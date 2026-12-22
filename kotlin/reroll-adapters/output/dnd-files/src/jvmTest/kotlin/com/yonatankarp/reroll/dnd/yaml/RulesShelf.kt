package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Files
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createParentDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText

/** The one root the shelves below hold their plugins under. */
val PLUGINS = listOf("plugins")

/** The tome, a rules plugin of D&D. */
val TOME: PluginId = PluginId.of("tome")

/** The lore, a rules plugin of D&D that requires the tome. */
val LORE: PluginId = PluginId.of("lore")

/** Glow, the tome's cantrip, whose file writes no ritual tag. */
const val GLOW = "- { id: tome:spell/glow, name: Glow, level: 0, school: evocation, classes: [], castingTime: Action, " +
    "range: Touch, components: V, duration: instantaneous, text: A glow., automation: text }\n"

/** Whisper, the lore's ritual. */
const val WHISPER = "- { id: lore:spell/whisper, name: Whisper, level: 1, school: divination, classes: [], " +
    "castingTime: Action, ritual: true, range: Self, components: V, duration: instantaneous, text: A whisper., " +
    "automation: text }\n"

/**
 * A plugin of D&D of [kind] under its kind's folder, named [id], requiring each of [requires], with its [files] by
 * their path in its folder.
 */
fun aPlugin(
    id: String,
    requires: List<String> = emptyList(),
    files: Map<String, String> = emptyMap(),
    kind: String = "rules",
): Map<String, String> {
    val required = requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }
    val manifest = "id: $id\nkind: $kind\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
        (if (required.isEmpty()) "" else "requires:\n$required") + "distribution: shipped\n"
    return (files + ("plugin.yaml" to manifest)).mapKeys { (path, _) -> "plugins/${if (kind == "adventure") "adventures" else "rules"}/$id/$path" }
}

/** The tome as it is, its spells [spells]. */
fun aTome(spells: String = GLOW, files: Map<String, String> = emptyMap()) =
    aPlugin("tome", files = files + ("spells/core.yaml" to spells))

/** The lore as it is, requiring [requires], its spells [spells]. */
fun aLore(requires: String = "tome", spells: String = WHISPER) = aPlugin("lore", listOf(requires), mapOf("spells/core.yaml" to spells))

/** An adventure that requires the tome and holds a spell of its own. */
fun anAdventureOnTheTome() = aPlugin(
    "quest", listOf("tome"),
    mapOf(
        "adventure.yaml" to "title: T\nstartScene: start\n",
        "scenes.yaml" to "- { id: start, text: S }\n",
        "spells/core.yaml" to GLOW.replace("tome:spell/glow", "quest:spell/spark"),
    ),
    kind = "adventure",
)

@OptIn(ExperimentalPathApi::class)
private val scratch = Files.createTempDirectory("rules-shelf").also { folder ->
    Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() })
}

/** A storage holding each of [plugins]' files, and nothing else. */
fun aShelfOf(vararg plugins: Map<String, String>): Folders {
    val storage = Files.createTempDirectory(scratch, "storage").toRealPath()
    for ((path, text) in plugins.flatMap { it.entries }) storage.resolve(path).createParentDirectories().writeText(text)
    return Folders(storage)
}

/** What was read, failing for a read that is not. */
fun RulesRead.read(): RulesRead.Read = when (this) {
    is RulesRead.Read -> this
    is RulesRead.Unchosen -> error("Not chosen: $findings")
    is RulesRead.Refused -> error("Refused: $issues")
}

/** The content id [text] writes. */
fun contentId(text: String): ContentId = requireNotNull(ContentId.parse(text))

/** The tome's blade, a magic weapon of three versions, and a feat that grants its second, named and declared nowhere. */
val A_BLADE_GRANTED = mapOf(
    "equipment/core.yaml" to "- { id: tome:item/blade-plus, name: 'Blade, +1, +2, or +3', type: magicItem, category: weapon, " +
        "rarity: varies, attunement: false, text: T, automation: full, " +
        "variants: [{ rarity: uncommon, bonuses: [{ to: attack, amount: 1 }] }, " +
        "{ rarity: rare, bonuses: [{ to: attack, amount: 2 }] }, { rarity: veryRare, bonuses: [{ to: attack, amount: 3 }] }] }\n",
    "feats/core.yaml" to "- { id: tome:feat/gifted, name: Gifted, category: general, text: T, grants: ['tome:item/blade-plus--2'] }\n",
)

/** A table and a rule term of the tome, two folders of kinds the rules do not play. */
val A_TABLE_AND_A_TERM = mapOf(
    "tables/core.yaml" to "- { id: tome:table/omens, name: Omens, die: d4, columns: [Omen], " +
        "rows: [{ min: 1, max: 4, cells: [Rain] }], source: Tome }\n",
    "rule-terms/core.yaml" to "- { id: tome:rule-term/omen, name: Omen, text: T, source: Tome }\n",
)

/** The realm, a world plugin of lore, one place in it. */
fun aRealm() = mapOf(
    "plugins/worlds/realm/plugin.yaml" to "id: realm\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: shipped\n",
    "plugins/worlds/realm/places/core.yaml" to "- { id: realm:place/keep, name: Keep, text: T, source: Realm }\n",
)
