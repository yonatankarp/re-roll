package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.blackbox.Screen
import kotlin.test.Test
import kotlin.test.assertEquals

// What the D&D cases recorded of a shop and of a skill picked on the way up a level, against what the view draws on
// the session behind the same screen: each choice's id, words and small print, in the order drawn. Only where the run
// still stands as recorded; a run that went another way shows another screen.
class RecordedSmallPrintTest {
    @Test
    fun `every shop and skill pick a case records, where the run stands as recorded, is drawn as recorded`() {
        // Given
        val screens = reachedAsRecorded { isAShop(it) || isASkillPick(it) }
        val expected = screens.map { (named, recorded, _) -> named to recorded.drawn() }

        // When
        val actual = screens.map { (named, _, session) -> named to session.drawn() }

        // Then
        assertEquals(expected, actual)
    }

    // Since #285 no run reaches a skill pick as recorded: the smart bot-0 runs, the only ones that level up, aim Sleep
    // where the recording's 3-by-3 sphere caught both goblins and leave the recording there. Owed: a recorded run that
    // reaches a skill pick again, when this pin goes back to true.
    @Test
    fun `since half-square spheres no run stands as recorded at a skill pick to compare`() {
        // Given
        val expected = false

        // When
        val actual = reachedAsRecorded(::isASkillPick).isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    private fun isAShop(screen: Screen): Boolean = screen.decision.orEmpty().startsWith("dnd5.5e:shop:")

    private fun isASkillPick(screen: Screen): Boolean =
        screen.decision.orEmpty().startsWith("dnd5.5e:build:player:") && screen.choices.isNotEmpty() &&
            screen.choices.all { it.id.value in SKILLS }

    /** Each choice recorded, by its id, with its words and its small print, in the order recorded. */
    private fun Screen.drawn(): List<Triple<String, String, String?>> = choices.map { Triple(it.id.value, it.label, details[it.id]) }

    /** Each choice the view draws, by its id, with its words and its small print, in the order drawn. */
    private fun Session.drawn(): List<Triple<String, String, String?>> =
        choices.flatMap { it.choices }.map { Triple(it.option.value, it.label, it.detail) }

    private companion object {
        val SKILLS = setOf(
            "acrobatics", "animalHandling", "arcana", "athletics", "deception", "history", "insight", "intimidation",
            "investigation", "medicine", "nature", "perception", "performance", "persuasion", "religion",
            "sleightOfHand", "stealth", "survival",
        )
    }
}

/**
 * Every screen a D&D case recorded that [chosen] picks, by its step, with the session the run shows after the same
 * command, where the run stands as recorded: it waits on a decision offering the same options. Its id may differ, as a
 * level's choice is keyed by what it asks.
 */
private fun reachedAsRecorded(chosen: (Screen) -> Boolean): List<Triple<String, Screen, Session>> =
    watchedCases.filter { it.case.listed.pack == "dnd" }.flatMap { watched ->
        watched.case.steps.mapIndexedNotNull { step, (_, recorded) ->
            val session = watched.played[step].second
            recorded.screen.takeIf { chosen(it) && session != null && it.standsAt(session) }
                ?.let { Triple(watched.named(step), it, requireNotNull(session)) }
        }
    }

/** Whether [session] waits on a decision offering the options this screen shows. */
private fun Screen.standsAt(session: Session): Boolean =
    session.pending?.options.orEmpty().map { it.id }.toSet() == choices.map { it.id }.toSet()
