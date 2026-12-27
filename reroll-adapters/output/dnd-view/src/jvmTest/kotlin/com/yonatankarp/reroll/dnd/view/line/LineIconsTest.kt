package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The pictures the journal's lines wear at the roadside, and the round of the fight each is told in.

private val LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))
private val FIRE_BOLT = KnownAction.Id.Cast(Spell.Id(requireNotNull(ContentId.parse("srd52:spell/fire-bolt"))))

private fun face(value: Int) = requireNotNull(D20Face.parse(value))

private fun attack(outcome: AttackOutcome, action: KnownAction.Id) =
    DndEvent.RollReported(ActorId.PLAYER, face(14), 19, Against.Attack(ROADSIDE_GOBLIN_1, 15, outcome, action))

private fun pictured(event: DndEvent) = THE_VIEW.icon(Occurrence.Own(event), THE_ROADSIDE)

class LineIconsTest {
    @Test
    fun `a blow that strikes wears the hit`() {
        // Given
        val expected = Icon.Hit

        // When
        val actual = pictured(attack(AttackOutcome.Hit(critical = false), LONGSWORD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow that misses wears the miss`() {
        // Given
        val expected = Icon.Miss

        // When
        val actual = pictured(attack(AttackOutcome.Miss, LONGSWORD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast at a creature wears the spell whether it hits or not`() {
        // Given
        val expected = listOf(Icon.Spell, Icon.Spell)

        // When
        val actual = listOf(AttackOutcome.Hit(critical = false), AttackOutcome.Miss).map { pictured(attack(it, FIRE_BOLT)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check wears whether it reached its dc`() {
        // Given
        val expected = listOf(Icon.Success, Icon.Failure)

        // When
        val actual = listOf(12, 11).map { total -> pictured(DndEvent.RollReported(ActorId.PLAYER, face(9), total, Against.Check(Dc.of(12)))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save on a natural 20 wears the success whatever its total`() {
        // Given
        val expected = Icon.Success

        // When
        val actual = pictured(DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.TWENTY, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage and what the story tells wear nothing`() {
        // Given
        val expected = listOf<Icon?>(null, null)

        // When
        val actual = listOf(
            pictured(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 4, critical = false, massive = false)),
            THE_VIEW.icon(Occurrence.Told(NarrativeEvent.ActorDefeated(ROADSIDE_GOBLIN_1)), THE_ROADSIDE),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line is told in the round of the fight going on, and in none outside a fight`() {
        // Given
        val expected = listOf(1, null)

        // When
        val actual = listOf(THE_VIEW.round(THE_ROADSIDE), THE_VIEW.round(HOLLIS_CHOSEN))

        // Then
        assertEquals(expected, actual)
    }
}
