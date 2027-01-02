package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature granted at level 1 that starts at character level 5, as a goliath's Large Form, is offered on a turn only
// from level 5. A made-up class grants it, used on oneself with the Bonus Action; its holder stands on 5,5, a goblin on 5,3.

private val GROWING = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/growing"))),
    "Growing",
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, null, Feature.Activation.Effect.Heal(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null)),
            null, Feature.Activation.Reach.Itself,
        ),
    ),
    starts = Level.of(5),
)

private val GROWER = characterClass("test:class/grower", grants = mapOf(Level.of(1) to listOf(GROWING)))

/** How often the player of [level] levels, in a wolf's form keeping [keeps] where given, is offered Growing on its turn. */
private fun offeredAt(level: Int, keeps: Set<Kept>? = null): Int {
    val player = thePlayer(SRD_CLERIC).copy(build = buildOf(levels = levels(GROWER, level)).built())
    val fight = anArena(
        (keeps?.let { player.inAWolfsForm(it) } ?: player) to Square(5, 5),
        aGoblin() to Square(5, 3),
    )
    return fight.actors.getValue(ActorId.PLAYER).featureUses(fight, ARENA_RULEBOOK)
        .count { it.feature == GROWING.id }
}

class LaterFeatureOfferedTest {
    @Test
    fun `a feature that starts at level 5 is not offered at level 4 and is at level 5`() {
        // Given
        val expected = listOf(0, 1)

        // When
        val actual = listOf(4, 5).map { offeredAt(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 in a wolf's form the feature is offered keeping the features and not keeping none`() {
        // Given
        val expected = listOf(1, 0)

        // When
        val actual = listOf(setOf(Kept.Features), emptySet()).map { offeredAt(5, it) }

        // Then
        assertEquals(expected, actual)
    }
}
