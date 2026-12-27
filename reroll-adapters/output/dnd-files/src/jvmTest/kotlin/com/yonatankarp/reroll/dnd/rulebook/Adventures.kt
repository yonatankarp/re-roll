package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.yaml.aPregen
import com.yonatankarp.reroll.dnd.yaml.aShelf
import com.yonatankarp.reroll.dnd.yaml.content
import com.yonatankarp.reroll.kernel.content.ContentId

/** What D&D makes of a run of the adventure a beside the SRD 5.2, with [files] by their path in its folder. */
fun assembledWith(files: Map<String, String>): Assembled = aShelf(files).content().assembled("a")

/** What keeps the rules from playing a run of the adventure a with [files], or nothing when it plays. */
fun findingsWith(files: Map<String, String>): List<Assembled.Finding> = when (val assembled = assembledWith(files)) {
    is Assembled.Built -> emptyList()
    is Assembled.Refused -> assembled.findings
}

/** The rulebook of a run of the adventure a with [files]. */
fun rulebookWith(files: Map<String, String>): Rulebook = when (val assembled = assembledWith(files)) {
    is Assembled.Built -> assembled.rulebook
    is Assembled.Refused -> error("Refused: ${assembled.findings}")
}

/** The content id written as [text]. */
fun id(text: String): ContentId = requireNotNull(ContentId.parse(text))

/** A file of [items], one a line. */
fun fileOf(vararg items: String): String = items.joinToString("") { "- $it\n" }

/** The class a:class/c, a d8 with simple and martial weapons and no armour, its [levels] written as they are. */
fun aClass(levels: String, name: String = "C") =
    "{ id: 'a:class/c', name: $name, hitDie: d8, primaryAbilities: [str], savingThrows: [], weapons: [simple, martial], " +
        "armor: [], levels: $levels }"

/**
 * The pregen a:pregen/<name>: the human soldier of [aPregen], taking a level of [characterClass] (the Fighter) with
 * [answers] at it.
 */
fun aPregenNamed(name: String, answers: String = "", characterClass: String = "srd52:class/fighter"): String =
    aPregen(answers).replace("a:pregen/x", "a:pregen/$name").replace("srd52:class/fighter", characterClass)
