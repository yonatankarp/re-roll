package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK

// The Ranger's Favored Enemy of plugins/rules/srd52 (features/ranger.yaml), as far as the rules read it.

/** Its uses, which cast Hunter's Mark without a slot: the favoredEnemy scaling number, all back on a Long Rest. */
val FAVORED_ENEMY_USES = Pool.of("favored-enemy")

/** Favored Enemy: Hunter's Mark always prepared, and cast without a slot by spending one of its uses. */
val FAVORED_ENEMY = Feature(
    featureId("favored-enemy"),
    "Favored Enemy",
    listOf(Passive.PreparedSpells(listOf(HUNTERS_MARK)), Passive.FreeCasts(FAVORED_ENEMY_USES, setOf(HUNTERS_MARK.id))),
    Feature.Uses(
        FAVORED_ENEMY_USES,
        Formula(0, listOf(Formula.Term.Scaling(ScalingKey.of("favoredEnemy"))), null),
        mapOf(Rest.Long to Feature.Uses.Recharge.All),
    ),
    emptyList(),
)
