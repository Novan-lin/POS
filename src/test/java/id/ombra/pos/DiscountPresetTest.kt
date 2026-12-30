package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class DiscountPresetTest {
    @Test fun ownerPresetAndSaleSnapshot() {
        val item = Item("Kopi","Minuman",20000)
        val preset = DiscountPreset("Promo",rate=10)
        val base = Store().put(item)
        assertThrows(IllegalArgumentException::class.java) { base.saveDiscount(preset,false) }
        val saved = base.saveDiscount(preset,true)
        assertThrows(IllegalArgumentException::class.java) { saved.saveDiscount(DiscountPreset("promo", fixed=5000),true) }
        val cart = saved.add(item).applyDiscount(preset.rate,preset.fixed)
        assertEquals(18000L, cart.draft.total)
        val paid = cart.pay(cart.draft.id,"Cash",18000)
        val changed = paid.saveDiscount(preset.copy(rate=20),true).deleteDiscount(preset.id,true)
        assertEquals(18000L,changed.history.single().total)
        assertTrue(changed.rules.discounts.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { saved.add(item).applyDiscount(0,20001) }
        changed.validate()
    }
}
