package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.selection.plugin
import com.yonatankarp.reroll.kernel.selection.system

// The world these tests play in. The bestiary is the base rules pack, with monsters and the items they carry. The
// expansion, the armoury, the homebrew and the wilderness are further rules packs, and the mill and the ford are
// adventures.
internal const val BESTIARY = "bestiary"
internal const val EXPANSION = "expansion"
internal const val ARMOURY = "armoury"
internal const val HOMEBREW = "homebrew"
internal const val WILDERNESS = "wilderness"
internal const val THE_MILL = "the-mill"
internal const val THE_FORD = "the-ford"

internal const val GOBLIN = "bestiary:monster/goblin"
internal const val WOLF = "bestiary:monster/wolf"
internal const val BEAR = "bestiary:monster/bear"
internal const val WOLF_RIDER = "bestiary:monster/wolf-rider"
internal const val CLUB = "bestiary:item/club"
internal const val GOBLIN_CHIEF = "expansion:monster/goblin-chief"
internal const val OGRE = "expansion:monster/ogre"
internal const val SPIKED_CLUB = "expansion:item/spiked-club"
internal const val MILLER = "the-mill:monster/miller"

/** Ids nobody declares. */
internal const val NO_MONSTER = "bestiary:monster/nothing"
internal const val NO_ITEM = "bestiary:item/nothing"
internal const val NOBODY_AT_THE_MILL = "the-mill:monster/nobody"

/** An installed plugin: its manifest, the entries it declares, and what else it names, as an adventure does. */
internal class Pack(val manifest: PluginManifest, val entries: List<Entry>, val names: List<ContentId>)

internal fun pack(
    id: String,
    vararg entries: Entry,
    requires: List<String> = emptyList(),
    names: List<String> = emptyList(),
) = Pack(plugin(id, requires = requires.map { it to "^1" }), entries.toList(), names.map(::content))

/** The base rules pack, declaring [entries]. */
internal fun aBestiary(vararg entries: Entry, requires: List<String> = emptyList()) =
    pack(BESTIARY, *entries, requires = requires)

/** A rules pack over the bestiary, declaring [entries]. */
internal fun anExpansion(vararg entries: Entry, requires: List<String> = listOf(BESTIARY)) =
    pack(EXPANSION, *entries, requires = requires)

/** The mill as an adventure that declares [entries] of its own and sends [names] to fight. */
internal fun anAdventure(
    vararg entries: Entry,
    requires: List<String> = emptyList(),
    names: List<String> = emptyList(),
) = pack(THE_MILL, *entries, requires = requires, names = names)

/** The base rules as shipped: a goblin that carries a club, a wolf, and the club. */
internal fun theBestiary() = aBestiary(entry(GOBLIN, refersTo = listOf(CLUB)), entry(WOLF), entry(CLUB))

/** The expansion as shipped: a spiked club in place of the bestiary's club. */
internal fun theExpansion() = anExpansion(entry(SPIKED_CLUB, replaces = CLUB))

/** The mill as shipped, on the expanded rules: its miller carries a club, and the goblin and the miller fight. */
internal fun theMill() =
    anAdventure(entry(MILLER, refersTo = listOf(CLUB)), requires = listOf(EXPANSION), names = listOf(GOBLIN, MILLER))

/** The ford as shipped, on the base rules alone, with a wolf to fight. */
internal fun theFord() = pack(THE_FORD, requires = listOf(BESTIARY), names = listOf(WOLF))

/**
 * What comes of reading the content of a run of [run] with [others] installed beside it. A pack that declares
 * nothing, or names nothing, is not listed, as a plugin with no such file has none to read.
 */
internal fun libraryOf(run: Pack, vararg others: Pack): Library.Result<Entry> {
    val installed = listOf(run, *others)
    val manifests = installed.map { it.manifest }
    val selected = when (val selection = Selection.of(manifests, run.manifest.id, listOf(system("coins", "1.0.0")))) {
        is Selection.Selected -> selection
        is Selection.Refused -> error("No run of ${run.manifest.id}: ${selection.findings}")
    }
    return Library.of(
        selected,
        installed.filter { it.entries.isNotEmpty() }.associate { it.manifest.id to it.entries },
        installed.filter { it.names.isNotEmpty() }.associate { it.manifest.id to it.names },
    )
}

/** The entry that plays for each of [ids] in a library that was built. */
internal fun Library.Result<Entry>.playing(vararg ids: String): Map<String, Entry?> = when (this) {
    is Library.Result.Built -> ids.associateWith { library.entry(content(it)) }
    is Library.Result.Refused -> error("No library: $findings")
}

/** What kept the library from being built, or nothing when it was. */
internal fun Library.Result<Entry>.findings(): List<Library.Finding> = when (this) {
    is Library.Result.Built -> emptyList()
    is Library.Result.Refused -> findings
}
