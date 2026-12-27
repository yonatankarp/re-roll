package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The lucky wizard's saves: keeping its Concentration (DC 10), a rival wizard's Thunderwave (9 Thunder, a Constitution
// save) caught in with a goblin warrior, and its Death Saving Throws while dying. Each is asked before the d20 is rolled;
// a point spent rolls two d20s and keeps the higher.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")

private val NINE_THUNDER = mapOf(DamageType.Thunder to 9)

private val KEEPING_CONCENTRATION = DndFrame.ConcentrationSave(PLAYER, Dc.of(10))

private fun aConcentratingWizard(wizard: Actor = aLuckyWizard()): DndState =
    anArena(wizard.copy(concentratingOn = BLESSING) to Square(5, 5), aGoblin() to Square(5, 4))

/** A wizard of the other side knowing Thunderwave, on 5,6 south of the goblin on 5,5 and the player on 5,4. */
private fun aRivalThunderingAt(player: Actor = aLuckyWizard(), goblin: Actor = aGoblin()): DndState {
    val wizard = aWizardOnlyKnowing(THUNDERWAVE, 1, 20)
    val rival = Actor(
        RIVAL, Actor.Side.Enemy, 20, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
        pregen = wizard.pregen,
    )
    return anArena(player to Square(5, 4), goblin to Square(5, 5), rival to Square(5, 6))
}

private val ASKED_ON_A_SAVE = Question(
    "dnd5.5e:luck:player:save", PLAYER, "Spend a Luck Point for Advantage on this saving throw? 3 left.",
    listOf(Option(Option.Id("luck"), "Spend a Luck Point"), Option(Option.Id("decline"), "Roll as it is")),
)

private fun Stepped.asked(): Question? = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.question()

class LuckySavesTest {
    @Test
    fun `the wizard is asked before its concentration save whether to spend a luck point`() {
        // Given
        val fight = aConcentratingWizard()
        val expected = ASKED_ON_A_SAVE

        // When
        val actual = ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, noDice()).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with two points spent it is told one is left`() {
        // Given
        val fight = aConcentratingWizard(aLuckyWizard(spent = 2))
        val expected = "Spend a Luck Point for Advantage on this saving throw? 1 left."

        // When
        val actual = ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, noDice()).asked()?.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending the point rolls the save with advantage, the higher of a 3 and a 15 counting`() {
        // Given
        val fight = aConcentratingWizard()
        val expected = luckSpentBy(PLAYER) to listOf(15)

        // When
        val events = ARENA_RULES.runFrame(KEEPING_CONCENTRATION.lucked(Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolling as it is spends nothing and rolls one d20`() {
        // Given
        val fight = aConcentratingWizard()
        val expected = listOf(3)

        // When
        val events = ARENA_RULES.runFrame(KEEPING_CONCENTRATION.lucked(Luck.Declined), fight, ScriptedDice(listOf(3))).events
        val actual = naturalsOf(events).takeIf { luckSpentBy(PLAYER) !in events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every point spent the save is rolled unasked`() {
        // Given
        val fight = aConcentratingWizard(aLuckyWizard(spent = 3))
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points that go only on checks are not asked about on a save`() {
        // Given
        val fight = aConcentratingWizard(aLuckyWizard(tests = setOf(Passive.Lucky.Test.Check)))
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion spends a point on its concentration save at once`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 2), aLuckyCompanion().copy(concentratingOn = BLESSING) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.ConcentrationSave(ALLY, Dc.of(10), Luck.Spent)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.ConcentrationSave(ALLY, Dc.of(10)), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `caught in a thunderwave after the goblin, the wizard is asked once the goblin has saved`() {
        // Given
        val fight = aRivalThunderingAt()
        val expected = listOf(3) to listOf<DndResume>(
            LuckOffer(PLAYER, Passive.Lucky.Test.Save, DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(PLAYER), emptyList()), 3),
        )

        // When
        val result = fight.savedInTurn(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(GOBLIN, PLAYER), ARENA_RULEBOOK, ScriptedDice(listOf(3)))
        val actual = naturalsOf(result.events) to result.next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().map { it.decision.resume }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the point spent on the thunderwave's save is spent before it, which keeps the higher die`() {
        // Given
        val fight = aRivalThunderingAt()
        val expected = luckSpentBy(PLAYER) to listOf(15)

        // When
        val frame = DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(PLAYER), emptyList(), Luck.Spent)
        val events = ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(3, 15))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a point chosen for the first target's save is not asked for again`() {
        // Given
        val fight = aRivalThunderingAt()
        val expected = listOf(3)

        // When
        val frame = DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(PLAYER), emptyList(), Luck.Declined)
        val actual = naturalsOf(ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion caught in it spends a point at once`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 2), aLuckyCompanion() to Square(5, 4), aRivalThunderingAt().actors.getValue(RIVAL) to Square(5, 6))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(ALLY), emptyList(), Luck.Spent)),
        )

        // When
        val actual = fight.savedInTurn(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(ALLY), ARENA_RULEBOOK, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dying wizard is asked before its death saving throw, nothing rolled yet`() {
        // Given
        val fight = anArena(aLuckyWizard().copy(hp = 0) to Square(5, 5), aGoblin() to Square(5, 2))
        val expected = emptyList<Occurrence<DndEvent>>() to ASKED_ON_A_SAVE

        // When
        val result = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave), fight, noDice())
        val actual = result.events to result.asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending a point on the death saving throw keeps the higher of a 3 and a 15`() {
        // Given
        val fight = anArena(aLuckyWizard().copy(hp = 0) to Square(5, 5), aGoblin() to Square(5, 2))
        val expected = luckSpentBy(PLAYER) to listOf(15)

        // When
        val events = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.DeathSave, Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy spends a point on a save, and so does a bot that plays sensibly`() {
        // Given
        val fight = aConcentratingWizard()
        val asked = checkNotNull(ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, noDice()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision)
        val expected = Option.Id("luck") to Option.Id("luck")

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice()) to ARENA_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose constitution saves have advantage already is not asked`() {
        // Given
        val resilient = ActiveEffect(
            ActiveEffect.Source.of("test:resilient"), PLAYER, ActiveEffect.What.Changes(Modifier.AdvantageOnSavesWith(Ability.Constitution)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val fight = aConcentratingWizard(aLuckyWizard().copy(effects = listOf(resilient)))
        val expected: Question? = null

        // When
        val actual = ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, ScriptedDice(listOf(3, 15))).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated wizard is not asked before its concentration save`() {
        // Given
        val fight = aConcentratingWizard(aLuckyWizard().copy(effects = listOf(given(Condition.Incapacitated, GOBLIN))))
        val expected: Question? = null

        // When
        val actual = ARENA_RULES.runFrame(KEEPING_CONCENTRATION, fight, ScriptedDice(listOf(3))).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the point the wizard chose for its own save is not the companion's after it, who spends its own`() {
        // Given
        val rival = aRivalThunderingAt().actors.getValue(RIVAL)
        val fight = anArena(aLuckyWizard() to Square(5, 4), aLuckyCompanion() to Square(4, 4), rival to Square(5, 6))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(ALLY), emptyList(), Luck.Spent)),
        )

        // When
        val frame = DndFrame.SavesAgainst(RIVAL, THUNDERWAVE.id, NINE_THUNDER, listOf(PLAYER, ALLY), emptyList(), Luck.Declined)
        val actual = ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(3))).next

        // Then
        assertEquals(expected, actual)
    }
}
