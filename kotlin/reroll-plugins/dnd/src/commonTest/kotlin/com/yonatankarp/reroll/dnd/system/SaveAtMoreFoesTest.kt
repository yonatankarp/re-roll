package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.dnd.spellcasting.HIDEOUS_LAUGHTER
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hideous Laughter and Command at one foe, and one more for each higher slot: the wizard at level 3 (24 Hit Points) or
// the cleric (30) with a level 2 slot, among three goblins, the one on 7,1 bloodied.

private const val LAUGHTER_KEY = "spell:srd52:spell/hideous-laughter"

private val SECOND = Spell.Level.of(2)

private fun aLaughterOnlyWizard(level: Int = 3) = aWizardOnlyKnowing(HIDEOUS_LAUGHTER, level, if (level == 3) 24 else 8)

/** The goblins [frame], played on dice showing [faces], leaves laughing. */
private fun DndState.laughingAfter(frame: DndFrame, vararg faces: Int): Set<ActorId> =
    played(frame, *faces).events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.EffectAdded)?.actor }.toSet()

/** Whom the rules add next to Hideous Laughter's targets from the level 2 slot, having picked each of [steps] in turn. */
private fun DndState.picksAfter(vararg steps: List<ActorId>): List<ActorId?> {
    val wizard = actors.getValue(ActorId.PLAYER)
    return steps.map { nextPick(wizard, HIDEOUS_LAUGHTER.id, SECOND, it, ARENA_RULEBOOK) }
}

/** The caster casting [spell] with the level 2 slot at [first] and [second], picked in that order. */
private fun castAtTwo(spell: Spell, first: ActorId, second: ActorId): DndFrame =
    DndFrame.CastAt(ActorId.PLAYER, spell.id, SECOND, listOf(first, second))

class SaveAtMoreFoesTest {
    @Test
    fun `at level 3 hideous laughter is offered at each goblin, then at two chosen one by one with the level 2 slot`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard())
        val expected = listOf(
            castAt(LAUGHTER_KEY, GOBLIN, "unhurt"), castAt(LAUGHTER_KEY, GOBLIN_2, "unhurt"), castAt(LAUGHTER_KEY, GOBLIN_3, "bloodied"),
            castOption(LAUGHTER_KEY, "pick", "choose up to 2 targets", slot = 2),
        )

        // When
        val actual = fight.castingOffered(LAUGHTER_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 1 it is offered only at one goblin`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard(level = 1))
        val expected = listOf(
            castAt(LAUGHTER_KEY, GOBLIN, "unhurt"), castAt(LAUGHTER_KEY, GOBLIN_2, "unhurt"), castAt(LAUGHTER_KEY, GOBLIN_3, "bloodied"),
        )

        // When
        val actual = fight.castingOffered(LAUGHTER_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the level 2 slot the wizard picks up to two goblins`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard())
        val expected = listOf("+goblin", "+goblin-2", "+goblin-3", "back")

        // When
        val actual = fight.askedBy(choosingTargets(HIDEOUS_LAUGHTER.id, slot = 2)).options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules pick the bloodied goblin, then the first of the others, then cast`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard())
        val expected = listOf(GOBLIN_3, GOBLIN, null)

        // When
        val actual = fight.picksAfter(emptyList(), listOf(GOBLIN_3), listOf(GOBLIN_3, GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the spell already holds is not picked`() {
        // Given
        val fight = anArena(
            aLaughterOnlyWizard() to Square(5, 5), aGoblin() to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
            aGoblin(GOBLIN_3, hp = 4, effects = LAUGHING_FIT) to Square(7, 1),
        )
        val expected = listOf(GOBLIN, GOBLIN_2, null)

        // When
        val actual = fight.picksAfter(emptyList(), listOf(GOBLIN), listOf(GOBLIN, GOBLIN_2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the two goblins picked save in the order picked`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard())
        val expected = listOf(savingWisdom(GOBLIN_3, 2), savingWisdom(GOBLIN, 3))

        // When
        val actual = fight.savesOf(castAtTwo(HIDEOUS_LAUGHTER, GOBLIN_3, GOBLIN), 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each goblin picked that fails laughs`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard())
        val expected = setOf(GOBLIN_3, GOBLIN)

        // When
        val actual = fight.laughingAfter(castAtTwo(HIDEOUS_LAUGHTER, GOBLIN_3, GOBLIN), 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin picked that saves laughs not, while the other does`() {
        // Given
        val fight = threeGoblinsBefore(aLaughterOnlyWizard())
        val expected = setOf(GOBLIN_2)

        // When
        val actual = fight.laughingAfter(castAtTwo(HIDEOUS_LAUGHTER, GOBLIN_2, GOBLIN), 3, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `command at two goblins rolls both saves first`() {
        // Given
        val fight = threeGoblinsBefore(aClericOnlyKnowing(COMMAND, 3, 30))
        val expected = listOf(savingWisdom(GOBLIN_3, 2), savingWisdom(GOBLIN, 19))

        // When
        val actual = fight.savesOf(castAtTwo(COMMAND, GOBLIN_3, GOBLIN), 2, 19)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `command then asks the command of the goblin that failed`() {
        // Given
        val fight = threeGoblinsBefore(aClericOnlyKnowing(COMMAND, 3, 30))
        val expected = GOBLIN_3

        // When
        val actual = (fight.played(castAtTwo(COMMAND, GOBLIN_3, GOBLIN), 2, 19).asked as? ChooseCommand)?.target

        // Then
        assertEquals(expected, actual)
    }
}
