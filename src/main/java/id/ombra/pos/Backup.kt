package id.ombra.pos

import android.app.job.*
import android.content.*
import android.net.Uri
import android.provider.DocumentsContract
import android.security.keystore.*
import android.util.Base64
import java.security.*
import javax.crypto.*
import javax.crypto.spec.*
import kotlinx.coroutines.*
import kotlinx.serialization.*

@Serializable data class Snapshot(val time: String, val store: Store)

private fun encrypt(key: SecretKey, bytes: ByteArray): ByteArray {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key)
    return cipher.iv + cipher.doFinal(bytes)
}

private fun decrypt(key: SecretKey, bytes: ByteArray): ByteArray {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes, 0, 12))
    return cipher.doFinal(bytes, 12, bytes.size - 12)
}

private fun derive(password: String, salt: ByteArray): SecretKey {
    val spec = PBEKeySpec(password.toCharArray(), salt, 600000, 256)
    return SecretKeySpec(
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,
        "AES",
    )
}

fun backup(s: Store, password: String): ByteArray {
    require(password.length >= 8) { "Gunakan minimal 8 karakter" }
    val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
    val data = storeJson.encodeToString(Snapshot(now(), s)).toByteArray()
    require(data.size <= MAX_BACKUP_BYTES - 44) { "Cadangan melebihi 64 MB. File belum dibuat." }
    return salt + encrypt(derive(password, salt), data)
}

fun restore(bytes: ByteArray, password: String): Snapshot {
    require(bytes.size > 44)
    val data = decrypt(derive(password, bytes.copyOf(16)), bytes.copyOfRange(16, bytes.size))
    return storeJson.decodeFromString<Snapshot>(data.decodeToString()).also { it.store.validate() }
}

// Android AtomicFile keeps the previous recovery snapshot if the new write fails.
fun writeRecovery(file: java.io.File, bytes: ByteArray) {
    val atomic = android.util.AtomicFile(file)
    val stream = atomic.startWrite()
    try {
        stream.write(bytes)
        atomic.finishWrite(stream)
    } catch (e: Exception) {
        atomic.failWrite(stream)
        throw e
    }
}

private fun deviceKey(): SecretKey {
    val alias = "OmbraDaily"
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    return store.getKey(alias, null) as? SecretKey
        ?: KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(
                        alias,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                    )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
            generateKey()
        }
}

fun Context.prefs() = getSharedPreferences("backup", Context.MODE_PRIVATE)

fun Context.schedule(folder: Uri, password: String) {
    contentResolver.takePersistableUriPermission(
        folder,
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
    )
    val token = Base64.encodeToString(encrypt(deviceKey(), password.toByteArray()), Base64.NO_WRAP)
    check(prefs().edit().putString("folder", folder.toString()).putString("token", token).commit())
    val info =
        JobInfo.Builder(42, ComponentName(this, DailyBackup::class.java))
            .setPersisted(true)
            .setPeriodic(86400000L)
            .build()
    check(getSystemService(JobScheduler::class.java).schedule(info) == JobScheduler.RESULT_SUCCESS)
}

class DailyBackup : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        work =
            CoroutineScope(Dispatchers.IO).launch {
                val ok =
                    runCatching {
                            val folder = Uri.parse(prefs().getString("folder", ""))
                            val token =
                                Base64.decode(prefs().getString("token", ""), Base64.NO_WRAP)
                            val password = decrypt(deviceKey(), token).decodeToString()
                            val data = backup(Ledger.get(applicationContext).read(), password)
                            val parent =
                                DocumentsContract.buildDocumentUriUsingTree(
                                    folder,
                                    DocumentsContract.getTreeDocumentId(folder),
                                )
                            val uri =
                                checkNotNull(
                                    DocumentsContract.createDocument(
                                        contentResolver,
                                        parent,
                                        "application/octet-stream",
                                        "Ombra-${now().replace(':','-')}.ombra",
                                    )
                                )
                            try {
                                checkNotNull(contentResolver.openOutputStream(uri)).use { it.write(data) }
                            } catch (e: Exception) {
                                runCatching { DocumentsContract.deleteDocument(contentResolver, uri) }
                                throw e
                            }
                        }
                        .isSuccess
                if (isActive) {
                    val edit = prefs().edit().putBoolean("failure", !ok)
                    if (ok) edit.putString("last", now())
                    edit.apply()
                    jobFinished(params, false)
                }
            }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }
}
