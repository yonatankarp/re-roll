package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The lucky wizard on 5,5 grappled by a goblin warrior on 5,4, escaping with its action: asked before the check whether
// to spend a Luck Point, its action spent only once it has answered.

private val PLAYER = ActorId.PLAYER
private val GRAPPLE = ActiveEffect.Source.of("tactic:grapple")

private fun escaping(escaper: ActorId, luck: Luck? = null) =
    DndFrame.TakeAction(escaper, TurnChoice.Escape(GOBLIN, GRAPPLE, Dc.of(1), present = true), luck)

private fun theWizardHeld(wizard: Actor = aLuckyWizard(), vararg more: ActiveEffect): DndState =
    anArena(wizard.copy(effects = listOf(grappledBy(GOBLIN)) + more) to Square(5, 5), aGoblin() to Square(5, 4))

private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))

private fun Stepped.asked(): Question? = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.question()

class LuckyChecksTest {
    @Test
    fun `the wizard is asked before its check to escape, nothing paid yet`() {
        // Given
        val fight = theWizardHeld()
        val expected = emptyList<Occurrence<DndEvent>>() to Question(
            "dnd5.5e:luck:player:check", PLAYER, "Spend a Luck Point for Advantage on this ability check? 3 left.",
            listOf(Option(Option.Id("luck"), "Spend a Luck Point"), Option(Option.Id("decline"), "Roll as it is")),
        )

        // When
        val result = TACTIC_RULES.runFrame(escaping(PLAYER), fight, noDice())
        val actual = result.events to result.asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending the point pays the action, then the point, then keeps the higher of a 3 and a 15`() {
        // Given
        val fight = theWizardHeld()
        val expected = listOf(THE_ACTION_SPENT, luckSpentBy(PLAYER)) to listOf(15)

        // When
        val events = TACTIC_RULES.runFrame(escaping(PLAYER, Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events
        val actual = events.take(2) to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolling as it is pays the action and rolls one d20`() {
        // Given
        val fight = theWizardHeld()
        val expected = THE_ACTION_SPENT to listOf(3)

        // When
        val events = TACTIC_RULES.runFrame(escaping(PLAYER, Luck.Declined), fight, ScriptedDice(listOf(3))).events
        val actual = events.first() to naturalsOf(events).takeIf { luckSpentBy(PLAYER) !in events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `helped with its checks already, the wizard escapes unasked`() {
        // Given
        val fight = theWizardHeld(aLuckyWizard(), helpedWithChecksBy(ALLY))
        val expected: Question? = null

        // When
        val actual = TACTIC_RULES.runFrame(escaping(PLAYER), fight, ScriptedDice(listOf(3, 15))).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points that go only on saves are not asked about on a check`() {
        // Given
        val fight = theWizardHeld(aLuckyWizard(tests = setOf(Passive.Lucky.Test.Save)))
        val expected = THE_ACTION_SPENT to listOf(3)

        // When
        val events = TACTIC_RULES.runFrame(escaping(PLAYER), fight, ScriptedDice(listOf(3))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion escaping rolls as it is, keeping its points for its saves`() {
        // Given
        val fight = anArena(
            aWizard(1) to Square(5, 2), aLuckyCompanion().copy(effects = listOf(grappledBy(GOBLIN))) to Square(5, 5), aGoblin() to Square(5, 4),
        )
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(escaping(ALLY, Luck.Declined)))

        // When
        val actual = TACTIC_RULES.runFrame(escaping(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy rolls a check as it is, and so does a bot that plays sensibly`() {
        // Given
        val fight = theWizardHeld()
        val asked = TACTIC_RULES.runFrame(escaping(PLAYER), fight, noDice()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision
        val expected = Option.Id("decline") to Option.Id("decline")

        // When
        val actual = TACTIC_RULES.policy(asked, fight, noDice()) to TACTIC_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answering a luck point runs the escape again with what was chosen`() {
        // Given
        val offer = LuckOffer(PLAYER, Passive.Lucky.Test.Check, escaping(PLAYER), 3)
        val expected: List<DndFrame> = listOf(escaping(PLAYER, Luck.Spent), escaping(PLAYER, Luck.Declined))

        // When
        val actual = listOf(offer.answered(Option.Id("luck")), offer.answered(Option.Id("decline")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard is asked before its check to break free of entangling plants, and spending keeps the higher die`() {
        // Given
        val fight = theWizardHeld()
        val breakingFree = DndFrame.TakeAction(PLAYER, TurnChoice.BreakFree(GOBLIN, ActiveEffect.Source.of("test:plants"), Skill.Athletics, Dc.of(13)))
        val expected = "dnd5.5e:luck:player:check" to listOf(15)

        // When
        val asked = TACTIC_RULES.runFrame(breakingFree, fight, noDice()).asked()?.id
        val actual = asked to naturalsOf(TACTIC_RULES.runFrame(breakingFree.lucked(Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point chosen to escape after the last was spent pays the action and rolls one d20`() {
        // Given
        val fight = theWizardHeld(aLuckyWizard(spent = 3))
        val expected = listOf(THE_ACTION_SPENT) to listOf(3)

        // When
        val events = TACTIC_RULES.runFrame(escaping(PLAYER, Luck.Spent), fight, ScriptedDice(listOf(3))).events
        val actual = events.filter { it == THE_ACTION_SPENT || it == luckSpentBy(PLAYER) } to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point chosen to break free after the last was spent rolls one d20`() {
        // Given
        val fight = theWizardHeld(aLuckyWizard(spent = 3))
        val breakingFree = DndFrame.TakeAction(PLAYER, TurnChoice.BreakFree(GOBLIN, ActiveEffect.Source.of("test:plants"), Skill.Athletics, Dc.of(13)))
        val expected = listOf(3)

        // When
        val actual = naturalsOf(TACTIC_RULES.runFrame(breakingFree.lucked(Luck.Spent), fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }
}
