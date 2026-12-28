package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The rolls Hollis Brand and the goblins make at the roadside, as the journal lists them: checks, saves, attacks, Death
// Saving Throws and damage taken, each with its die, what was added and what it had to reach, the d20 that counted
// leading it, and whether a foe of the party made it or took it.

private const val HOLLIS = "Hollis Brand"
private const val GOBLIN = "Goblin Warrior 1"

/** The sides of the die every roll here is made with. */
private const val D20 = 20

private fun face(value: Int) = requireNotNull(D20Face.parse(value))

// Whose roll it is to throw on the table is ThrownTest's, and what its pill tells RollToldTest's; here each is the
// journal's row alone.
private fun rolled(event: DndEvent) = THE_VIEW.roll(event, THE_ROADSIDE)?.copy(mine = false, bonus = null, verdict = Roll.Verdict.Told, said = null)

class RollsTest {
    @Test
    fun `a skill check is named for its skill and reaches its dc`() {
        // Given
        val expected = Roll(HOLLIS, "Perception check", "11 + 3 = 14 vs DC 12", Roll.Outcome.Success, Roll.Kept(D20, 11))

        // When
        val actual = rolled(
            DndEvent.RollReported(ActorId.PLAYER, face(11), 14, Against.Check(Dc.of(12), Against.Check.Made.WithSkill(Skill.Perception))),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made with a tool is named for the tool and the skill beside it`() {
        // Given
        val expected = Roll(HOLLIS, "Thieves' Tools (Sleight of Hand) check", "11 + 4 = 15 vs DC 15", Roll.Outcome.Success, Roll.Kept(D20, 11))

        // When
        val made = Against.Check.Made.WithTool(srdItem("thieves-tools"), Skill.SleightOfHand)
        val actual = rolled(DndEvent.RollReported(ActorId.PLAYER, face(11), 15, Against.Check(Dc.of(15), made)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made with a tool alone is named for the tool`() {
        // Given
        val expected = Roll(HOLLIS, "Thieves' Tools check", "6 + 2 = 8 vs DC 10", Roll.Outcome.Failure, Roll.Kept(D20, 6))

        // When
        val made = Against.Check.Made.WithTool(srdItem("thieves-tools"), null)
        val actual = rolled(DndEvent.RollReported(ActorId.PLAYER, face(6), 8, Against.Check(Dc.of(10), made)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made with nothing told is a plain check`() {
        // Given
        val expected = Roll(HOLLIS, "Check", "9 vs DC 10", Roll.Outcome.Failure, Roll.Kept(D20, 9))

        // When
        val actual = rolled(DndEvent.RollReported(ActorId.PLAYER, face(9), 9, Against.Check(Dc.of(10))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saving throw with a penalty shows what was taken away`() {
        // Given
        val expected = Roll(GOBLIN, "Wisdom save", "12 − 1 = 11 vs DC 13", Roll.Outcome.Failure, Roll.Kept(D20, 12), foe = true)

        // When
        val actual = rolled(DndEvent.RollReported(ROADSIDE_GOBLIN_1, face(12), 11, Against.Save(Ability.Wisdom, Dc.of(13))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on a natural 20 is a hit and says so beside the armor class it beat`() {
        // Given
        val expected = Roll(HOLLIS, "Attack → $GOBLIN", "20 + 5 = 25 vs AC 15, natural 20", Roll.Outcome.Hit, Roll.Kept(D20, 20))

        // When
        val actual = rolled(
            DndEvent.RollReported(ActorId.PLAYER, D20Face.TWENTY, 25, Against.Attack(ROADSIDE_GOBLIN_1, 15, AttackOutcome.Hit(critical = true))),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack on a natural 1 is a miss whatever its total`() {
        // Given
        val expected = Roll(HOLLIS, "Attack → $GOBLIN", "1 + 5 = 6 vs AC 15, natural 1", Roll.Outcome.Miss, Roll.Kept(D20, 1))

        // When
        val actual = rolled(
            DndEvent.RollReported(ActorId.PLAYER, D20Face.ONE, 6, Against.Attack(ROADSIDE_GOBLIN_1, 15, AttackOutcome.Miss)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's blow that strikes hollis is a foe's hit`() {
        // Given
        val expected = Roll(GOBLIN, "Attack → $HOLLIS", "14 + 4 = 18 vs AC 16", Roll.Outcome.Hit, Roll.Kept(D20, 14), foe = true)

        // When
        val actual = rolled(
            DndEvent.RollReported(ROADSIDE_GOBLIN_1, face(14), 18, Against.Attack(ActorId.PLAYER, 16, AttackOutcome.Hit(critical = false))),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save of 10 succeeds`() {
        // Given
        val expected = Roll(HOLLIS, "Death save", "10 vs 10", Roll.Outcome.Success, Roll.Kept(D20, 10))

        // When
        val actual = rolled(DndEvent.DeathSaveRolled(ActorId.PLAYER, face(10), 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save of 9 fails`() {
        // Given
        val expected = Roll(HOLLIS, "Death save", "9 vs 10", Roll.Outcome.Failure, Roll.Kept(D20, 9))

        // When
        val actual = rolled(DndEvent.DeathSaveRolled(ActorId.PLAYER, face(9), 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save on a natural 1 fails whatever its total`() {
        // Given
        val expected = Roll(HOLLIS, "Death save", "12 vs 10", Roll.Outcome.Failure, Roll.Kept(D20, 1))

        // When
        val actual = rolled(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.ONE, 12))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save on a natural 20 succeeds whatever its total`() {
        // Given
        val expected = Roll(HOLLIS, "Death save", "8 vs 10", Roll.Outcome.Success, Roll.Kept(D20, 20))

        // When
        val actual = rolled(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.TWENTY, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage from a critical hit names its type and the hit`() {
        // Given
        val expected = Roll(GOBLIN, "Damage taken", "13 radiant, critical hit", Roll.Outcome.None, foe = true)

        // When
        val actual = rolled(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 13, critical = true, massive = false, type = DamageType.Radiant))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage of no type is its amount alone`() {
        // Given
        val expected = Roll(HOLLIS, "Damage taken", "4", Roll.Outcome.None)

        // When
        val actual = rolled(DndEvent.Damaged(ActorId.PLAYER, 4, critical = false, massive = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an event that rolls nothing lists no roll`() {
        // Given
        val expected: Roll? = null

        // When
        val actual = rolled(DndEvent.Stabilized(ActorId.PLAYER))

        // Then
        assertEquals(expected, actual)
    }
}
