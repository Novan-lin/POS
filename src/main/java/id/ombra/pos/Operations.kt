package id.ombra.pos

import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.serialization.Serializable

@Serializable
data class Staff(
    val name: String,
    val role: String,
    val salt: String,
    val hash: ByteArray,
    val enabled: Boolean = true,
) {
    fun matches(pin: String) = MessageDigest.isEqual(hash, pinHash(pin, salt))

    override fun equals(other: Any?) =
        other is Staff &&
            salt == other.salt &&
            hash.contentEquals(other.hash) &&
            enabled == other.enabled &&
            name == other.name &&
            role == other.role

    override fun hashCode() = salt.hashCode()
}

fun pinHash(pin: String, salt: String): ByteArray {
    require(pin.length in 6..12 && pin.all { it in '0'..'9' }) { "PIN harus 6–12 angka" }
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(pin.toCharArray(), salt.toByteArray(), 210000, 256))
        .encoded
}

@Serializable data class LogEntry(val who: String, val event: String, val time: String = now())

@Serializable
data class Movement(val amount: Long, val note: String, val who: String, val time: String = now())

@Serializable
data class Shift(
    val who: String,
    val initial: Long,
    val start: String = now(),
    val id: String = uid(),
    val moves: List<Movement> = emptyList(),
    val close: String = "",
    val actual: Long? = null,
    val closer: String = "",
)

@Serializable
data class Customer(
    val name: String,
    val phone: String,
    val member: Boolean = false,
    val id: String = uid(),
)

@Serializable
data class Settlement(
    val amount: Long,
    val method: String,
    val time: String,
    val shift: String,
    val staff: String,
)

@Serializable
data class Rules(
    val features: Set<String> =
        setOf(
            "Antrean",
            "Dapur",
            "Diskon",
            "Pelanggan",
            "Barcode",
            "Resep",
            "Kedaluwarsa",
            "Grosir",
            "Membership",
            "Kasbon",
            "Saldo titipan",
            "Survei",
            "Pajak",
            "Layanan",
            "Takeaway",
            "QRIS",
            "Paket",
            "Open Bill",
            "Absensi",
        ),
    val dine: Int = 0,
    val take: Int = 0,
    val member: Int = 0,
    val cashLabel: String = "Tunai",
    val qrLabel: String = "QR statis",
    val discounts: List<DiscountPreset> = emptyList(),
    val points: PointPolicy = PointPolicy(),
)

fun Store.has(feature: String) = feature in rules.features

fun Store.log(who: String, event: String) = copy(logs = listOf(LogEntry(who, event)) + logs)

fun Store.startShift(who: String, amount: Long): Store {
    require(has("Shift") && activeShift == null && amount >= 0) { "Periksa status shift" }
    return copy(shifts = listOf(Shift(who, amount)) + shifts).log(who, "Buka shift")
}

fun Store.closeShift(who: String, actual: Long): Store {
    val shift = requireNotNull(activeShift)
    require(actual >= 0)
    return copy(
            shifts =
                listOf(shift.copy(close = now(), actual = actual, closer = who)) + shifts.drop(1)
        )
        .log(who, "Tutup shift")
}

fun Store.expected(s: Shift) =
    s.initial + s.moves.sumOf { it.amount } -
        expenses.filter { it.shift == s.id }.sumOf { it.amount } +
        wallet.filter { it.shift == s.id }.sumOf { it.cashDelta } +
        history.sumOf { b ->
            b.collections.filter { it.shift == s.id && it.method == "Cash" }.sumOf { it.amount } -
                (if (b.refundShift == s.id)
                    if (b.method == "Cash" && b.collections.isEmpty()) b.total
                    else b.collections.filter { it.method == "Cash" }.sumOf { it.amount }
                else 0L)
        }

// Equivalent to expected(shift), but one pass for the multi-shift report.
fun Store.expectedAllShifts(): Map<String, Long> {
    if (shifts.isEmpty()) return emptyMap()
    val totals = shifts.associate { it.id to (it.initial + it.moves.sumOf { move -> move.amount }) }.toMutableMap()
    fun add(id: String, value: Long) {
        if (id in totals) totals[id] = totals.getValue(id) + value
    }
    expenses.forEach { add(it.shift, -it.amount) }
    wallet.forEach { add(it.shift, it.cashDelta) }
    history.forEach { bill ->
        val receipts = bill.collections.filter { it.method == "Cash" }
        receipts.forEach { add(it.shift, it.amount) }
        if (bill.refundShift in totals) add(bill.refundShift,
            -(if (bill.method == "Cash" && bill.collections.isEmpty()) bill.total else receipts.sumOf { it.amount }))
    }
    return totals
}

fun Store.points(id: String) =
    history
        .filter {
            it.client == id && it.reversed.isBlank() && it.paid.isNotBlank() && it.balance == 0L
        }
        .sumOf { it.earned - it.used }

fun Store.collect(id: String, amount: Long, method: String, who: String): Store {
    require(has("Kasbon") && (method != "QRIS" || has("QRIS"))) { "Metode pembayaran nonaktif" }
    val b = history.first { it.id == id }
    require(
        b.method == "Kasbon" &&
            amount in 1..b.balance &&
            b.reversed.isEmpty() &&
            method in listOf("Cash", "QRIS")
    ) {
        "Periksa sisa tagihan"
    }
    val c = Settlement(amount, method, now(), shiftId(), who)
    return copy(
            history =
                history.map { if (it.id == id) b.copy(collections = b.collections + c) else it }
        )
        .log(who, "Pelunasan #${b.number} ${money(amount)}")
}

fun Store.shiftId(): String {
    require(!has("Shift") || activeShift != null) { "Buka shift dahulu" }
    return activeShift?.id.orEmpty()
}

fun Store.numbered(b: Bill): Bill {
    val prior = open.find { it.id == b.id }
    val changed =
        prior != null &&
            (prior.lines != b.lines || prior.note != b.note || prior.takeaway != b.takeaway)
    val order = if (changed) b.copy(stage = "Baru") else b
    if (!has("Antrean") || b.queue > 0) return order.copy(tracked = order.tracked || has("Dapur"))
    val today = now().take(10)
    return order.copy(
        queue =
            1 + ((history + open).filter { it.queueDate == today }.maxOfOrNull { it.queue } ?: 0),
        queueDate = today,
        tracked = true,
    )
}

fun Store.service(takeaway: Boolean) =
    if (!has("Layanan")) 0 else if (takeaway) rules.take else rules.dine

fun Bill.breakdown() =
    listOf(
            "Subtotal" to subtotal,
            "Diskon" to -discount,
            "Poin" to -used * pointValue,
            "Pajak" to tax,
            "Layanan" to serviceFee,
        )
        .filter { it.second != 0L }

fun Rules.toggleFeature(feature: String, on: Boolean): Rules {
    val next = features.toMutableSet()
    if (on) {
        next.add(feature)
        if (feature in setOf("Kasbon", "Membership", "Saldo titipan")) next.add("Pelanggan")
    } else {
        next.remove(feature)
        if (feature == "Pelanggan") next.removeAll(setOf("Kasbon", "Membership", "Saldo titipan"))
    }
    return copy(features = next)
}

fun Store.expiryWarnings(day: java.time.LocalDate = java.time.LocalDate.now()): List<Item> =
    if (!has("Kedaluwarsa")) emptyList()
    else items.filter { it.active && it.expiry.isNotBlank() && it.expiry <= day.plusDays(7).toString() }.sortedBy { it.expiry }

fun Store.inCatalog(item: Item): Boolean =
    item.active && item.unit.isEmpty() && !item.group.trim().equals("Bahan baku", ignoreCase = true) &&
        (item.parts.isEmpty() || has("Paket"))

fun Store.catalogCategories(): List<String> {
    val groups = items.filter(::inCatalog).mapTo(linkedSetOf()) { it.group }
    return (listOf("Semua") + shop.groups.filter { it in groups } + groups).distinct()
}

// Recent non-refunded paid sales only, excluding open and cancelled orders.
fun Store.bestSellerUnits(day: java.time.LocalDate = java.time.LocalDate.now()): Map<String, Long> {
    val start = day.minusDays(29).toString()
    val end = day.toString()
    val result = mutableMapOf<String, Long>()
    history.filter { it.paid.take(10) in start..end && it.reversed.isBlank() }.forEach { bill ->
        bill.lines.forEach { line -> result[line.id] = (result[line.id] ?: 0L) + line.qty }
    }
    return result
}

fun Store.filteredCatalog(group: String, query: String, quick: String, rank: Map<String, Long>): List<Item> {
    val found = items.filter {
        inCatalog(it) && (group == "Semua" || it.group == group) && it.name.contains(query, true) &&
            when (quick) {
                "Favorit" -> it.favorite
                "Terlaris 30 hari" -> (rank[it.id] ?: 0L) > 0L
                else -> true
            }
    }
    return if (quick == "Terlaris 30 hari")
        found.sortedWith(compareByDescending<Item> { rank[it.id] ?: 0L }.thenBy { it.name.lowercase() })
    else found
}

fun Store.scanProduct(code: String): Item? = if (!has("Barcode") || code.isBlank()) null
    else items.firstOrNull { it.barcode == code.trim() && inCatalog(it) }

fun Store.attendance(actor: String, previous: LogEntry?): Store {
    require(has("Absensi") && staff.any { it.name == actor && it.enabled }) { "Absensi tidak tersedia" }
    val last = logs.firstOrNull { it.who == actor && it.event in listOf("Absen masuk", "Absen pulang") }
    require(last == previous) { "Absensi telah berubah, periksa ulang" }
    return log(actor, if (last?.event == "Absen masuk") "Absen pulang" else "Absen masuk")
}

fun Store.submitSurvey(id: String, rating: Int): Store {
    require(has("Survei") && rating in 1..5) { "Nilai survei 1–5" }
    val b = history.find { it.id == id }
    require(b != null && b.paid.isNotBlank() && b.reversed.isBlank() && b.rating == 0) { "Survei sudah dicatat atau transaksi tidak aktif" }
    return copy(history = history.map { if (it.id == id) it.copy(rating = rating) else it })
}

fun Store.advanceKitchen(expected: Bill): Store {
    require(has("Dapur") || has("Antrean")) { "Pesanan sedang nonaktif" }
    val current = (open + history).find { it.id == expected.id }
    require(current == expected && expected.reversed.isBlank() && (expected.tracked || expected.paid.isBlank())) { "Pesanan telah berubah" }
    val next = when(expected.stage) { "Baru" -> "Diproses"; "Diproses" -> "Siap"; "Siap" -> "Selesai"; else -> error("Pesanan sudah selesai") }
    fun update(b: Bill) = if (b.id == expected.id) b.copy(stage=next) else b
    return copy(open=open.map(::update), history=history.map(::update), draft=update(draft))
}

fun Store.kitchenOrders(done: Boolean): List<Bill> =
    (open + history).filter {
        it.reversed.isEmpty() && (it.stage == "Selesai") == done &&
            (it.tracked || it.paid.isEmpty())
    }.sortedBy { it.opened }

fun Store.completeKitchen(expected: List<Bill>): Store {
    require(has("Dapur") || has("Antrean")) { "Pesanan sedang nonaktif" }
    require(expected.isNotEmpty() && kitchenOrders(false) == expected) {
        "Daftar pesanan berubah. Periksa kembali pesanan aktif."
    }
    val ids = expected.mapTo(mutableSetOf()) { it.id }
    fun finish(b: Bill) = if (b.id in ids) b.copy(stage = "Selesai") else b
    return copy(open = open.map(::finish), history = history.map(::finish), draft = finish(draft))
}
