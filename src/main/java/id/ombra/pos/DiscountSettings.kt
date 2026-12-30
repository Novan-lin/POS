package id.ombra.pos

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*

@Composable
fun DiscountSettings(s: Store, vm: Register) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, enabled = vm.owner, shape = round) { Text("Kelola diskon") }
    if (open) Popup("Diskon tersimpan", { open = false }) {
        var edit by remember { mutableStateOf<DiscountPreset?>(null) }
        var remove by remember { mutableStateOf<DiscountPreset?>(null) }
        if (s.rules.discounts.isEmpty()) Text("Belum ada diskon. Kasir dapat memasukkan nominal manual.", color = muted)
        s.rules.discounts.forEach { p ->
            PairRow(p.name, p.display())
            Row(horizontalArrangement = gap) {
                TextButton({ edit = p; remove = null }) { Text("Edit") }
                TextButton({ remove = p; edit = null }) { Text("Hapus") }
            }
        }
        if (s.rules.discounts.size < 50) OutlinedButton({ edit = DiscountPreset(""); remove = null }) { Text("Tambah diskon") }
        remove?.let { p ->
            Text("Hapus ${p.name}? Riwayat transaksi dan diskon pesanan yang sudah diterapkan tidak berubah.")
            Action("Hapus diskon") {
                vm.edit({ remove = null }) { it.deleteDiscount(p.id, vm.owner).log(vm.actor, "Hapus diskon ${p.name}") }
            }
            TextButton({ remove = null }) { Text("Batal") }
        }
        edit?.let { p ->
            var name by remember(p.id) { mutableStateOf(p.name) }
            var type by remember(p.id) { mutableStateOf(if (p.fixed > 0) "Rp" else "%") }
            var amount by remember(p.id) { mutableStateOf(if (p.fixed > 0) p.fixed.toString() else p.rate.takeIf { it > 0 }?.toString().orEmpty()) }
            Field("Nama diskon", name) { name = it }
            Options(listOf("%", "Rp"), type) { type = it; amount = "" }
            Field("Nilai diskon ($type)", amount, numeric = true, rupiah = type == "Rp") { amount = it }
            val n = amount.toLongOrNull() ?: 0L
            Action("Simpan diskon", name.isNotBlank() && n in 1L..(if (type == "%") 100L else 999999999L)) {
                val preset = p.copy(name=name, rate=if (type=="%") n.toInt() else 0, fixed=if (type=="Rp") n else 0L)
                vm.edit({ edit = null }) { it.saveDiscount(preset, vm.owner).log(vm.actor, "Simpan diskon ${preset.name}") }
            }
            TextButton({ edit = null }) { Text("Batal") }
        }
    }
}
