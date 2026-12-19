package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.kernel.content.ContentId

// The Wizard's features of plugins/rules/srd52 (features/core.yaml) through level 3, and the Evoker's, as far as the
// rules read them.

private val WIZARD_CLASS = requireNotNull(ContentId.parse("srd52:class/wizard"))

/**
 * Arcane Recovery: as a Short Rest ends, spent slots come back whose levels add up to half the Wizard level rounded up,
 * once between Long Rests.
 */
val ARCANE_RECOVERY = Feature(
    featureId("arcane-recovery"),
    "Arcane Recovery",
    listOf(
        Passive.SlotRecovery(
            Formula(0, listOf(Formula.Term.ClassLevel(WIZARD_CLASS, Formula.Term.ClassLevel.Portion.HalfRoundedUp, 1)), null),
            Pool.of("arcane-recovery"),
        ),
    ),
    Feature.Uses(Pool.of("arcane-recovery"), Formula(1, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
    emptyList(),
)

/** Potent Cantrip, the Evoker's: a damaging cantrip that misses still deals half its damage. */
val POTENT_CANTRIP = Feature(featureId("potent-cantrip"), "Potent Cantrip", listOf(Passive.PotentCantrip), null, emptyList())
