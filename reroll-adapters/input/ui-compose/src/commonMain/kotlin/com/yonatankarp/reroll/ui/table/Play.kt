package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.board.ChapterPlate
import com.yonatankarp.reroll.ui.board.Fight
import com.yonatankarp.reroll.ui.board.FirstSight
import com.yonatankarp.reroll.ui.board.Legend
import com.yonatankarp.reroll.ui.board.ZoomKeys
import com.yonatankarp.reroll.ui.creation.ChoiceDetails
import com.yonatankarp.reroll.ui.creation.CreationStep
import com.yonatankarp.reroll.ui.creation.HeroCard
import com.yonatankarp.reroll.ui.creation.Keyed
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.creation.keyed
import com.yonatankarp.reroll.ui.dice.ThrownDice
import com.yonatankarp.reroll.ui.dice.skipsTheDice
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.Waiting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Display
import com.yonatankarp.reroll.ui.look.Divider
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Pinned
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.fadedWhereMore
import com.yonatankarp.reroll.ui.moment.LevelUp
import com.yonatankarp.reroll.ui.moment.MomentCard
import com.yonatankarp.reroll.ui.moment.PickDetails
import com.yonatankarp.reroll.ui.moment.Stall
import com.yonatankarp.reroll.ui.sheet.SheetDrawer

/**
 * The game screen, an open book: on a desktop the painting on the left page and the story on the right; on a tablet
 * or a phone one page, the painting across its top. The story's lines read down the page and the choices stay below
 * them in view, each pressed or picked by its number key; a choice that ends the adventure early is put to the player
 * first. A moment of the rule system's, such as treasure found, is drawn above the choices, and a merchant's stall or
 * a level's choice in their place, whose wares and picks are pressed, not numbered, each taken as its choice; a level
 * pick's details open in a drawer, with a button to choose it. Once the story has ended, its words, then Play again
 * and the way back to the menu ([onMenu]). The bar's buttons and keys open the party's sheets and the journal in
 * drawers, and the camp in a letter, its rests numbered; what came of a save, of an autosave that failed, of a choice
 * taken back or of an answer that failed is said under the title, and the questions of leaving and of starting again
 * are asked over the page when the screen has them open. While the game works on an answer for more than a moment the
 * page says so, and a run that could not be begun or taken up says why, with Try again and the way back to the menu.
 * A step of making a hero is drawn in place of the choices, the hero being made on the
 * left page of a desktop, and a pick's details in a drawer. While a fight goes on, its board stands in the book's place,
 * the page's words and actions beside it on a desktop, and on one page its actions alone in a sheet below it,
 * the scene's words left to the journal; a fighter picked on it narrows
 * the actions to those aimed at it, which the number keys then pick, until Esc or the board puts the pick away. Esc
 * while a hero is made, where nothing on the page takes it, leaves for the menu ([onLeave]), whatever the platform's
 * back does there. A sheet in the party's drawer offers what [paper] draws of putting it on paper. What
 * the player does is sent up to [intents], which decides what is taken.
 * The page takes the keyboard's focus as each page is shown, so the number keys work without a click, and takes no
 * pick, by key or by press, until it has come in, so a second press meant for the page before never lands on a choice
 * the player has not seen.
 */
@Composable
fun Play(
    screen: PlayScreen,
    width: WidthClass,
    intents: PlayIntents,
    onMenu: () -> Unit,
    onLeave: () -> Unit = onMenu,
    paper: @Composable (Sheet) -> Unit = {},
) {
    val page = screen.page
    // A step of making a hero changes with each pick, so the page turns, and takes the keyboard back, only as the step
    // does, and a player pressing + again finds the focus where they left it. Any other page turns as it changes.
    val leaf = page?.making?.heading ?: page
    val turn = turnOf(leaf)
    val pick: (ChoiceGroup.Choice) -> Unit = { if (turn.value == 1f) intents.choose(it) }
    val give: (Option.Id) -> Unit = { if (turn.value == 1f) intents.pick(it) }
    val name: (String, Option.Id?) -> Unit = { typed, then -> if (turn.value == 1f) intents.name(typed, then) }
    // A question's dialog holds the keyboard, so the key that raised it is let go there, unseen: a new question, or
    // its putting away, starts the keys afresh.
    val numbers = remember(screen.open) { NumberKeys() }
    // The board's zoom keys are read wherever the page has the keyboard while the board is on it; a drawer or a question
    // open over the page holds the keyboard itself.
    val zoom = remember { ZoomKeys() }
    val walk: (Combat.Board.Spot) -> Unit = { if (turn.value == 1f) intents.walk(it) }
    // A square pointed at, or tapped once by touch, where it waits for Confirm; it is the board's to show, not the run's,
    // so a new page forgets it.
    var tapped by remember(page) { mutableStateOf<Combat.Board.Spot?>(null) }
    // The board is shown alone only on a phone, so a window widened past one shows the page and takes its keys again.
    val mapped = screen.mapped && width == WidthClass.Phone
    // A square tapped once on the board shown alone brings the page back, with Confirm to take it.
    val preview: (Combat.Board.Spot?) -> Unit = { spot ->
        tapped = spot
        if (spot != null && mapped) intents.close()
    }
    // A step of making or growing a character numbers its tiles itself, as their seals show.
    val step = page?.making ?: page?.levelUp
    val stepKeys = step?.keyed(screen.making).orEmpty()
    val keys = Modifier.onPreviewKeyEvent { event ->
        if (page?.combat?.board != null && zoom.read(event)) return@onPreviewKeyEvent true
        // Esc puts away the pick of a fighter, back to every action; while targets are picked or an area aimed, goes back
        // to choosing something else; and from past the ways in, back to them all.
        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
            val back = page?.combat?.picking?.let { page.choiceOf(it.back) }
            when {
                mapped -> intents.close()
                screen.picked != null -> intents.pickFighter(null)
                back != null -> pick(back)
                page?.making?.doors?.isNotEmpty() == true && screen.making != Making.AllWaysIn && screen.open == null -> intents.lookAt(Making.AllWaysIn)
                else -> return@onPreviewKeyEvent false
            }
            return@onPreviewKeyEvent true
        }
        // The board shown alone shows no actions, so no number key takes one unseen.
        val number = numbers.picked(event)?.takeUnless { mapped } ?: return@onPreviewKeyEvent false
        val choice = screen.numbered.getOrNull(number - 1)
        choice?.let(pick)
        val keyed = if (choice == null) stepKeys.getOrNull(number - 1) else null
        when (keyed) {
            // A level's pick is taken as the choice that gives it, a hero's as an answer of its step.
            is Keyed.Gives -> if (page?.levelUp != null) page.choiceOf(keyed.option)?.let(pick) else give(keyed.option)
            is Keyed.Looks -> intents.lookAt(keyed.making)
            is Keyed.Holds, null -> Unit
        }
        choice != null || keyed != null
    }
    // Seen only once the field or the page has let the key go, so Esc in the hero's name still only leaves the field.
    val leaves = Modifier.onKeyEvent { event ->
        val leaving = event.type == KeyEventType.KeyDown && event.key == Key.Escape && page?.making != null && screen.open == null
        if (leaving) onLeave()
        leaving
    }
    val leafContent: @Composable ColumnScope.() -> Unit = {
        Leaf(screen, page, width, Modifier.turnedBy(turn), tapped, pick, give, name, intents, onMenu)
    }
    // The page takes the keyboard back as a drawer, which may have taken it, is put away.
    // Any press or key puts the dice away while it does what it does.
    Box(
        // Esc puts the plate of a foe first seen away and goes no further, so it does not also step back.
        Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            val puttingAway = (screen.chapter != null || screen.sighted.isNotEmpty()) && event.type == KeyEventType.KeyDown && event.key == Key.Escape
            if (puttingAway) if (screen.chapter != null) intents.putAwayTheChapter() else intents.putAwayTheSight()
            puttingAway
        }.skipsTheDice(screen.thrown.isNotEmpty(), intents::putAwayTheDice)
            // The cues wait for the player's own dice, so a press putting the dice away leaves them to play.
            .skipsTheDice(screen.cues.isNotEmpty() && screen.thrown.isEmpty(), intents::putAwayTheCues)
            .skipsTheDice(screen.sighted.isNotEmpty() && screen.chapter == null, intents::putAwayTheSight).then(keys).then(leaves)
            // The page takes the keyboard back as the board is shown alone and as the page is shown again.
            .holdsTheKeyboard(Triple(leaf, screen.open.drawsADrawer, mapped)),
        contentAlignment = Alignment.TopCenter,
    ) {
        // A fight the answer ended stays on the page, as it was held, until its cues have played.
        val fight = (page?.combat ?: screen.held?.takeIf { screen.cues.isNotEmpty() })?.takeIf { page?.making?.hero == null }
        if (fight != null) {
            Battlefield(
                width, mapped, screen.picked, tapped, walk,
                endTurn = screen.endTurn?.let { end -> { Choice(screen.endTurnKey, end, page?.endsEarly?.contains(end.option) == true) { pick(end) } } },
                board = { modifier ->
                    Box(modifier) {
                        // The fight's cues play once the player's own dice are put away, each heard as it plays.
                        Fight(
                            fight, screen.pieces, touched = width != WidthClass.Desktop, zoom, screen.picked, walk, intents::pickFighter, preview, Modifier.fillMaxSize(),
                            cues = screen.cues, held = screen.held, waiting = screen.thrown.isNotEmpty(), playing = screen.playing, onCue = intents::beginCue, onCuesDone = intents::putAwayTheCues,
                            own = page?.party?.firstOrNull()?.actor,
                            seated = page?.party.orEmpty().map { it.actor }.toSet(),
                            seats = { order ->
                                page?.party?.takeIf { it.isNotEmpty() }?.let { Seats(it, page.closing?.fallen == true, screen.pieces, compact = width != WidthClass.Desktop, turns = order) }
                            },
                            over = { tokens, controls -> ThrownDice(screen.thrown, intents::putAwayTheDice, Modifier.fillMaxSize(), tokens, controls) },
                        )
                        // A fight with no board has no tokens to keep clear of.
                        if (fight.board == null) ThrownDice(screen.thrown, intents::putAwayTheDice, Modifier.align(Alignment.Center))
                    }
                },
                actions = leafContent,
            )
        } else when (width) {
            WidthClass.Desktop -> Book(
                // A hero being made takes the left page while it is; else the painting, with the party under it.
                left = {
                    when (val hero = page?.making?.hero) {
                        null -> {
                            LeftPage(screen, Modifier.weight(1f).fillMaxWidth())
                            // While a level's pick is made, its card takes the party's place under the painting.
                            when (val levelling = page?.card?.takeIf { page.levelUp != null && page.closing == null }) {
                                null -> page?.party?.takeIf { it.isNotEmpty() }?.let { Seats(it, page.closing?.fallen == true, screen.pieces, compact = false, Modifier.padding(top = Sizes.wide)) }
                                else -> MomentCard(levelling, Modifier.padding(top = Sizes.wide))
                            }
                        }
                        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { HeroCard(hero, picture = hero.picture?.let(screen.pieces::get)) }
                    }
                },
                right = { Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leafContent) },
            )
            // A run that could not be begun or taken up keeps Try again pinned at the page's foot, in reach of a thumb.
            WidthClass.Tablet, WidthClass.Phone -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    // A tablet's width holds the painting beside the page, with the party under it, as a desktop's spread
                    // does, so the page is not left empty under its choices; a hero being made keeps its one page.
                    if (width == WidthClass.Tablet && screen.page?.making == null) {
                        Row(Modifier.fillMaxSize().padding(Sizes.margin), horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                            Column(Modifier.weight(1f).fillMaxHeight()) {
                                LeftPage(screen, Modifier.weight(1f).fillMaxWidth())
                                page?.party?.takeIf { it.isNotEmpty() }?.let { Seats(it, page.closing?.fallen == true, screen.pieces, compact = false, Modifier.padding(top = Sizes.margin)) }
                            }
                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leafContent)
                        }
                    } else OnePage(
                        if (screen.page?.making != null) 0.dp else Sizes.banner,
                        painting = { Painting(screen, Modifier.padding(start = Sizes.margin, top = Sizes.near, end = Sizes.margin).fillMaxWidth()) },
                        page = { Column(Modifier.fillMaxWidth().padding(Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leafContent) },
                    )
                }
                // On one page the party sits along its foot, but while a hero is made or a level's card is up.
                if (width == WidthClass.Phone && page?.making == null && page?.levelUp == null) {
                    page?.party?.takeIf { it.isNotEmpty() }?.let { Seats(it, page.closing?.fallen == true, screen.pieces, compact = true, Modifier.padding(Sizes.near)) }
                }
                val run = screen.run
                if (run is PlayScreen.Run.Refused && run.retries) Pinned { BookButton(TRY_AGAIN, intents::playAgain, Modifier.weight(1f), look = ButtonLook.Primary) }
            }
        }
        // Out of a fight the dice are thrown in the middle of the page; in one, on the board.
        if (fight == null) ThrownDice(screen.thrown, intents::putAwayTheDice, Modifier.align(Alignment.Center).padding(Sizes.margin))
        // The foes first seen stand on their plate over all of it.
        val chapter = screen.chapter
        if (chapter == null) {
            FirstSight(screen.sighted, screen.pieces, intents::putAwayTheSight, Modifier.align(Alignment.Center).padding(Sizes.margin))
        } else {
            ChapterPlate(chapter, screen.pieces[chapter.picture], intents::putAwayTheChapter)
        }
    }
    // One folio at a time: a stall gives way to a drawer the bar opens over it.
    if (!screen.open.drawsADrawer) {
        page?.shop?.let { shop ->
            Stall(
                shop, screen.wares, width, intents::showWares, { option -> page.choiceOf(option)?.let(pick) },
                told = (screen.note as? PlayScreen.Note.Traded)?.said, onUndo = intents::undo.takeIf { page.undoable },
            )
        }
    }
    when (val open = screen.open) {
        // The bar's Menu and the phone's More are the frame's to draw.
        null, PlayScreen.Open.Menu, PlayScreen.Open.More -> Unit
        PlayScreen.Open.Camp -> if (page != null) Camp(page.rests, page.camp, page.combat != null, intents::takeRest, intents::close)
        PlayScreen.Open.Party -> if (page != null) {
            SheetDrawer(page.party, screen.sheet, width, intents::showSheet, intents::giveAnswer, intents::close, paper)
        }
        PlayScreen.Open.Journal -> if (page != null) JournalDrawer(screen, page, width, intents)
        PlayScreen.Open.FromTheBook -> FromTheBookDrawer(screen.fromTheBook, page?.title, width, intents::close)
        PlayScreen.Open.Leaving -> Confirmation(
            "Leave this adventure?",
            "Where it stands isn't saved, so it can't be taken up again from here.",
            keep = "Keep playing", leave = "Leave the adventure", onKeep = intents::close, onLeave = onMenu,
        )
        PlayScreen.Open.Restarting -> Confirmation(
            "Start this adventure again from the beginning?",
            if (screen.kept) {
                "This run stays in your saves as it stands now."
            } else {
                "Where this run stands isn't saved, so it can't be taken up again from here."
            },
            keep = "Keep playing", leave = "Start again", onKeep = intents::close, onLeave = intents::startAgain,
        )
        is PlayScreen.Open.Details -> when (page?.levelUp) {
            null -> ChoiceDetails(open.choice, width, onClose = intents::close)
            // A pick's details can be opened on a page still coming in, so its Choose waits for the page as a press on it does.
            else -> PickDetails(open.choice, width, onPick = { option -> page.choiceOf(option)?.let(pick) }, onClose = intents::close)
        }
        is PlayScreen.Open.EndingEarly -> Confirmation(
            "End the adventure here?",
            "“${open.choice.label}” ends this adventure. Other choices carry the story on.",
            keep = "Keep playing", leave = "End the adventure here", onKeep = intents::close, onLeave = intents::endHere,
        )
    }
}

/**
 * The page the story is read on, from the top down.
 *
 * - The heading: on a desktop or tablet, the adventure's title as a running head, then the page's own; on a phone,
 *   the page's title.
 * - What came of the last save, choice taken back or answer that failed, then the game at work, if it is.
 * - The lines told.
 * - Kept in view below them: the refusal of the last answer, then the choices, headed by what the decision asks, or how
 *   the story ended. These come in as [turning] has them.
 * - While a hero is made, the step alone in place of the headings, the lines and the choices. Its presses go to
 *   [onPick], a name typed to [onName].
 * - In a fight, the head of the actions shows the movement the square [tapped], or pointed at, would spend.
 */
@Composable
private fun ColumnScope.Leaf(
    screen: PlayScreen,
    page: Page?,
    width: WidthClass,
    turning: Modifier,
    tapped: Combat.Board.Spot?,
    onChoose: (ChoiceGroup.Choice) -> Unit,
    onPick: (Option.Id) -> Unit,
    onName: (String, Option.Id?) -> Unit,
    intents: PlayIntents,
    onMenu: () -> Unit,
) {
    // On a desktop or a tablet the adventure's title runs at the head of the page, as a book's does, and under it the
    // page's own title: the scene's while the story goes on, the ending's once it has ended, over a fleuron on a
    // desktop. A phone, short of room, heads its page with the page's title alone, or the adventure's where the page
    // has none.
    val phone = width == WidthClass.Phone
    val closing = page?.closing
    val title = closing?.title ?: page?.title
    val told = if (closing != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
    // While a hero is made the step heads the page, its place shown along the bar.
    val making = page?.making
    // A fight's sheet below the board heads with whose turn it is, as the phone's mock draws it, with no scene title;
    // what happened since the last answer comes under that head, above the actions, which keep their room.
    val onSheet = width != WidthClass.Desktop && page?.combat != null && making == null
    if (making != null || onSheet) Unit else when (width) {
        WidthClass.Phone -> Display(title ?: screen.adventure.title, phone, told)
        WidthClass.Tablet, WidthClass.Desktop -> {
            RunningHead(screen.adventure.title)
            title?.let {
                Column {
                    Display(it, phone, told)
                    if (width == WidthClass.Desktop) Divider(Modifier.padding(top = Sizes.apart))
                }
            }
        }
    }
    // A save that failed is told at once, as an error, in plain words, with what the store said under its details.
    when (val note = screen.note) {
        null -> Unit
        PlayScreen.Note.Saved -> SaveNote("Saved")
        is PlayScreen.Note.NotSaved -> NoticeLine(Notice(NOT_SAVED, listOf(note.why)))
        is PlayScreen.Note.AutosaveFailed -> NoticeLine(Notice(AUTOSAVE_FAILED, listOf(note.why)))
        PlayScreen.Note.Undone -> SaveNote(UNDONE)
        // Told at the stall the trade was made at.
        is PlayScreen.Note.Traded -> Unit
        is PlayScreen.Note.Failed -> NoticeLine(Notice(DID_NOT_WORK, listOf(note.why)))
        // A changed adventure is told, not raised as an error: the game still loads.
        is PlayScreen.Note.Changed -> Text(
            note.said.joinToString(" "),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    if (screen.busy) Waiting(if (screen.run == PlayScreen.Run.Opening) OPENING else ONE_MOMENT)
    when (val run = screen.run) {
        PlayScreen.Run.Opening -> Unit
        // On one page Try again is pinned at its foot instead.
        is PlayScreen.Run.Refused -> {
            NoticeLine(run.notice, onRetry = intents::playAgain.takeIf { width == WidthClass.Desktop && run.retries })
            BookButton("Back to the menu", onMenu)
        }
        is PlayScreen.Run.Playing -> if (making != null) {
            // A hero being made: the step alone, its picks scrolling, the scene's words left to the story it begins.
            Column(Modifier.weight(1f).fillMaxWidth().then(turning).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                screen.refusal?.let {
                    Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleSmall)
                }
                CreationStep(making, screen.making, width, page.undoable, screen.typed, onPick, onName, intents::type, intents::lookAt, intents::showDetails, intents::undo, screen.pieces)
            }
        } else if (page != null) {
            val refusal: @Composable () -> Unit = {
                screen.refusal?.let {
                    Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleSmall)
                }
            }
            // The pick bar heads the actions, so Back is in view on a phone's lowered sheet; then whose turn it is, as the
            // board stands while the cues play, though the choices are the answer's, the movement the square pointed at
            // would spend showing on the bar as it is pointed at.
            val head: @Composable () -> Unit = {
                page.combat?.picking?.let { PickBar(it, page.choiceOf(it.back), it.cast?.let(page::choiceOf), onChoose) }
                screen.acting?.let { TurnHead(it, screen.turnLeft, compact = width != WidthClass.Desktop, spending = tapped?.spends) }
            }
            // A stall, a level's picks and the ending have no head of a fight's actions.
            val headed = page.closing == null && page.shop == null && page.levelUp == null
            // The actions, headed by the pick bar and whose turn it is unless that head is drawn apart ([headless]).
            val listing: @Composable (headless: Boolean) -> Unit = { headless ->
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                    when (val closing = page.closing) {
                        null -> {
                            // A desktop draws a level's card under the painting while its pick is made.
                            page.card?.takeIf { width != WidthClass.Desktop || page.levelUp == null }?.let { MomentCard(it) }
                            // A ware or a level's pick is taken as the choice that gives its answer.
                            val chosen: (Option.Id) -> Unit = { option -> page.choiceOf(option)?.let(onChoose) }
                            val shop = page.shop
                            val levelUp = page.levelUp
                            when {
                                // A stall is a folio over the page, drawn with what is open over it.
                                shop != null -> Unit
                                levelUp != null -> {
                                    screen.prompt?.let { Prompt(it) }
                                    LevelUp(levelUp, width, screen.open.details, chosen, intents::showDetails)
                                }
                                else -> {
                                    if (!headless) head()
                                    // The key to the board's marks beside it on a desktop; a phone's sheet keeps its room for the actions.
                                    if (width == WidthClass.Desktop) page.combat?.board?.let { Legend(it, screen.acting?.name) }
                                    screen.prompt?.let { Prompt(it) }
                                    when (val fighter = screen.pickedFighter) {
                                        null -> ChoiceList(screen.listed, page.endsEarly, onChoose)
                                        else -> AimedAt(fighter, screen.listed, page.endsEarly, onChoose, onBack = { intents.pickFighter(null) })
                                    }
                                }
                            }
                        }
                        else -> Ending(closing, intents::playAgain, onMenu)
                    }
                }
            }
            if (onSheet) {
                // The system's words for what happened since the last answer are read here too, as the desktop's panel
                // reads them: a line no cue plays, such as an attack lost, is not left to the journal alone. The scene's
                // own words, the same on every answer of the fight, stay in the journal. Told under the head, the lines
                // keep at least [FIGHT_LINES] of their own and scroll; the actions take the rest of the sheet's room.
                val happened = page.lines.filter { it.kind == Line.Kind.Event }
                if (happened.isEmpty()) {
                    Column(Modifier.weight(1f).fillMaxWidth().then(turning), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                        refusal()
                        listing(false)
                    }
                } else {
                    Column(Modifier.weight(1f).fillMaxWidth().then(turning), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                        if (headed) head()
                        StoryAndChoices(
                            Modifier.weight(1f).fillMaxWidth(),
                            MaterialTheme.typography.titleSmall.lineHeight * FIGHT_LINES,
                            rise = { 0 },
                            story = { _ -> StoryLines(happened, phone = true, Modifier.verticalScroll(rememberScrollState())) },
                            refusal = refusal,
                            choices = { listing(headed) },
                        )
                    }
                }
            } else if (page.lines.isEmpty() && screen.fromTheBook.isEmpty()) {
                // A scene that reads as nothing, with nothing told, keeps no room for lines: its choices come under its title.
                Column(Modifier.weight(1f).fillMaxWidth().then(turning), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                    refusal()
                    listing(false)
                }
            } else {
                StoryAndChoices(
                    Modifier.weight(1f).fillMaxWidth().then(turning),
                    (if (phone) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge).lineHeight * LEAST_LINES,
                    rise = openingRise(page.lines, phone),
                    story = { roomy ->
                        val scroll = rememberScrollState()
                        // What the scene's books mark to be read aloud is offered under its lines, which scroll above it.
                        Column(verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                            StoryLines(page.lines, phone, Modifier.weight(1f, fill = false).testTag(STORY).fadedWhereMore(scroll).verticalScroll(scroll), raised = roomy)
                            FromTheBookButton(screen.fromTheBook, intents::toggleFromTheBook)
                        }
                    },
                    refusal = refusal,
                    choices = { listing(false) },
                )
            }
        }
    }
}

/**
 * The scene's lines, then the refusal of the last answer, then the choices, one under the other. The lines keep
 * [leastLines] of the page and the [rise] their raised initial adds at the page's width, or only as much as all of them
 * take where that is less, so the initial never takes one of those lines and they can be read whatever the fonts measure
 * on the system; they scroll above the choices, which take the room they need from the rest and scroll in it when they
 * need more. A page shorter than that is all the lines', and leaves the choices none. What it needs is the least that
 * shows every choice whole: that room for the lines, the refusal and the choices. The [story] is told whether its lines
 * are left that room (roomy), so a page that leaves them less opens its scene with no raised initial, which would take a
 * line's room above the first.
 */
@Composable
private fun StoryAndChoices(
    modifier: Modifier,
    leastLines: TextUnit,
    rise: (width: Int) -> Int,
    story: @Composable (roomy: Boolean) -> Unit,
    refusal: @Composable () -> Unit,
    choices: @Composable () -> Unit,
) {
    val gap = Sizes.margin
    // Known only once the choices are measured; it hangs on them and the page, never on the lines, so it settles at once.
    var roomy by remember { mutableStateOf(true) }
    val policy = object : MultiContentMeasurePolicy {
        /**
         * The room the lines keep at [width]: [leastLines] and their initial's rise, or less where all of them, opened by
         * that initial, take less. Their height is asked as they stand, so one set plainly is counted with the rise.
         */
        fun IntrinsicMeasureScope.linesNeed(lines: List<IntrinsicMeasurable>, width: Int): Int = minOf(leastLines.roundToPx() + rise(width), ownLines(lines, width))

        /** How tall all the lines stand at [width], opened by their initial; one set plainly is counted with its rise. */
        fun IntrinsicMeasureScope.ownLines(lines: List<IntrinsicMeasurable>, width: Int): Int =
            lines.sumOf { it.maxIntrinsicHeight(width) } + if (roomy) 0 else rise(width)

        /** The height of [lines] kept at [width] with the [refused] and the [offered] under them, one gap between each. */
        fun IntrinsicMeasureScope.stacked(lines: Int, refused: List<IntrinsicMeasurable>, offered: List<IntrinsicMeasurable>, width: Int): Int {
            val parts = listOf(lines) + (refused + offered).map { it.maxIntrinsicHeight(width) }
            return parts.sum() + gap.roundToPx() * (parts.size - 1)
        }

        override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
            val (lines, refused, offered) = measurables
            val space = gap.roundToPx()
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val told = refused.map { it.measure(loose) }
            val rest = (constraints.maxHeight - told.sumOf { it.height + space } - space).coerceAtLeast(0)
            val wanted = offered.sumOf { it.maxIntrinsicHeight(constraints.maxWidth) }
            val raisedLines = linesNeed(lines, constraints.maxWidth)
            // A page too short for even that gives the lines all of it.
            val keptForChoices = minOf(wanted, (rest - raisedLines).coerceAtLeast(0))
            roomy = rest - keptForChoices >= raisedLines
            val read = lines.map { it.measure(loose.copy(maxHeight = rest - keptForChoices)) }
            val shown = offered.map { it.measure(loose.copy(maxHeight = (rest - read.sumOf { it.height }).coerceAtLeast(0))) }
            val stacked = read + told + shown
            val height = stacked.sumOf { it.height } + space * (stacked.size - 1).coerceAtLeast(0)
            return layout(constraints.maxWidth, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
                var y = 0
                stacked.forEach {
                    it.placeRelative(0, y)
                    y += it.height + space
                }
            }
        }

        override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int {
            val (lines, refused, offered) = measurables
            return stacked(linesNeed(lines, width), refused, offered, width)
        }

        // The least it can do with: the lines' least room without their initial's rise, which they give up first.
        override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int {
            val (lines, refused, offered) = measurables
            return stacked(minOf(leastLines.roundToPx(), ownLines(lines, width)), refused, offered, width)
        }
    }
    Layout(listOf({ story(roomy) }, refusal, choices), modifier, policy)
}

/**
 * One page, as a phone shows the game, and a tablet while a hero is made: the scene's [painting] across its top, [banner] high, and the [page]
 * under it. The painting gives up only what makes the page show its heading, a few lines and every choice whole,
 * measured as the system's fonts draw them. Where that leaves less than its least band, it is still shown if the page's
 * least height (the least its lines can do with) leaves it that band, giving up below it only what the page needs beyond
 * its least, the rest scrolling; it is left out only when even then too little of it is left to show. Where even the whole
 * window would not show every choice, as a long stall or a hero's making, the choices scroll anyway and the painting
 * keeps its place, giving up only the page's reading room in a short window.
 */
@Composable
private fun OnePage(banner: Dp, painting: @Composable () -> Unit, page: @Composable () -> Unit) {
    // The painting is composed only where it is shown, so a page with none has none to find.
    SubcomposeLayout(Modifier.fillMaxSize()) { constraints ->
        val width = constraints.maxWidth
        val inset = Sizes.near.roundToPx()
        val paged = subcompose(OnePart.Page, page)
        val needed = paged.sumOf { it.maxIntrinsicHeight(width) } + inset
        val kept = if (needed <= constraints.maxHeight) needed else Sizes.readingRoom.roundToPx()
        val least = Sizes.leastBanner.roundToPx()
        val fits = minOf(banner.roundToPx(), constraints.maxHeight - kept)
        val must = paged.sumOf { it.minIntrinsicHeight(width) } + inset
        // A page whose least leaves the painting its least band keeps it, giving up below that band only what it needs
        // beyond its least (the room its lines' initial rises by), the rest scrolling.
        val keepsItsBand = banner.roundToPx() >= least && constraints.maxHeight - must >= least
        val band = if (fits >= least || !keepsItsBand) fits else maxOf(fits, least - (needed - must)).coerceAtLeast(0)
        val shown = if (band >= least || keepsItsBand) subcompose(OnePart.Painting, painting).map { it.measure(Constraints.fixed(width, band + inset)) } else emptyList()
        val below = (constraints.maxHeight - shown.sumOf { it.height }).coerceAtLeast(0)
        val read = paged.map { it.measure(Constraints.fixed(width, below)) }
        layout(width, constraints.maxHeight) {
            var y = 0
            (shown + read).forEach {
                it.placeRelative(0, y)
                y += it.height
            }
        }
    }
}

/**
 * How the story ended, under the ending's title at the head of the page: the line that says more where there is one,
 * what the run's moments added up to, then Play again, the button to prefer, and the way back to the menu.
 */
@Composable
private fun Ending(closing: Closing, onPlayAgain: () -> Unit, onMenu: () -> Unit) {
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        closing.text?.let { Text(it, style = MaterialTheme.typography.displayLarge) }
        closing.tally?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
    Row(Modifier.padding(top = Sizes.near), horizontalArrangement = Arrangement.spacedBy(Sizes.margin)) {
        BookButton("Play again", onPlayAgain, look = ButtonLook.Primary)
        BookButton("Back to the menu", onMenu)
    }
}

/** The adventure's title at the head of the page, in bold sans, as a book's running head. */
@Composable
private fun RunningHead(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier, style = MaterialTheme.typography.titleSmall)
}

/** The pick whose details are open over the page, if any. */
private val PlayScreen.Open?.details: Creation.Choice?
    get() = when (this) {
        is PlayScreen.Open.Details -> choice
        null, PlayScreen.Open.Party, PlayScreen.Open.Journal, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.EndingEarly,
        PlayScreen.Open.Camp, PlayScreen.Open.Menu, PlayScreen.Open.More, PlayScreen.Open.FromTheBook,
        -> null
    }

/** Whether this is a drawer, which may take the keyboard and gives it back to the page as it is put away. */
private val PlayScreen.Open?.drawsADrawer: Boolean
    get() = when (this) {
        PlayScreen.Open.Party, PlayScreen.Open.Journal, PlayScreen.Open.FromTheBook, PlayScreen.Open.Menu, PlayScreen.Open.More, PlayScreen.Open.Camp -> true
        null, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.Details, is PlayScreen.Open.EndingEarly -> false
    }

/** The parts of [OnePage], each composed on its own. */
private enum class OnePart { Page, Painting }

/** How many of the scene's lines stay in view above choices that need the rest of the page. */
private const val LEAST_LINES = 3

/** What the player is told of a save of theirs that failed; what the store said is under the notice's details. */
internal const val NOT_SAVED = "Not saved."

/** What the player is told of an autosave that failed; what the store said is under the notice's details. */
internal const val AUTOSAVE_FAILED = "Autosave failed."

/** What the player is told of the last choice taken back. */
internal const val UNDONE = "Your last choice is undone."

/** What the player is told of an answer the game failed on; what went wrong is under the notice's details. */
internal const val DID_NOT_WORK = "That didn't work. Try again; Details says what went wrong."

/** What the page says while the run is opened for more than a moment. */
internal const val OPENING = "Opening the book…"

/** What the page says while the game works on an answer for more than a moment. */
internal const val ONE_MOMENT = "One moment…"

/** What came of the player's save, told when the reader is next free: a check, then the words. */
@Composable
private fun SaveNote(said: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Glyph.Check.vector, null, Modifier.size(Sizes.icon), tint = Palette.edge)
        Text(said, style = MaterialTheme.typography.titleSmall)
    }
}

/** How many of the lines told stay in view on a fight's sheet above actions that need the rest of it. */
private const val FIGHT_LINES = 2

/** The test tag of the scene's lines on the page. */
internal const val STORY = "story"
