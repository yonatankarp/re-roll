package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The lucky wizard's own attack rolls: its Fire Bolt from 5,5 at a goblin warrior on 5,1. A point is asked about before
// the d20 is rolled; spent, it rolls two d20s and keeps the higher.

private val PLAYER = ActorId.PLAYER

private val ON_ATTACKS = setOf(Passive.Lucky.Test.Attack)

private val FIRING = DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN)

private fun aLuckyWizardFiring(wizard: Actor = aLuckyWizard(tests = ON_ATTACKS), goblin: Actor = aGoblin()): DndState =
    anArena(wizard to Square(5, 5), goblin to Square(5, 1))

private val ASKED_ON_AN_ATTACK = Question(
    "dnd5.5e:luck:player:attack", PLAYER, "Spend a Luck Point for Advantage on this attack roll? 3 left.",
    listOf(Option(Option.Id("luck"), "Spend a Luck Point"), Option(Option.Id("decline"), "Roll as it is")),
)

private fun Stepped.asked(): Question? = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.question()

class LuckyAttackTest {
    @Test
    fun `the wizard is asked before its fire bolt's attack roll whether to spend a luck point`() {
        // Given
        val fight = aLuckyWizardFiring()
        val expected = ASKED_ON_AN_ATTACK to emptyList<Occurrence<DndEvent>>()

        // When
        val result = ARENA_RULES.runFrame(FIRING, fight, noDice())
        val actual = result.asked() to result.events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending the point rolls the attack with advantage, the higher of a 3 and a 15 counting`() {
        // Given
        val fight = aLuckyWizardFiring()
        val expected = luckSpentBy(PLAYER) to listOf(15)

        // When
        val events = ARENA_RULES.runFrame(FIRING.lucked(Luck.Spent), fight, ScriptedDice(listOf(3, 15))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolling as it is spends nothing and rolls one d20`() {
        // Given
        val fight = aLuckyWizardFiring()
        val expected = listOf(3)

        // When
        val events = ARENA_RULES.runFrame(FIRING.lucked(Luck.Declined), fight, ScriptedDice(listOf(3))).events
        val actual = naturalsOf(events).takeIf { luckSpentBy(PLAYER) !in events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every point spent the attack is rolled unasked`() {
        // Given
        val fight = aLuckyWizardFiring(aLuckyWizard(spent = 3, tests = ON_ATTACKS))
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(FIRING, fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points that go only on saves and checks are not asked about on an attack roll`() {
        // Given
        val fight = aLuckyWizardFiring(aLuckyWizard())
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(FIRING, fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a restrained goblin, which it has advantage on already, the wizard is not asked`() {
        // Given
        val fight = aLuckyWizardFiring(goblin = aGoblin(effects = listOf(given(Condition.Restrained, by = PLAYER))))
        val expected = listOf(15)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(FIRING, fight, ScriptedDice(listOf(3, 15))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blinded, with disadvantage, the wizard is still asked, a point spent cancelling it to one d20`() {
        // Given
        val fight = aLuckyWizardFiring(aLuckyWizard(tests = ON_ATTACKS).copy(effects = listOf(given(Condition.Blinded, by = GOBLIN))))
        val expected = ASKED_ON_AN_ATTACK to listOf(3)

        // When
        val asked = ARENA_RULES.runFrame(FIRING, fight, noDice()).asked()
        val actual = asked to naturalsOf(ARENA_RULES.runFrame(FIRING.lucked(Luck.Spent), fight, ScriptedDice(listOf(3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion rolls its own attack as it is, asking nothing and spending nothing`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 9), aLuckyCompanion(tests = ON_ATTACKS) to Square(5, 5), aGoblin() to Square(5, 1))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.AttackRoll(ALLY, CAST_FIRE_BOLT, GOBLIN, luck = Luck.Declined)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(ALLY, CAST_FIRE_BOLT, GOBLIN), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy rolls its own attack as it is, and so does a bot that plays sensibly`() {
        // Given
        val fight = aLuckyWizardFiring()
        val asked = ARENA_RULES.runFrame(FIRING, fight, noDice()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision
        val expected = LuckOffer.DECLINE.id to LuckOffer.DECLINE.id

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice()) to ARENA_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `missing after a point spent, the reroll keeps the higher die and spends no second point`() {
        // Given
        val fight = aLuckyWizardFiring(aLuckyWizard(tests = ON_ATTACKS).copy(heroicInspiration = true))
        val expected = listOf(luckSpentBy(PLAYER)) to listOf(5, 5)

        // When
        val played = fight.played(FIRING, 3, 5, 4, 2) { asked, _ ->
            when (asked.resume) {
                is LuckOffer -> LuckOffer.SPEND.id
                is MissedAttack -> MissedAttack.REROLL.id
                else -> null
            }
        }
        val actual = played.events.filter { it == luckSpentBy(PLAYER) } to naturalsOf(played.events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reroll with no luck on it rolls one d20 unasked`() {
        // Given
        val fight = aLuckyWizardFiring(aLuckyWizard(tests = ON_ATTACKS).copy(heroicInspiration = true))
        val reroll = DndFrame.Reroll(PLAYER, CAST_FIRE_BOLT, GOBLIN, kept = D20Face.of(15))
        val expected = null to listOf(3)

        // When
        val result = ARENA_RULES.runFrame(reroll, fight, ScriptedDice(listOf(3)))
        val actual = result.asked() to naturalsOf(result.events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back the points spent`() {
        // Given
        val resting = aRunAs(SRD_FIGHTER).withPlayer { aLuckyWizard(spent = 3, tests = ON_ATTACKS) }
        val expected = Actor.Spent.Nothing

        // When
        val actual = resting.running(DndFrame.FinishRest(Rest.Long, resting.restStart())).events.filterIsInstance<Occurrence.Own<DndEvent>>()
            .map { it.event }.filterIsInstance<DndEvent.Rested>().single().spent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the goblin down and two foes in reach the wizard is asked where the fire bolt goes before any point`() {
        // Given
        val fight = anArena(
            aLuckyWizard(tests = ON_ATTACKS) to Square(5, 5), aGoblin(hp = 0) to Square(5, 1),
            aGoblin(GOBLIN_2) to Square(5, 10), aGoblin(GOBLIN_3) to Square(5, 15),
        )
        val expected = "dnd5.5e:retarget:player"

        // When
        val actual = ARENA_RULES.runFrame(FIRING, fight, noDice()).asked()?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the goblin down the point is asked about at the one foe the fire bolt goes to instead`() {
        // Given
        val fight = anArena(aLuckyWizard(tests = ON_ATTACKS) to Square(5, 5), aGoblin(hp = 0) to Square(5, 1), aGoblin(GOBLIN_2) to Square(5, 10))
        val expected = ASKED_ON_AN_ATTACK

        // When
        val actual = ARENA_RULES.runFrame(FIRING, fight, noDice()).asked()

        // Then
        assertEquals(expected, actual)
    }
}
