package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The odds of a choice on a turn, as the party is told them. The fighter (Strength 17, Dexterity 13, Wisdom 12,
// Intelligence 8, proficiency +2, Athletics, in chain mail; the longsword +5) on 5,5 with a goblin warrior (Armor
// Class 15, Strength 8, Dexterity 15, so its better save +2) beside it on 5,4. Each chance below is counted by hand on a
// d20: the faces that reach the number, out of twenty.

private val PLAYER = ActorId.PLAYER
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)
private val THE_LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** Exhaustion 3 takes 6 from the goblin's saves: its better save is then -4. */
private const val WORN_OUT = 3

private fun theFighterBeside(goblin: Actor = aGoblin(), effects: List<ActiveEffect> = emptyList()) =
    anArena(thePlayer(SRD_FIGHTER, effects) to Square(5, 5), goblin to Square(5, 4))

private fun DndState.oddsOfThe(id: ActorId, choice: TurnChoice): Odds? = oddsOf(actors.getValue(id), choice, JUDGE_RULEBOOK)

class ChoiceOddsTest {
    @Test
    fun `the longsword at the goblin is even odds, 11 faces in 20`() {
        // Given
        val fight = theFighterBeside()
        val expected = Odds.EvenOdds

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Use(THE_LONGSWORD, GOBLIN, UNHURT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the longsword at a restrained goblin is likely, with advantage 1 less 9 in 20 twice`() {
        // Given
        val fight = theFighterBeside(aGoblin(effects = listOf(given(Condition.Restrained, by = PLAYER))))
        val expected = Odds.Likely

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Use(THE_LONGSWORD, GOBLIN, UNHURT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the longsword in the other hand at a restrained goblin is likely too`() {
        // Given
        val fight = theFighterBeside(aGoblin(effects = listOf(given(Condition.Restrained, by = PLAYER))))
        val expected = Odds.Likely

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.OffHand(THE_LONGSWORD, GOBLIN, UNHURT, nick = false))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin is told no odds of its own attack at the fighter`() {
        // Given
        val fight = theFighterBeside()

        // When
        val actual = fight.oddsOfThe(GOBLIN, TurnChoice.Use(KnownAction.Id.Printed(0), PLAYER, TurnChoice.Use.Looks.HitPoints(12)))

        // Then
        assertNull(actual)
    }

    @Test
    fun `stabilizing an ally is even odds, a Medicine check of +1 reaching 10 on 12 faces in 20`() {
        // Given
        val fight = theFighterBeside()
        val expected = Odds.EvenOdds

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Stabilise(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned fighter stabilizing an ally is a long shot, with disadvantage 12 in 20 twice`() {
        // Given
        val fight = theFighterBeside(effects = listOf(given(Condition.Poisoned, by = GOBLIN)))
        val expected = Odds.LongShot

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Stabilise(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hiding in chain mail is a long shot, a Stealth check of +1 against 15 with disadvantage`() {
        // Given
        val fight = theFighterBeside()
        val expected = Odds.LongShot

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Hide(TurnChoice.Spending.Action))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `studying the goblin is a long shot, an Arcana check of -1 against 15 on 5 faces in 20`() {
        // Given
        val fight = theFighterBeside()
        val expected = Odds.LongShot

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Study(GOBLIN, Skill.Arcana))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `breaking free with Athletics against 13 is likely, +5 on 13 faces in 20`() {
        // Given
        val fight = theFighterBeside()
        val expected = Odds.Likely
        val breakFree = TurnChoice.BreakFree(GOBLIN, ActiveEffect.Source.of("test:web"), Skill.Athletics, Dc.of(13))

        // When
        val actual = fight.oddsOfThe(PLAYER, breakFree)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping the goblin's grapple is likely, Athletics +5 against its 9 on 17 faces in 20`() {
        // Given
        val fight = theFighterBeside(effects = listOf(grappledBy(GOBLIN)))
        val expected = Odds.Likely
        val escape = TurnChoice.Escape(GOBLIN, ActiveEffect.Source.of("tactic:grapple"), Dc.of(9), present = true)

        // When
        val actual = fight.oddsOfThe(PLAYER, escape)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping the cleric's grapple takes the fighter's Athletics, +5 against her 11 on 15 faces in 20`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, listOf(grappledBy(ALLY))) to Square(5, 5),
            aCompanion(pregen = SRD_CLERIC) to Square(5, 4),
        )
        val expected = Odds.Likely
        val escape = TurnChoice.Escape(ALLY, ActiveEffect.Source.of("tactic:grapple"), Dc.of(11), present = true)

        // When
        val actual = fight.oddsOfThe(PLAYER, escape)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping the goblin while another holds the fighter has no odds`() {
        // Given
        val fight = theFighterBeside(effects = listOf(grappledBy(ALLY)))
        val escape = TurnChoice.Escape(GOBLIN, ActiveEffect.Source.of("tactic:grapple"), Dc.of(9), present = true)

        // When
        val actual = fight.oddsOfThe(PLAYER, escape)

        // Then
        assertNull(actual)
    }

    @Test
    fun `escaping a grapple the fighter is not held by has no odds`() {
        // Given
        val fight = theFighterBeside()
        val escape = TurnChoice.Escape(GOBLIN, ActiveEffect.Source.of("tactic:grapple"), Dc.of(9), present = true)

        // When
        val actual = fight.oddsOfThe(PLAYER, escape)

        // Then
        assertNull(actual)
    }

    @Test
    fun `grappling a worn-out goblin is likely, as its save of -4 reaches 13 on only 4 faces in 20`() {
        // Given
        val fight = theFighterBeside(aGoblin(exhaustion = WORN_OUT))
        val expected = Odds.Likely

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Grapple(GOBLIN, Dc.of(13)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shoving a worn-out goblin prone is likely, as it fails its save`() {
        // Given
        val fight = theFighterBeside(aGoblin(exhaustion = WORN_OUT))
        val expected = Odds.Likely

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Shove(GOBLIN, TurnChoice.Shove.How.Prone, Dc.of(13)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sacred flame at a worn-out goblin is likely, its Dexterity save of -4 against the cleric's 13`() {
        // Given
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(exhaustion = WORN_OUT) to Square(5, 4))
        val expected = Odds.Likely
        val cast = TurnChoice.Cast(SACRED_FLAME.id, TurnChoice.Cast.Aim.At(GOBLIN, UNHURT))

        // When
        val actual = fight.oddsOfThe(PLAYER, cast)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sacred flame aimed at a square has no odds`() {
        // Given
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(exhaustion = WORN_OUT) to Square(5, 4))

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Cast(SACRED_FLAME.id, TurnChoice.Cast.Aim.Area))

        // Then
        assertNull(actual)
    }

    @Test
    fun `dodging has no odds`() {
        // Given
        val fight = theFighterBeside()

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Dodge(TurnChoice.Spending.Action))

        // Then
        assertNull(actual)
    }

    @Test
    fun `forcing a door has no odds`() {
        // Given
        val fight = theFighterAtTheDoor(aDoor(MapObject.Door.Locked, forceDc = 15))

        // When
        val actual = fight.oddsOfThe(PLAYER, TurnChoice.Door(THE_DOOR, TurnChoice.Door.How.Force))

        // Then
        assertNull(actual)
    }
}
