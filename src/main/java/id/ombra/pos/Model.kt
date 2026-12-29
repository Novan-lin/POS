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
)

@Serializable data class Part(val id: String, val name: String, val qty: Int, val cost: Long?)

@Serializable
data class Line(
    val id: String,
    val name: String,
    val price: Long,
    val parts: List<Part>,
    val qty: Int = 1,
) {
    val amount
        get() = price * qty
}

@Serializable
data class Bill(
    val id: String = uid(),
    val opened: String = now(),
    val customer: String = "",
    val takeaway: Boolean = false,
    val note: String = "",
    val lines: List<Line> = emptyList(),
    val paid: String = "",
    val method: String = "",
    val received: Long = 0,
    val reversed: String = "",
    val reason: String = "",
    val returned: Set<String> = emptySet(),
) {
    val number
        get() = id.take(8).uppercase()

    val total
        get() = lines.sumOf { it.amount }

    val needs
        get() =
            lines
                .flatMap { line ->
                    line.parts.map { it.copy(qty = Math.multiplyExact(it.qty, line.qty)) }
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
) {
    fun item(id: String) = items.first { it.id == id }

    fun reserved(id: String, except: String = "") =
        open.filter { it.id != except }.sumOf { it.needs[id] ?: 0 }

    fun components(p: Item) =
        p.parts
            .ifEmpty { mapOf(p.id to 1) }
            .map { (id, qty) ->
                val part = item(id)
                Part(id, part.name, qty, part.cost)
            }

    fun available(p: Item) =
        p.active &&
            components(p).all {
                val product = item(it.id)
                product.active &&
                    (product.stock == null ||
                        product.stock - reserved(it.id, draft.id) - (draft.needs[it.id] ?: 0) >=
                            it.qty)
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
        require(p.parts.isEmpty() || p.stock == null)
        p.parts.forEach { (id, q) ->
            require(id != p.id && item(id).parts.isEmpty() && q in 1..999)
        }
        val old = items.find { it.id == p.id }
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

    fun add(p: Item): Store {
        require(available(p)) { "Stok ${p.name} tidak cukup" }
        val line = Line(p.id, p.name, p.price, components(p))
        val i = draft.lines.indexOfFirst { it.copy(qty = 1) == line }
        return if (i < 0) update(draft.lines + line) else quantity(i, 1)
    }

    fun quantity(index: Int, delta: Int): Store {
        val lines = draft.lines.toMutableList()
        val qty = lines[index].qty + delta
        if (qty == 0) lines.removeAt(index) else lines[index] = lines[index].copy(qty = qty)
        return update(lines)
    }

    private fun update(lines: List<Line>): Store {
        val bill = draft.copy(lines = lines)
        checkStock(bill)
        return copy(draft = bill)
    }

    private fun checkStock(bill: Bill) {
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

    fun saveBill(): Store {
        require(draft.customer.isNotBlank() && draft.lines.isNotEmpty()) {
            "Isi nama pelanggan dan pesanan"
        }
        checkStock(draft)
        return copy(open = listOf(draft) + open.filterNot { it.id == draft.id }, draft = Bill())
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

    fun pay(id: String, method: String, cash: Long): Store {
        require(draft.id == id && draft.lines.isNotEmpty() && history.none { it.id == id }) {
            "Periksa riwayat transaksi"
        }
        checkStock(draft)
        require(method in listOf("Cash", "QRIS") && cash >= draft.total) { "Pembayaran kurang" }
        val bill =
            draft.copy(
                method = method,
                received = if (method == "Cash") cash else draft.total,
                paid = now(),
            )
        var result =
            copy(
                draft = Bill(),
                open = open.filterNot { it.id == id },
                history = listOf(bill) + history,
            )
        bill.needs.forEach { (key, qty) ->
            val p = result.item(key)
            if (p.stock != null)
                result = result.put(p.copy(stock = p.stock - qty), "Jual #${bill.number}")
        }
        return result
    }

    fun refund(id: String, reason: String, returns: Set<String>): Store {
        val bill = history.first { it.id == id }
        require(bill.paid.isNotEmpty() && bill.reversed.isEmpty() && reason.isNotBlank())
        val reversed = bill.copy(reason = reason, reversed = now(), returned = returns)
        var result = copy(history = history.map { if (it.id == id) reversed else it })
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
        require(version == 1 && shop.name.isNotBlank() && shop.width in listOf(32, 48))
        require(items.map { it.id }.distinct().size == items.size)
        require((open + history).map { it.id }.distinct().size == open.size + history.size)
        require(open.all { it.paid.isEmpty() && it.reversed.isEmpty() && it.customer.isNotBlank() })
        require(history.none { it.id == draft.id })
        items.forEach { put(it) }
        (open + history + draft).forEach { bill ->
            bill.lines.forEach { line ->
                item(line.id)
                require(line.qty in 1..999 && line.price in 1..999999999 && line.parts.isNotEmpty())
                line.parts.forEach {
                    item(it.id)
                    require(it.qty in 1..999)
                }
            }
        }
        expenses.forEach {
            LocalDate.parse(it.date)
            require(it.amount > 0)
        }
    }
}
