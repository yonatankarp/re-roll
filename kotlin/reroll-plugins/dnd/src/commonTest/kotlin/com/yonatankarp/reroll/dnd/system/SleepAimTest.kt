package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Offering Sleep and asking where its area goes: every square within its 60 feet, those catching the most standing foes
// the party knows of first, named as on a battle map with whom they catch.

private fun aimingAt(square: String, words: String) = Option(Option.Id(square), words)

private val TURNING_BACK = Option(Option.Id("back"), "Choose something else")

class SleepAimTest {
    @Test
    fun `the wizard 60 feet from a goblin may cast sleep`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 16), aGoblin() to Square(5, 4))
        val expected = listOf(SLEEP_OFFER)

        // When
        val actual = fight.castingOffered(SLEEP_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `65 feet from the goblin the wizard is not offered sleep`() {
        // Given
        val fight = anArena(aWizard(1) to Square(5, 17), aGoblin() to Square(5, 4))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(SLEEP_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both level 1 slots spent the wizard is not offered sleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(wizard = aWizard(1, slotsSpent(1 to 2)))
        val expected = emptyList<Option>()

        // When
        val actual = fight.castingOffered(SLEEP_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting it asks where it goes, by the round and the spell`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(round = 3)
        val expected = "dnd5.5e:aim:player:3|$SLEEP_KEY" to "Where does player aim $SLEEP_KEY?"

        // When
        val asked = fight.askedBy(CASTING_SLEEP.next(fight))
        val actual = asked.id to asked.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares catching both goblins come first, row by row, and turning back last`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = listOf(
            aimingAt("5,0", "F1: catches goblin and goblin-2"), aimingAt("6,0", "G1: catches goblin and goblin-2"),
            aimingAt("5,1", "F2: catches goblin and goblin-2"),
        ) + TURNING_BACK

        // When
        val options = fight.askedBy(CASTING_SLEEP.next(fight)).options
        val actual = options.take(3) + options.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every square within 60 feet of the wizard can be aimed at`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = 397

        // When
        val actual = fight.askedBy(CASTING_SLEEP.next(fight)).options.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `squares catching only the goblin the party sees name only that one, and one by the unseen goblin none`() {
        // Given
        val fight = aFoggedFight(aWizard(1) to Square(2, 0), aGoblin() to Square(2, 4), aGoblin(GOBLIN_2) to Square(2, 5), rows = THE_DARK_ROOM)
        val expected = listOf(
            aimingAt("1,4", "B5: catches goblin"), aimingAt("2,4", "C5: catches goblin"), aimingAt("2,5", "C6: catches goblin"),
            aimingAt("2,6", "C7: catches nobody"),
        )

        // When
        val actual = fight.askedBy(CASTING_SLEEP.next(fight)).options.filter { it.id.value in setOf("1,4", "2,4", "2,5", "2,6") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answering a square casts sleep there`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = sleepAimedAt(Square(5, 1))

        // When
        val actual = fight.askedBy(CASTING_SLEEP.next(fight)).answered(Option.Id("5,1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back chooses something else`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = DndFrame.ChooseSomethingElse

        // When
        val actual = fight.askedBy(CASTING_SLEEP.next(fight)).answered(TURNING_BACK.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aim it where it catches the most, the first such square`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins()
        val expected = Option.Id("5,0")

        // When
        val actual = ARENA_RULES.decidePolicy(fight.askedBy(CASTING_SLEEP.next(fight)), fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every foe it knows of down the rules turn back`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aGoblin(hp = 0), other = aGoblin(GOBLIN_2, hp = 0) to Square(6, 1))
        val asked = DndFrame.AimingArea(ActorId.PLAYER, SLEEP.id, null)
        val expected = TURNING_BACK.id

        // When
        val actual = ARENA_RULES.decidePolicy(fight.askedBy(asked), fight, noDice())

        // Then
        assertEquals(expected, actual)
    }
}

/** The frame casting this Sleep runs next: the aim asked for. */
private fun DndFrame.next(fight: DndState): DndFrame =
    when (val next = ARENA_RULES.runFrame(this, fight, noDice()).next.single()) {
        is Next.Run -> next.frame
        is Next.Ask -> error("$this asks at once")
    }
