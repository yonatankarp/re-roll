package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.library.ShelvedPlugin
import com.yonatankarp.reroll.yaml.library.WORLD_KINDS
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt

/** The keys of a world's entry that name where the book puts it, a deity's pantheon and an NPC's faction. */
private val LINKS = listOf("place", "pantheon", "faction")

/**
 * Each id a world plugin's own entry names as its place, its pantheon or its faction that neither its plugin nor a world
 * plugin it requires, however far down, declares, told at the entry's file, as a run of that world plugin would find
 * it. A world's entries name no other plugin's, so its run holds only those.
 */
internal fun worldLinksOf(storage: Folders, worlds: List<ShelvedPlugin>): List<PackFinding> {
    val byId = worlds.associateBy { it.id }
    val declared = worlds.associate { world -> world.id to entriesOf(storage, world).mapNotNull { it["id"]?.text() }.toSet() }
    fun held(world: ShelvedPlugin): Set<String> {
        val seen = mutableSetOf<String>()
        val waiting = ArrayDeque(listOf(world.id))
        while (waiting.isNotEmpty()) {
            val next = waiting.removeFirst()
            if (seen.add(next)) byId[next]?.requires?.let(waiting::addAll)
        }
        return seen.flatMap { declared[it].orEmpty() }.toSet()
    }
    return worlds.flatMap { world ->
        val id = PluginId.parse(world.id) ?: return@flatMap emptyList()
        val holds = held(world)
        // A ruling names what it rules on by its `about` alone, held to the entities by the coverage check.
        world.files.filter { it.substringBefore('/', "").let { kind -> kind in WORLD_KINDS && kind != "rulings" } && it.endsWith(".yaml") }.flatMap { file ->
            yamlAt(storage, "${world.root}/$file")?.sequence().orEmpty().mapNotNull { it.mapping() }
                .flatMap { entry -> LINKS.mapNotNull { entry[it]?.text() } }
                .filter { it !in holds }
                .map { PackFinding.UnknownReference(id, "${world.root}/$file", it) }
        }
    }
}

// The entries of the world-kind files of [world], as written.
private fun entriesOf(storage: Folders, world: ShelvedPlugin) =
    world.files.filter { it.substringBefore('/', "") in WORLD_KINDS && it.endsWith(".yaml") }
        .flatMap { yamlAt(storage, "${world.root}/$it")?.sequence().orEmpty().mapNotNull { item -> item.mapping() } }
