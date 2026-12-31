package id.ombra.pos

// Keep the Indonesian local format in the directory, including leading zeroes.
fun phoneKey(input: String): String {
    val digits = input.filter { it in '0'..'9' }
    return if (digits.startsWith("628")) "0" + digits.drop(2) else digits
}

fun customerSeed(query: String): Customer {
    val q = query.trim()
    return if (q.any { it.isDigit() } && q.all { it.isDigit() || it in "+ -()." }) Customer("", q)
    else Customer(q, "")
}

fun Customer.matchesQuery(query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty() || name.contains(q, true)) return true
    val key = phoneKey(q)
    return key.isNotEmpty() &&
        q.all { it.isDigit() || it in "+ -()." } &&
        phoneKey(phone).contains(key)
}

fun Store.clientError(c: Customer): String? {
    val number = phoneKey(c.phone)
    return when {
        c.name.isBlank() -> "Isi nama pelanggan."
        c.phone.isBlank() -> "Isi nomor telepon."
        number.length !in 1..20 || !c.phone.trim().matches(Regex("""[+]?[-0-9 ().]+""")) ->
            "Periksa nomor telepon."
        customers.any { it.id != c.id && phoneKey(it.phone) == number } &&
            customers.none { it.id == c.id && it.phone == c.phone } ->
            "Nomor ini sudah terdaftar. Cari pelanggan dengan nomor tersebut."
        else -> null
    }
}

fun Store.putClient(c: Customer): Store {
    val error = clientError(c)
    require(error == null) { error.orEmpty() }
    val saved = c.copy(name = c.name.trim(), phone = phoneKey(c.phone))
    val existing = customers.find { it.id == c.id }
    require(existing?.member != true || saved.member ||
        open.none { it.splitPricing != null && it.client == saved.id && it.used > 0L }) {
        "Selesaikan atau batalkan tagihan split yang memakai poin sebelum menonaktifkan member."
    }
    val list =
        if (existing == null) customers + saved
        else customers.map { if (it.id == c.id) saved else it }
    fun refresh(b: Bill): Bill {
        if (b.client != saved.id) return b
        if (b.splitPricing != null) return b.copy(customer = saved.name)
        return b.copy(
            customer = saved.name,
            loyalty = if (saved.member && has("Membership")) rules.member else 0,
            used = if (saved.member && has("Membership")) b.used else 0,
        ).reprice()
    }
    return copy(
        customers = list,
        draft = refresh(draft),
        open = if (existing == null) open else open.map(::refresh),
    )
}

fun Store.selectClient(c: Customer?): Store {
    require(draft.splitPricing == null) { "Pelanggan tagihan split terkunci" }
    val selected =
        c?.let { candidate ->
            requireNotNull(customers.find { it.id == candidate.id }) { "Pelanggan tidak ditemukan" }
        }
    require(selected == null || has("Pelanggan")) { "Fitur pelanggan nonaktif" }
    return copy(
        draft =
            draft.copy(
                customer = selected?.name.orEmpty(),
                client = selected?.id.orEmpty(),
                used = 0,
                loyalty = if (has("Membership") && selected?.member == true) rules.member else 0,
            ).reprice()
    )
}

fun Store.availablePoints(id: String, except: String) =
    (points(id) - open.filter { it.client == id && it.id != except }.sumOf { it.used })
        .coerceAtLeast(0L)

fun Store.checkCustomer(b: Bill) {
    if (b.used > 0L) {
        val policy = rules.points
        require(b.pointValue == policy.value && (b.splitPricing != null ||
            b.used in policy.minimum..policy.limit(b))) { "Periksa kembali penukaran poin." }
    }
    val c = customers.find { it.id == b.client }
    require(b.client.isEmpty() || c != null) { "Pilih ulang pelanggan" }
    require(
        b.used == 0L ||
            (has("Membership") && c?.member == true && b.used in 1..availablePoints(b.client, b.id))
    ) {
        "Poin tidak cukup atau dipakai Open Bill lain. Lepas penukaran poin."
    }
}

fun Store.redeem(on: Boolean): Store {
    require(draft.splitPricing == null) { "Poin tagihan split terkunci" }
    val policy = rules.points
    val n = if (on) {
        val available = availablePoints(draft.client, draft.id)
        val blocked = policy.blocked(draft, available)
        require(blocked == null) { blocked.orEmpty() }
        minOf(available, policy.limit(draft))
    } else 0L
    val next = draft.copy(used = n, pointValue = policy.value)
    checkCustomer(next)
    return copy(draft = next)
}

fun Store.saveCustomer(
    c: Customer,
    manager: Boolean,
    actor: String,
    choose: Boolean = false,
): Store {
    require(has("Pelanggan")) { "Aktifkan Pelanggan di Pengaturan" }
    val old = customers.find { it.id == c.id }
    if (old != null && !manager) {
        require(!old.member && c == old.copy(member = true)) {
            "Hanya Owner atau Supervisor yang dapat mengedit data pelanggan"
        }
    }
    if (c.member && old?.member != true) require(has("Membership")) { "Membership belum aktif" }
    val updated = putClient(c)
    val event =
        when {
            c.member && old?.member != true -> "Daftar member"
            old == null -> "Tambah pelanggan"
            old.member && !c.member -> "Nonaktifkan member"
            else -> "Edit pelanggan"
        }
    return (if (choose) updated.selectClient(c) else updated).log(
        actor,
        "$event · ${c.name.trim()}",
    )
}

fun Store.refundPointShortage(b: Bill): Long {
    if (b.balance > 0 || b.client.isBlank() || b.earned <= b.used) return 0
    return (b.earned - b.used - availablePoints(b.client, "")).coerceAtLeast(0L)
}
