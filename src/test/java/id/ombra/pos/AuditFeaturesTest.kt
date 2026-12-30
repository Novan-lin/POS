package id.ombra.pos

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AuditFeaturesTest {
    @Test fun barcodeAndExpiryBoundary() {
        val today = LocalDate.of(2026,12,30)
        val expired = Item("Lama","Uji",1000,barcode="001",expiry="2026-12-29")
        val soon = Item("Segera","Uji",1000,barcode="002",expiry="2027-01-06")
        val later = Item("Nanti","Uji",1000,expiry="2027-01-07")
        val inactive = Item("Arsip","Uji",1000,expiry="2026-12-29",active=false)
        val store = Store().put(expired).put(soon).put(later).put(inactive)
        assertEquals(listOf(expired.id,soon.id),store.expiryWarnings(today).map { it.id })
        assertEquals(expired,store.scanProduct("001"))
        assertNull(store.scanProduct("1"))
        val disabled = store.copy(rules=store.rules.toggleFeature("Barcode",false).toggleFeature("Kedaluwarsa",false))
        assertNull(disabled.scanProduct("001"))
        assertTrue(disabled.expiryWarnings(today).isEmpty())
    }
    @Test fun attendanceKitchenSurveyAndReceipt() {
        val salt = uid()
        val owner = Staff("Owner","Owner",salt,pinHash("123456",salt))
        val item = Item("Tea","Uji",10000,3000)
        val base = Store(staff=listOf(owner),rules=Rules(cashLabel="Kas tunai")).put(item)
        val arrived = base.attendance("Owner",null)
        val last = arrived.logs.first()
        assertEquals("Absen masuk",last.event)
        assertThrows(IllegalArgumentException::class.java) { arrived.attendance("Owner",null) }
        assertEquals("Absen pulang",arrived.attendance("Owner",last).logs.first().event)
        val draft = arrived.add(item)
        val cart = draft.copy(draft=draft.draft.copy(customer="Demo",note="Tanpa gula"))
        val held = cart.saveBill()
        val pending = held.open.single()
        val cooking = held.advanceKitchen(pending)
        assertEquals("Diproses",cooking.open.single().stage)
        assertThrows(IllegalArgumentException::class.java) { cooking.advanceKitchen(pending) }
        val sale = cooking.copy(draft=cooking.open.single()).pay(pending.id,"Cash",10000,"Owner")
        val rated = sale.submitSurvey(pending.id,4)
        assertEquals(4,rated.history.single().rating)
        assertThrows(IllegalArgumentException::class.java) { rated.submitSurvey(pending.id,5) }
        val receipt = receiptText(rated.shop.copy(compact=true),rated.history.single())
        assertTrue(receipt.contains("Tanpa gula"))
        assertTrue(receipt.contains("Kas tunai"))
        assertTrue(receipt.contains("Antrean"))
        assertFalse(receiptText(rated.shop,rated.history.single(),true).contains("Rp"))
        assertEquals(4,report(rated,now().take(10),now().take(10)).getValue("Survei").last().last())
    }
}
