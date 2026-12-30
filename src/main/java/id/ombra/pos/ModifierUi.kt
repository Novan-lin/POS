package id.ombra.pos

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private fun preset(name: String): ModifierGroup = when (name) {
    "Suhu" -> ModifierGroup(name, listOf(ModifierChoice("Panas"), ModifierChoice("Es")), required = true)
    "Gula" -> ModifierGroup(name, listOf(ModifierChoice("Normal"), ModifierChoice("Sedikit"), ModifierChoice("Tanpa gula")))
    "Ukuran" -> ModifierGroup(name, listOf(ModifierChoice("Reguler"), ModifierChoice("Besar")))
    "Topping" -> ModifierGroup(name, listOf(ModifierChoice("Topping")), multiple = true)
    else -> ModifierGroup("Pilihan", listOf(ModifierChoice("Pilihan 1")))
}

@Composable
fun ModifierEditor(groups: List<ModifierGroup>, rawItems: List<Item>, update: (List<ModifierGroup>) -> Unit) {
    Title("Pilihan produk", 16)
    Text("Atur suhu, gula, ukuran atau topping. Harga dan bahan tambahan disimpan pada pesanan saat dipilih.", color = muted)
    var menu by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ menu = true }, enabled = groups.size < 8) { Text("Tambah kelompok pilihan") }
        DropdownMenu(menu, { menu = false }) {
            listOf("Suhu", "Gula", "Ukuran", "Topping", "Lainnya").forEach { name ->
                DropdownMenuItem({ Text(name) }, {
                    menu = false
                    update(groups + preset(name))
                })
            }
        }
    }
    groups.forEachIndexed { gi, group ->
        key(group.id) {
            fun setGroup(next: ModifierGroup) = update(groups.mapIndexed { i, g -> if (i == gi) next else g })
            HorizontalDivider()
            Field("Nama kelompok", group.name) { setGroup(group.copy(name = it)) }
            Toggle("Wajib dipilih", group.required) { setGroup(group.copy(required = it)) }
            Toggle("Boleh lebih dari satu pilihan", group.multiple) { setGroup(group.copy(multiple = it)) }
            group.choices.forEachIndexed { ci, choice ->
                key(choice.id) {
                    fun setChoice(next: ModifierChoice) = setGroup(group.copy(
                        choices = group.choices.mapIndexed { i, c -> if (i == ci) next else c }
                    ))
                    Field("Nama pilihan", choice.name) { setChoice(choice.copy(name = it)) }
                    var price by remember(choice.id) { mutableStateOf(choice.price.toString()) }
                    Field("Tambahan harga", price, rupiah = true) { value ->
                        price = value
                        setChoice(choice.copy(price = value.toLongOrNull() ?: 0L))
                    }
                    var selectRaw by remember { mutableStateOf(false) }
                    val ingredient = rawItems.find { it.id == choice.ingredient }
                    Box {
                        OutlinedButton({ selectRaw = true }) {
                            Text(ingredient?.let { "Bahan: ${it.name} (${it.unit})" } ?: "Tanpa bahan tambahan")
                        }
                        DropdownMenu(selectRaw, { selectRaw = false }) {
                            DropdownMenuItem({ Text("Tanpa bahan tambahan") }, {
                                selectRaw = false
                                setChoice(choice.copy(ingredient = "", quantity = 0))
                            })
                            rawItems.forEach { raw ->
                                DropdownMenuItem({ Text("${raw.name} · ${raw.unit}") }, {
                                    selectRaw = false
                                    setChoice(choice.copy(ingredient = raw.id, quantity = 1, cost = null))
                                })
                            }
                        }
                    }
                    if (ingredient != null) {
                        var qty by remember(choice.id, ingredient.id) { mutableStateOf(choice.quantity.toString()) }
                        Field("Jumlah bahan (${ingredient.unit}) per item", qty, numeric = true) { value ->
                            qty = value
                            setChoice(choice.copy(quantity = value.toIntOrNull() ?: 0))
                        }
                    } else {
                        var cost by remember(choice.id) { mutableStateOf(choice.cost?.toString().orEmpty()) }
                        Field("Modal tambahan (opsional)", cost, rupiah = true) { value ->
                            cost = value
                            setChoice(choice.copy(cost = value.toLongOrNull()))
                        }
                        Text("Kosong berarti menggunakan HPP dasar untuk opsi gratis; untuk opsi berbayar HPP ditandai belum lengkap.", color = muted)
                    }
                    TextButton({
                        setGroup(group.copy(choices = group.choices.filterNot { it.id == choice.id }))
                    }, enabled = group.choices.size > 1) { Text("Hapus pilihan") }
                }
            }
            OutlinedButton({
                setGroup(group.copy(choices = group.choices + ModifierChoice("Pilihan ${group.choices.size + 1}")))
            }, enabled = group.choices.size < 20) { Text("Tambah pilihan") }
            TextButton({ update(groups.filterNot { it.id == group.id }) }) { Text("Hapus kelompok") }
        }
    }
}

@Composable
fun ModifierPicker(
    s: Store,
    product: Item,
    existing: Line? = null,
    dismiss: () -> Unit,
    submit: (Set<String>, String) -> Unit,
) {
    val initial = existing?.modifiers.orEmpty().map { it.id }.toSet()
    var selected by remember(product.id, existing) { mutableStateOf(initial) }
    var note by remember(product.id, existing) { mutableStateOf(existing?.option.orEmpty()) }
    val options = runCatching {
        if (existing != null && selected == initial) existing.modifiers else s.selectModifiers(product, selected)
    }.getOrNull()
    Popup(product.name, dismiss) {
        if (existing != null) Text("Perubahan berlaku untuk ${existing.qty} item pada baris ini.", color = muted)
        if (existing != null && existing.modifiers.any { m -> product.modifierGroups.none { g -> g.choices.any { it.id == m.id } } }) {
            Text("Pilihan lama tetap tercatat: ${existing.displayOption}. Ubah pilihan untuk memakai konfigurasi terbaru.", color = muted)
            TextButton({ selected = emptySet() }) { Text("Atur ulang pilihan lama") }
        }
        product.modifierGroups.forEach { group ->
            Title(group.name + if (group.required) " *" else "", 16)
            group.choices.forEach { choice ->
                val label = choice.name + if (choice.price > 0L) " · +${money(choice.price)}" else ""
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (group.multiple) Toggle(label, choice.id in selected) { on ->
                        selected = if (on) selected + choice.id else selected - choice.id
                    }
                    else {
                        val checked = choice.id in selected
                        TextButton({
                            val others = selected - group.choices.map { it.id }.toSet()
                            selected = if (checked && !group.required) others else others + choice.id
                        }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            RadioButton(checked, null)
                            Text(label, Modifier.weight(1f).padding(start = 12.dp))
                        }
                    }
                }
            }
        }
        Field("Catatan per produk", note) { note = it }
        PairRow("Tambahan per item", money(options?.sumOf { it.price } ?: 0L))
        Action(if (existing == null) "Tambah ke pesanan" else "Simpan perubahan", options != null) {
            submit(selected, note)
        }
    }
}
