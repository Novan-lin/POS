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
fun SignIn(s: Store, vm: Register) {
    var user by remember { mutableStateOf(s.staff.first { it.enabled }) }
    var pin by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(mint), contentAlignment = Alignment.Center) {
        Surface(shape = round) {
            Column(
                Modifier.widthIn(max = 440.dp).verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = gap,
            ) {
                Title(s.shop.name)
                Options(s.staff.filter { it.enabled }.map { it.name }, user.name) { n ->
                    user = s.staff.first { it.name == n }
                    pin = ""
                }
                Field("PIN pegawai", pin, true, true) { pin = it }
                Action("Masuk", !busy && pin.length >= 6) {
                    busy = true
                    val target = user
                    val input = pin
                    val session = vm.session
                    vm.task {
                        val valid = withContext(Dispatchers.Default) { target.matches(input) }
                        if (valid)
                            vm.edit({ vm.login(target.name) }, expectedSession = session) {
                                require(it.outletId == s.outletId && it.staff.any { staff -> staff == target && staff.enabled }) {
                                    "Data pegawai berubah. Masuk ulang."
                                }
                                it.log(target.name, "Masuk aplikasi")
                            }
                        else {
                            vm.message = "PIN salah"
                            delay(2000)
                        }
                        pin = ""
                        busy = false
                    }
                }
            }
        }
    }
}

@Composable
fun Team(s: Store, vm: Register) {
    var dialog by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf<Staff?>(null) }
    val who = vm.actor
    val last =
        s.logs.firstOrNull { it.who == who && it.event in listOf("Absen masuk", "Absen pulang") }
    LazyColumn(verticalArrangement = gap) {
        item {
            Title(who, 18)
            if (s.has("Absensi") && s.staff.isNotEmpty()) {
                last?.let { Text("${it.event} · ${it.time}") }
                val next = if (last?.event == "Absen masuk") "Absen pulang" else "Absen masuk"
                Action(next) {
                    vm.edit { current -> current.attendance(who,last) }
                }
            }
            if (s.staff.isNotEmpty())
                TextButton({ vm.logout() }) { Text("Kunci dan ganti pegawai") }
            if (vm.owner) {
                Title("Akses tablet", 18)
                if (s.staff.isEmpty())
                    Text("Buat PIN Owner untuk mengunci aplikasi. Simpan PIN di tempat aman.")
                Button({ dialog = true }) {
                    Text(if (s.staff.isEmpty()) "Buat akun Owner" else "Tambah pegawai")
                }
            }
        }
        if (vm.owner)
            items(s.staff) { u ->
                TextButton({ reset = u }) { Text("Ganti PIN · ${u.name}") }
                if (u.role == "Owner") PairRow(u.name, u.role)
                else
                    Toggle("${u.name} · ${u.role}", u.enabled) { on ->
                        vm.edit {
                            it.copy(
                                staff =
                                    it.staff.map { v -> if (v == u) v.copy(enabled = on) else v }
                            )
                        }
                    }
            }
        item { Title("Aktivitas", 18) }
        items(s.logs.filter { vm.manager || it.who == who }) {
            Text("${it.who} · ${it.event}")
            Text(it.time, color = muted)
            HorizontalDivider()
        }
    }
    reset?.let { u ->
        Popup("Ganti PIN · ${u.name}", { reset = null }) {
            var pin by remember { mutableStateOf("") }
            var confirm by remember { mutableStateOf("") }
            var current by remember { mutableStateOf("") }
            Field("PIN Owner", current, true, true) { current = it }
            Field("PIN baru", pin, true, true) { pin = it }
            Field("Ulangi PIN", confirm, true, true) { confirm = it }
            Action("Ganti PIN", current.length >= 6 && pin.length >= 6 && pin == confirm) {
                val owner = s.staff.first { it.role == "Owner" }
                val salt = uid()
                val secret = pin
                val input = current
                val session = vm.session
                vm.task {
                    val next =
                        withContext(Dispatchers.Default) {
                            require(owner.matches(input)) { "PIN Owner salah" }
                            u.copy(salt = salt, hash = pinHash(secret, salt))
                        }
                    vm.edit({
                        reset = null
                        vm.message = "PIN diperbarui"
                    }, expectedSession = session) {
                        require(vm.owner && it.staff == s.staff)
                        it.copy(staff = it.staff.map { v -> if (v == u) next else v })
                            .log(who, "Ganti PIN · ${u.name}")
                    }
                }
            }
        }
    }
    if (dialog)
        Popup("Akun baru", { dialog = false }) {
            var name by remember { mutableStateOf("") }
            var role by remember { mutableStateOf(if (s.staff.isEmpty()) "Owner" else "Kasir") }
            var pin by remember { mutableStateOf("") }
            var confirm by remember { mutableStateOf("") }
            if (s.staff.isNotEmpty()) Options(listOf("Kasir", "Supervisor"), role) { role = it }
            Field("Nama", name) { name = it }
            Field("PIN 6–12 angka", pin, true, true) { pin = it }
            Field("Ulangi PIN", confirm, true, true) { confirm = it }
            Action("Simpan akun", name.isNotBlank() && pin.length >= 6 && pin == confirm) {
                val salt = uid()
                val n = name.trim()
                val secret = pin
                val r = role
                val session = vm.session
                vm.task {
                    val user =
                        withContext(Dispatchers.Default) {
                            Staff(n, r, salt, pinHash(secret, salt))
                        }
                    vm.edit({
                        dialog = false
                        if (r == "Owner") vm.logout()
                    }, expectedSession = session) {
                        require(vm.owner) { "Hanya Owner dapat mengelola pegawai" }
                        require(
                            it.staff == s.staff && it.staff.none { u -> u.name.equals(n, true) }
                        ) {
                            "Nama sudah digunakan"
                        }
                        it.copy(staff = it.staff + user)
                    }
                }
            }
        }
}

@Composable
fun Shifts(s: Store, vm: Register) {
    var mode by remember { mutableStateOf("") }
    val current = s.activeShift
    LazyColumn(verticalArrangement = gap) {
        item {
            if (current == null) Action("Buka shift") { mode = "Buka shift" }
            else {
                Title("${current.who} · ${current.start}", 18)
                PairRow("Modal awal", money(current.initial))
                PairRow("Seharusnya di laci", money(s.expected(current)))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Kas masuk", "Kas keluar", "Tutup shift").forEach { m ->
                        TextButton({ mode = m }) { Text(m) }
                    }
                }
                current.moves.forEach { PairRow("${it.who} · ${it.note}", money(it.amount)) }
            }
            Title("Shift selesai", 18)
        }
        items(s.shifts.filter { it.actual != null && (vm.manager || it.who == vm.actor) }) { sh ->
            Text("${sh.start} – ${sh.close} · ${sh.who} / ${sh.closer}")
            PairRow("Saldo seharusnya", money(s.expected(sh)))
            PairRow("Kas aktual", money(sh.actual!!))
            PairRow("Selisih", money(sh.actual - s.expected(sh)))
            HorizontalDivider()
        }
    }
    if (mode != "")
        Popup(mode, { mode = "" }) {
            var input by remember { mutableStateOf("") }
            var note by remember { mutableStateOf("") }
            val move = mode.startsWith("Kas ")
            Field(
                if (move) "Nominal" else if (current == null) "Modal awal" else "Kas aktual",
                input,
                rupiah = true,
            ) {
                input = it
            }
            if (move) {
                Text("Untuk transfer kas. Catat belanja hanya di Pengeluaran.")
                Field("Alasan", note) { note = it }
            }
            val n = input.toLongOrNull()
            if (mode == "Tutup shift" && n != null && current != null)
                PairRow("Selisih", money(n - s.expected(current)))
            val op = mode
            Action("Konfirmasi", n != null && (!move || note.isNotBlank() && n > 0)) {
                vm.edit({ mode = "" }) {
                    require(current == it.activeShift)
                    when (op) {
                        "Buka shift" -> it.startShift(vm.actor, n!!)
                        "Tutup shift" -> it.closeShift(vm.actor, n!!)
                        else ->
                            it.copy(
                                    shifts =
                                        listOf(
                                            current!!.copy(
                                                moves =
                                                    current.moves +
                                                        Movement(
                                                            if (op == "Kas masuk") n!! else -n!!,
                                                            note,
                                                            vm.actor,
                                                        )
                                            )
                                        ) + it.shifts.drop(1)
                                )
                                .log(vm.actor, op)
                    }
                }
            }
        }
}

@Composable
fun Modules(s: Store, vm: Register) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }) { Text("Fitur, layanan dan pembayaran") }
    if (open)
        Popup("Fitur outlet", { open = false }) {
            var r by remember { mutableStateOf(s.rules) }
            (Rules().features + "Shift").sorted().forEach { f ->
                Toggle(f, f in r.features) { v -> r = r.toggleFeature(f, v) }
            }
            var dine by remember { mutableStateOf(r.dine.toString()) }
            var take by remember { mutableStateOf(r.take.toString()) }
            var member by remember { mutableStateOf(r.member.toString()) }
            if ("Layanan" in r.features) {
                Field("Layanan Dine In (%)", dine, true) { dine = it }
                Field("Layanan Takeaway (%)", take, true) { take = it }
            }
            if ("Membership" in r.features)
                Field("Diskon member (%)", member, true) { member = it }
            val rates = r.withPercentages(dine, take, member)
            if (rates == null) Text("Isi persentase 0 sampai 100.",color=MaterialTheme.colorScheme.error)
            Field("Label Cash", r.cashLabel) { r = r.copy(cashLabel = it) }
            Field("Label QRIS", r.qrLabel) { r = r.copy(qrLabel = it) }
            Action("Simpan fitur", rates != null) {
                val updated = requireNotNull(rates)
                vm.edit({ open = false }) {
                    require(it.draft.lines.isEmpty() && it.open.isEmpty()) {
                        "Selesaikan pesanan terbuka dahulu"
                    }
                    require("Shift" in r.features || it.activeShift == null) {
                        "Tutup shift dahulu"
                    }
                    require(
                        "Pelanggan" in r.features ||
                            (setOf("Kasbon", "Membership", "Saldo titipan").none { f -> f in r.features })
                    ) {
                        "Kasbon, saldo titipan dan membership membutuhkan Pelanggan"
                    }
                    require("Kasbon" in r.features || it.history.none { b -> b.balance > 0 }) {
                        "Masih ada piutang"
                    }
                    require("Saldo titipan" in r.features || it.customers.none { c -> it.walletBalance(c.id) > 0L } && it.history.none { b -> b.saldoUsed > 0L && b.reversed.isEmpty() }) {
                        "Masih ada saldo atau transaksi yang bisa direfund ke saldo"
                    }
                    require("Resep" in r.features || it.items.none { p -> p.recipe.isNotEmpty() }) {
                        "Masih ada resep aktif"
                    }
                    val draft = it.draft
                    val next =
                        it.copy(
                            rules = updated,
                            draft =
                                draft.copy(
                                    takeaway = draft.takeaway && "Takeaway" in r.features,
                                    rate = if ("Diskon" in r.features) draft.rate else 0,
                                    fixed = if ("Diskon" in r.features) draft.fixed else 0,
                                ),
                        )
                    if (draft.client.isEmpty()) next
                    else
                        next.selectClient(
                            it.customers.find { c ->
                                c.id == draft.client && "Pelanggan" in r.features
                            }
                        )
                }
            }
        }
}
