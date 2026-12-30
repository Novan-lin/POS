package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class KitchenTest {
    @Test fun completesOnlyActiveOrdersWithoutChangingPaymentsOrDraftEdits() {
        val pending = Bill(customer = "Ayu")
        val paid = Bill(tracked = true, paid = now(), method = "Cash", received = 50000, stage = "Diproses")
        val ready = Bill(tracked = true, paid = now(), method = "QRIS", stage = "Siap")
        val finished = Bill(stage = "Selesai")
        val refunded = Bill(tracked = true, paid = now(), reversed = now())
        val hidden = Bill(paid = now())
        val store = Store(open = listOf(pending, finished), history = listOf(paid, ready, refunded, hidden),
            draft = pending.copy(note = "Tanpa es"))
        val active = store.kitchenOrders(false)
        assertEquals(setOf(pending, paid, ready), active.toSet())
        val result = store.completeKitchen(active)
        assertEquals(store.copy(
            open = listOf(pending.copy(stage = "Selesai"), finished),
            history = listOf(paid.copy(stage = "Selesai"), ready.copy(stage = "Selesai"), refunded, hidden),
            draft = store.draft.copy(stage = "Selesai")
        ), result)
        assertTrue(result.kitchenOrders(false).isEmpty())
        assertEquals(4, result.kitchenOrders(true).size)
    }

    @Test fun rejectsStaleOrRepeatedBatch() {
        val store = Store(open = listOf(Bill()))
        val active = store.kitchenOrders(false)
        val changed = store.copy(open = store.open + Bill())
        assertThrows(IllegalArgumentException::class.java) { changed.completeKitchen(active) }
        val result = store.completeKitchen(active)
        assertThrows(IllegalArgumentException::class.java) { result.completeKitchen(active) }
        assertThrows(IllegalArgumentException::class.java) { result.completeKitchen(emptyList()) }
    }
}
