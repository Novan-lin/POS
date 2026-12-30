package id.ombra.pos

import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class StoreSectionsTest {
    @Test fun oldAndNewSplitFormatsKeepAllData() {
        val salt = uid()
        val owner = Staff("Owner", "Owner", salt, pinHash("123456",salt))
        val client = Customer("Demo", "081234")
        val old = Store(staff=listOf(owner)).putClient(client).moveWallet(client.id,5000,"Owner",true,"deposit")
        val full = old.createOutlet("Cabang","Owner")
        val previous = mapOf("current" to storeJson.encodeToString(full.copy(history=emptyList(),changes=emptyList(),expenses=emptyList(),inactiveOutlets=emptyList())),
            "history" to storeJson.encodeToString(full.history), "changes" to storeJson.encodeToString(full.changes),
            "expenses" to storeJson.encodeToString(full.expenses), "outlets" to storeJson.encodeToString(full.inactiveOutlets))
        assertEquals(full, decodeSections(previous.keys,previous::getValue))
        val next = previous + mapOf("current" to full.encodeCurrentSection(), "wallet" to storeJson.encodeToString(full.wallet))
        assertEquals(full, decodeSections(next.keys,next::getValue))
        val legacy = mapOf("current" to storeJson.encodeToString(Store()), "history" to "[]", "changes" to "[]", "expenses" to "[]")
        val restored = decodeSections(legacy.keys,legacy::getValue)
        assertEquals("utama",restored.outletId)
        assertTrue(restored.wallet.isEmpty())
        assertTrue(restored.inactiveOutlets.isEmpty())
    }
}
