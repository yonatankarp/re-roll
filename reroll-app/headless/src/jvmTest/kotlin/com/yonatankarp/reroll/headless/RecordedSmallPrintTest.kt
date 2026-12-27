package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.blackbox.Screen
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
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

    // Since #285 no recorded run reaches a skill pick by its own commands: the smart bot-0 runs, the only ones that
    // level up, aim Sleep where the recording's 3-by-3 sphere caught both goblins, and a later command is no longer
    // offered. So the story run is played to its first turn as recorded and on from there by the tactics' own answers,
    // until the wizard's level 2 skill pick: that pick is drawn as the recording drew it, choice for choice.
    @Test
    fun `the wizards level 2 skill pick, reached by the tactics from the story runs first turn, is drawn as recorded`() {
        // Given
        val watched = watchedCases.single { it.case.listed.pack == "dnd" && it.case.listed.name == "smart-story-bot-0" }
        val recorded = watched.case.steps.map { (_, step) -> step.screen }.first(::isASkillPick)
        val expected = recorded.drawn()

        // When
        val actual = playedOn(requireNotNull(watched.played[FIRST_TURN].second)).also { check(recorded.standsAt(it)) }.drawn()

        // Then
        assertEquals(expected, actual)
    }

    /** [session] played on by the tactics' answers (or the first option where they suggest none) to a skill pick. */
    private fun playedOn(session: Session): Session {
        val dice = SeededDice(RngState.fromSeed("bot-0:bot"))
        val answer = AnswerDecisionService(autosave = null)
        return generateSequence(session) { now ->
            val pending = checkNotNull(now.pending) { "The run ended before a skill pick" }
            when (val answered = answer(now, SuggestAnswerService(now, dice) ?: pending.options.first().id)) {
                is Answered.Next -> answered.session
                is Answered.Refused -> error("Refused: ${answered.reason}")
            }
        }.take(ANSWERS).first { now -> now.pending.let { it != null && it.id.startsWith(LEVEL_PICK) && it.options.isNotEmpty() && it.options.all { o -> o.id.value in SKILLS } } }
    }

    private fun isAShop(screen: Screen): Boolean = screen.decision.orEmpty().startsWith("dnd5.5e:shop:")

    private fun isASkillPick(screen: Screen): Boolean =
        screen.decision.orEmpty().startsWith(LEVEL_PICK) && screen.choices.isNotEmpty() &&
            screen.choices.all { it.id.value in SKILLS }

    /** Each choice recorded, by its id, with its words and its small print, in the order recorded. */
    private fun Screen.drawn(): List<Triple<String, String, String?>> = choices.map { Triple(it.id.value, it.label, details[it.id]) }

    /** Each choice the view draws, by its id, with its words and its small print, in the order drawn. */
    private fun Session.drawn(): List<Triple<String, String, String?>> =
        choices.flatMap { it.choices }.map { Triple(it.option.value, it.label, it.detail) }

    private companion object {
        /** The step of the story run waiting on the hero's first turn, before its Sleep. */
        const val FIRST_TURN = 3

        /** The most answers played on before a skill pick. */
        const val ANSWERS = 1000

        const val LEVEL_PICK = "dnd5.5e:build:player:"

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
