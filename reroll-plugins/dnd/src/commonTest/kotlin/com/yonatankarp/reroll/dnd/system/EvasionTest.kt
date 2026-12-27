package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Evasion (SaveFeatureFixture): a Dexterity save against damage halved on a success takes none on a success and half,
// rounded down, on a failure, while its bearer is not Incapacitated. 11 Fire damage is rolled; the fighter (40 Hit
// Points here, so none drops it) saves with Dexterity +1 against DC 12, on 15 a success and on 2 a failure.

private val PLAYER = ActorId.PLAYER

private fun theEvader(vararg conditions: Condition): Actor = thePlayerPlaying(aFighterWith(Passive.Evasion), hp = 40)
    .copy(effects = conditions.map(::conditioned))

private fun thePlainFighter(): Actor = thePlayerPlaying(aFighterWith(), hp = 40)

// The damage [target] takes from the goblin's save of [ability] against 11 Fire damage, the d20 showing [natural].
private fun damageTaken(target: Actor, natural: Int, ability: Ability = Ability.Dexterity, onSuccess: SavedDamage = SavedDamage.Half): Int {
    val state = anArena(aGoblin() to Square(5, 1), target to Square(5, 5))
    val struck = state.savedAgainst(
        state.actors.getValue(GOBLIN), ability, mapOf(DamageType.Fire to 11), onSuccess, PLAYER, ARENA_RULEBOOK,
        ScriptedDice(listOf(natural)), dc = Dc.of(12),
    )
    return struck.events.damageTo(PLAYER)
}

class EvasionTest {
    @Test
    fun `evasion takes no damage on a successful dexterity save that halves it`() {
        // Given
        val expected = 0

        // When
        val actual = damageTaken(theEvader(), 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion takes half the damage, rounded down, on a failed dexterity save that halves it`() {
        // Given
        val expected = 5

        // When
        val actual = damageTaken(theEvader(), 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without evasion the same saves take half and all of it`() {
        // Given
        val expected = listOf(5, 11)

        // When
        val actual = listOf(15, 2).map { damageTaken(thePlainFighter(), it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion does nothing while its bearer is incapacitated`() {
        // Given
        val expected = listOf(5, 11)

        // When
        val actual = listOf(15, 2).map { damageTaken(theEvader(Condition.Incapacitated), it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion does nothing against a dexterity save that leaves no damage on a success`() {
        // Given
        val expected = 11

        // When
        val actual = damageTaken(theEvader(), 2, onSuccess = SavedDamage.None)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion does nothing on a save of another ability`() {
        // Given: Wisdom +1, 15 a success
        val expected = 5

        // When
        val actual = damageTaken(theEvader(), 15, ability = Ability.Wisdom)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion takes half of a trap's damage on a failed dexterity save that halves it`() {
        // Given: 1d12 showing 11, then the save's 2
        val trap = DndEffect.SceneDamage(
            DiceExpression.of("1d12"), 0, DndEffect.SceneDamage.Hits.Fixed(1), DamageType.Fire, DndEffect.SceneDamage.Whom.Player,
            DndEffect.SceneDamage.Save(Ability.Dexterity, Dc.of(12), half = true),
        )
        val expected = 5

        // When
        val actual = DndState(listOf(theEvader())).applying(trap, ScriptedDice(listOf(11, 2))).events.damageTo(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `evasion does nothing for a bearer down at 0 hit points, which fails the save`() {
        // Given
        val expected = 11

        // When
        val actual = damageTaken(thePlayerPlaying(aFighterWith(Passive.Evasion), hp = 0), 15)

        // Then
        assertEquals(expected, actual)
    }
}
