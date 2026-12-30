package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class OnboardingPrinterTest {
    @Test fun freshOnboardingDoesNotLockLegacyStores() {
        val empty = Store()
        assertTrue(empty.requiresOnboarding())
        val owner = Staff("Pemilik", "Owner", "salt", pinHash("123456", "salt"))
        val ready = empty.setupOwner("Cafe", owner)
        assertEquals("Cafe", ready.shop.name)
        assertFalse(ready.requiresOnboarding())
        assertTrue(ready.staff.single().matches("123456"))
        assertThrows(IllegalArgumentException::class.java) { ready.setupOwner("Other", owner) }
        val legacy = Store().put(Item("Menu", "Coffee", 20000))
        assertFalse(legacy.requiresOnboarding())
        assertThrows(IllegalArgumentException::class.java) { legacy.setupOwner("Cafe", owner) }
    }

    @Test fun receiptWidthsPayloadAndKitchenDoNotExposePrices() {
        val p = Item("Kopi Café dengan nama produk yang sangat panjang", "Coffee", 58000)
        val bill = Store().put(p).add(p, note = "Tanpa es").let { it.pay(it.draft.id, "Kombinasi", 50000, qris = 18000) }.history.single()
        val logo = byteArrayOf(27, 97, 1, 29, 118, 48, 0, 1, 0, 1, 0, 127, 10, 27, 97, 0)
        for (width in listOf(32, 48)) {
            val shop = Shop(name = "Ombra Cafe", width = width, logo = java.util.Base64.getEncoder().encodeToString(logo))
            val text = receiptText(shop, bill)
            assertTrue(text.lines().all { it.length <= width })
            assertTrue(text.contains("Cafe"))
            assertTrue(text.contains("Cash Rp40.000"))
            assertTrue(text.contains("QRIS Rp18.000"))
            assertTrue(text.contains("Kembali tunai Rp10.000"))
            val payload = receiptPayload(shop, bill)
            assertArrayEquals(byteArrayOf(27,64) + logo, payload.take(2 + logo.size).toByteArray())
            val kitchen = receiptPayload(shop, bill, true)
            assertArrayEquals(byteArrayOf(27,64), kitchen.take(2).toByteArray())
            assertFalse(kitchen.drop(2).toByteArray().decodeToString().contains("Rp"))
            assertTrue(kitchen.drop(2).toByteArray().decodeToString().contains("Tanpa es"))
            assertNotEquals(payload.size, kitchen.size)
        }
    }
}
