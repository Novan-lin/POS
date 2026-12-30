package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class AuditFinalTest {
    @Test fun lockedSplitPreventsCompositionChangesButAllowsCostUpdates() {
        val raw = Item("Susu", "Bahan baku", 1, cost = 10, stock = 1000, unit = "ml")
        val latte = Item("Latte", "Coffee", 20000, recipe = mapOf(raw.id to 150))
        val pack = Item("Paket", "Paket", 35000, parts = mapOf(latte.id to 2))
        val s = Store().put(raw).put(latte).put(pack).add(pack).add(pack)
        val split = s.splitDraft(s.draft, mapOf(0 to 1), "Owner")
        assertThrows(IllegalArgumentException::class.java) { split.put(latte.copy(recipe = mapOf(raw.id to 160))) }
        assertThrows(IllegalArgumentException::class.java) { split.put(raw.copy(unit = "g")) }
        val changed = split.put(raw.copy(cost = 12))
        assertEquals(10L, changed.draft.lines.single().parts.single().cost)
        assertEquals(35000L, changed.draft.total)
        val paid = changed.pay(changed.draft.id, "Cash", 35000)
        assertEquals(700, paid.item(raw.id).stock)
    }

    @Test fun undoChecksCurrentStockAndBlockedCatalogProducts() {
        val p = Item("Roti", "Makanan", 10000, stock = 1)
        val s = Store().put(p).add(p)
        val removed = s.quantity(0, -1)
        assertEquals(s.draft, removed.undoDraftRemoval(removed.draft, s.draft).draft)
        val depleted = removed.put(p.copy(stock = 0))
        assertThrows(IllegalArgumentException::class.java) { depleted.undoDraftRemoval(removed.draft, s.draft) }
        val hidden = Item("Bahan lama", "BAHAN BAKU", 1000)
        val hiddenStore = Store().put(hidden)
        assertThrows(IllegalArgumentException::class.java) { hiddenStore.add(hidden) }
        val pack = Item("Paket", "Paket", 10000, parts = mapOf(p.id to 1))
        val disabled = Store(rules = Rules(features = Rules().features - "Paket")).put(p).put(pack)
        assertThrows(IllegalArgumentException::class.java) { disabled.add(pack) }
    }
}
