package id.ombra.pos

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Legacy no-account stores remain accessible; only genuinely empty installations
// require a first owner before sales.
fun Store.requiresOnboarding(): Boolean = staff.isEmpty() && items.isEmpty() && history.isEmpty() &&
    open.isEmpty() && expenses.isEmpty() && changes.isEmpty() && draft.emptyCart() && shifts.isEmpty() &&
    customers.isEmpty() && wallet.isEmpty() && inactiveOutlets.isEmpty()

fun Store.setupOwner(business: String, owner: Staff): Store {
    require(requiresOnboarding()) { "Data aplikasi berubah. Gunakan menu Pegawai." }
    require(business.isNotBlank() && business.length <= 120 && owner.name.isNotBlank() &&
        owner.role == "Owner" && owner.enabled && owner.salt.isNotBlank() && owner.hash.size == 32)
    return copy(shop = shop.copy(name = business.trim()), staff = listOf(owner.copy(name = owner.name.trim())))
        .log(owner.name.trim(), "Setup pemilik")
}

@Composable
fun OwnerOnboarding(s: Store, vm: Register) {
    var business by remember { mutableStateOf(s.shop.name) }
    var name by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 460.dp), shape = round) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = gap) {
                Title("Selamat datang di Ombra POS", 24)
                Text("Siapkan nama usaha dan PIN pemilik sebelum berjualan. Data tersimpan lokal di perangkat.", color = muted)
                if (!busy) RestoreButton(s, vm)
                Field("Nama usaha", business) { business = it }
                Field("Nama pemilik", name) { name = it }
                Field("PIN pemilik (6–12 angka)", pin, numeric = true, secret = true) { pin = it }
                Field("Ulangi PIN", confirm, numeric = true, secret = true) { confirm = it }
                if (confirm.isNotBlank() && pin != confirm) Text("PIN tidak sama.", color = MaterialTheme.colorScheme.error)
                Action("Buat akun pemilik", !busy && business.isNotBlank() && name.isNotBlank() && pin.length in 6..12 && pin == confirm) {
                    busy = true
                    val session = vm.session
                    val shopName = business.trim()
                    val ownerName = name.trim()
                    val secret = pin
                    vm.task {
                        try {
                            val salt = uid()
                            val owner = withContext(Dispatchers.Default) { Staff(ownerName, "Owner", salt, pinHash(secret, salt)) }
                            vm.edit({ vm.login(ownerName) }, expectedSession = session) {
                                it.setupOwner(shopName, owner)
                            }
                        } finally {
                            pin = ""; confirm = ""; busy = false
                        }
                    }
                }
            }
        }
    }
}
