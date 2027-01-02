package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Guidance cast by the cleric on 5,5 at its ally on 6,5, a goblin far off on 25,25: the action is spent and Concentration
// begins, the cleric picks which of the eighteen skills it guides the ally in, and the ally then adds 1d4 to its checks
// with that skill for a minute at most.

private val PLAYER = ActorId.PLAYER

private fun theClericBesideItsAlly(cleric: Actor = theClericGuiding(), allyAt: Square = Square(6, 5)): DndState =
    anArena(cleric to Square(5, 5), anAlly() to allyAt, aGoblin() to Square(25, 25))

private fun DndState.guidingTheAlly() = played(castingAt(GUIDANCE.id, ALLY))

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

private val PICKING = ChooseGuidedSkill(PLAYER, GUIDANCE.id, ALLY, Skill.entries)
private val ASKED = Decision<DndFrame, DndResume>("dnd5.5e:option:${ALLY.value}", PLAYER, "Which effect on ally?", PICKING.options, PICKING)

class GuidanceCastTest {
    @Test
    fun `it spends the action and no slot and begins concentration`() {
        // Given
        val expected = listOf(
            own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
            own(DndEvent.ConcentrationStarted(PLAYER, GUIDING)),
        )

        // When
        val actual = theClericBesideItsAlly().guidingTheAlly().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the concentration its caster had ends first`() {
        // Given
        val blessing = theClericGuiding().copy(concentratingOn = BLESSING)
        val expected = listOf(
            own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action)),
            own(DndEvent.ConcentrationEnded(PLAYER)),
            own(DndEvent.ConcentrationStarted(PLAYER, GUIDING)),
        )

        // When
        val actual = theClericBesideItsAlly(blessing).guidingTheAlly().events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its caster is then asked which of the skills it guides the ally in`() {
        // Given
        val expected = PICKING

        // When
        val actual = theClericBesideItsAlly().guidingTheAlly().asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking stealth adds a d4 to the ally's stealth checks for a minute while its caster concentrates`() {
        // Given: ten rounds on from the cleric's turn in the first
        val guiding = theClericBesideItsAlly().guidingTheAlly().state
        val expected = listOf(own(DndEvent.EffectAdded(ALLY, guidedIn(Skill.Stealth, runsOut = ActiveEffect.RunsOut(PLAYER, 11)))))

        // When
        val actual = ARENA_RULES.runFrame(ASKED.answered(Option.Id("Stealth")), guiding, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the caster and an ally it can touch are offered`() {
        // Given
        val expected = setOf("$GUIDANCE_KEY|${PLAYER.value}", "$GUIDANCE_KEY|${ALLY.value}")

        // When
        val actual = theClericBesideItsAlly().castingOffered(GUIDANCE_KEY).map { it.id.value }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 10 feet away is out of reach`() {
        // Given
        val expected = listOf("$GUIDANCE_KEY|${PLAYER.value}")

        // When
        val actual = theClericBesideItsAlly(allyAt = Square(7, 5)).castingOffered(GUIDANCE_KEY).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it does nothing between fights`() {
        // Given
        val expected = false

        // When
        val actual = GUIDANCE.castsBetweenFights

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guidance weighs nothing to a companion`() {
        // Given
        val cast = TurnChoice.Cast(GUIDANCE.id, TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(12)))
        val cleric = aCompanion(pregen = SRD_CLERIC, build = A_GUIDING_BUILD)
        val fight = theCompanionAmong(cleric, aGoblin() to Square(25, 25), playerAt = Square(5, 6))
        val expected = 0.0

        // When
        val actual = Judge(fight, cleric, ARENA_RULEBOOK).castWorth(cleric, cast)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with nothing else to do does not cast it`() {
        // Given: no foe in reach of anything it has, and the player beside it
        val cleric = aCompanion(pregen = SRD_CLERIC, build = A_GUIDING_BUILD)
        val fight = theCompanionAmong(cleric, aGoblin() to Square(25, 25), playerAt = Square(5, 6))
        val expected = emptyList<String>()

        // When
        val actual = listOf(fight.partyAnswer().value).filter { it.startsWith(GUIDANCE_KEY) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the skill guided is no tactic the bot is told`() {
        // Given
        val expected: Option.Id? = null

        // When
        val actual = ARENA_RULES.tactical(ASKED, theClericBesideItsAlly(), noDice())

        // Then
        assertEquals(expected, actual)
    }
}
