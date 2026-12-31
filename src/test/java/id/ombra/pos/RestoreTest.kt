package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class RestoreTest {
    private val empty = Store()
    private val owner = Staff("Owner", "Owner", "sample", ByteArray(32))
    private val setup = empty.copy(staff = listOf(owner))
    private val product = Item("Latte", "Coffee", 18000)
    private val populated = setup.put(product)

    @Test fun filePickerRejectsEmptyAndTruncatedFiles() {
        for (size in listOf(0,1,44)) {
            assertThrows(IllegalArgumentException::class.java) { ByteArray(size).inputStream().readBackup() }
        }
        val bytes = backup(populated, "test-1234")
        val loaded = restore(bytes.inputStream().readBackup(), "test-1234")
        assertEquals(populated, loaded.store)
        assertTrue(loaded.store.backupSummary().contains("1 produk"))
    }

    @Test fun neverReplaceBusinessDataWithBlankInstallation() {
        assertNotNull(populated.restoreBlock(empty))
        assertNotNull(populated.restoreBlock(setup))
        assertNull(empty.restoreBlock(populated))
        assertNull(setup.restoreBlock(populated))
        assertNotNull(setup.copy(customers = listOf(Customer("Uji","081234"))).restoreBlock(setup))
    }

    @Test fun showsInactiveOutletDataAndGuardsMultiOutletRestore() {
        val both = populated.createOutlet("Baru", "Owner")
        val swapped = both.switchOutlet(both.inactiveOutlets.single().outletId, "Owner")
        assertTrue(swapped.items.isEmpty())
        assertTrue(swapped.hasBusinessData())
        assertTrue(swapped.inactiveOutlets.single().backupSummary().contains("1 produk"))
        val chosen = swapped.restoreAt(populated.outletId)
        assertEquals(populated.items, chosen.items)
        assertEquals(swapped, chosen.restoreAt(swapped.outletId))
        chosen.validate()
        val active = swapped.copy(rules = Rules(features = Rules().features + "Shift")).startShift("Owner", 0)
        assertThrows(IllegalArgumentException::class.java) { active.restoreAt(populated.outletId) }
        assertNull(populated.restoreBlock(swapped))
        assertNotNull(swapped.restoreBlock(populated))
    }
}
