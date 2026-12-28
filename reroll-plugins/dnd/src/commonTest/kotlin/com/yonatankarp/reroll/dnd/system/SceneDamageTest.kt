package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.DndEffect.SceneDamage
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A trap's or a hazard's damage outside a fight, on the fighter (12 Hit Points, Dexterity save +1) and the rogue beside
// it (10, Dexterity save +5).

private val PLAYER = ActorId.PLAYER

private fun damage(
    dice: String,
    type: DamageType,
    hits: SceneDamage.Hits = SceneDamage.Hits.Fixed(1),
    whom: SceneDamage.Whom = SceneDamage.Whom.Player,
    save: SceneDamage.Save? = null,
    bonus: Int = 0,
) = SceneDamage(DiceExpression.of(dice), bonus, hits, type, whom, save)

private fun dexterity(dc: Int, half: Boolean) = SceneDamage.Save(Ability.Dexterity, Dc.of(dc), half)

/** The fighter at [hp], with [tempHp], and the rogue at [rogueHp], beside it, on [difficulty]. */
private fun theFighterAndTheRogue(
    hp: Int = 12,
    tempHp: Int = 0,
    rogueHp: Int = 10,
    difficulty: Difficulty = Difficulty.Normal,
    rogueFailures: Int = 0,
    effects: List<ActiveEffect> = emptyList(),
): DndState {
    val run = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = hp, tempHp = tempHp, effects = effects) }
        .joinedBy(aCompanion(ALLY, SRD_ROGUE, hp = rogueHp, failures = rogueFailures))
    return DndState(run.actors.values.toList(), run.gold, difficulty)
}

private fun hurt(actor: ActorId, amount: Int, type: DamageType) =
    Occurrence.Own(DndEvent.Damaged(actor, amount, critical = false, massive = false, type = type))

private fun dexSave(actor: ActorId, natural: Int, total: Int, dc: Int) = Occurrence.Own(
    DndEvent.RollReported(actor, D20Face.of(natural), total, DndEvent.RollReported.Against.Save(Ability.Dexterity, Dc.of(dc))),
)

private fun DndState.dealt(effect: SceneDamage, vararg faces: Int) = applying(effect, ScriptedDice(faces.toList())).events

class SceneDamageTest {
    @Test
    fun `damage with no save hurts the player's character by its roll alone`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(hurt(PLAYER, 4, DamageType.Fire))

        // When
        val actual = run.dealt(damage("1d6", DamageType.Fire), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to the party is rolled once and hurts each living character in turn`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(hurt(PLAYER, 11, DamageType.Force), hurt(ALLY, 9, DamageType.Force))

        // When
        val actual = run.dealt(damage("5d8", DamageType.Force, whom = SceneDamage.Whom.Party), 8, 7, 6, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead member of the party is not caught`() {
        // Given
        val run = theFighterAndTheRogue(rogueHp = 0, rogueFailures = 3)
        val expected = listOf(hurt(PLAYER, 11, DamageType.Fire))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Fire, whom = SceneDamage.Whom.Party), 6, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead player's character takes nothing, though the dice are rolled`() {
        // Given
        val run = theFighterAndTheRogue().withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3)) }
        val dice = ScriptedDice(listOf(6, 5))
        val expected = Pair(emptyList<Occurrence<DndEvent>>(), emptyList<Int>())

        // When
        val actual = Pair(run.applying(damage("2d6", DamageType.Fire), dice).events, dice.left)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled hits are counted first, and a save that succeeds with none to take takes nothing`() {
        // Given
        val run = theFighterAndTheRogue()
        val dice = ScriptedDice(listOf(2, 1, 2, 3, 4, 6, 5, 4, 3, 20))
        val expected = Pair(listOf(dexSave(PLAYER, 20, 21, 15)), emptyList<Int>())

        // When
        val effect = damage("4d6", DamageType.Poison, SceneDamage.Hits.Rolled(1, 3), save = dexterity(15, half = false))
        val actual = Pair(run.applying(effect, dice).events, dice.left)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save takes every hit`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(dexSave(PLAYER, 2, 3, 15), hurt(PLAYER, 10, DamageType.Poison))

        // When
        val effect = damage("4d6", DamageType.Poison, SceneDamage.Hits.Rolled(1, 3), save = dexterity(15, half = false))
        val actual = run.dealt(effect, 1, 1, 2, 3, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that succeeds against half takes half, rounded down`() {
        // Given
        val run = theFighterAndTheRogue(hp = 40)
        val expected = listOf(dexSave(PLAYER, 19, 20, 15), hurt(PLAYER, 27, DamageType.Lightning))

        // When
        val actual = run.dealt(damage("10d10", DamageType.Lightning, save = dexterity(15, half = true)), 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each one caught saves in turn, before its own damage`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(
            dexSave(PLAYER, 15, 16, 12), hurt(PLAYER, 4, DamageType.Lightning),
            dexSave(ALLY, 2, 7, 12), hurt(ALLY, 9, DamageType.Lightning),
        )

        // When
        val effect = damage("2d6", DamageType.Lightning, whom = SceneDamage.Whom.Party, save = dexterity(12, half = true))
        val actual = run.dealt(effect, 5, 4, 15, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on Story a party member takes a third, to the nearest`() {
        // Given
        val run = theFighterAndTheRogue(difficulty = Difficulty.Story)
        val expected = listOf(hurt(PLAYER, 2, DamageType.Poison))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Poison), 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on Story damage that hurts at all takes at least 1`() {
        // Given
        val run = theFighterAndTheRogue(difficulty = Difficulty.Story)
        val expected = listOf(hurt(PLAYER, 1, DamageType.Poison))

        // When
        val actual = run.dealt(damage("1d4", DamageType.Poison), 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on Hard a party member takes half as much again`() {
        // Given
        val run = theFighterAndTheRogue(difficulty = Difficulty.Hard)
        val expected = listOf(hurt(PLAYER, 11, DamageType.Poison))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Poison), 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage leaves at least 1 Hit Point`() {
        // Given
        val run = theFighterAndTheRogue(hp = 5)
        val expected = listOf(hurt(PLAYER, 4, DamageType.Cold))

        // When
        val actual = run.dealt(damage("3d6", DamageType.Cold), 6, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Temporary Hit Points count toward what damage can take`() {
        // Given
        val run = theFighterAndTheRogue(hp = 5, tempHp = 3)
        val expected = listOf(hurt(PLAYER, 7, DamageType.Cold))

        // When
        val actual = run.dealt(damage("3d6", DamageType.Cold), 6, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character at 1 Hit Point takes nothing`() {
        // Given
        val run = theFighterAndTheRogue(hp = 1)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = run.dealt(damage("3d6", DamageType.Cold), 6, 6, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus is added to each hit, and a hit below 0 counts as 0`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(hurt(PLAYER, 1, DamageType.Fire))

        // When
        val actual = run.dealt(damage("1d4", DamageType.Fire, SceneDamage.Hits.Fixed(2), bonus = -3), 1, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus above 0 adds to the hit`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(hurt(PLAYER, 5, DamageType.Fire))

        // When
        val actual = run.dealt(damage("1d4", DamageType.Fire, bonus = 2), 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resistance halves what a character takes`() {
        // Given
        val resisting = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.Resists(DamageType.Fire)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val run = theFighterAndTheRogue(effects = listOf(resisting))
        val expected = listOf(hurt(PLAYER, 5, DamageType.Fire))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Fire), 6, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to the player alone leaves a companion untouched`() {
        // Given
        val run = theFighterAndTheRogue()
        val expected = listOf(hurt(PLAYER, 11, DamageType.Fire))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Fire), 6, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member of the party set apart is not caught`() {
        // Given
        val run = theFighterAndTheRogue().withApart(ALLY)
        val expected = listOf(hurt(PLAYER, 11, DamageType.Fire))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Fire, whom = SceneDamage.Whom.Party), 6, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player's character set apart the party's damage catches the rest alone`() {
        // Given
        val run = theFighterAndTheRogue().withApart(PLAYER)
        val expected = listOf(hurt(ALLY, 9, DamageType.Force))

        // When
        val actual = run.dealt(damage("5d8", DamageType.Force, whom = SceneDamage.Whom.Party), 8, 7, 6, 5, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character set apart is still hurt by damage aimed at it, as it plays the scene`() {
        // Given
        val run = theFighterAndTheRogue().withApart(PLAYER)
        val expected = listOf(hurt(PLAYER, 4, DamageType.Fire))

        // When
        val actual = run.dealt(damage("1d6", DamageType.Fire), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character set apart with no companion is the party, and caught by the party's damage`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withApart(PLAYER)
        val expected = listOf(hurt(PLAYER, 11, DamageType.Fire))

        // When
        val actual = run.dealt(damage("2d6", DamageType.Fire, whom = SceneDamage.Whom.Party), 6, 5)

        // Then
        assertEquals(expected, actual)
    }
}
