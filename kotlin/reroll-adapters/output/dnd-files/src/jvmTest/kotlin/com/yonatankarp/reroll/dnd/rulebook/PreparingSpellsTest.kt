package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The player's wizard choosing what to prepare of its spellbook: a spell for each one more it prepares after a level,
// and whether to change them after a Long Rest. The shipped wizard pregen writes four spells in its book at level 1,
// all prepared, and two more at level 2, when it prepares five.

/** The shipped wizard at level 2, its book holding the four spells it began with and the two its level added. */
private fun aLevel2Wizard(): DndState = aRunAs(SHIPPED_WIZARD).playing(DndEffect.LevelUp, times = 1)

/** The spells the player's wizard has prepared. */
private val DndState.prepared: List<Spell.Id>? get() = actors.getValue(ActorId.PLAYER).prepared

/** What the decision asks of what to prepare; null for any other decision. */
private val Decision<DndFrame, DndResume>.preparing: PrepareChoice.Mode? get() = (resume as? PrepareChoice)?.mode

/** What each decision asking what to prepare asked, in the order asked. */
private val Played.modes: List<PrepareChoice.Mode> get() = asked.mapNotNull { (decision, _) -> decision.preparing }

/** The answer given to each of the level's spell picks, in the order asked. */
private val Played.spellsLearned: List<Spell.Id>
    get() = asked.filter { (decision, _) -> decision.id.contains(":spells-") }
        .map { (_, answer) -> Spell.Id(requireNotNull(ContentId.parse(answer.value))) }

/** The last spell offered to prepare, and the policy's answer to anything else. */
private val THE_LAST_SPELL: Answering = { decision, _ -> decision.options.last().id.takeIf { decision.preparing != null } }

class PreparingSpellsTest {
    @Test
    fun `going up to level 2 the wizard is asked to prepare one of the two spells the level wrote in its book`() {
        // Given
        val played = aRunAs(SHIPPED_WIZARD).playing(DndEffect.LevelUp)
        val expected = played.spellsLearned.map { Option.Id(it.toString()) }

        // When
        val actual = played.asked.single { (decision, _) -> decision.preparing == PrepareChoice.Mode.Fill }.first.options.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spell the wizard prepares at level 2 joins the four it began with, and the other stays in its book`() {
        // Given
        val run = aRunAs(SHIPPED_WIZARD)
        val began = run.player.spells.filterNot { it.level.isCantrip }.map { it.id }
        val played = run.playing(DndEffect.LevelUp, THE_LAST_SPELL)
        val expected = began + played.spellsLearned.last() to listOf(played.spellsLearned.first())

        // When
        val actual = played.state.prepared to played.state.player.unpreparedWith(played.state.prepared).toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going up to level 3 the wizard is asked once more, as it prepares one more again`() {
        // Given
        val atLevel2 = aLevel2Wizard()
        val expected = listOf(PrepareChoice.Mode.Fill)

        // When
        val actual = atLevel2.playing(DndEffect.LevelUp).modes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a long rest a wizard whose book holds more than it prepares is asked whether to keep or replace each`() {
        // Given
        val wizard = aLevel2Wizard()
        val expected = listOf(PrepareChoice.KEEP.id) + wizard.player.preparedWith(wizard.prepared).map { Option.Id("replace:$it") }

        // When
        val played = wizard.playing(DndEffect.LongRest)
        val actual = played.asked.single { (decision, _) -> decision.preparing == PrepareChoice.Mode.Change }.first.options.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping its prepared spells after a long rest leaves them as they were`() {
        // Given
        val wizard = aLevel2Wizard()
        val expected = wizard.prepared

        // When
        val actual = wizard.playing(DndEffect.LongRest) { _, _ -> PrepareChoice.KEEP.id }.state.prepared

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `replacing a prepared spell after a long rest prepares the spell picked in its place, then asks again`() {
        // Given
        val wizard = aLevel2Wizard()
        val prepared = checkNotNull(wizard.prepared)
        val unprepared = wizard.player.unpreparedWith(prepared).single()
        var replaced = false
        val expected = listOf(unprepared) + prepared.drop(1) to
            listOf(PrepareChoice.Mode.Change, PrepareChoice.Mode.Replace(prepared.first()), PrepareChoice.Mode.Change)

        // When
        val played = wizard.playing(DndEffect.LongRest) { decision, _ ->
            when (decision.preparing) {
                PrepareChoice.Mode.Change -> if (replaced) PrepareChoice.KEEP.id else decision.options[1].id.also { replaced = true }
                is PrepareChoice.Mode.Replace -> decision.options.single().id
                PrepareChoice.Mode.Fill, null -> null
            }
        }
        val actual = played.state.prepared to played.modes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard companion is never asked what to prepare, going up a level or after a long rest`() {
        // Given
        val party = aRunAs(SHIPPED_FIGHTER, SHIPPED_WIZARD)
        val expected = emptyList<PrepareChoice.Mode>() to null

        // When
        val levelled = party.playing(DndEffect.LevelUp)
        val rested = levelled.state.playing(DndEffect.LongRest)
        val actual = (levelled.modes + rested.modes) to rested.state.actors.getValue(ActorId("ally-0")).prepared

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard whose book holds no more than it prepares is not asked after a long rest`() {
        // Given
        val run = aRunAs(SHIPPED_WIZARD)
        val expected = emptyList<PrepareChoice.Mode>()

        // When
        val actual = run.playing(DndEffect.LongRest).modes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each spell the wizard prepares is told with all it has prepared, its first choice after the four it began with`() {
        // Given
        val run = aRunAs(SHIPPED_WIZARD)
        val began = run.player.spells.filterNot { it.level.isCantrip }.map { it.id }
        val played = run.playing(DndEffect.LevelUp)
        val expected = listOf(began, began + played.spellsLearned.first()).map { DndEvent.SpellsPrepared(ActorId.PLAYER, it) }

        // When
        val actual = played.events.filterIsInstance<DndEvent.SpellsPrepared>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a short rest the wizard is not asked what to prepare`() {
        // Given
        val wizard = aLevel2Wizard()
        val expected = emptyList<PrepareChoice.Mode>()

        // When
        val actual = wizard.playing(DndEffect.ShortRest).modes

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `played by the policy, the wizard keeps its prepared spells after a long rest`() {
        // Given
        val wizard = aLevel2Wizard()
        val expected = listOf(PrepareChoice.KEEP.id) to wizard.prepared

        // When
        val played = wizard.playing(DndEffect.LongRest)
        val actual = played.asked.filter { (decision, _) -> decision.preparing != null }.map { it.second } to played.state.prepared

        // Then
        assertEquals(expected, actual)
    }
}
