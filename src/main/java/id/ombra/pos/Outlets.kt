package id.ombra.pos

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import java.time.LocalDate

@Composable
fun OutletPanel(s: Store, vm: Register) {
    var open by remember(s.outletId) { mutableStateOf(false) }
    Title("Outlet", 18)
    PairRow("Outlet aktif", s.outletLabel)
    if (s.staff.isEmpty()) Text("Buat PIN Owner di Pegawai untuk menambah outlet.", color = muted)
    else OutlinedButton({ open = true }, enabled = vm.owner, shape = round) { Text("Kelola outlet lokal") }
    if (open) Popup("Outlet lokal", { open = false }) {
        var label by remember { mutableStateOf("") }
        var target by remember { mutableStateOf<Store?>(null) }
        Text("Setiap outlet punya stok, pelanggan, transaksi, shift dan pegawai sendiri. Data tidak disinkronkan ke perangkat lain.", color = muted)
        val day = LocalDate.now().toString()
        Title("Penjualan bersih hari ini", 17)
        PairRow("${s.outletLabel} · Aktif", money(s.outletSales(day)))
        s.inactiveOutlets.forEach { outlet ->
            PairRow(outlet.outletLabel, money(outlet.outletSales(day)))
            OutlinedButton({ target = outlet }, shape = round) { Text("Pilih outlet ini") }
        }
        PairRow("Total semua outlet", money(s.outletSales(day) + s.inactiveOutlets.sumOf { it.outletSales(day) }))
        target?.let { outlet ->
            Text("Pindah ke ${outlet.outletLabel}? Masuk kembali memakai PIN Owner outlet tujuan.")
            Action("Pindah outlet") {
                vm.edit({ open = false; vm.logout() }) { current -> current.switchOutlet(outlet.outletId, vm.actor) }
            }
            TextButton({ target = null }) { Text("Batal") }
        }
        HorizontalDivider()
        Field("Nama outlet baru", label) { label = it }
        Action("Tambah outlet", label.isNotBlank()) {
            val name = label
            vm.edit({ label = ""; vm.message = "Outlet ditambahkan" }) { current -> current.createOutlet(name, vm.actor) }
        }
    }
}
