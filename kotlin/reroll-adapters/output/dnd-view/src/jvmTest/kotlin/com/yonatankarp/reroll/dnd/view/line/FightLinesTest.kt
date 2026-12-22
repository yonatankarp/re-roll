package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.aFreshGoblin
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the player is told as a fight goes, at the start of the roadside fight: Hollis Brand against Goblin Warrior 1
// and Goblin Warrior 2.

private val ROADSIDE = Encounter.Id("roadside")

/** A goblin warrior's Shortbow, the second of its stat block's actions. */
private val GOBLIN_SHORTBOW = KnownAction.Id.Printed(1)

private fun withSkill(skill: Skill) = DndEvent.RollReported.Against.Check.Made.WithSkill(skill)

class FightLinesTest {
    @Test
    fun `a fight breaking out is told`() {
        // Given
        val expected = "A fight breaks out!"

        // When
        val actual = told(NarrativeEvent.EncounterStarted(ROADSIDE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `getting away is told`() {
        // Given
        val expected = "You get away."

        // When
        val actual = told(NarrativeEvent.EncounterEnded(ROADSIDE, Encounter.Outcome.Flee))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight ended in defeat is told as lost`() {
        // Given
        val expected = "The fight is lost."

        // When
        val actual = told(NarrativeEvent.EncounterEnded(ROADSIDE, Encounter.Outcome.Defeat))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight won is told as over`() {
        // Given
        val expected = "The fight is over."

        // When
        val actual = told(NarrativeEvent.EncounterEnded(ROADSIDE, Encounter.Outcome.Victory))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party defeated is told as the fight lost`() {
        // Given
        val expected = "The fight is lost."

        // When
        val actual = told(NarrativeEvent.PartyDefeated)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero going down is told by name`() {
        // Given
        val expected = "Hollis Brand is down!"

        // When
        val actual = told(NarrativeEvent.ActorDowned(ActorId.PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin defeated is told by its number`() {
        // Given
        val expected = "Goblin Warrior 1 is defeated."

        // When
        val actual = told(NarrativeEvent.ActorDefeated(ROADSIDE_GOBLIN_1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chance for the director is not told`() {
        // Given
        val chance = NarrativeEvent.GmOpportunity

        // When
        val actual = told(chance)

        // Then
        assertNull(actual)
    }

    @Test
    fun `an attack saved before its weapon was kept is told as an attack, with the roll and the armour class`() {
        // Given
        val hit = AttackOutcome.Hit(critical = false)
        val roll = DndEvent.RollReported(
            ActorId.PLAYER, D20Face.of(18), 21, DndEvent.RollReported.Against.Attack(ROADSIDE_GOBLIN_1, 15, hit),
        )
        val expected = "Hollis Brand attacks Goblin Warrior 1: rolled 18, total 21 against AC 15, hit."

        // When
        val actual = told(roll)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin missing the hero with its shortbow is told as a miss`() {
        // Given
        val roll = DndEvent.RollReported(
            ROADSIDE_GOBLIN_2, D20Face.of(15), 19,
            DndEvent.RollReported.Against.Attack(ActorId.PLAYER, 21, AttackOutcome.Miss, GOBLIN_SHORTBOW),
        )
        val expected = "Goblin Warrior 2 uses Shortbow on Hollis Brand: rolled 15, total 19 against AC 21, miss."

        // When
        val actual = told(roll)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that succeeds is told with its skill and its dc`() {
        // Given
        val roll = DndEvent.RollReported(
            ActorId.PLAYER, D20Face.of(14), 16, DndEvent.RollReported.Against.Check(Dc.of(12), withSkill(Skill.Perception)),
        )
        val expected = "Perception check: rolled 14, total 16 against DC 12, success."

        // When
        val actual = told(roll)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that fails is told as a failure`() {
        // Given
        val roll = DndEvent.RollReported(
            ActorId.PLAYER, D20Face.of(4), 9, DndEvent.RollReported.Against.Check(Dc.of(13), withSkill(Skill.Athletics)),
        )
        val expected = "Athletics check: rolled 4, total 9 against DC 13, failure."

        // When
        val actual = told(roll)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check saved before its skill was kept is told as a check`() {
        // Given
        val roll = DndEvent.RollReported(ActorId.PLAYER, D20Face.of(14), 16, DndEvent.RollReported.Against.Check(Dc.of(12)))
        val expected = "Check: rolled 14, total 16 against DC 12, success."

        // When
        val actual = told(roll)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saving throw rolled is not told`() {
        // Given
        val roll = DndEvent.RollReported(
            ROADSIDE_GOBLIN_1, D20Face.of(4), 5,
            DndEvent.RollReported.Against.Save(Ability.Dexterity, Dc.of(13)),
        )

        // When
        val actual = told(roll)

        // Then
        assertNull(actual)
    }

    @Test
    fun `damage taken is told with its amount and its type`() {
        // Given
        val expected = "Goblin Warrior 1 takes 3 slashing damage."

        // When
        val actual = told(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 3, critical = false, massive = false, DamageType.Slashing))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage from a critical hit says so`() {
        // Given
        val expected = "Goblin Warrior 1 takes 9 piercing damage from a critical hit."

        // When
        val actual = told(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 9, critical = true, massive = false, DamageType.Piercing))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage saved before its type was kept is told with its amount alone`() {
        // Given
        val expected = "Goblin Warrior 1 takes 3 damage."

        // When
        val actual = told(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 3, critical = false, massive = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing is told in hit points`() {
        // Given
        val expected = "Hollis Brand regains 6 HP."

        // When
        val actual = told(DndEvent.Healed(ActorId.PLAYER, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points gained are told`() {
        // Given
        val expected = "Hollis Brand gains 4 temporary HP."

        // When
        val actual = told(DndEvent.TempHpGained(ActorId.PLAYER, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death saving throw is told with what the die counts as`() {
        // Given
        val expected = "Hollis Brand rolls a death saving throw: 7."

        // When
        val actual = told(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.of(7), 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `becoming stable is told`() {
        // Given
        val expected = "Hollis Brand is stable."

        // When
        val actual = told(DndEvent.Stabilized(ActorId.PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passing is not told`() {
        // Given
        val passing = DndEvent.TurnAdvanced

        // When
        val actual = told(passing)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a goblin fleeing the fight is told`() {
        // Given
        val expected = "Goblin Warrior 1 flees the fight."

        // When
        val actual = told(DndEvent.LeftFight(ROADSIDE_GOBLIN_1, DndEvent.LeftFight.Way.Fled))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin surrendering is told`() {
        // Given
        val expected = "Goblin Warrior 2 surrenders."

        // When
        val actual = told(DndEvent.LeftFight(ROADSIDE_GOBLIN_2, DndEvent.LeftFight.Way.Surrendered))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin arriving is told by the number it takes among its kind`() {
        // Given
        val arriving = aFreshGoblin(ActorId("roadside:goblin-warrior-3"))
        val expected = "Goblin Warrior 3 arrives."

        // When
        val actual = told(DndEvent.MonstersArrived(listOf(arriving), emptyMap()))

        // Then
        assertEquals(expected, actual)
    }
}
