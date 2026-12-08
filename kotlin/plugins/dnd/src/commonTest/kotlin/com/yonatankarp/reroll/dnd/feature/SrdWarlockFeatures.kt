package com.yonatankarp.reroll.dnd.feature

// Some of the Warlock's Eldritch Invocations of plugins/rules/srd52 (features/warlock.yaml), as features with nothing
// the rules play, since what they do is not what these tests are about.

private fun invocation(name: String, title: String) = Feature(featureId("warlock-$name"), title, emptyList(), null, emptyList(), emptyList())

val AGONIZING_BLAST = invocation("agonizing-blast", "Agonizing Blast")

val ELDRITCH_MIND = invocation("eldritch-mind", "Eldritch Mind")

val GAZE_OF_TWO_MINDS = invocation("gaze-of-two-minds", "Gaze of Two Minds")

val PACT_OF_THE_BLADE = invocation("pact-of-the-blade", "Pact of the Blade")

val PACT_OF_THE_TOME = invocation("pact-of-the-tome", "Pact of the Tome")

val REPELLING_BLAST = invocation("repelling-blast", "Repelling Blast")

val THIRSTING_BLADE = invocation("thirsting-blade", "Thirsting Blade")

/** Primal Order's Magician, with no bonus to checks, since what it adds is not what these tests are about. */
val MAGICIAN = Feature.Variant("Magician", emptyList())

/** Primal Order's Warden, with no training, as for the Magician. */
val WARDEN = Feature.Variant("Warden", emptyList())

/** Primal Order: Magician or Warden. */
val PRIMAL_ORDER = Feature(featureId("primal-order"), "Primal Order", emptyList(), null, emptyList(), listOf(MAGICIAN, WARDEN))
