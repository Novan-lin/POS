package id.ombra.pos

private fun Store.checkOutletOwner(actor: String): Staff =
    requireNotNull(staff.find { it.enabled && it.role == "Owner" && it.name == actor }) {
        "Masuk menggunakan PIN Owner untuk mengelola outlet"
    }

fun Store.createOutlet(label: String, actor: String): Store {
    val owner = checkOutletOwner(actor)
    val name = label.trim()
    require(name.isNotBlank() && name.length <= 120) { "Isi nama outlet" }
    require((inactiveOutlets.map { it.outletLabel } + outletLabel).none { it.equals(name, true) }) {
        "Nama outlet sudah digunakan"
    }
    val outlet = Store(
        shop = Shop(name = shop.name),
        rules = rules,
        staff = listOf(owner),
        outletId = uid(),
        outletLabel = name,
    )
    return copy(inactiveOutlets = inactiveOutlets + outlet).log(actor, "Tambah outlet $name")
}

fun Store.switchOutlet(targetId: String, actor: String): Store {
    checkOutletOwner(actor)
    require(activeShift == null) { "Tutup shift outlet ini dahulu" }
    // The original outlet keeps its own table, customer and note when switched out.
    require(draft.lines.isEmpty()) {
        "Masih ada ${draft.lines.size} baris produk di Kasir. Simpan pesanan atau kosongkan keranjang dahulu."
    }
    val target = requireNotNull(inactiveOutlets.find { it.outletId == targetId }) { "Outlet tidak ditemukan" }
    val previous = log(actor, "Pindah outlet ke ${target.outletLabel}").copy(inactiveOutlets = emptyList())
    return target.copy(inactiveOutlets = inactiveOutlets.filterNot { it.outletId == targetId } + previous)
}

fun Store.outletSales(day: String) = history.filter { it.paid.take(10) == day }.sumOf { it.total } -
    history.filter { it.paid.isNotEmpty() && it.reversed.take(10) == day }.sumOf { it.total }


fun Store.outletDisplayName() = if (inactiveOutlets.isEmpty()) shop.name else "${shop.name} - $outletLabel"

fun Store.receiptShop() = shop.copy(name = outletDisplayName())

fun Store.outletSummary(start: String, end: String): Rows {
    val rows = (listOf(this) + inactiveOutlets).map { outlet ->
        val report = report(outlet, start, end)
        val summary = report.getValue("Ringkasan").associate { it.first() to it.last() }
        val payments = report.getValue("Pembayaran").associate { it.first() to it.last() }
        listOf(outlet.outletLabel, summary.getValue("Penjualan bersih"), payments.getValue("Cash"), payments.getValue("QRIS"))
    }
    return listOf(listOf("Outlet", "Penjualan bersih", "Penerimaan tunai", "Penerimaan QRIS")) +
        rows + listOf(listOf("Total") + (1..3).map { column -> rows.sumOf { it[column] as Long } })
}
