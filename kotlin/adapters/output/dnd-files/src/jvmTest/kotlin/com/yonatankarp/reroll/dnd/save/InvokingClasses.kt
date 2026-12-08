package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.MAGICIAN_CANTRIP
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.feature.MAGICIAN
import com.yonatankarp.reroll.dnd.feature.PRIMAL_ORDER
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.EVERY_SRD_SPECIES
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.aRulebookWithCompanions

/** Two Eldritch Invocations, Pact of the Tome asking its cantrips. */
val TWO_INVOCATIONS = CharacterClass.Choice.Invocations(1, listOf(TAKING_ELDRITCH_MIND, TAKING_PACT_OF_THE_TOME))

/** Primal Order, the Magician asking its cantrip. */
val PRIMAL_ORDER_ASKING = CharacterClass.Choice.Variant(PRIMAL_ORDER, mapOf(MAGICIAN to listOf(MAGICIAN_CANTRIP)))

/** A class whose first level asks for an invocation and Primal Order, what a save names of either found in it. */
val AN_INVOKING_DRUID: CharacterClass = characterClass(
    "srd52:class/invoking-druid",
    choices = mapOf(Level.of(1) to listOf(TWO_INVOCATIONS, PRIMAL_ORDER_ASKING)),
)

/** The SRD's four classes and the invoking druid, every species, and the SRD's backgrounds. */
val THE_RULEBOOK_WITH_INVOCATIONS: Rulebook =
    aRulebookWithCompanions(classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD, AN_INVOKING_DRUID), species = EVERY_SRD_SPECIES)
