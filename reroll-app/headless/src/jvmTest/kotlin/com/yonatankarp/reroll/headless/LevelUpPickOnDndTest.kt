package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush played from seed u8a to the party's level after the fight: the companions go up at once and the
// hero, Corin Vale, picks a skill and then a spell for theirs. The "Level up!" card is read from the live session at
// each pick and after the last.

private val PICKING_A_SKILL: Session get() = u8a.offering("arcana", "history", "investigation")

private val PICKING_A_SPELL: Session get() = u8a.first { it.pending?.id.orEmpty().endsWith(":spells-0") }

/** The session the hero's last pick of the level, the spell its spellbook prepares, came to. */
private val AFTER_THE_LAST_PICK: Session
    get() = u8a.sessions.zipWithNext().last { (before, _) -> before.pending?.id.orEmpty().startsWith("dnd5.5e:build") }.second

/** Each row of [card] by its heading, its note's end and its step. */
private fun rows(card: Card?): List<Triple<String, String?, Card.Member.Step?>> =
    card?.members.orEmpty().map { Triple(it.heading, it.note?.substringAfterLast(" · "), it.step) }

class LevelUpPickOnDndTest {
    @Test
    fun `while the hero picks a skill the companions are done and the hero is choosing, first`() {
        // Given
        val done = Card.Member.Step.Done
        val expected = listOf(
            Triple("Corin Vale reaches level 2", "choosing a skill", Card.Member.Step.Choosing),
            Triple("Tobin reaches level 2", "Fighting Style, Paladin\u2019s Smite, Defense, Detect Magic, Fighting Style feat", done),
            Triple("Bram reaches level 2", "Channel Divinity, Detect Magic, 3 level 1 spell slots", done),
            Triple("Oren reaches level 2", "Deft Explorer, Fighting Style, Archery, Survival expertise, Goodberry, Fighting Style feat", done),
        )

        // When
        val actual = rows(PICKING_A_SKILL.card)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's next pick says what it picks, the same rows standing`() {
        // Given
        val expected = rows(PICKING_A_SKILL.card).map { (heading, note, step) ->
            Triple(heading, if (step == Card.Member.Step.Choosing) "choosing a spell" else note, step)
        }

        // When
        val actual = rows(PICKING_A_SPELL.card)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the last pick the card is the plain level up, with no row at a step`() {
        // Given
        val expected = listOf(Triple("Corin Vale reaches level 2", null, null as Card.Member.Step?))

        // When
        val actual = AFTER_THE_LAST_PICK.card?.members.orEmpty().map { Triple(it.heading, null, it.step) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level's fanfare comes on one answer alone, so its sting is heard once`() {
        // Given: the sting plays as a fanfare card comes on an answer, as Sting.between has it
        val expected = 1

        // When
        val actual = u8a.sessions.zipWithNext().count { (before, after) ->
            after.card?.fanfare == true && after.card != before.card && after.inputs.size > before.inputs.size
        }

        // Then
        assertEquals(expected, actual)
    }
}
