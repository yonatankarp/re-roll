package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SCORCHING_RAY
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The player choosing where an attack goes once its target is gone: each of Scorching Ray's rays is its own attack, so
// once the first drops the goblin all three were aimed at, the player picks among the foes a ray reaches. The wizard at
// level 5 on 5,5; the small goblin of 10 Hit Points on 9,1, a goblin of 40 on 5,10 and another of 40 on 5,15, all within
// 120 feet. Each ray a natural 15, the first dealing 11, the others 2.

private val THE_RAY = KnownAction.Id.Cast(SCORCHING_RAY.id)

private val AT_THE_SMALL_GOBLIN = DndFrame.CastAt(ActorId.PLAYER, SCORCHING_RAY.id, null, List(3) { GOBLIN_2 })

private val RAYS = intArrayOf(15, 5, 6, 15, 1, 1, 15, 1, 1)

private fun threeGoblins() = anArena(
    aWizardOnlyKnowing(SCORCHING_RAY, 5, 40) to Square(5, 5), aGoblin(hp = 40) to Square(5, 10),
    aGoblin(GOBLIN_2) to Square(9, 1), aGoblin(GOBLIN_3, hp = 40) to Square(5, 15),
)

private val ASKED = ChooseRetarget(ActorId.PLAYER, THE_RAY, Spell.Level.of(2), null, false, listOf(GOBLIN, GOBLIN_3))

/** Each question answered with [target]. */
private fun goingTo(target: ActorId): (Decision<DndFrame, DndResume>, DndState) -> Option.Id? =
    { asked, _ -> Option.Id(target.value).takeIf { asked.resume is ChooseRetarget } }

/** Whom each ray's attack roll went to, in order. */
private fun Played.raysAt(): List<ActorId> = events
    .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
    .map { it.target }

class RetargetChoiceTest {
    @Test
    fun `with two goblins in reach the wizard is asked where the second ray goes, in the initiative order`() {
        // When
        val actual = threeGoblins().played(AT_THE_SMALL_GOBLIN, *RAYS).asked

        // Then
        assertEquals(ASKED, actual)
    }

    @Test
    fun `the question asks where the attack goes now`() {
        // Given
        val fight = threeGoblins().played(AT_THE_SMALL_GOBLIN, 15, 5, 6).state
        val expected = "Where does the attack go now?"

        // When
        val actual = (
            ARENA_RULES.runFrame(DndFrame.AttackRoll(ActorId.PLAYER, THE_RAY, GOBLIN_2, slot = Spell.Level.of(2)), fight, ScriptedDice(emptyList()))
                .next.single() as Next.Ask
            ).decision.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answered with the farther goblin both later rays roll at it`() {
        // Given
        val expected = listOf(GOBLIN_2, GOBLIN_3, GOBLIN_3)

        // When
        val actual = threeGoblins().played(AT_THE_SMALL_GOBLIN, *RAYS, answering = goingTo(GOBLIN_3)).raysAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is rolled before the question`() {
        // Given
        val expected = listOf(GOBLIN_2)

        // When
        val actual = threeGoblins().played(AT_THE_SMALL_GOBLIN, *RAYS).raysAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally whose target is down goes to the first foe in reach unasked`() {
        // Given: the ally's turn, a downed goblin and two standing beside it
        val fight = anArena(
            anAlly() to Square(5, 5), aGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(4, 5),
            aGoblin(GOBLIN_3) to Square(6, 5),
        )
        val expected = GOBLIN_2

        // When
        val actual = (attacked(fight, ALLY, UNARMED_STRIKE, GOBLIN, 15).events.single() as Occurrence.Own).event
            .let { ((it as DndEvent.RollReported).against as DndEvent.RollReported.Against.Attack).target }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature not offered is refused`() {
        // When, then
        assertFailsWith<Refusal> { ASKED.answered(Option.Id(GOBLIN_2.value)) }
    }

    @Test
    fun `the answer is the attack roll at the creature picked, with its slot`() {
        // Given
        val expected = DndFrame.AttackRoll(ActorId.PLAYER, THE_RAY, GOBLIN_3, slot = Spell.Level.of(2))

        // When
        val actual = ASKED.answered(Option.Id(GOBLIN_3.value))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off-hand attack sent to another goblin still leaves out the ability modifier`() {
        // Given
        val offHand = ChooseRetarget(ActorId.PLAYER, SHORTSWORD, null, null, true, listOf(GOBLIN, GOBLIN_3))
        val expected = DndFrame.AttackRoll(ActorId.PLAYER, SHORTSWORD, GOBLIN_3, withoutModifier = true)

        // When
        val actual = offHand.answered(Option.Id(GOBLIN_3.value))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy sends it to the first offered`() {
        // Given
        val fight = threeGoblins()
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:retarget:player", ActorId.PLAYER, "Where does the attack go now?", ASKED.options, ASKED)
        val expected = Option.Id(GOBLIN.value)

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }
}
