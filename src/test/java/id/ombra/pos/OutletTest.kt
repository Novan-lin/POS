package id.ombra.pos

import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class OutletTest {
    private val salt = uid()
    private val owner = Staff("Owner", "Owner", salt, pinHash("123456", salt))
    private val coffee = Item("Kopi", "Minuman", 20000, 5000, 10)
    private val client = Customer("Demo", "0812")
    private val base = Store(staff = listOf(owner)).put(coffee).putClient(client)

    @Test fun isolateAndRestoreAllOutlets() {
        val cart = base.selectClient(client).add(coffee)
        val paid = cart.pay(cart.draft.id, "Cash", 40000, "Owner", saveChange = 20000)
        val withTwo = paid.createOutlet("Cabang Barat", "Owner")
        val newId = withTwo.inactiveOutlets.single().outletId
        val other = withTwo.switchOutlet(newId, "Owner")
        assertEquals("Cabang Barat", other.outletLabel)
        assertTrue(other.history.isEmpty())
        assertTrue(other.items.isEmpty())
        assertTrue(other.customers.isEmpty())
        assertTrue(other.wallet.isEmpty())
        val item = Item("Teh", "Minuman", 10000, 2000, 4)
        val c2 = other.put(item).add(item)
        val second = c2.pay(c2.draft.id,"Cash", 10000)
        val restored = restore(backup(second,"testoutlet"),"testoutlet").store
        assertEquals(second, restored)
        val back = restored.switchOutlet("utama", "Owner")
        assertEquals(9,back.item(coffee.id).stock)
        assertEquals(20000L,back.walletBalance(client.id))
        assertEquals(20000L,back.outletSales(now().take(10)))
        assertEquals(10000L,back.inactiveOutlets.single().outletSales(now().take(10)))
        assertEquals(1,back.history.size)
        val summary = back.outletSummary(now().take(10), now().take(10))
        assertEquals(listOf("Total", 30000L, 50000L, 0L), summary.last())
        assertTrue(back.receiptShop().name.contains("Outlet utama"))
        back.validate()
    }
    @Test fun emptyCartWithTableCustomerAndNoteStaysAtOriginalOutlet() {
        val first = base.createOutlet("Cabang", "Owner").chooseTable("01").selectClient(client)
        val empty = first.copy(draft = first.draft.copy(note = "Tanpa gula"))
        val other = empty.switchOutlet(first.inactiveOutlets.single().outletId, "Owner")
        assertTrue(other.draft.emptyCart())
        assertEquals(empty.draft, other.switchOutlet(empty.outletId, "Owner").draft)
        val saved = first.add(coffee).saveBill()
        val back = saved.switchOutlet(other.outletId, "Owner").switchOutlet(first.outletId, "Owner")
        assertEquals(saved.open, back.open)
    }

    @Test fun guardsAndLegacy() {
        val legacy = storeJson.decodeFromString<Store>("""{"version":1}""")
        assertEquals("utama",legacy.outletId)
        assertTrue(legacy.inactiveOutlets.isEmpty())
        assertThrows(IllegalArgumentException::class.java){base.createOutlet("Cabang","Kasir")}
        val new = base.createOutlet("Cabang","Owner")
        val id = new.inactiveOutlets.single().outletId
        assertThrows(IllegalArgumentException::class.java){new.createOutlet("cabang","Owner")}
        assertThrows(IllegalArgumentException::class.java){new.add(coffee).switchOutlet(id,"Owner")}
        val shift = new.copy(rules=Rules(features=Rules().features+"Shift")).startShift("Owner",0)
        assertThrows(IllegalArgumentException::class.java){shift.switchOutlet(id,"Owner")}
        assertThrows(IllegalArgumentException::class.java){new.switchOutlet(id,"Kasir")}
        assertEquals(new,storeJson.decodeFromString<Store>(storeJson.encodeToString(new)))
    }
}
