package id.ombra.pos

fun defaultTables() = (1..12).map { it.toString().padStart(2, '0') }

fun Store.inUse(name: String) =
    name in seated || draft.table == name || open.any { it.table == name }

fun Store.configureTable(original: String?, value: String?, owner: Boolean): Store {
    require(owner) { "Hanya Owner dapat mengatur meja" }
    require(original == null || (original in tables && !inUse(original))) {
        "Selesaikan meja dahulu"
    }
    val name = value?.trim()
    if (name != null) {
        require(name.length in 1..24 && name.all { it.code >= 32 }) {
            "Nama meja harus 1–24 karakter"
        }
        require(tables.none { it != original && it.equals(name, true) }) {
            "Nama meja sudah digunakan"
        }
    }
    val next =
        when {
            original == null -> tables + requireNotNull(name)
            name == null -> tables - original
            else -> tables.map { if (it == original) name else it }
        }
    require(next.size in 1..200) { "Jumlah meja harus 1–200" }
    return copy(tables = next)
}

fun Store.chooseTable(name: String): Store {
    require(name in tables) { "Meja tidak ditemukan" }
    require(draft.table.isBlank() || draft.table == name) { "Gunakan Pindah meja" }
    val held = open.find { it.table == name && it.id == draft.id } ?: open.find { it.table == name }
    if (held != null && held.id != draft.id) {
        require(draft.emptyCart()) {
            "Simpan atau kosongkan keranjang sebelum membuka bill meja ini"
        }
        return copy(draft = held)
    }
    return copy(
        draft =
            draft.copy(
                table = name,
                visit = seated[name] ?: draft.visit.ifEmpty { uid() },
                takeaway = false,
                service = service(false),
            )
    )
}

fun Bill.emptyCart() = lines.isEmpty() && customer.isBlank() && note.isBlank() && table.isBlank()

fun Bill.atTable() =
    if (table.isEmpty()) customer
    else listOf("Meja $table", customer).filter { it.isNotBlank() }.joinToString(" · ")

fun Store.location(b: Bill) =
    if (b.visit.isEmpty()) b
    else b.copy(table = seated.entries.find { it.value == b.visit }?.key ?: b.table)

fun Store.switchType(takeaway: Boolean): Store {
    require(draft.splitPricing == null) { "Tipe pesanan tagihan split terkunci" }
    require(!takeaway || has("Takeaway"))
    return copy(
        draft =
            draft.copy(
                takeaway = takeaway,
                service = service(takeaway),
                table = if (takeaway) "" else draft.table,
                visit = if (takeaway) "" else draft.visit,
            )
    )
}

fun Store.seat(b: Bill): Map<String, String> {
    if (b.table.isEmpty()) {
        require(b.visit.isEmpty())
        return seated
    }
    require(!b.takeaway && b.table in tables && b.visit.isNotEmpty())
    require(
        (seated[b.table] ?: b.visit) == b.visit &&
            open.none { it.table == b.table && it.id != b.id && it.visit != b.visit }
    ) {
        "Meja sudah memiliki pesanan"
    }
    return seated + (b.table to b.visit)
}

fun Store.moveTable(from: String, to: String): Store {
    require(from in tables && inUse(from) && to in tables && !inUse(to)) {
        "Meja tujuan harus tersedia"
    }
    fun move(b: Bill) = if (b.table == from) b.copy(table = to) else b
    val visit = seated[from]
    return copy(
        draft = move(draft),
        open = open.map(::move),
        seated = if (visit == null) seated else (seated - from) + (to to visit),
    )
}

fun Store.pendingTickets(name: String): List<Bill> {
    val visit = seated[name] ?: return emptyList()
    return history.filter {
        it.visit == visit && it.tracked && it.reversed.isBlank() && it.stage != "Selesai"
    }
}

fun Store.finishTable(name: String): Store {
    require(pendingTickets(name).isEmpty()) { "Selesaikan tiket aktif di menu Pesanan dahulu" }
    require(name in seated) { "Meja tidak aktif" }
    require(open.none { it.table == name }) { "Lunasi atau batalkan Open Bill dahulu" }
    require(
        draft.table != name ||
            (draft.lines.isEmpty() && draft.note.isBlank() && draft.customer.isBlank())
    ) {
        "Selesaikan pesanan di keranjang dahulu"
    }
    return copy(seated = seated - name, draft = if (draft.table == name) Bill() else draft)
}

fun Store.checkTables() {
    require(
        tables.size in 1..200 &&
            tables.all { it.isNotBlank() && it.length <= 24 } &&
            tables.distinctBy { it.lowercase() }.size == tables.size
    )
    require(
        seated.keys.all { it in tables } &&
            seated.values.none { it.isBlank() } &&
            seated.values.distinct().size == seated.size
    )
    open.forEach { require(seat(it) == seated) }
    seat(draft)
}

// Merge only an unpaid source visit. Historical paid receipts retain their visit,
// so moving a visit with prior paid tickets into a different active visit is not implicit.
fun Store.mergeTables(from: String, to: String): Store {
    require(from != to && from in tables && to in tables && inUse(from) && inUse(to)) {
        "Pilih dua meja aktif yang berbeda"
    }
    fun visit(name: String): String = seated[name]
        ?: open.firstOrNull { it.table == name }?.visit
        ?: draft.takeIf { it.table == name }?.visit.orEmpty()
    val source = visit(from)
    val target = visit(to)
    require(source.isNotBlank() && target.isNotBlank() && source != target)
    require(history.none { it.visit == source && it.paid.isNotBlank() }) {
        "Meja sumber pernah dibayar. Selesaikan kunjungan secara terpisah agar histori tetap benar."
    }
    fun move(b: Bill) = if (b.table == from) b.copy(table = to, visit = target) else b
    val next = copy(
        draft = move(draft), open = open.map(::move),
        seated = (seated - from) + (to to target),
    )
    next.checkTables()
    return next
}
