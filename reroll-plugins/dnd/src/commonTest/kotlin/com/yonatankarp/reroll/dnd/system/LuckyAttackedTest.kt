package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A goblin warrior's scimitar (+4) on 5,8 at the lucky wizard on 5,9 (AC 12), or at a lucky companion there. A point is
// asked about before the d20 is rolled; spent, the goblin rolls two d20s and keeps the lower.

private val PLAYER = ActorId.PLAYER

private val ON_FOES_ATTACKS = setOf(Passive.Lucky.Test.Attacked)

private fun slashingAt(target: ActorId) = DndFrame.AttackRoll(GOBLIN, SCIMITAR, target)

private val SLASHING = slashingAt(PLAYER)

private fun theGoblinBeside(wizard: Actor = aLuckyWizard(tests = ON_FOES_ATTACKS), goblin: Actor = aGoblin()): DndState =
    anArena(goblin to Square(5, 8), wizard to Square(5, 9))

private fun theGoblinBesideTheCompanion(companion: Actor, goblin: Actor = aGoblin()): DndState =
    anArena(aWizard(1) to Square(1, 1), goblin to Square(5, 8), companion to Square(5, 9))

private val ASKED_ON_A_FOES_ATTACK = Question(
    "dnd5.5e:luck:player:attacked", PLAYER, "A foe makes an attack roll against you. Spend a Luck Point to give it Disadvantage? 3 left.",
    listOf(Option(Option.Id("luck"), "Spend a Luck Point"), Option(Option.Id("decline"), "Let it roll")),
)

private fun Stepped.asked(): Question? = next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().singleOrNull()?.decision?.question()

class LuckyAttackedTest {
    @Test
    fun `the wizard is asked before the goblin's attack roll whether to give it disadvantage`() {
        // Given
        val fight = theGoblinBeside()
        val expected = ASKED_ON_A_FOES_ATTACK

        // When
        val actual = ARENA_RULES.runFrame(SLASHING, fight, noDice()).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending the point has the goblin roll with disadvantage, the lower of an 18 and a 3 counting`() {
        // Given
        val fight = theGoblinBeside()
        val expected = luckSpentBy(PLAYER) to listOf(3)

        // When
        val events = ARENA_RULES.runFrame(SLASHING.lucked(Luck.Imposed), fight, ScriptedDice(listOf(18, 3))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `letting it roll spends nothing and the goblin rolls one d20`() {
        // Given
        val fight = theGoblinBeside()
        val expected = listOf(18)

        // When
        val events = ARENA_RULES.runFrame(SLASHING.lucked(Luck.Declined), fight, ScriptedDice(listOf(18))).events
        val actual = naturalsOf(events).takeIf { luckSpentBy(PLAYER) !in events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every point spent the goblin rolls unasked`() {
        // Given
        val fight = theGoblinBeside(aLuckyWizard(spent = 3, tests = ON_FOES_ATTACKS))
        val expected = listOf(18)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(SLASHING, fight, ScriptedDice(listOf(18))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points that go only on its own rolls are not asked about on the goblin's`() {
        // Given
        val fight = theGoblinBeside(aLuckyWizard(tests = setOf(Passive.Lucky.Test.Save, Passive.Lucky.Test.Attack)))
        val expected = listOf(18)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(SLASHING, fight, ScriptedDice(listOf(18))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin, with disadvantage already, rolls unasked`() {
        // Given
        val fight = theGoblinBeside(goblin = aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER))))
        val expected = listOf(3)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(SLASHING, fight, ScriptedDice(listOf(18, 3))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated wizard is not asked`() {
        // Given
        val wizard = aLuckyWizard(tests = ON_FOES_ATTACKS).copy(effects = listOf(given(Condition.Incapacitated, by = GOBLIN)))
        val fight = theGoblinBeside(wizard)
        val expected = listOf(18)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(SLASHING, fight, ScriptedDice(listOf(18))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally's attack at the wizard is not asked about`() {
        // Given
        val fight = anArena(aLuckyWizard(tests = ON_FOES_ATTACKS) to Square(5, 9), aLuckyCompanion() to Square(5, 5))
        val expected = listOf(18)

        // When
        val actual = naturalsOf(ARENA_RULES.runFrame(DndFrame.AttackRoll(ALLY, CAST_FIRE_BOLT, PLAYER), fight, ScriptedDice(listOf(18))).events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin restrained, so the wizard has advantage on it, is still asked about`() {
        // Given
        val wizard = aLuckyWizard(tests = ON_FOES_ATTACKS).copy(effects = listOf(given(Condition.Restrained, by = GOBLIN)))
        val fight = theGoblinBeside(wizard)
        val expected = ASKED_ON_A_FOES_ATTACK

        // When
        val actual = ARENA_RULES.runFrame(SLASHING, fight, noDice()).asked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion at full health lets the goblin roll`() {
        // Given
        val fight = theGoblinBesideTheCompanion(aLuckyCompanion(tests = ON_FOES_ATTACKS))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(slashingAt(ALLY).lucked(Luck.Declined)))

        // When
        val actual = ARENA_RULES.runFrame(slashingAt(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion at half its hit points or fewer gives the goblin disadvantage`() {
        // Given
        val fight = theGoblinBesideTheCompanion(aLuckyCompanion(tests = ON_FOES_ATTACKS, hp = 1))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(slashingAt(ALLY).lucked(Luck.Imposed)))

        // When
        val actual = ARENA_RULES.runFrame(slashingAt(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion the goblin has advantage on gives it disadvantage at full health`() {
        // Given
        val companion = aLuckyCompanion(tests = ON_FOES_ATTACKS).copy(effects = listOf(given(Condition.Restrained, by = GOBLIN)))
        val fight = theGoblinBesideTheCompanion(companion)
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(slashingAt(ALLY).lucked(Luck.Imposed)))

        // When
        val actual = ARENA_RULES.runFrame(slashingAt(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion's point is spent with the goblin's roll`() {
        // Given
        val fight = theGoblinBesideTheCompanion(aLuckyCompanion(tests = ON_FOES_ATTACKS, hp = 1))
        val expected = luckSpentBy(ALLY) to listOf(3)

        // When
        val events = ARENA_RULES.runFrame(slashingAt(ALLY).lucked(Luck.Imposed), fight, ScriptedDice(listOf(18, 3))).events
        val actual = events.first() to naturalsOf(events)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at full health the policy lets the goblin roll, and so does a bot that plays sensibly`() {
        // Given
        val fight = theGoblinBeside()
        val asked = ARENA_RULES.runFrame(SLASHING, fight, noDice()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision
        val expected = LuckOffer.DECLINE.id to LuckOffer.DECLINE.id

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice()) to ARENA_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at half its hit points or fewer the policy spends a point, and so does a bot that plays sensibly`() {
        // Given
        val fight = theGoblinBeside(aLuckyWizard(tests = ON_FOES_ATTACKS).copy(hp = 1))
        val asked = ARENA_RULES.runFrame(SLASHING, fight, noDice()).next.filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision
        val expected = LuckOffer.SPEND.id to LuckOffer.SPEND.id

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice()) to ARENA_RULES.tactical(asked, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion at exactly half its 8 hit points gives the goblin disadvantage`() {
        // Given
        val fight = theGoblinBesideTheCompanion(aLuckyCompanion(tests = ON_FOES_ATTACKS, hp = 4))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(slashingAt(ALLY).lucked(Luck.Imposed)))

        // When
        val actual = ARENA_RULES.runFrame(slashingAt(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky companion one hit point above half lets the goblin roll`() {
        // Given
        val fight = theGoblinBesideTheCompanion(aLuckyCompanion(tests = ON_FOES_ATTACKS, hp = 5))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(slashingAt(ALLY).lucked(Luck.Declined)))

        // When
        val actual = ARENA_RULES.runFrame(slashingAt(ALLY), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard spending its point gives the goblin's roll disadvantage, and letting it roll gives it none`() {
        // Given
        val offer = LuckOffer(PLAYER, Passive.Lucky.Test.Attacked, SLASHING, 3)
        val expected: List<DndFrame> = listOf(SLASHING.lucked(Luck.Imposed), SLASHING.lucked(Luck.Declined))

        // When
        val actual = listOf(offer.answered(LuckOffer.SPEND.id), offer.answered(LuckOffer.LET_IT_ROLL.id))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's attack at the downed wizard going to a lucky companion instead is given disadvantage by the companion`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), aLuckyWizard(tests = ON_FOES_ATTACKS).copy(hp = 0) to Square(5, 5),
            aLuckyCompanion(tests = ON_FOES_ATTACKS, hp = 1) to Square(5, 3),
        )
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(SLASHING.lucked(Luck.Imposed)))

        // When
        val actual = ARENA_RULES.runFrame(SLASHING, fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }
}
