package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A species trait used with an action, as the Dragonborn's Breath Weapon: a made-up species whose trait heals its
// bearer with the Bonus Action, its bearer of a made-up class on 5,5 and a goblin on 5,3. It is offered on the
// bearer's turn out of a form, and not in a wolf's form, even one keeping the features.

private val MENDING = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/mending"))),
    "Mending",
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction, null, Feature.Activation.Effect.Heal(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null)),
            null, Feature.Activation.Reach.Itself,
        ),
    ),
)

private val MENDING_FOLK = Species(requireNotNull(ContentId.parse("test:species/menders")), 30, listOf(MENDING))

/** How often [player] is offered Mending on its turn. */
private fun Actor.offeredMending(): Int {
    val fight = anArena(this to Square(5, 5), aGoblin() to Square(5, 3))
    return fight.actors.getValue(ActorId.PLAYER).featureUses(fight, ARENA_RULEBOOK).count { it.feature == MENDING.id }
}

class SpeciesTraitUsedTest {
    @Test
    fun `a species trait used with the bonus action is offered out of a form and not in a wolf's form keeping the features`() {
        // Given
        val mender = thePlayer(SRD_CLERIC).copy(build = buildOf(levels = levels(characterClass("test:class/plain"), 1), species = MENDING_FOLK).built())
        val expected = listOf(1, 0)

        // When
        val actual = listOf(mender, mender.inAWolfsForm(setOf(Kept.Features))).map { it.offeredMending() }

        // Then
        assertEquals(expected, actual)
    }
}
