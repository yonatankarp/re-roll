package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Right after another creature's turn ends, each monster with Legendary Actions may take one, in the Initiative order,
// as the moment between that turn and the next asks each in turn: a drake on 5,4 beside a fighter of 12 Hit Points
// (Armor Class 11) on 5,5, whose turn just ended.

/** The drake beside the fighter on its turn, with [others] on theirs after them in the order. */
private fun aDrakeBesideTheFighter(others: Array<Pair<Actor, Square>> = emptyArray()) =
    anArena(anAlly() to Square(5, 5), aDrake() to Square(5, 4), *others)

/** What the moment after [after]'s turn gives in this fight: what it spends, and what it runs next. */
private fun DndState.momentAfter(after: ActorId): Pair<List<DndEvent>, List<Next<DndFrame, DndResume>>> {
    val result = LEGENDARY_RULES.runFrame(DndFrame.LegendaryMoment(after), this, noDice())
    return result.events.mapNotNull { (it as? Occurrence.Own)?.event } to result.next
}

/** What a drake takes after its Rend at [foe], made right after it spends its use of the option at [place]. */
private fun aRendAt(foe: ActorId, by: ActorId = DRAKE, place: Int = TAIL_SWIPE) = legendarySpent(by, place) to listOf(
    Next.Run(DndFrame.AttackRoll(by, DRAKE_REND, foe)),
    Next.Run(DndFrame.LegendaryMoment(by)),
)

private val NOTHING_TAKEN = emptyList<DndEvent>() to emptyList<Next<DndFrame, DndResume>>()

private fun anEffectBy(caster: ActorId, what: ActiveEffect.What, lasts: ActiveEffect.Lasts = ActiveEffect.Lasts.UntilEnded) =
    ActiveEffect(ActiveEffect.Source.of("test:effect"), caster, what, lasts)

class LegendaryMomentTest {
    @Test
    fun `right after the fighter's turn the drake spends a use and its tail swipe's own, and rends the fighter`() {
        // Given
        val expected = aRendAt(ALLY)

        // When
        val actual = aDrakeBesideTheFighter().momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the drake's own turn ends no moment opens, as no other monster takes legendary actions`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aDrakeBesideTheFighter().onTurnOf(DRAKE).let { LEGENDARY_RULES.runFrame(DndFrame.FinishTurn, it, noDice()).next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as one drake's turn ends the other takes a legendary action and it takes none`() {
        // Given: both Rends miss the fighter on a 2
        val expected = listOf(DRAKE_2)

        // When
        val actual = anArena(anAlly() to Square(5, 5), aDrake() to Square(5, 4), aDrake(DRAKE_2) to Square(4, 5), index = 1)
            .played(DndFrame.FinishTurn, 2, rules = LEGENDARY_RULES).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.ResourceSpent)?.takeIf { spent -> spent.resource == LEGENDARY }?.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the fighter's turn each of two drakes takes one legendary action, in the initiative order`() {
        // Given: both Rends miss the fighter on a 2
        val expected = listOf(DRAKE, DRAKE_2)

        // When
        val actual = aDrakeBesideTheFighter(others = arrayOf(aDrake(DRAKE_2) to Square(4, 5)))
            .played(DndFrame.LegendaryMoment(ALLY), 2, 2, rules = LEGENDARY_RULES).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.ResourceSpent)?.takeIf { spent -> spent.resource == LEGENDARY }?.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the drake's turn starts every use it spent comes back`() {
        // Given
        val spent = aDrake(spent = mapOf(LEGENDARY to 3, legendaryOption(TAIL_SWIPE) to 3))
        val expected = listOf(
            DndEvent.TurnAdvanced,
            DndEvent.ResourceRestored(DRAKE, LEGENDARY, DndEvent.ResourceRestored.Restoring.All),
            DndEvent.ResourceRestored(DRAKE, legendaryOption(TAIL_SWIPE), DndEvent.ResourceRestored.Restoring.All),
        )

        // When
        val actual = anArena(anAlly() to Square(5, 5), spent to Square(5, 4))
            .let { LEGENDARY_RULES.runFrame(DndFrame.PassTurn, it, noDice()).events }
            .mapNotNull { (it as? Occurrence.Own)?.event }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its three uses spent the drake takes none`() {
        // Given
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 5), aDrake(spent = mapOf(LEGENDARY to 3)) to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rake taken once before the drake's turn is not taken again`() {
        // Given
        val raked = aDrake(statBlock = RAKING_DRAKE, spent = mapOf(LEGENDARY to 1, legendaryOption(0) to 1))
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 5), raked to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a use spent on another option the rake is still taken`() {
        // Given
        val used = aDrake(statBlock = RAKING_DRAKE, spent = mapOf(LEGENDARY to 1))
        val expected = aRendAt(ALLY, place = 0)

        // When
        val actual = anArena(anAlly() to Square(5, 5), used to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated drake takes none`() {
        // Given
        val stunned = aDrake(effects = listOf(given(Condition.Incapacitated, by = ALLY)))
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 5), stunned to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drake a command halts takes none`() {
        // Given
        val halted = aDrake(effects = listOf(anEffectBy(ALLY, ActiveEffect.What.Changes(Modifier.Halted))))
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 5), halted to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after an ally's turn the drake takes none while a foe has a turn before its own`() {
        // Given: the goblin's turn ended, the fighter's comes before the drake's
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(goblin() to Square(9, 9), anAlly() to Square(5, 5), aDrake() to Square(5, 4)).momentAfter(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after an ally's turn the drake takes one where no foe has a turn before its own`() {
        // Given: the goblin's turn ended, and the drake's comes next
        val expected = aRendAt(ALLY)

        // When
        val actual = anArena(anAlly() to Square(5, 5), goblin() to Square(9, 9), aDrake() to Square(5, 4), index = 1).momentAfter(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `among foes it reaches where it stands the drake rends the most hurt`() {
        // Given
        val expected = aRendAt(ALLY_2)

        // When
        val actual = aDrakeBesideTheFighter(others = arrayOf(anAlly(ALLY_2, hp = 3) to Square(4, 4))).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drake swipes a foe it reaches where it stands before pouncing on one more hurt`() {
        // Given: a hurt fighter on 5,7, 15 feet off, reached from 5,6 after a 10-foot walk
        val drake = aDrake(statBlock = SWIPING_AND_POUNCING_DRAKE)
        val expected = aRendAt(ALLY, place = 0)

        // When
        val actual = anArena(anAlly() to Square(5, 3), drake to Square(5, 4), anAlly(ALLY_2, hp = 3) to Square(5, 7)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pouncing drake walks beside a fighter out of reach, then rends it`() {
        // Given: the fighter on 5,7, 15 feet off; of the nearest squares beside it, 10 feet away, the walk finds 4,6 first,
        // through 4,5, spending none of the drake's own movement
        val drake = aDrake(statBlock = POUNCING_DRAKE)
        val expected = legendarySpent(place = 0) to listOf(
            Next.Run(DndFrame.FinishMove(DRAKE, Square(4, 6), 0, path = listOf(Square(5, 4), Square(4, 5), Square(4, 6)))),
            Next.Run(DndFrame.CheckCombatEnd),
            Next.Run(DndFrame.AttackRoll(DRAKE, DRAKE_REND, ALLY)),
            Next.Run(DndFrame.LegendaryMoment(DRAKE)),
        )

        // When
        val actual = anArena(anAlly() to Square(5, 7), drake to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pounce's walk provokes an opportunity attack that drops the drake before its rend`() {
        // Given: a fighter on 4,4 beside the drake, which it can't attack, as that one has it Charmed; leaving its reach
        // for the fighter on 5,8 provokes its Unarmed Strike, which hits on a 15 for the drake's last Hit Point; the player
        // stands far off on 20,20
        val drake = aDrake(statBlock = POUNCING_DRAKE, hp = 1, effects = listOf(given(Condition.Charmed, by = ALLY_2)))
        val expected = listOf(ALLY_2)

        // When
        val actual = anArena(anAlly() to Square(5, 8), drake to Square(5, 4), anAlly(ALLY_2) to Square(4, 4), fighter(ActorId.PLAYER) to Square(20, 20))
            .played(DndFrame.LegendaryMoment(ALLY), 15, rules = LEGENDARY_RULES).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an opportunity attack that misses the pouncing drake leaves it to rend after its walk`() {
        // Given: as above, the Unarmed Strike missing on a 2, then the Rend missing on a 2
        val drake = aDrake(statBlock = POUNCING_DRAKE, hp = 1, effects = listOf(given(Condition.Charmed, by = ALLY_2)))
        val expected = listOf(ALLY_2, DRAKE)

        // When
        val actual = anArena(anAlly() to Square(5, 8), drake to Square(5, 4), anAlly(ALLY_2) to Square(4, 4), fighter(ActorId.PLAYER) to Square(20, 20))
            .played(DndFrame.LegendaryMoment(ALLY), 2, 2, rules = LEGENDARY_RULES).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the fighter's turn ends beside a drake, what lasts until its turn ends runs out before the moment`() {
        // Given
        val hindrance = anEffectBy(ALLY, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilCastersTurnEnds)
        val fight = anArena(anAlly() to Square(5, 5), aDrake(effects = listOf(hindrance)) to Square(5, 4))
        val expected = listOf<Occurrence<DndEvent>>(Occurrence.Own(DndEvent.EffectRanOut(DRAKE, hindrance))) to
            listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.LegendaryMoment(ALLY)), Next.Run(DndFrame.PassTurn))

        // When
        val actual = LEGENDARY_RULES.runFrame(DndFrame.FinishTurn, fight, noDice()).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the fighter's turn ends with no legendary monster in the fight, the turn passes at once`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = anArena(anAlly() to Square(5, 5), goblin() to Square(5, 4))
            .let { LEGENDARY_RULES.runFrame(DndFrame.FinishTurn, it, noDice()).next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter 25 feet off is beyond the pounce's walk of half the drake's speed`() {
        // Given: from 5,4 the nearest square beside the fighter on 5,9 is 20 feet off, past the 15 feet the pounce walks
        val drake = aDrake(statBlock = POUNCING_DRAKE)
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 9), drake to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled drake does not pounce on a fighter out of its reach`() {
        // Given: the fighter on 5,7, 15 feet off, which an unheld drake reaches after a 10-foot walk
        val held = aDrake(statBlock = POUNCING_DRAKE, effects = listOf(given(Condition.Grappled, by = ALLY)))
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 7), held to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tail swipe, which does not move, is not taken at a fighter out of the drake's reach`() {
        // Given: the fighter on 5,7, 15 feet off
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 7), aDrake() to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as another creature's turn starts the drake's spent uses stay spent`() {
        // Given: the second fighter's turn comes next, the drake's after it
        val spent = aDrake(spent = mapOf(LEGENDARY to 3, legendaryOption(TAIL_SWIPE) to 3))
        val expected = listOf<DndEvent>(DndEvent.TurnAdvanced)

        // When
        val actual = anArena(anAlly() to Square(5, 5), anAlly(ALLY_2) to Square(4, 5), spent to Square(5, 4))
            .let { LEGENDARY_RULES.runFrame(DndFrame.PassTurn, it, noDice()).events }
            .mapNotNull { (it as? Occurrence.Own)?.event }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the drake makes its bolt, a spell attack, at the fighter beside it`() {
        // Given
        val drake = aDrake(statBlock = BOLTING_DRAKE)
        val expected = legendarySpent(place = 0) to listOf(
            Next.Run(DndFrame.AttackRoll(DRAKE, SPIRIT_BOLT, ALLY)),
            Next.Run(DndFrame.LegendaryMoment(DRAKE)),
        )

        // When
        val actual = anArena(anAlly() to Square(5, 5), drake to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a drake barred from spells does not make its bolt`() {
        // Given
        val barred = aDrake(statBlock = BOLTING_DRAKE, effects = listOf(anEffectBy(ALLY, ActiveEffect.What.Changes(Modifier.NoSpells))))
        val expected = NOTHING_TAKEN

        // When
        val actual = anArena(anAlly() to Square(5, 5), barred to Square(5, 4)).momentAfter(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the fighter's turn ends, what another caster keeps until its own turn ends stays on the drake`() {
        // Given
        val hindrance = anEffectBy(ALLY, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilCastersTurnEnds)
        val kept = anEffectBy(ALLY_2, ActiveEffect.What.Has(Condition.Frightened), ActiveEffect.Lasts.UntilCastersTurnEnds)
        val fight = anArena(anAlly() to Square(5, 5), aDrake(effects = listOf(hindrance, kept)) to Square(5, 4), anAlly(ALLY_2) to Square(4, 5))
        val expected = listOf<Occurrence<DndEvent>>(Occurrence.Own(DndEvent.EffectRanOut(DRAKE, hindrance)))

        // When
        val actual = LEGENDARY_RULES.runFrame(DndFrame.FinishTurn, fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}
