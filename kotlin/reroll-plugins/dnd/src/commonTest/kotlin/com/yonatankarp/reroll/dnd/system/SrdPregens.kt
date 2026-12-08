package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.roguePregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.kernel.content.ContentId

// The four pregens of plugins/rules/srd52/pregens/core.yaml as the player chooses them: the name the choice shows,
// the level 1 build, and the equipment in the order listed.

fun pregenId(name: String) = Pregen.Id(requireNotNull(ContentId.parse("srd52:pregen/$name")))

/** A pregen for a test, under `srd52:pregen/<name>`. */
fun pregen(name: String, label: String, build: CharacterBuild, vararg equipment: String) =
    Pregen(pregenId(name), label, build, equipment.map { srdItem(it) })

val SRD_FIGHTER =
    pregen("fighter", "Human Fighter", fighterPregen(1).built(), "longsword", "shortbow", "chain-mail", "shield")
val SRD_ROGUE =
    pregen("rogue", "Human Rogue", roguePregen(1).built(), "shortsword", "shortbow", "leather-armor", "thieves-tools")
val SRD_CLERIC = pregen("cleric", "Human Cleric", clericPregen(1).built(), "mace", "shortbow", "scale-mail", "shield")
val SRD_WIZARD = pregen("wizard", "Human Wizard", wizardPregen(1).built(), "dagger", "shortbow")
