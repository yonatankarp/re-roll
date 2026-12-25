package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A monster in its lair plays the higher counts its stat block prints there: a drake with three Legendary Actions, four
// in its lair, beside a fighter whose turn just ended, and a goblin warrior with Legendary Resistance once a day, twice
// in its lair, failing a Constitution save against DC 15 on a 5. Outside its lair, or in another's, each plays the
// base count; the uses spent count against the higher one. The fight's lair is the encounter's: the first creature
// of the monster it names, or its one legendary creature.

/** What the drake spends in the moment after the fighter's turn, having spent [spent] uses, in the lair of [lair]. */
private fun spentByTheDrake(spent: Int, lair: ActorId?): List<DndEvent> {
    val drake = aDrake(statBlock = LAIR_DRAKE, spent = mapOf(LEGENDARY to spent, legendaryOption(0) to spent))
    val fight = anArena(anAlly() to Square(5, 5), drake to Square(5, 4), aDrake(DRAKE_2) to Square(9, 9), lair = lair)
    return LEGENDARY_RULES.runFrame(DndFrame.LegendaryMoment(ALLY), fight, noDice()).events
        .mapNotNull { (it as? Occurrence.Own)?.event }.filter { it is DndEvent.ResourceSpent && it.actor == DRAKE }
}

/** Whether the goblin, having spent [spent] uses of Legendary Resistance, saves in the lair of [lair]. */
private fun savedByTheGoblin(spent: Int, lair: ActorId?): Boolean {
    val fight = anArena(aLegendaryGoblin(statBlock = LAIR_LEGENDARY_GOBLIN, spent = spent) to Square(5, 5), lair = lair)
    return fight.actors.getValue(GOBLIN).rollSave(Ability.Constitution, Dc.of(15), fight, ARENA_RULEBOOK, ScriptedDice(listOf(5))).saved
}

/** The fighter's fight with the creatures of [fielded], in the lair [lair] says, as it starts. */
private fun startedIn(lair: DndEncounter.Lair, vararg fielded: DndEncounter.Fielded): DndState =
    aRunAs(SRD_FIGHTER, ARENA_RULES).fighting(encounterOf("den", null, *fielded, lair = lair), "start-0", ARENA_RULES)

class LairCountsTest {
    @Test
    fun `in its lair the drake with three of its uses spent takes a fourth`() {
        // Given
        val expected = legendarySpent(DRAKE, 0)

        // When
        val actual = spentByTheDrake(3, lair = DRAKE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its lair the drake with all four spent takes none`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = spentByTheDrake(4, lair = DRAKE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside any lair the drake with three spent takes none`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = spentByTheDrake(3, lair = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in another drake's lair the drake with three spent takes none`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = spentByTheDrake(3, lair = DRAKE_2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its lair the goblin that spent its one use a day resists again`() {
        // Given
        val expected = true

        // When
        val actual = savedByTheGoblin(1, lair = GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its lair the goblin that spent both uses fails`() {
        // Given
        val expected = false

        // When
        val actual = savedByTheGoblin(2, lair = GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `outside its lair the goblin that spent its one use fails`() {
        // Given
        val expected = false

        // When
        val actual = savedByTheGoblin(1, lair = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in its lair the goblin has its higher count left`() {
        // Given
        val expected = 1 to 0

        // When
        val goblin = aLegendaryGoblin(statBlock = LAIR_LEGENDARY_GOBLIN, spent = 1)
        val actual = anArena(goblin to Square(5, 5), lair = GOBLIN).let { goblin.legendaryResistanceLeft(ARENA_RULEBOOK, it.combat) } to
            anArena(goblin to Square(5, 5)).let { goblin.legendaryResistanceLeft(ARENA_RULEBOOK, it.combat) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the lair of a monster fielded twice is fought in the lair of its first`() {
        // Given
        val expected = ActorId("den:legendary-in-lair-1")

        // When
        val actual = startedIn(DndEncounter.Lair.Of(LAIR_LEGENDARY_GOBLIN), DndEncounter.Fielded(LAIR_LEGENDARY_GOBLIN, 2)).combat?.lair

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the lair of its one legendary creature is fought in that creature's lair`() {
        // Given
        val expected = ActorId("den:legendary-in-lair-1")

        // When
        val actual = startedIn(
            DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(GOBLIN_WARRIOR, 2), DndEncounter.Fielded(LAIR_LEGENDARY_GOBLIN, 1),
        ).combat?.lair

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the lair of its one legendary creature that fields two is fought in no one's`() {
        // Given
        val expected: ActorId? = null

        // When
        val actual = startedIn(
            DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(LAIR_LEGENDARY_GOBLIN, 1), DndEncounter.Fielded(THRICE_LEGENDARY_GOBLIN, 1),
        ).combat?.lair

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the goblin's lair is still in it once the turn passes and the goblin moves`() {
        // Given
        val expected = GOBLIN

        // When
        val fight = anArena(anAlly() to Square(5, 5), aLegendaryGoblin(statBlock = LAIR_LEGENDARY_GOBLIN) to Square(5, 4), lair = GOBLIN)
        val actual = fight.apply(DndEvent.TurnAdvanced).apply(DndEvent.Moved(GOBLIN, Square(6, 4), 5)).combat?.lair

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight whose lair's monster flees is fought in no one's lair after`() {
        // Given
        val expected: ActorId? = null

        // When
        val fight = anArena(anAlly() to Square(5, 5), aLegendaryGoblin(statBlock = LAIR_LEGENDARY_GOBLIN) to Square(5, 4), lair = GOBLIN)
        val actual = fight.apply(DndEvent.LeftFight(GOBLIN, DndEvent.LeftFight.Way.Fled)).combat?.lair

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight in the lair of a member of the party is refused`() {
        // Given
        val expected = "A fight's plan or lair names someone not among its monsters"

        // When
        val started = DndEvent.CombatStarted(
            A_FIGHT, emptyList(), listOf(ActorId.PLAYER), placed(5, 5, ActorId.PLAYER to Square(1, 1)), openGround(5, 5),
            NO_WAY_OUT, null, null, lair = ActorId.PLAYER,
        )
        val actual = assertFailsWith<Refusal> { aRunAs(SRD_FIGHTER).apply(started) }.message

        // Then
        assertEquals(expected, actual)
    }
}
