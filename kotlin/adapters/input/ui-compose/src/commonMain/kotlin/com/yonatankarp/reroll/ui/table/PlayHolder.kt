package com.yonatankarp.reroll.ui.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.StartRun
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.application.port.input.play.AnswerDecision
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.ui.frame.bitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds the [screen] of a run of [adventure] with the options [settings] chose: started through [startRun], each
 * answer given through [answerDecision], and the scene's painting, or else the adventure's cover (the cover alone for
 * an adventure that cannot be played), read through [readPicture]; each in [scope], on [worker], off the thread that
 * draws. Nothing of the run is kept here but the session the game gave last. While the game works on one thing a
 * second is not asked, so a double press answers once. It is a ViewModel, kept by its navigation entry, and its fields
 * beside the screen are only read and changed on the thread [scope] works on, as the screen is.
 */
class PlayHolder(
    private val adventure: AdventureCard,
    private val settings: Map<SystemSetting.Id, Option.Id>,
    private val startRun: StartRun,
    private val answerDecision: AnswerDecision,
    private val readPicture: ReadPicture,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope), PlayIntents {
    private val shown = MutableStateFlow(PlayScreen(adventure))
    private var session: Session? = null
    private var working = false
    private var painted: PicturePath? = null

    val screen: StateFlow<PlayScreen> = shown.asStateFlow()

    init {
        begin()
    }

    /**
     * Takes [choice]: answered at once, or, when it ends the adventure while another choice carries it on, put to the
     * player first. Nothing is taken while anything is open over the page (a question, the party's drawer) or the game
     * works on an answer, whether the choice was pressed or picked by its key, and a choice the page shown does not
     * offer, as one pressed on the page before, is never taken.
     */
    override fun choose(choice: ChoiceGroup.Choice) {
        val screen = shown.value
        val page = screen.page ?: return
        when {
            working || choice !in page.numbered || screen.open != null -> Unit
            choice.option in page.endsEarly -> shown.update { it.copy(open = PlayScreen.Open.EndingEarly(choice)) }
            else -> answer(choice.option)
        }
    }

    override fun endHere() {
        val open = shown.value.open
        if (open !is PlayScreen.Open.EndingEarly) return
        shown.update { it.copy(open = null) }
        answer(open.choice.option)
    }

    override fun playAgain() {
        begin()
    }

    override fun openParty() {
        if (shown.value.page?.party?.isNotEmpty() == true) shown.update { it.copy(open = PlayScreen.Open.Party) }
    }

    override fun close() {
        shown.update { it.copy(open = null) }
    }

    /** Asks whether to leave the adventure for the menu. */
    fun leave() {
        shown.update { it.copy(open = PlayScreen.Open.Leaving) }
    }

    private fun begin() = work {
        when (val started = withContext(worker) { startRun(adventure.id, settings) }) {
            is Started.Playing -> show(started.session)
            is Started.Refused -> {
                val cover = adventure.cover?.let { withContext(worker) { readPicture.bitmap(it) } }
                shown.update { it.copy(run = PlayScreen.Run.Refused, picture = cover) }
            }
        }
    }

    private fun answer(option: Option.Id) = work {
        val now = session ?: return@work
        when (val answered = withContext(worker) { answerDecision(now, option) }) {
            is Answered.Next -> show(answered.session)
            is Answered.Refused -> shown.update { it.copy(refusal = answered.reason.said) }
        }
    }

    // The page is read on the worker too: the choices that end early are found by trying each. A new painting is read
    // before the page is shown, so a scene's words and its painting arrive together.
    private suspend fun show(next: Session) {
        session = next
        val page = withContext(worker) { Page.of(next) }
        val path = next.picture ?: adventure.cover
        val picture = if (path == painted) shown.value.picture else path?.let { withContext(worker) { readPicture.bitmap(it) } }
        painted = path
        // A question about the page before is put away with it; the party's drawer and the question of leaving stay.
        shown.update { screen ->
            screen.copy(
                run = PlayScreen.Run.Playing(page), picture = picture, refusal = null,
                open = screen.open.takeUnless { it is PlayScreen.Open.EndingEarly },
            )
        }
    }

    private fun work(job: suspend () -> Unit) {
        if (working) return
        working = true
        viewModelScope.launch {
            try {
                job()
            } finally {
                working = false
            }
        }
    }
}
