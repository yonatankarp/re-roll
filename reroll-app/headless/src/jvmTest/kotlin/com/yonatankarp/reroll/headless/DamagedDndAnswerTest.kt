// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.AnswerDecisionService
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.application.usecase.SuggestAnswerService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.turn.Step
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

// A D&D goblin ambush saved in its first fight, its log then changed to stack a question the fighter could never be
// asked: which condition a spell the fighter doesn't cast leaves on a goblin, or a turn offering a spell the fighter (or
// a companion) doesn't know. Folding it asks the rules nothing, so it is taken up as playing; answering it is refused as
// a damaged save's answer is, in the rules' words, never thrown while the frames settle. Asked for a suggestion, as the
// bot asks, the rules' tactics refuse to weigh it, so they suggest nothing rather than throw; any other fault escapes.

private val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")

private val A_PLAYERS_CARD = SaveCard(SaveCard.Kind.Manual, Instant.parse("2026-12-08T12:00:00Z"), null, null, null, false)

/** How a decision waiting on top is pushed, as the log holds it. */
private const val A_WAIT_PUSHED = """{"kind":"framePushed","frame":{"kind":"waiting""""

/** The fighter asked which condition Blindness/Deafness, which the fighter doesn't cast, leaves on the first goblin. */
private const val THE_CONDITION_ASKED =
    """{"kind":"framePushed","frame":{"kind":"waiting","decision":{"id":"asked-999","actor":"player","prompt":"What now?",""" +
        """"options":[{"id":"Blinded","label":"Blinded"},{"id":"Deafened","label":"Deafened"}],"resume":{"kind":"dnd5.5e:chooseCondition",""" +
        """"caster":"player","spell":"srd52:spell/blindness-deafness","target":"roadside:goblin-warrior-1","conditions":["Blinded","Deafened"]}}}},"""

/** Blindness/Deafness, which the fighter doesn't cast, blinding the first goblin, stacked as work still to do. */
private const val THE_CONDITION_GIVEN =
    """{"kind":"framePushed","frame":{"kind":"dnd5.5e:giveCondition","caster":"player","spell":"srd52:spell/blindness-deafness",""" +
        """"target":"roadside:goblin-warrior-1","condition":"Blinded"}},"""

/** What answering [option] on the fight taken up waiting on [stacked] comes to: the refusal, or the session it carried on to. */
private fun answering(stacked: String, option: String): Any = when (val answered = theFightWaitingOn(stacked).answer(Option.Id(option))) {
    is Answered.Refused -> answered.reason
    is Answered.Next -> answered.session
}

/** The rules' refusal of the condition given from a spell the fighter doesn't cast. */
private val THE_REFUSAL: Step.Refused = Step.Refused.Unplayable("player casts no spell srd52:spell/blindness-deafness")

/** The first goblin as the fighter sees it, unhurt. */
private const val THE_GOBLIN = """"roadside:goblin-warrior-1""""
private const val UNHURT = """{"is":"hurt","wounds":"Unhurt"}"""

/** [actor]'s turn waiting to be chosen, offering each of [choices] under its option's id. */
private fun aTurnOf(actor: String, vararg choices: Pair<String, String>): String =
    """{"kind":"framePushed","frame":{"kind":"waiting","decision":{"id":"turn-999-$actor","actor":"$actor","prompt":"What now?",""" +
        """"options":[${choices.joinToString(",") { (id, _) -> """{"id":"$id","label":"$id"}""" }}],""" +
        """"resume":{"kind":"dnd5.5e:turnOf","actor":"$actor","choices":[${choices.joinToString(",") { it.second }}]}}}},"""

/** The fighter's turn offering to cast Magic Missile, which the fighter doesn't know, at creatures picked next. */
private val MISSILES_AT_CREATURES_PICKED = aTurnOf(
    "player",
    "spell:srd52:spell/magic-missile|pick" to """{"is":"cast","spell":"srd52:spell/magic-missile","aim":{"is":"creatures","count":2}}""",
)

/** The fighter's turn offering to cast Thunderwave, which the fighter doesn't know, at an area aimed next. */
private val THUNDERWAVE_AIMED = aTurnOf(
    "player",
    "spell:srd52:spell/thunderwave|aim" to """{"is":"cast","spell":"srd52:spell/thunderwave","aim":{"is":"area"}}""",
)

/** The fighter's turn offering to cast Magic Missile, which the fighter doesn't know, at the first goblin. */
private val MISSILES_AT_THE_GOBLIN = aTurnOf(
    "player",
    "spell:srd52:spell/magic-missile|roadside:goblin-warrior-1" to
        """{"is":"cast","spell":"srd52:spell/magic-missile","aim":{"is":"at","target":$THE_GOBLIN,"looks":$UNHURT}}""",
)

/** The fighter's turn offering to move the mark of Hunter's Mark, which the fighter doesn't know, to the first goblin. */
private val HUNTERS_MARK_MOVED = aTurnOf(
    "player",
    "lasting:srd52:spell/hunter-s-mark|roadside:goblin-warrior-1" to
        """{"is":"moveMark","spell":"srd52:spell/hunter-s-mark","target":$THE_GOBLIN,"looks":$UNHURT}""",
)

/** The fighter aiming Thunderwave, which the fighter doesn't know, with nowhere to aim it but back. */
private const val AIMING_TO_TURN_BACK =
    """{"kind":"framePushed","frame":{"kind":"waiting","decision":{"id":"aim-999","actor":"player","prompt":"Where?",""" +
        """"options":[{"id":"back","label":"Choose something else"}],""" +
        """"resume":{"kind":"dnd5.5e:aimArea","actor":"player","spell":"srd52:spell/thunderwave","squares":[]}}}},"""

/** The first companion's turn, under the fighter's aiming, offering Wish, which it doesn't know, at the first goblin, or nothing. */
private val A_COMPANION_WISHING = aTurnOf(
    "companion-1",
    "spell:srd52:spell/wish|roadside:goblin-warrior-1" to
        """{"is":"cast","spell":"srd52:spell/wish","aim":{"is":"at","target":$THE_GOBLIN,"looks":$UNHURT}}""",
    "pass" to """{"is":"pass"}""",
) + AIMING_TO_TURN_BACK

/**
 * The third companion's turn, under the fighter's aiming, offering to move the mark of Wish, which it doesn't know, to
 * the first goblin, or nothing. Not the first companion's: it holds its own Hunter's Mark, so it weighs moving no mark.
 */
private val A_COMPANION_MOVING_A_MARK = aTurnOf(
    "companion-3",
    "lasting:srd52:spell/wish|roadside:goblin-warrior-1" to
        """{"is":"moveMark","spell":"srd52:spell/wish","target":$THE_GOBLIN,"looks":$UNHURT}""",
    "pass" to """{"is":"pass"}""",
) + AIMING_TO_TURN_BACK

/** The fighter picking the creatures Magic Missile, which the fighter doesn't know, strikes, with only a way back. */
private const val MISSILES_BEING_PICKED =
    """{"kind":"framePushed","frame":{"kind":"waiting","decision":{"id":"pick-999","actor":"player","prompt":"Whom?",""" +
        """"options":[{"id":"back","label":"Choose something else"}],"resume":{"kind":"dnd5.5e:pickTargets","actor":"player",""" +
        """"picking":{"is":"ofSpell","spell":"srd52:spell/magic-missile"},"candidates":[{"id":"roadside:goblin-warrior-1","hp":7}],""" +
        """"count":3,"darts":true,"picked":[]}}}},"""

/** The fighter asked which condition Blindness/Deafness leaves on a goblin the fight doesn't hold. */
private val A_CONDITION_FOR_NO_ONE = THE_CONDITION_ASKED.replace("roadside:goblin-warrior-1", "roadside:goblin-warrior-99")

/** What the rules' tactics suggest, asked as the bot asks, for the fight taken up waiting on [stacked]. */
private fun suggestedFor(stacked: String): Option.Id? = SuggestAnswerService(theFightWaitingOn(stacked), SeededDice(RngState.fromSeed("bot-0:bot")))

/** The goblin ambush with the fighter pregen, in the roadside fight, the fighter swapped with the first companion. */
private fun aFighterInTheRoadsideFight(): Session {
    val started = when (val opened = StartRunService(theDndAdventures(), NumberedSeeds("bot"), autosave = null)(GOBLIN_AMBUSH, emptyMap())) {
        is Started.Playing -> opened.session
        is Started.Refused -> error("Refused: ${opened.issues}")
    }
    return listOf("srd52:pregen/fighter", "0", "companion-1").fold(started) { session, option ->
        when (val answered = session.answer(Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason}")
        }
    }
}

/** The fighter's save with [stacked] pushed just under the last decision it waited on, loaded through the real store. */
private fun theFightLoadedWith(stacked: String): Restored {
    val store = FileSaveStore(Files.createTempDirectory("saves"))
    val name = SaveName(GOBLIN_AMBUSH, "roadside")
    val text = aFighterInTheRoadsideFight().saved().text
    val lastWait = text.lastIndexOf(A_WAIT_PUSHED)
    require(lastWait >= 0) { "The save waits on nothing" }
    store.write(name, SavedText(text.substring(0, lastWait) + stacked + text.substring(lastWait)), A_PLAYERS_CARD)
    return LoadRunService(theDndAdventures(), store)(name)
}

/** The fight taken up waiting on the condition the fighter is asked for. */
private fun theConditionAsked(): Session = theFightWaitingOn(THE_CONDITION_ASKED)

/** The fight taken up waiting on the decision [stacked] pushes last. */
private fun theFightWaitingOn(stacked: String): Session = when (val restored = theFightLoadedWith(stacked)) {
    is Restored.Playing -> restored.session
    Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> error("Not taken up: $restored")
}

class DamagedDndAnswerTest {
    @Test
    fun `a condition picked for a spell the fighter doesn't cast is refused through the session in the rules words`() {
        // Given
        val session = theConditionAsked()

        // When
        val actual = when (val answered = session.answer(Option.Id("Blinded"))) {
            is Answered.Refused -> answered.reason
            is Answered.Next -> answered.session
        }

        // Then
        assertEquals(THE_REFUSAL, actual)
    }

    @Test
    fun `a condition picked for a spell the fighter doesn't cast is refused by the answering use case in the rules words`() {
        // Given
        val session = theConditionAsked()

        // When
        val actual = when (val answered = AnswerDecisionService(autosave = null)(session, Option.Id("Deafened"))) {
            is Answered.Refused -> answered.reason
            is Answered.Next -> answered.session
        }

        // Then
        assertEquals(THE_REFUSAL, actual)
    }

    @Test
    fun `a condition given for a spell the fighter doesn't cast, stacked as work to do, is refused as unsettled when loaded`() {
        // Given
        val expected = listOf(Loaded.Finding.Unresumable(Resumption.Finding.Unsettled))

        // When
        val actual = when (val restored = theFightLoadedWith(THE_CONDITION_GIVEN)) {
            is Restored.Refused -> restored.findings
            is Restored.Playing, Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable -> error("Not refused: $restored")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile the fighter doesn't know, cast at creatures it picks, is refused as their picking is asked`() {
        // When
        val actual = answering(MISSILES_AT_CREATURES_PICKED, "spell:srd52:spell/magic-missile|pick")

        // Then
        assertEquals(Step.Refused.Unplayable("player knows no spell srd52:spell/magic-missile"), actual)
    }

    @Test
    fun `thunderwave the fighter doesn't know, cast at an area, is refused as its aiming is asked`() {
        // When
        val actual = answering(THUNDERWAVE_AIMED, "spell:srd52:spell/thunderwave|aim")

        // Then
        assertEquals(Step.Refused.Unplayable("player knows no spell srd52:spell/thunderwave"), actual)
    }

    @Test
    fun `magic missile the fighter doesn't know, cast at a goblin, is refused for what it costs`() {
        // When
        val actual = answering(MISSILES_AT_THE_GOBLIN, "spell:srd52:spell/magic-missile|roadside:goblin-warrior-1")

        // Then
        assertEquals(Step.Refused.Unplayable("player knows no spell srd52:spell/magic-missile"), actual)
    }

    @Test
    fun `a hunter's mark the fighter doesn't know, moved to a goblin, is refused`() {
        // When
        val actual = answering(HUNTERS_MARK_MOVED, "lasting:srd52:spell/hunter-s-mark|roadside:goblin-warrior-1")

        // Then
        assertEquals(Step.Refused.Unplayable("player knows no spell srd52:spell/hunter-s-mark"), actual)
    }

    @Test
    fun `a companion's turn offering a wish it doesn't know is refused as the policy weighs it`() {
        // When
        val actual = answering(A_COMPANION_WISHING, "back")

        // Then
        assertEquals(Step.Refused.Unplayable("companion-1 knows no spell srd52:spell/wish"), actual)
    }

    @Test
    fun `a companion's turn offering to move a mark it doesn't know is refused as the policy weighs it`() {
        // When
        val actual = answering(A_COMPANION_MOVING_A_MARK, "back")

        // Then
        assertEquals(Step.Refused.Unplayable("companion-3 knows no spell srd52:spell/wish"), actual)
    }

    @Test
    fun `the fighter's own turn in the fight, undamaged, gets a suggestion`() {
        // When
        val actual = SuggestAnswerService(aFighterInTheRoadsideFight(), SeededDice(RngState.fromSeed("bot-0:bot")))

        // Then
        assertNotNull(actual)
    }

    @Test
    fun `a condition asked for a spell the fighter doesn't cast gets no suggestion`() {
        // When
        val actual = suggestedFor(THE_CONDITION_ASKED)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a turn offering magic missile the fighter doesn't know, at a goblin, gets no suggestion`() {
        // When
        val actual = suggestedFor(MISSILES_AT_THE_GOBLIN)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a turn offering to move a hunter's mark the fighter doesn't know gets no suggestion`() {
        // When
        val actual = suggestedFor(HUNTERS_MARK_MOVED)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a turn offering thunderwave the fighter doesn't know, at an area, gets no suggestion`() {
        // When
        val actual = suggestedFor(THUNDERWAVE_AIMED)

        // Then
        assertNull(actual)
    }

    @Test
    fun `aiming thunderwave the fighter doesn't know gets no suggestion`() {
        // When
        val actual = suggestedFor(AIMING_TO_TURN_BACK)

        // Then
        assertNull(actual)
    }

    @Test
    fun `picking whom magic missile the fighter doesn't know strikes gets no suggestion`() {
        // When
        val actual = suggestedFor(MISSILES_BEING_PICKED)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a condition asked for a goblin the fight doesn't hold is a fault, and escapes the suggestion`() {
        // When
        val actual = assertFailsWith<NoSuchElementException> { suggestedFor(A_CONDITION_FOR_NO_ONE) }.message.orEmpty()

        // Then
        assertContains(actual, "roadside:goblin-warrior-99")
    }
}
