package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Heroic Inspiration rerolls one die: under Advantage or Disadvantage only the lower d20 is rolled again, beside the
// higher one kept, the two then counting by the edge as usual; what the effects' dice added is kept, not rolled again.
// The fighter (longsword +5) on 5,5 at a goblin warrior (Armor Class 15) on 5,4: Advantage on a Restrained goblin,
// Disadvantage for a Poisoned fighter.

private val PLAYER = ActorId.PLAYER

private fun aFight(fighterEffects: List<ActiveEffect> = emptyList(), goblinEffects: List<ActiveEffect> = emptyList()): DndState =
    anArena(
        thePlayer(SRD_FIGHTER).copy(heroicInspiration = true, effects = fighterEffects) to Square(5, 5),
        aGoblin(effects = goblinEffects) to Square(5, 4),
    )

private val WITH_ADVANTAGE = aFight(goblinEffects = listOf(given(Condition.Restrained, by = PLAYER)))
private val WITH_DISADVANTAGE = aFight(fighterEffects = listOf(given(Condition.Poisoned, by = GOBLIN)))

/** What the player's missed swing at the goblin on [faces] asks about. */
private fun DndState.missedOn(vararg faces: Int): DndResume {
    val ran = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), this, ScriptedDice(faces.toList()))
    return when (val next = ran.next.single()) {
        is Next.Ask -> next.decision.resume
        is Next.Run -> error("Ran ${next.frame}")
    }
}

/** The reroll's events, and the faces left of [faces] after it. */
private fun DndState.rerolledOn(reroll: DndFrame.Reroll, vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return ARENA_RULES.runFrame(reroll, this, dice).events to dice.left
}

private val SPENT = Occurrence.Own(DndEvent.InspirationSpent(PLAYER))

class InspirationRerollOneDieTest {
    @Test
    fun `a miss with advantage keeps the higher d20 for the reroll`() {
        // Given
        val expected = MissedAttack(PLAYER, LONGSWORD, GOBLIN, kept = face(7))

        // When
        val actual = WITH_ADVANTAGE.missedOn(3, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage the reroll rolls one d20, and the kept die still counts when it is higher`() {
        // Given: the fresh 4 below the kept 7, the 15 not rolled
        val expected = listOf(SPENT, reported(PLAYER, LONGSWORD, 7, 12, GOBLIN, 15, A_MISS, setAside = 4)) to listOf(15)

        // When
        val actual = WITH_ADVANTAGE.rerolledOn(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(7)), 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with advantage a fresh d20 higher than the kept one counts`() {
        // Given
        val expected = listOf(SPENT, reported(PLAYER, LONGSWORD, 14, 19, GOBLIN, 15, A_HIT, setAside = 7)) to emptyList<Int>()

        // When
        val actual = WITH_ADVANTAGE.rerolledOn(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(7)), 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss with disadvantage keeps the higher d20, the one that did not count`() {
        // Given
        val expected = MissedAttack(PLAYER, LONGSWORD, GOBLIN, kept = face(15))

        // When
        val actual = WITH_DISADVANTAGE.missedOn(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage the reroll rolls one d20, and the kept die holds a higher fresh one down`() {
        // Given: the fresh 18 above the kept 15, the 20 not rolled
        val expected = listOf(SPENT, reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 18)) to listOf(20)

        // When
        val actual = WITH_DISADVANTAGE.rerolledOn(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(15)), 18, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage a fresh d20 lower than the kept one counts`() {
        // Given
        val expected = listOf(SPENT, reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS, setAside = 15)) to emptyList<Int>()

        // When
        val actual = WITH_DISADVANTAGE.rerolledOn(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(15)), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain miss keeps no die, and its reroll is one d20 as before`() {
        // Given
        val fight = aFight()
        val expected = MissedAttack(PLAYER, LONGSWORD, GOBLIN) to
            (listOf(SPENT, reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT)) to listOf(3))

        // When
        val actual = fight.missedOn(2) to fight.rerolledOn(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN), 12, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed miss keeps what its d4 added`() {
        // Given: 2 on the d20, 1 on the d4
        val expected = MissedAttack(PLAYER, LONGSWORD, GOBLIN, added = 1)

        // When
        val actual = aFight(fighterEffects = blessedBy(PLAYER)).missedOn(2, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed reroll adds the d4 kept and rolls no d4 again`() {
        // Given: 9 on the fresh d20, 5 for the longsword, the 1 kept; the 4 not rolled
        val expected = listOf(SPENT, reported(PLAYER, LONGSWORD, 9, 15, GOBLIN, 15, A_HIT)) to listOf(4)

        // When
        val actual = aFight(fighterEffects = blessedBy(PLAYER))
            .rerolledOn(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, added = 1), 9, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the reroll asks nothing more, even before the inspiration it spent is gone`() {
        // Given
        val expected = listOf(Next.Run(DndFrame.MasteryMiss(PLAYER, LONGSWORD, GOBLIN)))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN), aFight(), ScriptedDice(listOf(3))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rerolling a miss carries the kept die and the added dice to the reroll`() {
        // Given
        val expected = DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(7), added = 2)

        // When
        val actual = MissedAttack(PLAYER, LONGSWORD, GOBLIN, kept = face(7), added = 2).answered(MissedAttack.REROLL.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vexed miss spends nothing, and its reroll spends the vex once, the kept die rolled with the vex's advantage`() {
        // Given: Advantage from the vex alone; the miss on 3 and 7 keeps the 7
        val fight = aFight(goblinEffects = listOf(vexing(PLAYER)))
        val missed = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(3, 7)))
        val reroll = DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(7))
        val vexEnded = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, vexing(PLAYER).source, PLAYER))
        val expected = Triple(emptyList<Occurrence<DndEvent>>(), listOf(vexEnded), emptyList<ActiveEffect>())

        // When
        val rerolled = ARENA_RULES.runFrame(reroll, fight.after(missed.events), ScriptedDice(listOf(4)))
        val actual = Triple(
            missed.events.filter { (it as? Occurrence.Own)?.event is DndEvent.EffectEnded },
            rerolled.events.filter { (it as? Occurrence.Own)?.event is DndEvent.EffectEnded },
            fight.after(missed.events + rerolled.events).actors.getValue(GOBLIN).effects,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss at a helped goblin spends nothing, and its reroll spends the help once, the kept die rolled with its advantage`() {
        // Given: Advantage from the ally's Help alone; the miss on 3 and 7 keeps the 7
        val fight = aFight(goblinEffects = listOf(openedBy(ALLY)))
        val missed = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(3, 7)))
        val reroll = DndFrame.Reroll(PLAYER, LONGSWORD, GOBLIN, kept = face(7))
        val helpEnded = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, openedBy(ALLY).source, ALLY))
        val expected = Triple(emptyList<Occurrence<DndEvent>>(), listOf(helpEnded), emptyList<ActiveEffect>())

        // When
        val rerolled = ARENA_RULES.runFrame(reroll, fight.after(missed.events), ScriptedDice(listOf(4)))
        val actual = Triple(
            missed.events.filter { (it as? Occurrence.Own)?.event is DndEvent.EffectEnded },
            rerolled.events.filter { (it as? Occurrence.Own)?.event is DndEvent.EffectEnded },
            fight.after(missed.events + rerolled.events).actors.getValue(GOBLIN).effects,
        )

        // Then
        assertEquals(expected, actual)
    }
}
