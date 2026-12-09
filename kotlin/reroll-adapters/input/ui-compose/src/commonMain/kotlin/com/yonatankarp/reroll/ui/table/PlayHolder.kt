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
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.audio.Accompanist
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.creation.answers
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
 * by another tab or by closing the journal, so the clues found since are marked as new. An answer a sheet's row gives
 * is taken like a choice, from the party's drawer while the page offers it. Each session shown is followed
 * by [accompanist], if the game is heard, told whether the run was just begun, and told when the run is left, as the
 * holder is cleared. A press while a character is made is answered as a choice is, and where the player looks among
 * the ways in, and a pick's details, are kept until the next session is shown. It is a ViewModel, kept by its navigation entry, and its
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
     * works on an answer, whether the choice was pressed, picked by its key, or given by a ware or a level's pick, and
     * a choice the page shown does not offer, as one pressed on the page before, is never taken. The one exception is a
     * pick's details: while they are open, that pick alone is taken, which puts them away.
     */
    override fun choose(choice: ChoiceGroup.Choice) {
        val screen = shown.value
        val page = screen.page ?: return
        val free = when (val open = screen.open) {
            null -> true
            is PlayScreen.Open.Details -> open.choice.option == choice.option
            PlayScreen.Open.Party, PlayScreen.Open.Journal, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting,
            is PlayScreen.Open.EndingEarly -> false
        }
        when {
            working || !page.offers(choice) || !free -> Unit
            choice.option in page.endsEarly -> shown.update { it.copy(open = PlayScreen.Open.EndingEarly(choice)) }
            else -> {
                if (screen.open != null) shown.update { it.copy(open = null) }
                answer(choice.option)
            }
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

    // A press of the step of making a hero shown is given as a choice is, and only an answer that step draws, so one
    // meant for the step before is never given; any other step's options are taken by [choose] alone, which asks before
    // one that ends the adventure early. Nothing is given while anything is open over the page but a pick's details,
    // and then only that pick, pressed on its own card beside them, which puts them away.
    override fun pick(option: Option.Id) {
        val screen = shown.value
        val creation = screen.page?.making ?: return
        val open = screen.open
        val taken = when (open) {
            null -> true
            is PlayScreen.Open.Details -> open.choice.option == option
            PlayScreen.Open.Party, PlayScreen.Open.Journal, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting,
            is PlayScreen.Open.EndingEarly -> false
        }
        if (!taken || option !in creation.answers) return
        if (open != null) shown.update { it.copy(open = null) }
        answer(option)
    }

    override fun lookAt(making: Making) {
        shown.update { it.copy(making = making) }
    }

    // One drawer at a time is open, never over a question.
    override fun showDetails(choice: Creation.Choice) {
        if (shown.value.open == null) shown.update { it.copy(open = PlayScreen.Open.Details(choice)) }
    }

    override fun showWares(tab: ShopTab) {
        if (shown.value.page?.shop != null) shown.update { it.copy(wares = tab) }
    }

    override fun close() {
        shown.update { it.leavingLeads().copy(open = null) }
    }

    override fun showSheet(actor: ActorId) {
        if (shown.value.open == PlayScreen.Open.Party) shown.update { it.copy(sheet = actor) }
    }

    // Taken only from the open drawer of the page shown, and only while the decision offers it, so a press meant for
    // the page before is never given; the drawer stays open over the page the answer brings.
    override fun giveAnswer(answer: Sheet.Answer) {
        val screen = shown.value
        val page = screen.page ?: return
        if (screen.open == PlayScreen.Open.Party && answer in page.offered) answer(answer.option)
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
        // A question about a choice of the page before, or the details of a pick, is put away with it; the drawers and the
        // questions of leaving and starting again stay. A character's making shows every way in again, and a stall
        // keeps its tab while it stays open, Buy again once it is left.
        shown.update { screen ->
            screen.copy(
                run = PlayScreen.Run.Playing(page), picture = picture, refusal = null, kept = kept, note = note,
                open = screen.open.takeUnless { it is PlayScreen.Open.EndingEarly || it is PlayScreen.Open.Details },
                making = Making.AllWaysIn,
                wares = if (page.shop == null) ShopTab.Buy else screen.wares,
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
