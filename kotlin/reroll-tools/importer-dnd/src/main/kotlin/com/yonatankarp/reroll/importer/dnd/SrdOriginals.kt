package com.yonatankarp.reroll.importer.dnd

/** The SRD 5.2, which prints its entries from the 2024 core books. */
const val SRD = "srd52"

/** The 2024 core books the SRD's entries are copied from. */
val CORE_BOOKS = listOf("phb", "monster-manual", "dmg")

/**
 * The core books' entries an SRD entry copies: those among [ids] whose id ends with its own id's tail, behind the names
 * the core book's ids carry and the SRD's leave out (a class's feature, "barbarian-rage"), [owners] giving those names
 * for an SRD id, one for each class or subclass that grants it. Nothing for an id that is not the SRD's.
 */
fun srdOriginals(ids: Iterable<String>, owners: Map<String, List<String>> = emptyMap()): (String) -> List<String> {
    val known = ids.toSet()
    return { id ->
        if (!id.startsWith("$SRD:")) {
            emptyList()
        } else {
            val rest = id.substring(SRD.length + 1)
            val slash = rest.indexOf('/')
            val tails = listOf(rest) + owners[id].orEmpty().map { owner -> rest.substring(0, slash + 1) + "$owner-" + rest.substring(slash + 1) }
            CORE_BOOKS.flatMap { book -> tails.map { "$book:$it" } }.filter { it in known }
        }
    }
}

/** A class or subclass as the SRD's owners read it: its id, a subclass's class, and what each level grants. */
class Granting(val id: String, val ofClass: String? = null, val levels: List<List<String>> = emptyList())

private fun tailOf(id: String) = id.substring(id.indexOf('/') + 1)

/**
 * Each SRD subclass's and feature's owner names, from the SRD's [classes] and [subclasses]: a class's feature and
 * subclass carry the class's name, a subclass's feature the class's and the subclass's. A feature more than one class
 * grants (Evasion, Extra Attack) carries each class's.
 */
fun srdOwners(classes: List<Granting>, subclasses: List<Granting>): Map<String, List<String>> {
    val found = LinkedHashMap<String, LinkedHashSet<String>>()
    fun add(id: String, owner: String) = found.getOrPut(id) { LinkedHashSet() }.add(owner)
    for (entry in classes) for (id in entry.levels.flatten()) add(id, tailOf(entry.id))
    for (entry in subclasses) {
        val owner = tailOf(entry.ofClass ?: continue)
        add(entry.id, owner)
        for (id in entry.levels.flatten()) add(id, "$owner-${tailOf(entry.id)}")
    }
    return found.mapValues { it.value.toList() }
}
