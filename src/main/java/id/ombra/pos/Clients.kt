package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.*

@Composable
fun Customers(s: Store, vm: Register, checkout: () -> Unit) {
    var edit by remember { mutableStateOf<Customer?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Semua") }
    val tabs = buildList {
        add("Semua")
        if (s.has("Membership")) add("Member")
        if (s.has("Kasbon")) add("Ada piutang")
        if (s.has("Saldo titipan")) add("Ada saldo")
    }
    var bill by remember { mutableStateOf<Bill?>(null) }
    var details by remember { mutableStateOf<Customer?>(null) }
    val records =
        remember(s.history) {
            s.history
                .filter { it.client.isNotEmpty() && it.paid.isNotBlank() }
                .groupBy { it.client }
        }
    val results =
        s.customers.filter { c ->
            c.matchesQuery(query) &&
                when (filter) {
                    "Member" -> c.member
                    "Ada saldo" -> s.walletBalance(c.id) > 0L
                    "Ada piutang" -> records[c.id].orEmpty().any { it.balance > 0 }
                    else -> true
                }
        }
    val scroll = rememberLazyListState()
    LaunchedEffect(query, filter) { scroll.scrollToItem(0) }
    Column(verticalArrangement = gap) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = gap,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button({ edit = customerSeed(query) }, shape = round) { Text("Tambah pelanggan") }
            if (s.has("Membership"))
                OutlinedButton({ edit = customerSeed(query).copy(member = true) }, shape = round) {
                    Text("Daftar member")
                }
            if (vm.manager) Transfer(vm, s, true)
        }
        Field("Cari nama atau telepon", query) { query = it }
        if (tabs.size > 1) Options(tabs, filter) { filter = it }
        if (s.has("Kasbon")) {
            PairRow(
                "${results.size} pelanggan",
                "Piutang " +
                    money(results.sumOf { c -> records[c.id].orEmpty().sumOf { it.balance } }),
            )
        }
        if (s.has("Saldo titipan"))
            PairRow("Total saldo titipan", money(results.sumOf { s.walletBalance(it.id) }))
        LazyColumn(state = scroll, verticalArrangement = gap) {
            if (results.isEmpty())
                item {
                    Text(
                        if (s.customers.isEmpty())
                            "Belum ada pelanggan. Tambahkan pelanggan untuk mencatat kasbon."
                        else "Tidak ada pelanggan yang cocok.",
                        color = muted,
                    )
                }
            items(results, key = { it.id }) { c ->
                val due = records[c.id].orEmpty().filter { it.balance > 0 }
                Column(Modifier.fillMaxWidth().clickable { details = c }.padding(vertical = 8.dp)) {
                    PairRow(
                        c.name,
                        if (due.isEmpty()) "Detail" else money(due.sumOf { it.balance }),
                    )
                    Text(
                        c.phone +
                            if (c.member && s.has("Membership"))
                                "  ·  Member  ·  ${s.points(c.id)} poin"
                            else "",
                        color = muted,
                    )
                }
                if (s.has("Saldo titipan")) PairRow("Saldo titipan", money(s.walletBalance(c.id)))
                due.forEach { b ->
                    OutlinedButton({ bill = b }) {
                        Text("Bayar #${b.number} · ${b.paid.take(10)} · ${money(b.balance)}")
                    }
                }
                HorizontalDivider()
            }
        }
    }
    details?.let { c ->
        val purchases = records[c.id].orEmpty()
        Popup(c.name, { details = null }) {
            Text(c.phone)
            PairRow("Total piutang", money(purchases.sumOf { it.balance }))
            if (s.has("Saldo titipan")) WalletPanel(s, vm, c)
            if (c.member && s.has("Membership")) {
                PairRow("Member aktif", "${s.availablePoints(c.id,"")} poin tersedia")
                Text("Diskon member ${s.rules.member}% · 1 poin per ${money(s.rules.points.spend)}", color = muted)
            } else if (s.has("Membership")) {
                Enroll(c, vm) { details = it }
            }
            if (s.draft.client.isEmpty() || s.draft.client == c.id)
                Action("Pilih di kasir") {
                    vm.edit({
                        details = null
                        checkout()
                    }) { current ->
                        require(current.draft == s.draft) { "Keranjang berubah" }
                        if (current.draft.client == c.id) current else current.selectClient(c)
                    }
                }
            else Text("Ganti pelanggan lewat keranjang yang sedang aktif.", color = muted)
            if (vm.manager)
                TextButton({
                    details = null
                    edit = c
                }) {
                    Text("Edit pelanggan")
                }
            Title("Riwayat pembelian", 17)
            if (purchases.isEmpty()) Text("Belum ada pembelian", color = muted)
            var shown by remember { mutableIntStateOf(10) }
            purchases.take(shown).forEach { b ->
                PairRow("#${b.number} · ${b.paid.take(10)}", money(b.total))
                Text(
                    when {
                        b.reversed.isNotEmpty() -> "Refund"
                        b.balance > 0 -> "Sisa " + money(b.balance)
                        else -> "${b.method} · Lunas"
                    },
                    color = muted,
                )
                if (b.method == "Kasbon")
                    b.collections.forEach {
                        PairRow("${it.time.take(10)} · ${it.method}", money(it.amount))
                    }
                HorizontalDivider()
            }
            if (purchases.size > shown) TextButton({ shown += 10 }) { Text("Lihat lainnya") }
        }
    }
    edit?.let { c ->
        CustomerForm(
            s,
            vm,
            c,
            { edit = null },
            saved = {
                query = ""
                filter = "Semua"
                details = it
            },
        )
    }
    bill?.let { b ->
        Popup("Pelunasan kasbon", { bill = null }) {
            Detail(b)
            var n by remember { mutableStateOf(b.balance.toString()) }
            var method by remember { mutableStateOf("Cash") }
            Field("Dibayar", n, rupiah = true) { n = it }
            if (s.has("QRIS")) Options(listOf("Cash", "QRIS"), method) { method = it }
            var verified by remember(b.id, method, n) { mutableStateOf(false) }
            if (method == "QRIS")
                Toggle("Dana sudah masuk di aplikasi merchant", verified) { verified = it }
            Action(
                "Catat pembayaran",
                (method != "QRIS" || verified) && (n.toLongOrNull() ?: 0) in 1..b.balance,
            ) {
                vm.edit({
                    bill = null
                    vm.message =
                        "Pembayaran tercatat. Sisa piutang ${money(vm.data!!.history.first{it.id==b.id}.balance)}"
                }) { current ->
                    require(current.history.first { it.id == b.id } == b) {
                        "Tagihan sudah berubah. Periksa sisa kasbon."
                    }
                    current.collect(b.id, n.toLong(), method, vm.actor)
                }
            }
        }
    }
}

@Composable
fun CustomerForm(
    s: Store,
    vm: Register,
    c: Customer,
    close: () -> Unit,
    choose: Boolean = false,
    saved: (Customer) -> Unit = {},
) {
    Popup(if (s.customers.any { it.id == c.id }) "Edit pelanggan" else "Pelanggan baru", close) {
        var name by remember { mutableStateOf(c.name) }
        var phone by remember { mutableStateOf(c.phone) }
        var member by remember { mutableStateOf(c.member) }
        Field("Nama", name) { name = it }
        Field("Telepon", phone) { phone = it }
        if (s.has("Membership")) {
            Options(
                listOf("Pelanggan biasa", "Member"),
                if (member) "Member" else "Pelanggan biasa",
            ) {
                member = it == "Member"
            }
            if (member)
                Text("Diskon ${s.rules.member}% · 1 poin per ${money(s.rules.points.spend)} setelah lunas", color = muted)
        } else
            Text("Membership nonaktif. Owner dapat mengaktifkannya di Pengaturan.", color = muted)
        val next = c.copy(name = name.trim(), phone = phone, member = member)
        val issue = s.clientError(next)
        if (issue != null && (phone.isNotEmpty() || name.isNotEmpty()))
            Text(issue, color = MaterialTheme.colorScheme.error)
        val existing = s.customers.find { it.id != c.id && phoneKey(it.phone) == phoneKey(phone) }
        if (existing != null) {
            Text("${existing.name} · ${existing.phone}")
            if (member && !existing.member && s.has("Membership"))
                Enroll(existing, vm, choose) {
                    close()
                    saved(it)
                }
            else
                TextButton({
                    if (choose) vm.edit(close) { it.selectClient(existing) }
                    else {
                        close()
                        saved(existing)
                    }
                }) {
                    Text(if (choose) "Pilih pelanggan terdaftar" else "Buka data terdaftar")
                }
        }
        Action(
            if (choose) "Simpan dan pilih" else if (member) "Simpan member" else "Simpan",
            issue == null,
        ) {
            vm.edit({
                close()
                saved(next.copy(phone = phoneKey(next.phone)))
            }) { current ->
                current.saveCustomer(next, vm.manager, vm.actor, choose)
            }
        }
    }
}

@Composable
fun ClientButton(s: Store, vm: Register, initiallyOpen: Boolean = false, dismiss: () -> Unit = {}) {
    var show by remember { mutableStateOf(initiallyOpen) }
    var create by remember { mutableStateOf<Customer?>(null) }
    val b = s.draft
    if (!initiallyOpen)
        TextButton({ show = true }) {
            Text(if (b.customer.isBlank()) "+ Pelanggan (opsional)" else "${b.customer} · Ganti")
        }
    if (show)
        Popup(
            "Pelanggan",
            {
                show = false
                dismiss()
            },
        ) {
            var q by remember { mutableStateOf(b.customer) }
            var limit by remember(q) { mutableIntStateOf(15) }
            val matches = s.customers.filter { it.matchesQuery(q) }
            Field("Nama atau telepon", q) { q = it }
            if (!initiallyOpen && q.isNotBlank() && b.client.isBlank())
                TextButton({
                    vm.edit({ show = false }) {
                        it.copy(draft = it.draft.copy(customer = q.trim()))
                    }
                }) {
                    Text("Gunakan nama tanpa mendaftar")
                }
            TextButton({
                create = customerSeed(q)
                show = false
            }) {
                Text("+ Daftar pelanggan")
            }
            if (!initiallyOpen && (b.client != "" || b.customer.isNotEmpty()))
                TextButton({ vm.edit({ show = false }) { it.selectClient(null) } }) {
                    Text("Hapus dari pesanan")
                }
            matches.take(limit).forEach { c ->
                TextButton({
                    vm.edit({
                        show = false
                        dismiss()
                    }) {
                        it.selectClient(c)
                    }
                }) {
                    Text(
                        "${c.name} · ${c.phone}" +
                            if (c.member && s.has("Membership")) " · Member" else ""
                    )
                }
            }
            if (matches.size > limit)
                TextButton({ limit += 15 }) { Text("Lihat lainnya (${matches.size-limit})") }
            if (matches.isEmpty()) Text("Pelanggan belum ditemukan.", color = muted)
        }
    create?.let { c ->
        CustomerForm(
            s,
            vm,
            c,
            {
                create = null
                dismiss()
            },
            true,
        )
    }
    if (initiallyOpen) return
    if (s.has("Membership"))
        s.customers.find { it.id == b.client && !it.member }?.let { Enroll(it, vm) {} }
    if (s.has("Membership") && s.customers.any { it.id == b.client && it.member }) {
        val points = s.availablePoints(b.client, b.id)
        Text("Member · $points poin · Diskon ${b.loyalty}%", color = green)
        if ((points > 0 || b.used > 0) && b.lines.isNotEmpty() && b.splitPricing == null) {
            val policy = s.rules.points
            val blocked = policy.blocked(b, points)
            if (blocked != null && b.used == 0L) Text(blocked, color = muted)
            else {
                val count = if (b.used > 0) b.used else minOf(points, policy.limit(b))
                Toggle("Tukar $count poin · ${money(count * policy.value)}", b.used > 0) { on ->
                    vm.edit { it.redeem(on) }
                }
                Text("1 poin = ${money(policy.value)}", color = muted)
            }
        }
    }
}

@Composable
fun Discount(s: Store, vm: Register) {
    val b = s.draft
    var show by remember { mutableStateOf(false) }
    TextButton({ show = true }) { Text("Diskon") }
    if (show)
        Popup("Diskon pesanan", { show = false }) {
            var type by remember { mutableStateOf(if (b.fixed > 0) "Rp" else "%") }
            var value by remember {
                mutableStateOf(if (b.fixed > 0) b.fixed.toString() else b.rate.toString())
            }
            if (s.rules.discounts.isNotEmpty()) {
                Title("Diskon tersimpan", 17)
                s.rules.discounts.forEach { preset ->
                    OutlinedButton(
                        {
                            type = if (preset.rate > 0) "%" else "Rp"
                            value =
                                if (preset.rate > 0) preset.rate.toString()
                                else preset.fixed.toString()
                        },
                        enabled = preset.fixed <= b.fixedLimit,
                        shape = round,
                    ) {
                        Text("${preset.name} · ${preset.display()}")
                    }
                }
            }
            Options(listOf("%", "Rp"), type) {
                type = it
                value = ""
            }
            Field("Diskon ($type)", value, numeric = true, rupiah = type == "Rp") { value = it }
            if (b.loyalty > 0)
                Text(
                    "Member ${b.loyalty}%. Tarif terbesar berlaku. Nominal tetap ditambah diskon member."
                )
            val n = value.toLongOrNull() ?: 0L
            if (type == "Rp" && n > b.fixedLimit)
                Text("Batas diskon nominal ${money(b.fixedLimit)}")
            Action("Terapkan", n <= if (type == "%") 100L else b.fixedLimit) {
                vm.edit({ show = false }) { current ->
                    require(current.draft == b) { "Pesanan berubah. Periksa diskon ulang." }
                    current.applyDiscount(
                        if (type == "%") n.toInt() else 0,
                        if (type == "Rp") n else 0L,
                    )
                }
            }
        }
}

@Composable
fun Kitchen(s: Store, vm: Register) {
    var done by remember { mutableStateOf(false) }
    val orders = s.kitchenOrders(done)
    var completed by remember { mutableIntStateOf(0) }
    Options(listOf("Aktif", "Selesai"), if (done) "Selesai" else "Aktif") {
        done = it == "Selesai"
        completed = 0
    }
    if (!done && orders.isNotEmpty()) {
        Button(
            onClick = {
                vm.edit({ completed = orders.size }) { it.completeKitchen(orders) }
            },
            modifier = Modifier.heightIn(min = 48.dp),
            shape = round,
        ) { Text("Selesaikan semua (${orders.size})") }
    }
    LazyColumn(verticalArrangement = gap) {
        if (orders.isEmpty()) item {
            Text(
                when {
                    done -> "Belum ada pesanan selesai"
                    completed > 0 -> "$completed pesanan selesai. Status pembayaran tetap."
                    else -> "Tidak ada pesanan aktif"
                },
                color = muted,
            )
        }
        items(orders) { original ->
            val b = s.location(original)
            PairRow("${b.ticket} · ${b.atTable()}", b.stage)
            Text("${b.opened} · " + if (b.takeaway) "Takeaway" else "Dine In", color = muted)
            b.lines.forEach {
                Text("${it.qty} × ${it.name}")
                if (it.option.isNotBlank()) Text(it.option, color = green)
            }
            if (b.note != "") Text(b.note, color = green)
            if (!done) {
                val next =
                    when (b.stage) {
                        "Baru" -> "Diproses"
                        "Diproses" -> "Siap"
                        else -> "Selesai"
                    }
                Button({ vm.edit { current -> current.advanceKitchen(original) } }) {
                    Text("Tandai $next")
                }
            }
            if (s.has("Dapur")) PrintButton(vm, s.receiptShop(), b, true)
            HorizontalDivider()
        }
    }
}

@Composable
fun Survey(b: Bill, vm: Register) {
    val rating = vm.data?.history?.find { it.id == b.id }?.rating ?: 0
    if (rating == 0) {
        Text("Bagaimana pelayanan kami? 1–5")
        Options((1..5).map { it.toString() }, "") { v ->
            vm.edit { it.submitSurvey(b.id, v.toInt()) }
        }
    } else Text("Penilaian $rating/5 · Terima kasih")
}

@Composable
private fun Enroll(c: Customer, vm: Register, choose: Boolean = false, done: (Customer) -> Unit) {
    var confirm by remember(c.id) { mutableStateOf(false) }
    TextButton({ confirm = true }) { Text("Jadikan member") }
    if (confirm)
        Popup("Daftarkan sebagai member?", { confirm = false }) {
            Text("${c.name} · ${c.phone}")
            Text(
                "Diskon member berlaku untuk keranjang dan Open Bill pelanggan ini. Transaksi lama tetap sama."
            )
            Action("Konfirmasi pendaftaran") {
                val next = c.copy(member = true)
                vm.edit({
                    confirm = false
                    done(next)
                }) { current ->
                    require(current.customers.any { it == c }) {
                        "Data pelanggan berubah. Buka ulang pelanggan."
                    }
                    current.saveCustomer(next, vm.manager, vm.actor, choose)
                }
            }
        }
}

@Composable
private fun WalletPanel(s: Store, vm: Register, c: Customer) {
    val balance = s.walletBalance(c.id)
    val entries = s.wallet.filter { it.client == c.id }.asReversed()
    var operation by remember(c.id) { mutableStateOf("") }
    var amount by remember(c.id, operation) { mutableStateOf("") }
    var request by remember(c.id, operation) { mutableStateOf(uid()) }
    var shown by remember(c.id) { mutableIntStateOf(5) }
    PairRow("Saldo titipan", money(balance))
    Row(horizontalArrangement = gap) {
        OutlinedButton({ operation = "Setor" }) { Text("Tambah saldo") }
        if (vm.manager)
            OutlinedButton({ operation = "Tarik" }, enabled = balance > 0L) { Text("Tarik saldo") }
    }
    if (operation.isNotBlank()) {
        Field("Nominal $operation tunai", amount, rupiah = true) { amount = it }
        val n = amount.toLongOrNull() ?: 0L
        Action(
            "Catat $operation",
            n in 1..999999999999L && (operation != "Tarik" || n <= balance),
        ) {
            val withdrawal = operation == "Tarik"
            val key = request
            vm.edit({ operation = "" }) { current ->
                current.moveWallet(c.id, if (withdrawal) -n else n, vm.actor, vm.manager, key)
            }
        }
        TextButton({ operation = "" }) { Text("Batal") }
    }
    if (entries.isNotEmpty()) {
        Title("Riwayat saldo", 17)
        entries.take(shown).forEach {
            PairRow(it.reason, money(it.amount))
            Text("${it.time} · ${it.staff}", color = muted)
        }
        if (entries.size > shown) TextButton({ shown += 10 }) { Text("Lihat mutasi lainnya") }
    }
}
