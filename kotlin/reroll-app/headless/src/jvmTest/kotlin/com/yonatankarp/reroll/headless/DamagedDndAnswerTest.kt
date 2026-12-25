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
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.turn.Step
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

// A D&D goblin ambush saved in its first fight, its log then changed to stack a question the fighter could never be
// asked: which condition a spell the fighter doesn't cast leaves on a goblin. Folding it asks the rules nothing, so it
// is taken up as playing; answering it is refused as a damaged save's answer is, never thrown while the frames settle.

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

/** The rules' refusal of the condition given from a spell the fighter doesn't cast. */
private val THE_REFUSAL: Step.Refused = Step.Refused.Unplayable("player casts no spell srd52:spell/blindness-deafness")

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
private fun theConditionAsked(): Session = when (val restored = theFightLoadedWith(THE_CONDITION_ASKED)) {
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
}
