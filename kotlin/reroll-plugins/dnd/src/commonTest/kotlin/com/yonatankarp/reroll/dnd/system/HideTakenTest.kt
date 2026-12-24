package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hiding: the part of the turn is spent, then a Stealth check against DC 15; a success leaves the Invisible condition
// and the mark of having hidden with its total until something ends them. Either way the hider is done with it, as with an attack. The
// player on 5,5 beside a blinded goblin warrior on 5,4, or a goblin beside the blinded fighter, on d20s showing the
// faces given.

private val PLAYER = ActorId.PLAYER
private val HIDE_DC = Dc.of(15)
private val DONE = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))
private val GOBLIN_DONE = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(GOBLIN)))

private fun beside(player: Actor) =
    anArena(player to Square(5, 5), aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER))) to Square(5, 4))

private fun DndState.hidingAs(hider: ActorId, spending: TurnChoice.Spending, vararg faces: Int) =
    TACTIC_RULES.runFrame(DndFrame.TakeAction(hider, TurnChoice.Hide(spending)), this, ScriptedDice(faces.toList()))
        .let { it.events to it.next }

private fun spent(by: ActorId, part: Actor.Budget.Part) = Occurrence.Own(DndEvent.BudgetSpent(by, part))

private fun stealth(by: ActorId, natural: Int, total: Int, setAside: Int? = null) =
    Occurrence.Own(DndEvent.RollReported(by, face(natural), total, DndEvent.RollReported.Against.Check(HIDE_DC, WITH_STEALTH), setAside?.let(::face)))

private val WITH_STEALTH = DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth)

private fun hid(by: ActorId, stealth: Int) = hiding(by, stealth).map { Occurrence.Own(DndEvent.EffectAdded(by, it)) }

private fun thePlayerHiding(pregen: Pregen, vararg faces: Int, effects: List<ActiveEffect> = emptyList()) =
    beside(thePlayer(pregen, effects = effects)).hidingAs(PLAYER, TurnChoice.Spending.Action, *faces)

class HideTakenTest {
    @Test
    fun `the rogue meeting the dc exactly hides`() {
        // Given
        val expected = listOf(spent(PLAYER, Actor.Budget.Part.Action), stealth(PLAYER, 8, 15)) + hid(PLAYER, 15) to DONE

        // When
        val actual = thePlayerHiding(SRD_ROGUE, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue falling short stays seen, its action spent all the same`() {
        // Given
        val expected = listOf(spent(PLAYER, Actor.Budget.Part.Action), stealth(PLAYER, 5, 12)) to DONE

        // When
        val actual = thePlayerHiding(SRD_ROGUE, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter hides with disadvantage in its chain mail`() {
        // Given
        val expected = listOf(spent(PLAYER, Actor.Budget.Part.Action), stealth(PLAYER, 3, 4, setAside = 18)) to DONE

        // When
        val actual = thePlayerHiding(SRD_FIGHTER, 18, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard hides with its dexterity alone`() {
        // Given
        val expected = listOf(spent(PLAYER, Actor.Budget.Part.Action), stealth(PLAYER, 13, 15)) + hid(PLAYER, 15) to DONE

        // When
        val actual = thePlayerHiding(SRD_WIZARD, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned rogue hides with disadvantage`() {
        // Given
        val poisoned = listOf(given(Condition.Poisoned, by = GOBLIN))
        val expected = listOf(spent(PLAYER, Actor.Budget.Part.Action), stealth(PLAYER, 9, 16, setAside = 18)) + hid(PLAYER, 16) to DONE

        // When
        val actual = thePlayerHiding(SRD_ROGUE, 18, 9, effects = poisoned)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a helped rogue hides with advantage, which ends the help`() {
        // Given
        val helped = listOf(helpedWithChecksBy(ALLY))
        val expected = listOf(
            spent(PLAYER, Actor.Budget.Part.Action), stealth(PLAYER, 12, 19, setAside = 3),
            Occurrence.Own(DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:help"), null)),
        ) + hid(PLAYER, 19) to DONE

        // When
        val actual = thePlayerHiding(SRD_ROGUE, 3, 12, effects = helped)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hides with its bonus action and its dexterity modifier`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4),
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Blinded, by = GOBLIN))) to Square(5, 5),
        )
        val expected = listOf(spent(GOBLIN, Actor.Budget.Part.BonusAction), stealth(GOBLIN, 13, 15)) + hid(GOBLIN, 15) to
            GOBLIN_DONE

        // When
        val actual = fight.hidingAs(GOBLIN, TurnChoice.Spending.BonusAction, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with a level of exhaustion falls short where it would have hidden`() {
        // Given
        val fight = anArena(
            aGoblin(exhaustion = 1) to Square(5, 4),
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Blinded, by = GOBLIN))) to Square(5, 5),
        )
        val expected = listOf(spent(GOBLIN, Actor.Budget.Part.BonusAction), stealth(GOBLIN, 13, 13)) to GOBLIN_DONE

        // When
        val actual = fight.hidingAs(GOBLIN, TurnChoice.Spending.BonusAction, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin under an ordeal of 2 falls short of the check as one level of exhaustion does`() {
        // Given
        val fight = anArena(
            aGoblin().copy(ordeal = 2) to Square(5, 4),
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Blinded, by = GOBLIN))) to Square(5, 5),
        )
        val expected = listOf(spent(GOBLIN, Actor.Budget.Part.BonusAction), stealth(GOBLIN, 13, 13)) to GOBLIN_DONE

        // When
        val actual = fight.hidingAs(GOBLIN, TurnChoice.Spending.BonusAction, 13)

        // Then
        assertEquals(expected, actual)
    }
}
