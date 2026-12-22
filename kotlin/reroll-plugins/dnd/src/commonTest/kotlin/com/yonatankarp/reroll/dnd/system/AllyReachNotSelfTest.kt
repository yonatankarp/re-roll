package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom a feature that heals one creature of its user's side within 30 feet is offered at: the user too, unless it must
// be another creature (`notSelf`); and with the action Action Surge gave, only one that isn't the Magic action. A made-up
// class grants a heal of each kind at level 1; its holder stands on 5,5 with an ally on 6,5 and a goblin on 5,3.

private fun aHeal(name: String, notSelf: Boolean, magic: Boolean = false) = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/$name"))),
    name,
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Action, null, Feature.Activation.Effect.Heal(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), null)),
            null, Feature.Activation.Reach.Ally(30, notSelf), magic,
        ),
    ),
)

private val MENDING = aHeal("mending", notSelf = false)

private val NUDGING = aHeal("nudging", notSelf = true)

private val A_MAGIC_HEAL = aHeal("magic-heal", notSelf = false, magic = true)

private val HEALER = characterClass("test:class/healer", grants = mapOf(Level.of(1) to listOf(MENDING, NUDGING, A_MAGIC_HEAL)))

private fun theFight(surged: Boolean = false): DndState = anArena(
    thePlayer(SRD_CLERIC).copy(
        build = buildOf(levels = listOf(level(HEALER))).built(),
        usedThisTurn = if (surged) listOf(SURGED) else emptyList(),
    ) to Square(5, 5),
    anAlly(hp = 3) to Square(6, 5),
    aGoblin() to Square(5, 3),
)

/** Whom the player's [feature] is offered at in [fight]. */
private fun offeredAt(feature: Feature, fight: DndState = theFight()): List<ActorId> =
    fight.actors.getValue(ActorId.PLAYER).featureUses(fight, ARENA_RULEBOOK).filter { it.feature == feature.id }
        .map { (it.aim as TurnChoice.UseFeature.Aim.At).id }

class AllyReachNotSelfTest {
    @Test
    fun `a heal of the user's side may be used on the user or its ally, in the initiative order`() {
        // Given
        val expected = listOf(ActorId.PLAYER, ALLY)

        // When
        val actual = offeredAt(MENDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that must go to another creature is used on the ally alone`() {
        // Given
        val expected = listOf(ALLY)

        // When
        val actual = offeredAt(NUDGING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action action surge gave a heal that isn't the magic action is still offered`() {
        // Given
        val expected = listOf(ActorId.PLAYER, ALLY)

        // When
        val actual = offeredAt(MENDING, theFight(surged = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with it a heal that is the magic action is not, though it is with the user's own action`() {
        // Given
        val expected = emptyList<ActorId>() to listOf(ActorId.PLAYER, ALLY)

        // When
        val actual = offeredAt(A_MAGIC_HEAL, theFight(surged = true)) to offeredAt(A_MAGIC_HEAL)

        // Then
        assertEquals(expected, actual)
    }
}
