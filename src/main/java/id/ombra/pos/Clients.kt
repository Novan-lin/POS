package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

@Composable
fun Customers(s: Store, vm: Register) {
    var edit by remember { mutableStateOf<Customer?>(null) }
    var query by remember { mutableStateOf("") }
    var bill by remember { mutableStateOf<Bill?>(null) }
    LazyColumn(verticalArrangement = gap) {
        item {
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) {
                Button({ edit = Customer("", "") }) { Text("Tambah pelanggan") }
                if (vm.manager) Transfer(vm, s, true)
            }
            Field("Cari nama atau telepon", query) { query = it }
            if (s.has("Kasbon")) PairRow("Total piutang", money(s.history.sumOf { it.balance }))
        }
        items(s.customers.filter { it.name.contains(query, true) || it.phone.contains(query) }) { c
            ->
            val due = s.history.filter { it.client == c.id && it.balance > 0 }
            TextButton({ edit = c }) { Text("${c.name} · ${c.phone}") }
            if (c.member && s.has("Membership")) Text("Member · ${s.points(c.id)} poin")
            due.forEach { b ->
                OutlinedButton({ bill = b }) {
                    Text("#${b.number} · ${b.paid.take(10)} · Sisa ${money(b.balance)}")
                }
            }
            HorizontalDivider()
        }
    }
    edit?.let { c -> CustomerForm(s, vm, c, { edit = null }) }
    bill?.let { b ->
        Popup("Pelunasan kasbon", { bill = null }) {
            Detail(b)
            var n by remember { mutableStateOf(b.balance.toString()) }
            var method by remember { mutableStateOf("Cash") }
            Field("Dibayar", n, true) { n = it }
            if (s.has("QRIS")) Options(listOf("Cash", "QRIS"), method) { method = it }
            if (method == "QRIS") Text("Periksa pembayaran di aplikasi merchant.")
            Action("Catat pembayaran", (n.toLongOrNull() ?: 0) in 1..b.balance) {
                vm.edit({ bill = null }) { current ->
                    require(current.history.first { it.id == b.id } == b)
                    current.collect(b.id, n.toLong(), method, vm.actor)
                }
            }
        }
    }
}

fun Store.putClient(c: Customer): Store {
    require(
        c.name.isNotBlank() &&
            c.phone.isNotBlank() &&
            customers.none { it.phone == c.phone && it.id != c.id }
    ) {
        "Nama dan nomor unik wajib diisi"
    }
    return copy(customers = customers.filterNot { it.id == c.id } + c)
}

@Composable
fun CustomerForm(s: Store, vm: Register, c: Customer, close: () -> Unit, choose: Boolean = false) {
    Popup("Data pelanggan", close) {
        var name by remember { mutableStateOf(c.name) }
        var phone by remember { mutableStateOf(c.phone) }
        var member by remember { mutableStateOf(c.member) }
        Field("Nama", name) { name = it }
        Field("Telepon", phone) { if (it.length <= 20 && it.all(Char::isDigit)) phone = it }
        if (s.has("Membership") && vm.manager) Toggle("Member", member) { member = it }
        Action("Simpan") {
            val next = c.copy(name = name.trim(), phone = phone, member = member)
            vm.edit(close) { current ->
                require(vm.manager || current.customers.none { it.id == c.id }) {
                    "Hanya supervisor atau owner yang bisa mengedit"
                }
                val updated = current.putClient(next)
                if (choose) updated.selectClient(next) else updated
            }
        }
    }
}

fun Store.selectClient(c: Customer?) =
    copy(
        draft =
            draft.copy(
                customer = c?.name.orEmpty(),
                client = c?.id.orEmpty(),
                used = 0,
                loyalty = if (has("Membership") && c?.member == true) rules.member else 0,
            )
    )

@Composable
fun ClientButton(s: Store, vm: Register) {
    var show by remember { mutableStateOf(false) }
    var create by remember { mutableStateOf<Customer?>(null) }
    val b = s.draft
    TextButton({ show = true }) {
        Text(if (b.client.isEmpty()) "Pilih pelanggan" else "${b.customer} · Ganti")
    }
    if (show)
        Popup("Pelanggan", { show = false }) {
            var q by remember { mutableStateOf("") }
            Field("Nama atau telepon", q) { q = it }
            TextButton({
                create = Customer(q, "")
                show = false
            }) {
                Text("+ Daftar pelanggan")
            }
            if (b.client != "")
                TextButton({ vm.edit({ show = false }) { it.selectClient(null) } }) {
                    Text("Lepas pelanggan")
                }
            s.customers
                .filter { it.name.contains(q, true) || it.phone.contains(q) }
                .take(15)
                .forEach { c ->
                    TextButton({ vm.edit({ show = false }) { it.selectClient(c) } }) {
                        Text("${c.name} · ${c.phone}")
                    }
                }
        }
    create?.let { c -> CustomerForm(s, vm, c, { create = null }, true) }
    if (s.has("Membership") && s.customers.any { it.id == b.client && it.member }) {
        val points = s.points(b.client)
        Text("$points poin · Rp10.000 dapat 1 poin", color = muted)
        if ((points > 0 || b.used > 0) && b.lines.isNotEmpty())
            Toggle("Tukar poin · Rp1.000/poin", b.used > 0) { on ->
                vm.edit {
                    it.copy(
                        draft =
                            it.draft.copy(
                                used =
                                    if (on) minOf(points, (b.subtotal - b.discount) / 1000) else 0
                            )
                    )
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
            Options(listOf("%", "Rp"), type) {
                type = it
                value = ""
            }
            Field("Diskon ($type)", value, true) { value = it }
            if (b.loyalty > 0)
                Text(
                    "Member ${b.loyalty}%. Tarif terbesar berlaku. Nominal tetap ditambah diskon member."
                )
            val n = value.toLongOrNull() ?: 0
            Action("Terapkan", n <= if (type == "%") 100L else b.subtotal) {
                vm.edit({ show = false }) {
                    it.copy(
                        draft =
                            it.draft.copy(
                                rate = if (type == "%") n.toInt() else 0,
                                fixed = if (type == "Rp") n else 0,
                                used = 0,
                            )
                    )
                }
            }
        }
}

@Composable
fun Kitchen(s: Store, vm: Register) {
    var done by remember { mutableStateOf(false) }
    val orders =
        (s.open + s.history)
            .filter {
                it.reversed == "" &&
                    (it.stage == "Selesai") == done &&
                    (it.tracked || it.paid.isEmpty())
            }
            .sortedBy { it.opened }
    LazyColumn(verticalArrangement = gap) {
        item {
            Options(listOf("Aktif", "Selesai"), if (done) "Selesai" else "Aktif") {
                done = it == "Selesai"
            }
        }
        if (orders.isEmpty()) item { Text("Belum ada pesanan", color = muted) }
        items(orders) { b ->
            PairRow("${b.ticket} · ${b.customer}", b.stage)
            Text("${b.opened} · " + if (b.takeaway) "Takeaway" else "Dine In", color = muted)
            b.lines.forEach { Text("${it.qty} × ${it.name}") }
            if (b.note != "") Text(b.note, color = green)
            if (!done) {
                val next =
                    when (b.stage) {
                        "Baru" -> "Diproses"
                        "Diproses" -> "Siap"
                        else -> "Selesai"
                    }
                Button({
                    vm.edit { current ->
                        fun update(order: Bill) =
                            if (order.id == b.id) order.copy(stage = next) else order
                        current.copy(
                            open = current.open.map(::update),
                            history = current.history.map(::update),
                            draft = update(current.draft),
                        )
                    }
                }) {
                    Text("Tandai $next")
                }
            }
            if (s.has("Dapur")) PrintButton(vm, s.shop, b, true)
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
            vm.edit {
                it.copy(
                    history =
                        it.history.map { o -> if (o.id == b.id) o.copy(rating = v.toInt()) else o }
                )
            }
        }
    } else Text("Penilaian $rating/5 · Terima kasih")
}
