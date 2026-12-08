package com.yonatankarp.reroll.ui.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.audio.Accompanist
import com.yonatankarp.reroll.ui.frame.CANT_LOAD
import com.yonatankarp.reroll.ui.frame.CANT_OPEN
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.bitmap
import com.yonatankarp.reroll.ui.moment.ShopTab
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
 * not asked, so a double press answers once; but a save, or a start again the player was asked about, pressed while
 * the game works on an answer waits for it and is done once it is, a later such press taking the place of an earlier
 * one. An autosave that fails is told until a save is kept. The journal's leads count as seen once they are put away,
 * by another tab or by closing the journal, so the clues found since are marked as new. Each session shown is followed
 * by [accompanist], if the game is heard, told whether the run was just begun, and told when the run is left, as the
 * holder is cleared. It is a ViewModel, kept by its navigation entry, and its
 * fields beside the screen are only read and changed on the thread [scope] works on, as the screen is.
 */
class PlayHolder(
    private val adventure: AdventureCard,
    private val opening: Opening,
    private val cases: RunCases,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
    private val clock: Clock = Clock.System,
    private val accompanist: Accompanist? = null,
) : ViewModel(scope), PlayIntents {
    private val shown = MutableStateFlow(PlayScreen(adventure))
    private var session: Session? = null
    private var working = false
    private var answering = false
    private var waiting: (suspend () -> Unit)? = null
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

    /**
     * Gives [option] when the page shown draws it outside the numbered choices, as a ware, a stall's way out or a pick,
     * and nothing is open over the page but, for a pick, its own details, which it puts away; never while the game works
     * on an answer.
     */
    override fun give(option: Option.Id) {
        val screen = shown.value
        val page = screen.page ?: return
        val free = when (val open = screen.open) {
            null -> true
            is PlayScreen.Open.Details -> open.choice.option == option
            PlayScreen.Open.Party, PlayScreen.Open.Journal, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.EndingEarly -> false
        }
        if (working || !free || option !in page.answers) return
        shown.update { it.copy(open = null) }
        answer(option)
    }

    override fun showWares(tab: ShopTab) {
        if (shown.value.page?.shop != null) shown.update { it.copy(wares = tab) }
    }

    // A pick's details open in place of a drawer, as one drawer at a time is open, never over a question.
    override fun openDetails(choice: Creation.Choice) {
        val screen = shown.value
        if (choice !in screen.page?.levelUp?.choices.orEmpty()) return
        when (screen.open) {
            null, PlayScreen.Open.Party, PlayScreen.Open.Journal, is PlayScreen.Open.Details ->
                shown.update { it.leavingLeads().copy(open = PlayScreen.Open.Details(choice)) }
            PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.EndingEarly -> Unit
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

    // The party's drawer opens in the journal's place, as one drawer at a time is open, never over a question.
    override fun toggleParty() {
        val screen = shown.value
        when (screen.open) {
            PlayScreen.Open.Party -> close()
            null, PlayScreen.Open.Journal, is PlayScreen.Open.Details ->
                if (screen.page?.party?.isNotEmpty() == true) shown.update { it.leavingLeads().copy(open = PlayScreen.Open.Party) }
            PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.EndingEarly -> Unit
        }
    }

    // The journal opens over the party's drawer in its place, as one drawer at a time is open, never over a question.
    override fun toggleJournal() {
        val screen = shown.value
        when (screen.open) {
            PlayScreen.Open.Journal -> close()
            null, PlayScreen.Open.Party, is PlayScreen.Open.Details -> if (screen.page != null) shown.update { it.copy(open = PlayScreen.Open.Journal) }
            PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.EndingEarly -> Unit
        }
    }

    override fun showTab(tab: PlayScreen.JournalTab) {
        if (shown.value.open != PlayScreen.Open.Journal) return
        shown.update { it.leavingLeads().copy(tab = tab) }
    }

    // The run saved is the one shown once any answer worked on is, and none once its story has ended; a drawer open
    // over the page stays open.
    override fun save() {
        if (session == null || !shown.value.underWay || shown.value.asking) return
        afterAnswer {
            val now = session ?: return@afterAnswer
            if (!shown.value.underWay) return@afterAnswer
            val saved = withContext(worker) { cases.saveRun(now, clock.now().toString()) }
            shown.update { screen ->
                when (val why = saved.why) {
                    null -> screen.copy(kept = true, note = PlayScreen.Note.Saved)
                    else -> screen.copy(note = PlayScreen.Note.NotSaved(why))
                }
            }
        }
    }

    // Asked in place of a drawer open over the page.
    override fun restart() {
        if (shown.value.underWay && !shown.value.asking) shown.update { it.leavingLeads().copy(open = PlayScreen.Open.Restarting) }
    }

    override fun startAgain() {
        if (shown.value.open != PlayScreen.Open.Restarting) return
        shown.update { it.copy(open = null) }
        afterAnswer { session?.let { restartFrom(it) } }
    }

    override fun close() {
        shown.update { it.leavingLeads().copy(open = null) }
    }

    override fun onCleared() {
        accompanist?.leave()
    }

    /** Asks whether to leave the adventure for the menu. */
    fun leave() {
        shown.update { it.copy(open = PlayScreen.Open.Leaving) }
    }

    private suspend fun begin() {
        when (opening) {
            is Opening.New -> started(withContext(worker) { cases.startRun(adventure.id, opening.settings) })
            is Opening.Load -> when (val restored = withContext(worker) { cases.loadRun(opening.name) }) {
                is Restored.Playing -> show(restored.session, kept = true, begun = true)
                Restored.NoSuchSave -> refused(Notice("This save is no longer there."))
                is Restored.NotRead -> refused(Notice(CANT_LOAD, listOf(restored.said)))
                is Restored.Unplayable -> refused(Notice(CANT_OPEN, restored.issues.map(Issue::toString)))
                is Restored.Refused -> refused(Notice(CANT_LOAD, restored.findings.map(Loaded.Finding::said)))
            }
        }
    }

    private suspend fun restartFrom(run: Session) {
        started(withContext(worker) { cases.restartRun(run) })
    }

    private suspend fun started(started: Started) {
        when (started) {
            is Started.Playing -> show(started.session, kept = false, begun = true)
            is Started.Refused -> refused(Notice(CANT_OPEN, started.issues.map(Issue::toString)))
        }
    }

    private suspend fun refused(notice: Notice) {
        val cover = cover()
        shown.update { it.copy(run = PlayScreen.Run.Refused(notice), picture = cover) }
    }

    private suspend fun cover() = adventure.cover?.let { withContext(worker) { cases.readPicture.bitmap(it) } }

    // The run is kept under its autosave as each answer is shown, in the same work, so the player's next press waits
    // for it and leaving after an answer never loses it.
    private fun answer(option: Option.Id) {
        if (working) return
        answering = true
        work {
            try {
                val now = session ?: return@work
                when (val answered = withContext(worker) { cases.answerDecision(now, option) }) {
                    is Answered.Next -> {
                        val why = withContext(worker) { cases.autosave(answered.session) }.why
                        show(answered.session, kept = why == null, note = why?.let(PlayScreen.Note::AutosaveFailed))
                    }
                    is Answered.Refused -> shown.update { it.copy(refusal = answered.reason.said) }
                }
            } finally {
                answering = false
            }
        }
    }

    // The page is read on the worker too: the choices that end early are found by trying each. A new painting is read
    // before the page is shown, so a scene's words and its painting arrive together. The leads of a run just begun, or
    // taken up again, are no news.
    private suspend fun show(next: Session, kept: Boolean, note: PlayScreen.Note? = null, begun: Boolean = false) {
        session = next
        val page = withContext(worker) { Page.of(next) }
        val path = next.picture ?: adventure.cover
        val picture = if (path == painted) shown.value.picture else path?.let { withContext(worker) { cases.readPicture.bitmap(it) } }
        painted = path
        accompanist?.follow(next, begun)
        // A question about a choice of the page before is put away with it; the drawers and the questions of leaving and
        // starting again stay. A stall just opened shows what is for sale.
        shown.update { screen ->
            screen.copy(
                run = PlayScreen.Run.Playing(page), picture = picture, refusal = null, kept = kept, note = note,
                open = screen.open.takeUnless { it is PlayScreen.Open.EndingEarly },
                wares = if (screen.page?.shop == null) ShopTab.Buy else screen.wares,
                leadsSeen = if (begun) next.inputs.size else screen.leadsSeen,
            )
        }
    }

    // Only an answer is waited for: a press while anything else is worked on, such as a second Save while the first
    // is written, is not taken, so it is done once.
    private fun afterAnswer(job: suspend () -> Unit) {
        if (answering) waiting = job else work(job)
    }

    private fun work(job: suspend () -> Unit) {
        if (working) return
        working = true
        viewModelScope.launch {
            try {
                job()
            } finally {
                working = false
                waiting?.let { next ->
                    waiting = null
                    work(next)
                }
            }
        }
    }

    /** This screen once the journal's leads, if shown, are put away: every clue found so far has been seen. */
    private fun PlayScreen.leavingLeads(): PlayScreen =
        if (open == PlayScreen.Open.Journal && tab == PlayScreen.JournalTab.Leads) copy(leadsSeen = session?.inputs?.size ?: leadsSeen) else this

    /** Why the run was not kept, in the words the player is told, or none when it was. */
    private val Saved.why: String?
        get() = when (this) {
            Saved.Kept -> null
            Saved.NameTooLong -> "Its name is too long to keep."
            is Saved.NotKept -> said
        }
}
