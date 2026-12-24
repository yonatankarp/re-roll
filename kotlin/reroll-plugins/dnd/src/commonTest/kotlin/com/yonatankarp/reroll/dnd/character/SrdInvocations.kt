package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.AGONIZING_BLAST
import com.yonatankarp.reroll.dnd.feature.ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.feature.ELDRITCH_SPEAR
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.GAZE_OF_TWO_MINDS
import com.yonatankarp.reroll.dnd.feature.PACT_OF_THE_BLADE
import com.yonatankarp.reroll.dnd.feature.PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.feature.REPELLING_BLAST
import com.yonatankarp.reroll.dnd.feature.THIRSTING_BLADE
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST

// Eldritch Invocations as plugins/rules/srd52 prints their prerequisites, and one whose content only tells.

private fun needing(level: Int, cantrip: Invocation.Prerequisite.Cantrip? = null, features: Set<Feature.Id> = emptySet()) =
    Invocation.Prerequisite(Level.of(level), features, cantrip)

val TAKING_ELDRITCH_MIND = Invocation(ELDRITCH_MIND, Invocation.Prerequisite.NONE, tells = false, emptyList())

val TAKING_PACT_OF_THE_BLADE = Invocation(PACT_OF_THE_BLADE, Invocation.Prerequisite.NONE, tells = false, emptyList())

val TAKING_AGONIZING_BLAST = Invocation(AGONIZING_BLAST, needing(2, Invocation.Prerequisite.Cantrip.Damage), tells = false, emptyList())

val TAKING_ELDRITCH_SPEAR = Invocation(ELDRITCH_SPEAR, needing(2, Invocation.Prerequisite.Cantrip.Damage), tells = false, emptyList())

val TAKING_REPELLING_BLAST = Invocation(REPELLING_BLAST, needing(2, Invocation.Prerequisite.Cantrip.Attack), tells = false, emptyList())

val TAKING_THIRSTING_BLADE = Invocation(THIRSTING_BLADE, needing(5, features = setOf(PACT_OF_THE_BLADE.id)), tells = false, emptyList())

/** Gaze of Two Minds as content that only tells what it does, which the shipped content's isn't. */
val TAKING_GAZE_OF_TWO_MINDS_TOLD = Invocation(GAZE_OF_TWO_MINDS, Invocation.Prerequisite.NONE, tells = true, emptyList())

/** The Book of Shadows' cantrips, of three cantrips here, one the rules cast. */
val TOME_CANTRIPS = CharacterClass.Choice.SpellsFrom(
    "eldritch-invocations:srd52:feature/warlock-pact-of-the-tome-tome-cantrips", 3, listOf(THAUMATURGY, MAGE_HAND, RAY_OF_FROST),
)

val TAKING_PACT_OF_THE_TOME = Invocation(PACT_OF_THE_TOME, Invocation.Prerequisite.NONE, tells = false, listOf(TOME_CANTRIPS))

/** The Magician's Druid cantrip, of the same three. */
val MAGICIAN_CANTRIP = CharacterClass.Choice.SpellsFrom(
    "variant:srd52:feature/primal-order:magician-cantrip", 1, listOf(THAUMATURGY, MAGE_HAND, RAY_OF_FROST),
)
