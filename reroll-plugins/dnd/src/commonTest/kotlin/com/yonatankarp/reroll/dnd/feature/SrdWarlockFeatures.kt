package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.kernel.content.ContentId

// Some of the Warlock's Eldritch Invocations of plugins/rules/srd52 (features/warlock.yaml): Agonizing Blast and Eldritch
// Spear with the riders they give a cantrip, the others with nothing the rules play, since what they do is not what
// these tests are about.

private fun invocation(name: String, title: String, passives: List<Passive> = emptyList()) =
    Feature(featureId("warlock-$name"), title, passives, null, emptyList(), emptyList())

private val WARLOCK_CLASS = requireNotNull(ContentId.parse("srd52:class/warlock"))

/** The Charisma modifier added to the damage of a Warlock cantrip. */
val AGONIZING_BLAST = invocation(
    "agonizing-blast", "Agonizing Blast",
    listOf(Passive.CantripRider(WARLOCK_CLASS, Formula(0, listOf(Formula.Term.AbilityMod(Ability.Charisma)), null), null)),
)

/** 30 feet of a Warlock cantrip's range for each Warlock level. */
val ELDRITCH_SPEAR = invocation(
    "eldritch-spear", "Eldritch Spear",
    listOf(
        Passive.CantripRider(
            WARLOCK_CLASS,
            null,
            Formula(0, listOf(Formula.Term.ClassLevel(WARLOCK_CLASS, Formula.Term.ClassLevel.Portion.Whole, 30)), null),
        ),
    ),
)

val ELDRITCH_MIND = invocation("eldritch-mind", "Eldritch Mind")

val GAZE_OF_TWO_MINDS = invocation("gaze-of-two-minds", "Gaze of Two Minds")

val PACT_OF_THE_BLADE = invocation("pact-of-the-blade", "Pact of the Blade")

val PACT_OF_THE_TOME = invocation("pact-of-the-tome", "Pact of the Tome")

val REPELLING_BLAST = invocation("repelling-blast", "Repelling Blast")

val THIRSTING_BLADE = invocation("thirsting-blade", "Thirsting Blade")

/** Primal Order's Magician, with no bonus to checks, since what it adds is not what these tests are about. */
val MAGICIAN = Feature.Variant("magician", "Magician", emptyList())

/** Primal Order's Warden, with no training, as for the Magician. */
val WARDEN = Feature.Variant("warden", "Warden", emptyList())

/** Primal Order: Magician or Warden. */
val PRIMAL_ORDER = Feature(featureId("primal-order"), "Primal Order", emptyList(), null, emptyList(), listOf(MAGICIAN, WARDEN))
