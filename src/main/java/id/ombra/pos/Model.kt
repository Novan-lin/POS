package id.ombra.pos

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.serialization.Serializable

val storeJson = kotlinx.serialization.json.Json { encodeDefaults = true }

fun uid() = UUID.randomUUID().toString()

fun now() = LocalDateTime.now().withNano(0).toString().replace('T', ' ')

fun money(amount: Long) = "Rp" + "%,d".format(java.util.Locale.US, amount).replace(',', '.')

fun suggestions(total: Long): List<Long> {
    val step =
        when {
            total < 40000 -> 5000L
            total < 90000 -> 10000L
            else -> 50000L
        }
    val first = (total / step + 1) * step
    val second =
        when {
            total < 15000 -> 20000L
            total < 40000 -> 50000L
            total < 90000 -> 100000L
            else -> first + step
        }
    return listOf(first, second)
}

@Serializable
data class Item(
    val name: String,
    val group: String,
    val price: Long,
    val cost: Long? = null,
    val stock: Int? = null,
    val minimum: Int = 0,
    val parts: Map<String, Int> = emptyMap(),
    val active: Boolean = true,
    val id: String = uid(),
    val barcode: String = "",
    val expiry: String = "",
    val unit: String = "",
    val recipe: Map<String, Int> = emptyMap(),
    val taxRate: Int = 0,
    val bulkQty: Int = 0,
    val bulkPrice: Long = 0,
    val favorite: Boolean = false,
    val modifierGroups: List<ModifierGroup> = emptyList(),
)

@Serializable data class Part(val id: String, val name: String, val qty: Int, val cost: Long?)

@Serializable
data class Line(
    val id: String,
    val name: String,
    val price: Long,
    val parts: List<Part>,
    val qty: Int = 1,
    val taxRate: Int = 0,
    val bulkQty: Int = 0,
    val bulkPrice: Long = 0,
    val option: String = "",
    val bulkAcrossOptions: Boolean = false,
    val modifiers: List<ModifierSelection> = emptyList(),
) {
    val amount
        get() = unitPrice * qty

    val unitPrice
        get() = (if (bulkQty > 0 && (qty >= bulkQty || bulkAcrossOptions)) bulkPrice else price) +
            modifiers.sumOf { it.price }

    val consumedParts: List<Part>
        get() = parts + modifiers.mapNotNull { it.part }

    val displayOption: String
        get() = (modifiers.map { "${it.group}: ${it.name}" } + option).filter { it.isNotBlank() }.joinToString(" · ")
}

@Serializable
data class Bill(
    val id: String = uid(),
    val opened: String = now(),
    val customer: String = "",
    val takeaway: Boolean = false,
    val table: String = "",
    val visit: String = "",
    val note: String = "",
    val lines: List<Line> = emptyList(),
    val paid: String = "",
    val method: String = "",
    val received: Long = 0,
    val reversed: String = "",
    val reason: String = "",
    val returned: Set<String> = emptySet(),
    val queue: Int = 0,
    val queueDate: String = "",
    val stage: String = "Baru",
    val tracked: Boolean = false,
    val staff: String = "",
    val refundShift: String = "",
    val rate: Int = 0,
    val fixed: Long = 0,
    val service: Int = 0,
    val client: String = "",
    val loyalty: Int = 0,
    val used: Long = 0,
    val earned: Long = 0,
    val collections: List<Settlement> = emptyList(),
    val rating: Int = 0,
    val label: String = "",
    val changeSaved: Long = 0,
    val splitPricing: SplitPricing? = null,
    val pointValue: Long = 1_000L,
) {
    val number
        get() = id.take(8).uppercase()

    val subtotal
        get() = lines.sumOf { it.amount }

    val discount
        get() = splitPricing?.discount ?: minOf(subtotal, fixed + subtotal * maxOf(rate, loyalty) / 100)

    val base
        get() = subtotal - discount - used * pointValue

    val tax
        get() =
            splitPricing?.tax ?: if (subtotal == 0L) 0L
            else
                java.math.BigInteger.valueOf(lines.sumOf { it.amount * it.taxRate })
                    .multiply(base.toBigInteger())
                    .divide(subtotal.toBigInteger() * 100.toBigInteger())
                    .toLong()

    val serviceFee
        get() = splitPricing?.serviceFee ?: (base * service / 100)

    val total
        get() = base + tax + serviceFee

    val saldoUsed
        get() = collections.filter { it.method == "Saldo" }.sumOf { it.amount }

    val cashPart
        get() = if (method == "Cash" && collections.isEmpty()) total - saldoUsed
            else collections.filter { it.method == "Cash" }.sumOf { it.amount }

    val qrisPart
        get() = if (method == "QRIS" && collections.isEmpty()) total - saldoUsed
            else collections.filter { it.method == "QRIS" }.sumOf { it.amount }

    val cashChange
        get() = if (method in listOf("Cash", "Kombinasi")) received - cashPart - changeSaved else 0L

    val balance
        get() =
            if (method == "Kasbon" && reversed.isEmpty()) total - collections.sumOf { it.amount }
            else 0L

    val ticket
        get() = if (queue > 0) "A%03d".format(queue) else "#$number"

    val needs
        get() =
            lines
                .flatMap { line ->
                    line.consumedParts.map { it.copy(qty = Math.multiplyExact(it.qty, line.qty)) }
                }
                .groupBy { it.id }
                .mapValues { (_, parts) -> parts.sumOf { it.qty.toLong() }.toIntExact() }
}

fun Long.toIntExact() = Math.toIntExact(this)

@Serializable
data class Expense(
    val name: String,
    val category: String,
    val amount: Long,
    val source: String,
    val date: String,
    val purchase: Boolean,
    val note: String,
    val shift: String = "",
    val id: String = uid(),
)

@Serializable
data class Change(
    val name: String,
    val before: Int?,
    val after: Int?,
    val reason: String,
    val time: String = now(),
    val id: String = uid(),
)

@Serializable
data class Shop(
    val name: String = "Ombra",
    val address: String = "",
    val footer: String = "Terima kasih",
    val groups: List<String> = listOf("Coffee", "Non Coffee", "Makanan", "Paket"),
    val categories: List<String> = listOf("Bahan baku", "Listrik", "Transportasi", "Operasional"),
    val printer: String = "",
    val width: Int = 32,
    val compact: Boolean = false,
    val logo: String = "",
)

@Serializable
data class Store(
    val shop: Shop = Shop(),
    val items: List<Item> = emptyList(),
    val draft: Bill = Bill(),
    val open: List<Bill> = emptyList(),
    val history: List<Bill> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val changes: List<Change> = emptyList(),
    val version: Int = 1,
    val rules: Rules = Rules(),
    val staff: List<Staff> = emptyList(),
    val shifts: List<Shift> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val wallet: List<WalletEntry> = emptyList(),
    val outletId: String = "utama",
    val outletLabel: String = "Outlet utama",
    val inactiveOutlets: List<Store> = emptyList(),
    val tables: List<String> = defaultTables(),
    val seated: Map<String, String> = emptyMap(),
) {
    val activeShift
        get() = shifts.firstOrNull()?.takeIf { it.close.isEmpty() }

    fun item(id: String) = items.first { it.id == id }

    fun reserved(id: String, except: String = "") =
        open.filter { it.id != except }.sumOf { it.needs[id] ?: 0 }

    fun components(p: Item) =
        p.parts
            .ifEmpty { mapOf(p.id to 1) }
            .flatMap { (id, qty) ->
                val part = item(id)
                part.recipe
                    .ifEmpty { mapOf(id to 1) }
                    .map { (key, n) ->
                        val raw = item(key)
                        Part(key, raw.name, Math.multiplyExact(n, qty), raw.cost)
                    }
            }

    fun saleIssue(p: Item, parts: List<Part> = components(p)): String? {
        val today = LocalDate.now().toString()
        val products = listOf(p) + p.parts.keys.map(::item) + parts.map { item(it.id) }
        for (product in products) {
            if (!product.active) return "${product.name} nonaktif"
            if (product.expiry.isNotBlank() && product.expiry < today)
                return "${product.name} kedaluwarsa"
        }
        return if (p.unit.isNotBlank() || p.group.trim().equals("Bahan baku", ignoreCase = true))
            "Bahan tidak dijual langsung" else null
    }

    private fun checkLine(line: Line) {
        val p = item(line.id)
        val issue = saleIssue(p, line.consumedParts)
        require(issue == null) { issue.orEmpty() }
        require(components(p).map { it.id to it.qty } == line.parts.map { it.id to it.qty }) {
            "Komposisi ${p.name} berubah. Hapus lalu tambahkan ulang."
        }
    }

    // Additional portions that can be made with physical stock after Open Bill and cart
    // reservations. Null means no tracked component limits the product.
    fun productionCapacity(p: Item): Long? {
        val parts = components(p)
        if (saleIssue(p, parts) != null) return 0L
        val draftNeeds = draft.needs
        return parts.groupBy { it.id }.mapNotNull { (key, components) ->
            val product = item(key)
            product.stock?.let { stock ->
                val left = stock.toLong() - reserved(key, draft.id) - (draftNeeds[key] ?: 0)
                left.coerceAtLeast(0L) / components.sumOf { it.qty.toLong() }
            }
        }.minOrNull()
    }

    fun available(p: Item): Boolean = productionCapacity(p)?.let { it > 0L } ?: true

    // Estimate at current catalog cost; paid lines retain their own cost snapshots.
    fun estimatedCost(p: Item): Long? {
        val parts = components(p)
        if (parts.any { it.cost == null }) return null
        return parts.fold(0L) { total, part ->
            Math.addExact(total, Math.multiplyExact(part.cost!!, part.qty.toLong()))
        }
    }

    fun put(p: Item, reason: String = "Edit produk"): Store {
        require(
            p.name.isNotBlank() &&
                p.group.isNotBlank() &&
                p.price in 1..999999999 &&
                (p.cost ?: 0) in 0..999999999 &&
                p.minimum >= 0
        ) {
            "Periksa nama, kategori dan harga"
        }
        require(
            p.taxRate in 0..100 &&
                (p.bulkQty == 0 || (p.bulkQty in 2..999 && p.bulkPrice in 1..p.price))
        ) {
            "Periksa tarif pajak atau harga grosir"
        }
        require(p.barcode.isBlank() || items.none { it.id != p.id && it.barcode == p.barcode }) {
            "Barcode sudah dipakai"
        }
        require(p.expiry.isBlank() || runCatching { LocalDate.parse(p.expiry) }.isSuccess) {
            "Tanggal kedaluwarsa tidak valid"
        }
        require(p.unit.isBlank() || (p.stock != null && p.parts.isEmpty() && p.recipe.isEmpty())) {
            "Bahan wajib memiliki stok"
        }
        require(p.recipe.isEmpty() || (p.stock == null && p.parts.isEmpty())) {
            "Matikan stok produk untuk memakai resep"
        }
        p.recipe.forEach { (k, n) -> require(item(k).unit.isNotBlank() && n in 1..999999) }
        require(p.parts.isEmpty() || p.stock == null)
        p.parts.forEach { (id, q) ->
            require(
                id != p.id && item(id).parts.isEmpty() && item(id).unit.isBlank() && q in 1..999
            )
        }
        validateModifiers(p)
        val old = items.find { it.id == p.id }
        require(old == null || old.unit == p.unit) { "Satuan dasar produk yang sudah tersimpan tidak boleh diubah" }
        if (old != null && (old.recipe != p.recipe || old.parts != p.parts)) {
            val locked = (open + draft).filter { it.splitPricing != null }.any { bill ->
                bill.lines.any { line -> line.id == p.id || item(line.id).parts.containsKey(p.id) }
            }
            require(!locked) { "Selesaikan tagihan split yang memakai resep/paket ini dahulu" }
        }
        if (p.stock != null)
            require(p.stock >= reserved(p.id)) { "Stok di bawah jumlah yang dicadangkan" }
        if (old?.stock != null && p.stock == null)
            require(reserved(p.id) == 0) { "Selesaikan Open Bill dahulu" }
        val moves =
            if (old?.stock == p.stock) changes
            else listOf(Change(p.name, old?.stock, p.stock, reason)) + changes
        return copy(
            items = if (old == null) items + p else items.map { if (it.id == p.id) p else it },
            changes = moves,
            shop = shop.copy(groups = (shop.groups + p.group).distinct()),
        )
    }

    fun add(p: Item, selected: Set<String> = emptySet(), note: String = ""): Store {
        require(draft.splitPricing == null) { "Tagihan split terkunci. Bayar atau tutup sebelum menambah barang." }
        require(p.parts.isEmpty() || has("Paket")) { "Paket sedang nonaktif" }
        require(items.any { it.id == p.id && it.copy(stock = p.stock) == p }) {
            "Produk berubah. Pilih ulang produk"
        }
        require(available(p)) { saleIssue(p) ?: "Stok ${p.name} tidak cukup" }
        require(note.length <= 120)
        val options = selectModifiers(p, selected)
        val line =
            Line(
                p.id,
                p.name,
                p.price,
                components(p),
                taxRate = if (has("Pajak")) p.taxRate else 0,
                bulkQty = if (has("Grosir")) p.bulkQty else 0,
                bulkPrice = p.bulkPrice,
                option = note.trim(),
                modifiers = options,
            )
        checkLine(line)
        val i = draft.lines.indexOfFirst { it.copy(qty = 1, bulkAcrossOptions = false) == line }
        return if (i < 0) update(draft.lines + line) else quantity(i, 1)
    }

    fun configureLine(expected: Bill, index: Int, selected: Set<String>, note: String): Store {
        require(draft.splitPricing == null) { "Tagihan split terkunci" }
        require(draft == expected && index in draft.lines.indices && note.length <= 120) { "Pesanan berubah, buka ulang item" }
        val old = draft.lines[index]
        val options = if (selected == old.modifiers.map { it.id }.toSet()) old.modifiers
            else selectModifiers(item(old.id), selected)
        val line = old.copy(option = note.trim(), modifiers = options)
        checkLine(line)
        val lines = draft.lines.toMutableList()
        lines[index] = line
        return if (options == old.modifiers) copy(draft = draft.copy(lines = lines)) else update(lines)
    }

    fun quantity(index: Int, delta: Int): Store {
        require(draft.splitPricing == null) { "Tagihan split terkunci" }
        val lines = draft.lines.toMutableList()
        if (delta > 0) checkLine(lines[index])
        val qty = lines[index].qty + delta
        if (qty == 0) lines.removeAt(index) else lines[index] = lines[index].copy(qty = qty)
        return update(lines)
    }

    private fun update(lines: List<Line>): Store {
        // Different preparation notes on the same menu item still count toward one price tier.
        fun Line.tier() = copy(qty = 1, option = "", bulkAcrossOptions = false, modifiers = emptyList())
        val counts = lines.filter { it.bulkQty > 0 }.groupBy { it.tier() }
            .mapValues { (_, group) -> group.sumOf { it.qty } }
        val priced = lines.map { line ->
            if (line.bulkQty == 0) line
            else line.copy(bulkAcrossOptions = line.qty < line.bulkQty &&
                counts.getValue(line.tier()) >= line.bulkQty)
        }
        val bill =
            draft.copy(
                lines = priced,
                used = 0,
                service = service(draft.takeaway),
                fixed = if (lines.isEmpty()) 0L else draft.fixed,
                rate = if (lines.isEmpty()) 0 else draft.rate,
            ).reprice()
        checkStock(bill)
        return copy(draft = bill)
    }

    private fun checkStock(bill: Bill) {
        bill.splitPricing?.let { split ->
            require(split.subtotal == bill.subtotal && split.discount in 0..bill.subtotal &&
                split.tax >= 0L && split.serviceFee >= 0L) { "Alokasi tagihan split tidak valid" }
        }
        require(bill.base >= 0 && bill.rate in 0..100 && bill.fixed >= 0 && bill.used >= 0) {
            "Periksa diskon dan poin"
        }
        require(bill.lines.all { it.qty in 1..999 } && bill.total <= 999999999999L) {
            "Jumlah terlalu besar"
        }
        bill.needs.forEach { (id, amount) ->
            val p = item(id)
            if (p.stock != null) {
                val left = p.stock - reserved(id, bill.id)
                require(amount <= left) { "${p.name} tersisa $left" }
            }
        }
    }

    fun checkOrder() {
        require(draft.fixed <= draft.fixedLimit) { "Diskon melebihi sisa belanja. Atur ulang diskon." }
        draft.lines.forEach(::checkLine)
        checkCustomer(draft)
        checkStock(draft)
    }

    fun saveBill(): Store {
        require(has("Open Bill")) { "Open Bill sedang nonaktif" }
        require((draft.customer.isNotBlank() || draft.table.isNotEmpty()) && draft.lines.isNotEmpty()) {
            "Pilih meja atau isi nama pelanggan, lalu tambahkan produk"
        }
        checkOrder()
        return copy(
            seated = seat(draft),
            open = listOf(numbered(draft)) + open.filterNot { it.id == draft.id },
            draft = Bill(),
        )
    }

    fun cancel(id: String, reason: String): Store {
        require(reason.isNotBlank())
        val bill = open.first { it.id == id }
        return copy(
            open = open - bill,
            draft = if (id == draft.id) Bill() else draft,
            history = listOf(bill.copy(reversed = now(), reason = reason)) + history,
        )
    }

    fun pay(
        id: String,
        method: String,
        cash: Long,
        who: String = "Owner",
        saldo: Long = 0,
        saveChange: Long = 0,
        ownerPin: String = "",
        freeReason: String = "",
        qris: Long = 0L,
    ): Store {
        require(draft.id == id && draft.lines.isNotEmpty() && history.none { it.id == id }) {
            "Periksa riwayat transaksi"
        }
        checkOrder()
        val approver = if (draft.manualFreeSale) {
            val owner = staff.singleOrNull { it.role == "Owner" && it.enabled }
            require(owner != null) { "Daftarkan Owner sebelum memberi diskon penuh" }
            require(freeReason.isNotBlank() && owner.matches(ownerPin)) { "Periksa PIN Owner dan alasan" }
            owner.name
        } else null
        val shift = shiftId()
        val debt = method == "Kasbon"
        require(saldo in 0..draft.total && saveChange in 0..999999999999L && cash >= 0) { "Periksa nominal" }
        if (saldo > 0 || saveChange > 0) {
            checkWallet(draft.client)
            require(saldo <= walletBalance(draft.client)) { "Saldo tidak cukup" }
        }
        val due = draft.total - saldo
        val mixed = method == "Kombinasi"
        require(if (mixed) qris in 1 until due else qris == 0L) { "Periksa nominal QRIS" }
        val cashDue = due - qris
        require(saveChange == 0L || (method in listOf("Cash", "Kombinasi") && saveChange <= cash - cashDue)) {
            "Titipan tidak boleh melebihi kembalian"
        }
        require(
            if (debt)
                has("Kasbon") &&
                    draft.client.isNotBlank() &&
                    saldo == 0L && saveChange == 0L &&
                    cash < draft.total &&
                    draft.used == 0L
            else when (method) {
                "Cash" -> cash >= due && (saldo == 0L || due > 0L)
                "QRIS" -> cash == due && (due > 0L || saldo == 0L)
                "Kombinasi" -> cash >= cashDue
                "Saldo" -> saldo > 0L && due == 0L && cash == 0L
                else -> false
            }
        ) {
            "Periksa pembayaran dan pelanggan"
        }
        require(method !in listOf("QRIS", "Kombinasi") || has("QRIS")) { "QRIS sedang nonaktif" }
        val paidAt = now()
        val amount = if (debt) cash else cashDue
        val bill =
            numbered(draft)
                .copy(
                    staff = who,
                    label =
                        when (method) {
                            "Cash" -> rules.cashLabel
                            "QRIS" -> rules.qrLabel
                            "Kombinasi" -> "${rules.cashLabel} + ${rules.qrLabel}"
                            "Saldo" -> "Saldo titipan"
                            else -> "Kasbon"
                        },
                    earned =
                        if (
                            has("Membership") &&
                                customers.any { it.id == draft.client && it.member }
                        )
                            draft.base / rules.points.spend
                        else 0,
                    collections = buildList {
                        if (saldo > 0) add(Settlement(saldo, "Saldo", paidAt, shift, who))
                        if (amount > 0) add(Settlement(amount, if (debt || mixed) "Cash" else method, paidAt, shift, who))
                        if (mixed) add(Settlement(qris, "QRIS", paidAt, shift, who))
                    },
                    changeSaved = saveChange,
                    method = method,
                    received = cash,
                    paid = paidAt,
                )
        var result =
            copy(
                draft = Bill(),
                open = open.filterNot { it.id == id },
                seated = seat(bill),
                history = listOf(bill) + history,
                wallet = wallet + buildList {
                    if (saldo > 0) add(WalletEntry(bill.client, -saldo, 0, "Bayar pesanan", paidAt, shift, who, bill.id))
                    if (saveChange > 0) add(WalletEntry(bill.client, saveChange, saveChange, "Titip kembalian", paidAt, shift, who, bill.id))
                },
            )
        bill.needs.forEach { (key, qty) ->
            val p = result.item(key)
            if (p.stock != null)
                result = result.put(p.copy(stock = p.stock - qty), "Jual #${bill.number}")
        }
        return if (approver == null) result else result.log(
            who, "Diskon penuh #${bill.number} · ${money(bill.discount)} · disetujui $approver · ${freeReason.trim()}"
        )
    }

    fun refund(id: String, reason: String, returns: Set<String>, who: String = "Owner"): Store {
        val bill = history.first { it.id == id }
        require(bill.paid.isNotEmpty() && bill.reversed.isEmpty() && reason.isNotBlank())
        require(refundPointShortage(bill) == 0L) {
            "Poin sudah dipakai. Lepas poin di Open Bill atau selesaikan pembalikan penukaran dahulu."
        }
        require(returns.all { it in bill.needs })
        val reversed =
            bill.copy(
                refundShift = shiftId(),
                reason = reason,
                reversed = now(),
                returned = returns,
            )
        var result = copy(
            history = history.map { if (it.id == id) reversed else it },
            wallet = if (bill.saldoUsed == 0L) wallet else wallet + WalletEntry(
                bill.client, bill.saldoUsed, 0, "Refund saldo", reversed.reversed,
                reversed.refundShift, who, bill.id
            ),
        )
        returns.forEach {
            val p = result.item(it)
            if (p.stock != null)
                result =
                    result.put(
                        p.copy(stock = Math.addExact(p.stock, bill.needs.getValue(it))),
                        "Refund #${bill.number}",
                    )
        }
        return result
    }

    fun validate() {
        require(outletId.isNotBlank() && outletLabel.isNotBlank())
        require((inactiveOutlets.map { it.outletId } + outletId).distinct().size == inactiveOutlets.size + 1)
        require((inactiveOutlets.map { it.outletLabel.lowercase() } + outletLabel.lowercase()).distinct().size == inactiveOutlets.size + 1)
        require(inactiveOutlets.all { it.inactiveOutlets.isEmpty() && it.activeShift == null && it.staff.any { u -> u.role == "Owner" && u.enabled } })
        if (inactiveOutlets.isNotEmpty()) require(staff.any { it.role == "Owner" && it.enabled })
        inactiveOutlets.forEach { it.validate() }
        require(shop.logo.length <= 8192)
        require(staff.isEmpty() || staff.count { it.enabled && it.role == "Owner" } == 1)
        require(
            staff.map { it.name }.distinct().size == staff.size &&
                staff.all { it.name.isNotBlank() && it.hash.size == 32 }
        )
        require(shifts.count { it.close.isEmpty() } <= 1 && shifts.map { it.id }.distinct().size == shifts.size)
        require(shifts.all { it.id.isNotBlank() && it.initial >= 0L && (it.actual == null || it.actual >= 0L) })
        require(customers.map { it.id }.distinct().size == customers.size)
        validateWallet()
        require(rules.dine in 0..100 && rules.take in 0..100 && rules.member in 0..100)
        require(rules.points.valid())
        rules.validateDiscounts()
        require(version == 1 && shop.name.isNotBlank() && shop.width in listOf(32, 48))
        require(items.map { it.id }.distinct().size == items.size)
        require((open + history).map { it.id }.distinct().size == open.size + history.size)
        checkTables()
        require(open.all { it.paid.isEmpty() && it.reversed.isEmpty() && (it.customer.isNotBlank() || it.table.isNotEmpty()) })
        require(history.none { it.id == draft.id })
        items.forEach { put(it) }
        (open + history + draft).forEach { bill ->
            require(bill.pointValue in 1..999_999_999L && bill.used in 0..(bill.subtotal / bill.pointValue))
            bill.splitPricing?.let { split ->
                require(split.subtotal == bill.subtotal && split.discount in 0..bill.subtotal &&
                    split.tax >= 0L && split.serviceFee >= 0L)
            }
            require(
                bill.balance >= 0 &&
                    bill.base >= 0 &&
                    bill.rate in 0..100 &&
                    bill.service in 0..100 &&
                    bill.used >= 0 &&
                    bill.loyalty in 0..100
            )
            require(bill.total in 0..999999999999L)
            require(bill.collections.all { it.amount in 1..999999999999L && it.method in listOf("Cash", "QRIS", "Saldo") })
            require(bill.needs.values.all { it > 0 })
            require(bill.changeSaved >= 0 && bill.saldoUsed <= bill.total && ((bill.changeSaved == 0L && bill.saldoUsed == 0L) || bill.cashChange >= 0L))
            if (bill.collections.isNotEmpty()) {
                require(bill.paid.isNotBlank()) { "Pembayaran pada tagihan belum lunas" }
                val receivedTotal = bill.collections.sumOf { it.amount }
                when (bill.method) {
                    "Kasbon" -> require(receivedTotal <= bill.total && bill.collections.none { it.method == "Saldo" })
                    "Cash", "QRIS" -> {
                        require(receivedTotal == bill.total && bill.collections.all { it.method == bill.method || it.method == "Saldo" })
                        if (bill.method == "Cash") require(bill.cashChange >= 0L)
                    }
                    "Saldo" -> require(receivedTotal == bill.total && bill.collections.all { it.method == "Saldo" })
                    "Kombinasi" -> require(receivedTotal == bill.total)
                    else -> error("Metode pembayaran tidak valid")
                }
            }
            if (bill.method == "Saldo") require(bill.saldoUsed == bill.total && bill.saldoUsed > 0L)
            if (bill.method == "Kombinasi") {
                require(bill.paid.isNotBlank() && bill.cashPart > 0 && bill.qrisPart > 0 &&
                    bill.cashPart + bill.qrisPart + bill.saldoUsed == bill.total && bill.cashChange >= 0L) {
                    "Pembayaran kombinasi tidak seimbang"
                }
            }
            bill.lines.forEach { line ->
                item(line.id)
                require(line.qty in 1..999 && line.price in 1..999999999 && line.parts.isNotEmpty())
                require(line.modifiers.map { it.id }.distinct().size == line.modifiers.size)
                require(line.modifiers.all { it.name.isNotBlank() && it.group.isNotBlank() &&
                    it.price in 0..999999999L && (it.cost == null || it.cost in 0..999999999L) })
                line.consumedParts.forEach {
                    item(it.id)
                    require(it.qty > 0 && (it.cost == null || it.cost in 0..999999999L))
                }
            }
        }
        expenses.forEach {
            LocalDate.parse(it.date)
            require(it.amount > 0)
        }
    }
}

fun Store.updateOption(expected: Bill, index: Int, value: String): Store {
    require(draft.splitPricing == null) { "Tagihan split terkunci" }
    require(draft == expected && value.length <= 120) { "Pesanan berubah, buka ulang item" }
    require(index in draft.lines.indices)
    val lines = draft.lines.toMutableList()
    lines[index] = lines[index].copy(option = value.trim())
    return copy(draft = draft.copy(lines = lines))
}

fun Store.undoDraftRemoval(expected: Bill, previous: Bill): Store {
    require(draft == expected && draft.id == previous.id && draft.splitPricing == null && previous.splitPricing == null) {
        "Pesanan berubah. Urungkan hanya penghapusan terakhir."
    }
    val restored = copy(draft = previous)
    restored.checkOrder()
    return restored
}
