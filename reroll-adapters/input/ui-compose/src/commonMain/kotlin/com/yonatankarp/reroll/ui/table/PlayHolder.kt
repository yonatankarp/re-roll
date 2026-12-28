package com.yonatankarp.reroll.ui.table

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.application.port.input.library.readAloudBeyond
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.shown.ChapterOpening
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.ui.audio.Accompanist
import com.yonatankarp.reroll.ui.board.shorterWay
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.creation.answers
import com.yonatankarp.reroll.ui.dice.thrownBetween
import com.yonatankarp.reroll.ui.frame.CANT_LOAD
import com.yonatankarp.reroll.ui.frame.CANT_OPEN
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.PictureCache
import com.yonatankarp.reroll.ui.frame.told
import com.yonatankarp.reroll.ui.moment.ShopTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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
 * cannot be played or a save that cannot be loaded), decoded through [pictures]; each in [scope], on [worker], off the thread that draws.
 * Nothing of the run is kept here but the session the game gave last. While the game works on one thing a second is
 * not asked, so a double press answers once; but a save, or a start again the player was asked about, pressed while
 * the game works on an answer waits for it and is done once it is, a later such press taking the place of an earlier
 * one. An autosave that fails is told until a save is kept. The journal's leads count as seen once they are put away,
 * by another tab or by closing the journal, so the clues found since are marked as new. An answer a sheet's row gives
 * is taken like a choice, from the party's drawer while the page offers it. Each session shown is followed
 * by [accompanist], if the game is heard, told whether the run was just begun, and told when the run is left, as the
 * holder is cleared. A press while a character is made is answered as a choice is, and where the player looks among
 * the ways in, and a pick's details, are kept until the next session is shown. The last answer is taken back as the
 * session allows, and the run kept under its autosave after it, as after an answer; a rest the camp offers is taken as
 * a choice is. One drawer, the bar's Menu, the phone's More or the camp is open at a time. Work that runs long shows
 * the screen busy, and what a use case throws is told rather than left to end the game. What the books a scene links
 * mark to be read aloud is read once for its sections, as the scene is first shown. It is a ViewModel, kept by its navigation entry, and its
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
    private val pictures: PictureCache,
) : ViewModel(scope), PlayIntents {
    private val shown = MutableStateFlow(PlayScreen(adventure))
    private var session: Session? = null
    private var doing: Work = Work.Idle

    /** Whether the game works on anything, so a press is not taken. */
    private val working: Boolean
        get() = when (doing) {
            Work.Idle -> false
            Work.Other, Work.Answer, is Work.AnswerThen -> true
        }
    private var painted: PicturePath? = null

    // What each scene's sections mark to be read aloud, read once for those sections, so an answer that stays in the
    // scene reads nothing again.
    private val readAloud = mutableMapOf<List<BookSection>, List<String>>()

    // The kinds of foe the party has seen in the run shown: the screen's alone, never the run's or a save's.
    private var seen: Set<Combat.Fighter.Kind> = emptySet()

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
        when {
            working || !page.offers(choice) || !screen.takes(choice.option) -> Unit
            choice.option in page.endsEarly -> shown.update { it.copy(open = PlayScreen.Open.EndingEarly(choice)) }
            else -> {
                if (screen.open != null) shown.update { it.copy(open = null) }
                answer(listOf(choice.option))
            }
        }
    }

    // A square, or the shorter way to it, is taken only with nothing open over the page, its first answer one the page offers and none that ends
    // the adventure, which is only ever asked about first.
    override fun walk(spot: Combat.Board.Spot) {
        val screen = shown.value
        val page = screen.page ?: return
        val first = spot.answers.first()
        val offered = page.combat?.board?.spots.orEmpty().any { it == spot || it.shorterWay == spot } && page.choiceOf(first) != null && first !in page.endsEarly
        if (working || screen.open != null || !offered) return
        answer(spot.answers)
    }

    // Only a view of the page's choices: nothing is answered, so it is taken whatever the game is working on.
    override fun pickFighter(fighter: ActorId?) {
        val found = shown.value.page?.combat?.fighters?.firstOrNull { it.id == fighter }
        val picks = found != null && (found.aimedAt.isNotEmpty() || found.whyNot != null)
        // A fighter picked on the board shown alone brings the page back, its actions narrowed.
        shown.update { it.copy(picked = fighter.takeIf { picks }, mapped = it.mapped && !picks) }
    }

    // Only the screen's dice: nothing is answered, so they are put away whatever the game is working on.
    override fun putAwayTheDice() {
        shown.update { it.copy(thrown = emptyList()) }
    }

    // Only the screen's cues, as the dice are.
    override fun putAwayTheCues() {
        shown.update { it.copy(cues = emptyList(), held = null, playing = null) }
    }

    // Only a sound, so it is heard whatever the game is working on; a cue begun again, by a board drawn again, is not heard again.
    override fun beginCue(place: Int) {
        var begun: Cue? = null
        shown.update { screen ->
            begun = screen.cues.getOrNull(place)?.takeIf { place > (screen.playing ?: -1) }
            if (begun == null) screen else screen.copy(playing = place)
        }
        begun?.let { accompanist?.cue(it) }
    }

    // Only the screen's plate, as the dice are.
    override fun putAwayTheChapter() {
        shown.update { it.copy(chapter = null) }
    }

    override fun putAwayTheSight() {
        shown.update { it.copy(sighted = emptyList()) }
    }

    override fun endHere() {
        val open = shown.value.open
        if (open !is PlayScreen.Open.EndingEarly) return
        shown.update { it.copy(open = null) }
        answer(listOf(open.choice.option))
    }

    // A run that never began is begun again as it was meant to; one that did is started afresh with its own options.
    override fun playAgain() = work {
        val now = session ?: return@work begin()
        restartFrom(now)
    }

    override fun toggleParty() = toggle(PlayScreen.Open.Party, shown.value.page?.party?.isNotEmpty() == true)

    override fun toggleJournal() = toggle(PlayScreen.Open.Journal, shown.value.page != null)

    override fun toggleFromTheBook() = toggle(PlayScreen.Open.FromTheBook, shown.value.fromTheBook.isNotEmpty())

    override fun camp() = toggle(PlayScreen.Open.Camp, shown.value.page != null)

    override fun toggleMenu() = toggle(PlayScreen.Open.Menu, opens = true)

    override fun toggleMore() = toggle(PlayScreen.Open.More, shown.value.page != null)

    // Only a rest the camp open offers is taken, so a press meant for the camp before is never given.
    override fun takeRest(rest: ChoiceGroup.Choice) {
        val screen = shown.value
        if (screen.open != PlayScreen.Open.Camp || rest !in screen.page?.rests.orEmpty() || working) return
        shown.update { it.copy(open = null) }
        answer(listOf(rest.option))
    }

    // Asked of the session itself, so a choice that cannot be taken back is told why. The Menu or More it was pressed
    // from is put away, so what comes of it is in view; anything else open stays.
    override fun undo() {
        val now = session ?: return
        if (shown.value.asking || working) return
        leaveTheBarsMenus()
        work {
            when (val undone = withContext(worker) { cases.undoAnswer(now) }) {
                is Undone.Back -> show(
                    undone.session, kept = undone.autosaved == Saved.Kept,
                    note = undone.autosaved?.why?.let(PlayScreen.Note::AutosaveFailed) ?: PlayScreen.Note.Undone,
                )
                is Undone.Refused -> shown.update { it.copy(refusal = undone.reason.said) }
            }
        }
    }

    override fun pickPin(scene: Scene.Id) {
        shown.update { it.copy(pin = scene.takeUnless { chosen -> chosen == it.pin }) }
    }

    override fun showTab(tab: PlayScreen.JournalTab) {
        if (shown.value.open != PlayScreen.Open.Journal) return
        shown.update { it.leavingLeads().copy(tab = tab) }
    }

    // The run saved is the one shown once any answer worked on is, and none once its story has ended; a drawer open
    // over the page stays open, but the More it was pressed from is put away, so "Saved" is in view.
    override fun save() {
        if (session == null || !shown.value.underWay || shown.value.asking) return
        leaveTheBarsMenus()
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
        if (!screen.takes(option) || option !in creation.answers) return
        if (screen.open != null) shown.update { it.copy(open = null) }
        // A name typed and not yet given is given first, so a step gone to along the bar never loses it.
        answer(listOfNotNull(creation.name?.let { named(it, screen.typed) }, option))
    }

    // The name is given as its decision takes typed text, the asked prefix before it, trimmed; whether the hero may go
    // by it is the decision's to say. The way on after it is given only where the step shows it, to the session the
    // name brings, which takes it or says why not; nothing is given while anything is open over the page.
    override fun name(text: String, then: Option.Id?) {
        val screen = shown.value
        val creation = screen.page?.making ?: return
        val asked = creation.name ?: return
        if (screen.open != null) return
        val given = listOfNotNull(named(asked, text), then?.takeIf { it in creation.answers })
        if (given.isNotEmpty()) answer(given)
    }

    // The answer giving [text] as the name [asked] for, trimmed after its prefix; none for no text, an empty one or the
    // name the hero goes by already.
    private fun named(asked: Creation.Name, text: String?): Option.Id? {
        val typed = text?.trim() ?: return null
        return Option.Id("${asked.prefix}$typed").takeIf { typed.isNotEmpty() && typed != asked.value }
    }

    override fun type(text: String) {
        if (shown.value.page?.making?.name != null) shown.update { it.copy(typed = text) }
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
        shown.update { it.leavingLeads().copy(open = null, mapped = false) }
    }

    // Only a view of the fight: nothing is answered, so it is shown whatever the game is working on, but never over a question.
    override fun showMap() {
        val screen = shown.value
        if (screen.page?.combat == null || screen.asking) return
        shown.update { it.leavingLeads().copy(open = null, mapped = true) }
    }

    override fun showSheet(actor: ActorId) {
        if (shown.value.open == PlayScreen.Open.Party) shown.update { it.copy(sheet = actor) }
    }

    // Taken only from the open drawer of the page shown, and only while the decision offers it, so a press meant for
    // the page before is never given; the drawer stays open over the page the answer brings.
    override fun giveAnswer(answer: Sheet.Answer) {
        val screen = shown.value
        val page = screen.page ?: return
        if (screen.open == PlayScreen.Open.Party && answer in page.offered) answer(listOf(answer.option))
    }

    override fun onCleared() {
        accompanist?.leave(session)
    }

    /**
     * The run as the game gave it last, to mark its autosave among the saved games, which are opened over it: the
     * bar's Menu or More is put away, so the run is found as it was left when the player comes back.
     */
    fun toTheSaves(): Session? {
        leaveTheBarsMenus()
        return session
    }

    /** Asks whether to leave the adventure for the menu, in the place of a drawer or the bar's Menu open over the page. */
    fun leave() {
        shown.update { it.copy(open = PlayScreen.Open.Leaving) }
    }

    private suspend fun begin() {
        when (opening) {
            is Opening.New -> started(withContext(worker) { cases.startRun(adventure.id, opening.settings) })
            is Opening.Load -> when (val restored = withContext(worker) { cases.loadRun(opening.name) }) {
                // Told once: the next answer, save or undo shows its own note in its place.
                is Restored.Playing -> show(restored.session, kept = true, begun = true, note = restored.changedNote)
                // Neither can come out otherwise when tried again.
                Restored.NoSuchSave -> refused(Notice("This save is no longer there."), retries = false)
                is Restored.NotRead -> refused(Notice(CANT_LOAD, listOf(restored.said)))
                is Restored.Unplayable -> refused(Notice(CANT_OPEN, restored.issues.map(Issue::toString)))
                is Restored.Refused -> refused(Notice(CANT_LOAD, restored.findings.map(Loaded.Finding::said)), retries = false)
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

    private suspend fun refused(notice: Notice, retries: Boolean = true) {
        val cover = cover()
        shown.update { it.copy(run = PlayScreen.Run.Refused(notice, retries), picture = cover) }
    }

    private fun failed(why: String) {
        shown.update { screen ->
            when (screen.run) {
                PlayScreen.Run.Opening, is PlayScreen.Run.Refused -> {
                    // A run already taken up failed to start again, whichever way it was opened.
                    val words = when {
                        session != null -> CANT_OPEN
                        opening is Opening.New -> CANT_OPEN
                        else -> CANT_LOAD
                    }
                    screen.copy(run = PlayScreen.Run.Refused(Notice(words, listOf(why))))
                }
                is PlayScreen.Run.Playing -> screen.copy(note = PlayScreen.Note.Failed(why))
            }
        }
    }

    private suspend fun cover() = adventure.cover?.let { withContext(worker) { pictures.bitmap(it) } }

    // The answer keeps the run under its autosave before it is shown, in the same work, so the player's next press
    // waits for it and leaving after an answer never loses it.
    // Answers given in turn, as a square that walks there, are each answered to the decision the one before led to; the
    // run is shown as the last that was taken left it, with the refusal that stopped the rest, if one did.
    // A ware's trade is told at the stall in the words the rule system told it in; leaving the stall is no trade.
    private fun answer(options: List<Option.Id>) = work(Work.Answer) {
        var now = session ?: return@work
        val trades = shown.value.page?.shop?.let { shop -> options.none { it == shop.leave } } == true
        var taken: Answered.Next? = null
        for (option in options) {
            when (val answered = withContext(worker) { cases.answerDecision(now, option) }) {
                is Answered.Next -> {
                    taken = answered
                    now = answered.session
                }
                is Answered.Refused -> {
                    taken?.let { show(it, trades) }
                    shown.update { it.copy(refusal = answered.reason.said) }
                    return@work
                }
            }
        }
        taken?.let { show(it, trades) }
    }

    private suspend fun show(answered: Answered.Next, trades: Boolean) = show(
        answered.session, kept = answered.autosaved == Saved.Kept, thrown = thrownBetween(session, answered.session), cues = answered.session.cues,
        // The fight as it stood before the answer is held while its cues play, even one the answer ended.
        held = session?.combat?.takeIf { answered.session.cues.isNotEmpty() },
        note = answered.autosaved?.why?.let(PlayScreen.Note::AutosaveFailed)
            ?: answered.session.lines.filter { trades && it.kind == Line.Kind.Event }.takeIf { it.isNotEmpty() }
                ?.let { told -> PlayScreen.Note.Traded(told.joinToString(" ") { it.text }) },
    )

    // The page is read on the worker too: the choices that end early are found by trying each. A new painting is read
    // before the page is shown, so a scene's words and its painting arrive together. The leads of a run just begun, or
    // taken up again, are no news.
    private suspend fun show(
        next: Session,
        kept: Boolean,
        note: PlayScreen.Note? = null,
        begun: Boolean = false,
        thrown: List<Roll> = emptyList(),
        cues: List<Cue> = emptyList(),
        held: Combat? = null,
    ) {
        val page = withContext(worker) { Page.of(next) }
        // No title page while a hero is made. One already up stays until the run moves on.
        val opened = cases.chapters?.takeIf { page.making == null }?.unseen(next)
            ?.let { ChapterOpening(it.chapter, it.picture, adventure.title, next.sceneTitle.orEmpty()) }
        val chapter = opened ?: shown.value.chapter.takeIf { next === session }
        // Foes whose plate still waits behind a title page are not lost when the run moves on.
        val waiting = if (shown.value.chapter != null && !begun) shown.value.sighted else emptyList()
        val path = next.picture ?: adventure.cover
        // While the path stays, so does the picture: never faded in again, nor a missing one asked for again.
        val picture = if (path == painted) shown.value.picture else path?.let { withContext(worker) { pictures.bitmap(it) } }
        painted = path
        // The fight held while its cues play keeps its pieces, though the answer ended it; the party's portraits are pieces too,
        // and so are those of a hero being made and of its picks, the ready heroes behind the ways in among them.
        val making = page.making
        val picks = making?.doors.orEmpty().flatMap { door -> door.choices + door.question?.answers.orEmpty().flatMap { it.choices } } +
            making?.groups.orEmpty().flatMap { it.choices }
        val pieces = (listOfNotNull(chapter?.picture, making?.hero?.picture, next.map?.picture) + page.party.mapNotNull { it.picture } + picks.mapNotNull { it.picture } + listOfNotNull(next.combat, held).flatMap { fight -> listOfNotNull(fight.board?.map?.picture) + fight.fighters.flatMap { listOfNotNull(it.picture, it.kind?.picture) } })
            .distinct().mapNotNull { piece -> withContext(worker) { pictures.bitmap(piece) }?.let { piece to it } }.toMap()
        // Boxes that only repeat the scene's own words give no button.
        val fromTheBook = readAloudBeyond(readAloud.getOrPut(next.sections) { withContext(worker) { readAloudOf(next.sections) } }, next.scene)
        accompanist?.follow(next, begun)
        // The run is taken up only once its page is ready, so a page that could not be read leaves the next press
        // (and Try again) on the run the player sees.
        session = next
        opened?.let { cases.chapters.markSeen(next, it.chapter) }
        // The kinds of foe the party sees for the first time in the run; a run begun or taken up has seen its own already.
        val kinds = next.combat?.fighters.orEmpty().filter { it.side == Combat.Side.Enemy }.mapNotNull { it.kind }.distinct()
        val sighted = if (begun) emptyList() else (waiting + (kinds - seen)).distinct()
        seen = if (begun) kinds.toSet() else seen + kinds
        // A question about a choice of the page before, or the details of a pick, is put away with it; the drawers and the
        // questions of leaving and starting again stay. A character's making shows every way in again, and a stall
        // keeps its tab while it stays open, Buy again once it is left.
        shown.update { screen ->
            screen.copy(
                run = PlayScreen.Run.Playing(page), picture = picture, refusal = null, kept = kept, note = note, pieces = pieces, picked = null, thrown = thrown, cues = cues, held = held, playing = null, sighted = sighted, chapter = chapter,
                fromTheBook = fromTheBook,
                // What the books said of the scene before is put away with it where this one has nothing of theirs.
                open = screen.open.takeUnless { it is PlayScreen.Open.EndingEarly || it is PlayScreen.Open.Details || (it == PlayScreen.Open.FromTheBook && fromTheBook.isEmpty()) },
                mapped = screen.mapped && page.combat != null,
                making = Making.AllWaysIn,
                typed = null,
                wares = if (page.shop == null) ShopTab.Buy else screen.wares,
                leadsSeen = if (begun) next.inputs.size else screen.leadsSeen,
            )
        }
    }

    // Only the read-aloud part of each section, never its whole text, the DM's.
    private suspend fun readAloudOf(sections: List<BookSection>): List<String> =
        cases.readSection?.let { reading -> sections.flatMap { reading.readAloud(it.book, it.file, it.anchor) } }.orEmpty()

    // Only an answer is waited for, a later press taking the place of an earlier one: a press while anything else is
    // worked on, such as a second Save while the first is written, is not taken, so it is done once.
    private fun afterAnswer(job: suspend () -> Unit) {
        when (doing) {
            Work.Idle -> work(job = job)
            Work.Other -> Unit
            Work.Answer, is Work.AnswerThen -> doing = Work.AnswerThen(job)
        }
    }

    // Work that runs long enough to be seen waiting shows the screen busy; what a use case throws past what it tells is
    // told, never left to end the game: a run not yet shown as refused to open, a press on a page as failed, to try
    // again. A cancel still cancels. What waited for an answer is begun once the answer is done, however it ended.
    private fun work(kind: Work = Work.Other, job: suspend () -> Unit) {
        when (doing) {
            Work.Idle -> doing = kind
            Work.Other, Work.Answer, is Work.AnswerThen -> return
        }
        viewModelScope.launch {
            val slow = launch {
                delay(BUSY_AFTER)
                shown.update { it.copy(busy = true) }
            }
            try {
                told(::failed) { job() }
            } catch (cancelled: CancellationException) {
                // A cancel of the screen still cancels; a use case's own cancellation, as a timeout inside it, is told.
                currentCoroutineContext().ensureActive()
                failed(cancelled.message ?: cancelled.toString())
            } finally {
                slow.cancel()
                shown.update { it.copy(busy = false) }
                val next = when (val done = doing) {
                    Work.Idle, Work.Other, Work.Answer -> null
                    is Work.AnswerThen -> done.next
                }
                doing = Work.Idle
                next?.let { work(job = it) }
            }
        }
    }

    // One drawer, menu or camp is open at a time, each in the place of another, and none over a question.
    private fun toggle(drawer: PlayScreen.Open, opens: Boolean) {
        val screen = shown.value
        when {
            screen.open == drawer -> close()
            opens && !screen.asking -> shown.update { it.leavingLeads().copy(open = drawer) }
        }
    }

    private fun leaveTheBarsMenus() {
        if (shown.value.open == PlayScreen.Open.Menu || shown.value.open == PlayScreen.Open.More) shown.update { it.copy(open = null) }
    }

    /** This screen once the journal's leads, if shown, are put away: every clue found so far has been seen. */
    private fun PlayScreen.leavingLeads(): PlayScreen =
        if (open == PlayScreen.Open.Journal && tab == PlayScreen.JournalTab.Leads) copy(leadsSeen = session?.inputs?.size ?: leadsSeen) else this

    /** What the game works on, so a press while it does is dropped, or, while it answers, waits for the answer. */
    private sealed interface Work {
        /** Nothing: a press is taken. */
        data object Idle : Work

        /** Something but an answer: a start, Try again, an undo, a save, a start again, or a job that waited for an answer. */
        data object Other : Work

        /** An answer, with nothing waiting for it. */
        data object Answer : Work

        /** An answer, with [next] to be begun once it is done. */
        class AnswerThen(val next: suspend () -> Unit) : Work
    }

    /** The plugins changed since the save was kept, told as a note, or none when none has. */
    private val Restored.Playing.changedNote: PlayScreen.Note?
        get() = changed.takeIf { it.isNotEmpty() }?.let { PlayScreen.Note.Changed(it.map(Loaded.Changed::said)) }

    /** Why the run was not kept, in the words the player is told, or none when it was. */
    private val Saved.why: String?
        get() = when (this) {
            Saved.Kept -> null
            Saved.NameTooLong -> "Its name is too long to keep."
            is Saved.NotKept -> said
        }
}

/** How long the game works on something before the screen shows it busy: a quicker step shows nothing, so nothing flickers. */
internal const val BUSY_AFTER = 300L
