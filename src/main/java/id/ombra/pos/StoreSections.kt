package id.ombra.pos

import kotlinx.serialization.encodeToString

fun Store.encodeCurrentSection(): String = storeJson.encodeToString(copy(
    history=emptyList(), changes=emptyList(), expenses=emptyList(), inactiveOutlets=emptyList(), wallet=emptyList()
))

fun decodeSections(keys: Set<String>, read: (String) -> String): Store {
    val current = storeJson.decodeFromString<Store>(read("current"))
    return current.copy(
        history=storeJson.decodeFromString(read("history")),
        changes=storeJson.decodeFromString(read("changes")),
        expenses=storeJson.decodeFromString(read("expenses")),
        inactiveOutlets=if ("outlets" in keys) storeJson.decodeFromString(read("outlets")) else current.inactiveOutlets,
        wallet=if ("wallet" in keys) storeJson.decodeFromString(read("wallet")) else current.wallet,
    )
}
