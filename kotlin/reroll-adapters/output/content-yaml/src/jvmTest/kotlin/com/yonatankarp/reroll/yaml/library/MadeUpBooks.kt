package com.yonatankarp.reroll.yaml.library

/** An entity of the [plugin] its [id] names, of the kind it names, called [name], of the [edition] given. */
internal fun anEntity(id: String, name: String, edition: String = NEW, plugin: String = id.substringBefore(':')) =
    Entity(id = id, plugin = plugin, kind = id.substringAfter(':').substringBefore('/'), name = name, edition = edition)

/** The edition the made-up books play. */
internal const val NEW = "new"

/** The edition an older made-up book plays. */
internal const val OLD = "old"

/** The made-up books' entities: a handbook's (hb), a bestiary's (mm), and an older book's (old). */
internal val HANDBOOK = listOf(
    anEntity("hb:species/aasimar", "Aasimar"),
    anEntity("hb:class/bard", "Bard"),
    anEntity("hb:feature/barbarian-rage", "Rage"),
    anEntity("hb:item/acid", "Acid"),
    anEntity("hb:species/elf-high-elf-lineage", "High Elf Lineage"),
    anEntity("hb:spell/bane", "Bane"),
    anEntity("hb:spell/gloom", "Gloom"),
    anEntity("hb:bastion/treasure", "Treasure"),
    anEntity("mm:monster/yuan-ti-malison-type-1", "Yuan-ti Malison (Type 1)"),
    anEntity("mm:monster/yuan-ti-malison", "Yuan-ti Malison"),
    anEntity("mm:monster/glimmerwing", "Glimmerwing"),
    anEntity("old:spell/rage", "Rage", OLD),
    anEntity("hb:deity/glimmer", "Glimmer"),
    anEntity("hb:condition/dizzy", "Dizzy").copy(lore = true),
)

/** Where a heading of the [book] is matched, among the [kinds] named or any. */
internal fun aScope(book: String, kinds: List<String>? = null, asked: Boolean = false, adventure: List<String>? = null, edition: String = NEW) =
    EntityIndex.Scope(book, edition, kinds, asked, adventure)
