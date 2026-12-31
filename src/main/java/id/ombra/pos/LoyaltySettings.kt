package id.ombra.pos

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun LoyaltySettings(s: Store, vm: Register) {
    val initial = s.rules.points
    var spend by rememberSaveable(initial.spend) { mutableStateOf(initial.spend.toString()) }
    var value by rememberSaveable(initial.value) { mutableStateOf(initial.value.toString()) }
    var minimum by rememberSaveable(initial.minimum) { mutableStateOf(initial.minimum.toString()) }
    var cap by rememberSaveable(initial.cap) { mutableStateOf(initial.cap.toString()) }
    var combine by rememberSaveable(initial.combine) { mutableStateOf(initial.combine) }
    val policy = PointPolicy(spend.toLongOrNull() ?: 0, value.toLongOrNull() ?: 0,
        minimum.toLongOrNull() ?: 0, cap.toIntOrNull() ?: -1, combine)
    Title("Membership & Loyalitas", 18)
    Text(if (s.has("Membership")) "Diskon member ${s.rules.member}% · Atur di Fitur dan diskon"
         else "Aktifkan Pelanggan dan Membership di Fitur dan diskon.", color = muted)
    Field("Belanja untuk 1 poin (Rp)", spend, rupiah = true) { spend = it }
    Text("Poin diperoleh saat lunas, setelah potongan dan sebelum pajak serta layanan.", color = muted)
    Field("Nilai tukar 1 poin (Rp)", value, rupiah = true) { value = it }
    Field("Minimal poin sekali tukar", minimum, numeric = true) { minimum = it }
    Field("Batas potongan poin (%)", cap, numeric = true) { cap = it }
    Text("Dihitung dari sisa belanja setelah diskon. Isi 0 untuk mematikan penukaran.", color = muted)
    Toggle("Gabungkan poin dengan diskon member", combine) { combine = it }
    if (!combine) Text("Diskon member diprioritaskan. Poin tetap tersimpan.", color = muted)
    if (!policy.valid())
        Text("Isi nominal dan minimal poin antara 1 dan 999.999.999, serta batas 0–100%.",
            color = MaterialTheme.colorScheme.error)
    else if (policy.cap > 0)
        Text("Minimal ${policy.minimum} poin = ${money(policy.minimum * policy.value)}. Nilai baru juga berlaku untuk saldo poin yang belum ditukar.", color = muted)
    val blocked = s.open.isNotEmpty() || s.draft.lines.isNotEmpty()
    if (blocked) Text("Selesaikan keranjang dan Open Bill sebelum mengubah aturan poin.",
        color = MaterialTheme.colorScheme.error)
    Action("Simpan aturan poin", vm.owner && !blocked && policy.valid() && policy != initial) {
        vm.edit({ vm.message = "Aturan poin tersimpan" }) {
            it.setPointPolicy(policy, vm.owner, vm.actor)
        }
    }
}
