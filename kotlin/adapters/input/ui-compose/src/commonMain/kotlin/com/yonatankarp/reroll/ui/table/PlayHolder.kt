package com.yonatankarp.reroll.ui.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.kernel.decision.Option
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
import kotlin.time.Clock

/**
 * Holds the [screen] of a run of [adventure], begun as [opening] says through [cases]: started or loaded, each answer
 * given and the run kept under the adventure's autosave after it, saved when the player asks, under the time [clock]
 * says, started again, and the scene's painting, or else the adventure's cover (the cover alone for an adventure that
 * cannot be played or a save that cannot be loaded), read; each in [scope], on [worker], off the thread that draws.
 * Nothing of the run is kept here but the session the game gave last. While the game works on one thing a second is
 * not asked, so a double press answers once. It is a ViewModel, kept by its navigation entry, and its fields beside the
 * screen are only read and changed on the thread [scope] works on, as the screen is.
 */
class PlayHolder(
    private val adventure: AdventureCard,
    private val opening: Opening,
    private val cases: RunCases,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val clock: Clock = Clock.System,
) : ViewModel(scope), PlayIntents {
    private val shown = MutableStateFlow(PlayScreen(adventure))
    private var session: Session? = null
    private var working = false
    private var painted: PicturePath? = null

    val screen: StateFlow<PlayScreen> = shown.asStateFlow()

    init {
        work { begin() }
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

    // A run that never began is begun again as it was meant to; one that did is started afresh with its own options.
    override fun playAgain() = work {
        val now = session ?: return@work begin()
        restartFrom(now)
    }

    override fun openParty() {
        if (shown.value.page?.party?.isNotEmpty() == true) shown.update { it.copy(open = PlayScreen.Open.Party) }
    }

    override fun save() {
        val now = session ?: return
        if (!shown.value.underWay || shown.value.open != null) return
        work {
            val saved = withContext(worker) { cases.saveRun(now, clock.now().toString()) }
            shown.update { screen ->
                when (saved) {
                    Saved.Kept -> screen.copy(kept = true, note = PlayScreen.Note.Saved)
                    Saved.NameTooLong -> screen.copy(note = PlayScreen.Note.NotSaved("Its name is too long to keep."))
                    is Saved.NotKept -> screen.copy(note = PlayScreen.Note.NotSaved(saved.said))
                }
            }
        }
    }

    override fun restart() {
        if (shown.value.underWay && shown.value.open == null) shown.update { it.copy(open = PlayScreen.Open.Restarting) }
    }

    override fun startAgain() {
        if (shown.value.open != PlayScreen.Open.Restarting) return
        shown.update { it.copy(open = null) }
        val now = session ?: return
        work { restartFrom(now) }
    }

    override fun close() {
        shown.update { it.copy(open = null) }
    }

    /** Asks whether to leave the adventure for the menu. */
    fun leave() {
        shown.update { it.copy(open = PlayScreen.Open.Leaving) }
    }

    private suspend fun begin() {
        when (opening) {
            is Opening.New -> started(withContext(worker) { cases.startRun(adventure.id, opening.settings) })
            is Opening.Load -> when (val restored = withContext(worker) { cases.loadRun(opening.name) }) {
                is Restored.Playing -> show(restored.session, kept = true)
                Restored.NoSuchSave -> unloaded("This save is no longer there.")
                is Restored.NotRead -> unloaded("This save can't be read: ${restored.said}")
                is Restored.Unplayable -> unloaded("This save's adventure can't be played: something in its files is wrong.")
                is Restored.Refused -> unloaded("This save can't be taken up again: it doesn't fit its adventure as it is now.")
            }
        }
    }

    private suspend fun restartFrom(run: Session) {
        started(withContext(worker) { cases.restartRun(run) })
    }

    private suspend fun started(started: Started) {
        when (started) {
            is Started.Playing -> show(started.session, kept = false)
            is Started.Refused -> {
                val cover = cover()
                shown.update { it.copy(run = PlayScreen.Run.Refused, picture = cover) }
            }
        }
    }

    private suspend fun unloaded(why: String) {
        val cover = cover()
        shown.update { it.copy(run = PlayScreen.Run.Unloaded(why), picture = cover) }
    }

    private suspend fun cover() = adventure.cover?.let { withContext(worker) { cases.readPicture.bitmap(it) } }

    // The run is kept under its adventure's autosave as each answer is shown, in the same work, so the player's next
    // press waits for it and leaving after an answer never loses it.
    private fun answer(option: Option.Id) = work {
        val now = session ?: return@work
        when (val answered = withContext(worker) { cases.answerDecision(now, option) }) {
            is Answered.Next -> {
                val autosaved = withContext(worker) { cases.autosave(answered.session) }
                show(answered.session, kept = autosaved == Saved.Kept)
            }
            is Answered.Refused -> shown.update { it.copy(refusal = answered.reason.said) }
        }
    }

    // The page is read on the worker too: the choices that end early are found by trying each. A new painting is read
    // before the page is shown, so a scene's words and its painting arrive together.
    private suspend fun show(next: Session, kept: Boolean) {
        session = next
        val page = withContext(worker) { Page.of(next) }
        val path = next.picture ?: adventure.cover
        val picture = if (path == painted) shown.value.picture else path?.let { withContext(worker) { cases.readPicture.bitmap(it) } }
        painted = path
        // A question about a choice of the page before is put away with it; the party's drawer and the questions of
        // leaving and starting again stay.
        shown.update { screen ->
            screen.copy(
                run = PlayScreen.Run.Playing(page), picture = picture, refusal = null, kept = kept, note = null,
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
