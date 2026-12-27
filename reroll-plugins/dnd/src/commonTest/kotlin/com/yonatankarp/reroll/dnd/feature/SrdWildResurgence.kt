package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest

// The Druid's Wild Resurgence of plugins/rules/srd52 (features/druid.yaml) as far as the rules read it, and the
// Wild Shape uses it spends, as two features of their own.

/** The pool of Wild Shape's uses. */
val WILD_SHAPE_USES = Pool.of("wild-shape")

/** The pool of Wild Resurgence's own use. */
val WILD_RESURGENCE_USE = Pool.of("wild-resurgence")

private fun uses(pool: Pool, most: Int) =
    Feature.Uses(pool, Formula(most, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All))

/** Wild Shape's two uses, its shapes left out. */
val WILD_SHAPE = Feature(featureId("wild-shape"), "Wild Shape", emptyList(), uses(WILD_SHAPE_USES, 2), emptyList())

/** Wild Resurgence: for no part of the turn, a use of Wild Shape and its own one use give back a level 1 spell slot. */
val WILD_RESURGENCE = Feature(
    featureId("wild-resurgence"),
    "Wild Resurgence",
    emptyList(),
    uses(WILD_RESURGENCE_USE, 1),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Free,
            listOf(Feature.Activation.Spend(WILD_SHAPE_USES, 1), Feature.Activation.Spend(WILD_RESURGENCE_USE, 1)),
            Feature.Activation.Effect.Regain(Feature.Activation.Effect.Regain.Regained.Slot(1)),
            null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)
