package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.ChoiceDetails
import com.yonatankarp.reroll.ui.creation.CreationStep
import com.yonatankarp.reroll.ui.creation.HeroCard
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.moment.LevelUp
import com.yonatankarp.reroll.ui.moment.MomentCard
import com.yonatankarp.reroll.ui.moment.PickDetails
import com.yonatankarp.reroll.ui.moment.Stall
import com.yonatankarp.reroll.ui.sheet.PARTY
import com.yonatankarp.reroll.ui.sheet.SheetDrawer

/**
 * The game screen, an open book: on a desktop the painting on the left page and the story on the right; on a tablet
 * or a phone one page, the painting across its top. The story's lines read down the page and the choices stay below
 * them in view, each pressed or picked by its number key; a choice that ends the adventure early is put to the player
 * first. A moment of the rule system's, such as treasure found, is drawn above the choices, and a merchant's stall or
 * a level's choice in their place, whose wares and picks are pressed, not numbered, each taken as its choice; a level
 * pick's details open in a drawer, with a button to choose it. Once the story has ended, its words, then Play again
 * and the way back to the menu ([onMenu]). The party's sheets open in a drawer, when there are any, by their button or
 * Ctrl+I (⌘I on a Mac), and the journal in another, by its button or Ctrl+J (⌘J), each put away again by its own
 * button or keys and the other's keys opening it in its place; on a tablet or desktop a drawer opens below the title's
 * row, whose buttons stay in view and pressable. While the story goes on the run is saved by Save or Ctrl+S (⌘S on a Mac), what came of it, or of
 * an autosave that failed, said under the title, and started again by Restart, asked first, the question saying
 * whether the run stays in the saves; the questions of leaving and of starting again are asked over the page when the
 * screen has them open. A step of making a hero is drawn in place of the choices, the hero being made on the
 * left page of a desktop, and a pick's details in a drawer. What the player does is sent up to [intents], which decides
 * what is taken.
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
) {
    val page = screen.page
    // A step of making a hero changes with each pick, so the page turns, and takes the keyboard back, only as the step
    // does, and a player pressing + again finds the focus where they left it. Any other page turns as it changes.
    val leaf = page?.making?.heading ?: page
    val turn = turnOf(leaf)
    val pick: (ChoiceGroup.Choice) -> Unit = { if (turn.value == 1f) intents.choose(it) }
    val give: (Option.Id) -> Unit = { if (turn.value == 1f) intents.pick(it) }
    // A question's dialog holds the keyboard, so the key that raised it is let go there, unseen: a new question, or
    // its putting away, starts the keys afresh.
    val numbers = remember(screen.open) { NumberKeys() }
    val keys = Modifier.onPreviewKeyEvent { event ->
        if (event.savesTheRun()) {
            intents.save()
            return@onPreviewKeyEvent true
        }
        if (event.togglesTheJournal()) {
            intents.toggleJournal()
            return@onPreviewKeyEvent true
        }
        if (event.togglesTheSheets()) {
            intents.toggleParty()
            return@onPreviewKeyEvent true
        }
        val choice = numbers.picked(event)?.let { page?.numbered?.getOrNull(it - 1) }
        choice?.let(pick)
        choice != null
    }
    // Where the heading's row ends below the top of the screen, so a drawer on a tablet or desktop opens under it and
    // leaves the page's buttons to be pressed while it is open.
    var screenTop by remember { mutableFloatStateOf(0f) }
    var headingBottom by remember { mutableFloatStateOf(0f) }
    val underTheHeading = with(LocalDensity.current) { (headingBottom - screenTop).coerceAtLeast(0f).toDp() }
    val heading = Modifier.onGloballyPositioned { headingBottom = it.positionInRoot().y + it.size.height }
    val leafContent: @Composable ColumnScope.() -> Unit = {
        Leaf(screen, page, width, Modifier.turnedBy(turn), heading, pick, give, intents, onMenu)
    }
    // The page takes the keyboard back as a drawer, which may have taken it, is put away.
    Box(
        Modifier.fillMaxSize().onGloballyPositioned { screenTop = it.positionInRoot().y }.then(keys)
            .holdsTheKeyboard(leaf to (screen.open == PlayScreen.Open.Journal || screen.open == PlayScreen.Open.Party)),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (width) {
            WidthClass.Desktop -> Row(Modifier.widthIn(max = Sizes.page).fillMaxHeight().padding(Sizes.margin)) {
                // An ending's title heads the right page, so the painting's caption is the scene's only while it goes on. A
                // hero being made takes the left page while it is.
                when (val hero = page?.making?.hero) {
                    null -> LeftPage(screen, page?.takeIf { it.closing == null }?.title, Modifier.weight(1f).fillMaxHeight())
                    else -> Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { HeroCard(hero) }
                }
                VerticalDivider(Modifier.padding(horizontal = Sizes.margin), thickness = Sizes.rule, color = Palette.gold)
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leafContent)
            }
            WidthClass.Tablet, WidthClass.Phone -> BoxWithConstraints(Modifier.fillMaxSize()) {
                // A short window keeps the page its room to read and choose in: the band gives up what the page needs,
                // and is left out when too little of it is left to show.
                val band = minOf(width.banner, maxHeight - with(LocalDensity.current) { Sizes.readingRoom.toDp() })
                Column(Modifier.fillMaxSize()) {
                    if (band >= Sizes.leastBanner) Painting(screen, Modifier.fillMaxWidth().height(band))
                    Column(
                        Modifier.weight(1f).fillMaxWidth().padding(Sizes.margin),
                        verticalArrangement = Arrangement.spacedBy(Sizes.margin),
                        content = leafContent,
                    )
                }
            }
        }
    }
    when (val open = screen.open) {
        null -> Unit
        PlayScreen.Open.Party -> if (page != null) {
            SheetDrawer(
                page.party, screen.sheet, width, underTheHeading, intents::showSheet, intents::giveAnswer, intents::close,
                Modifier.onPreviewKeyEvent { event -> drawerKeys(event, intents) },
            )
        }
        PlayScreen.Open.Journal -> if (page != null) JournalDrawer(screen, page, width, underTheHeading, intents)
        PlayScreen.Open.Leaving -> Confirmation(
            "Leave this adventure? Where it stands isn't saved, so it can't be taken up again from here.",
            keep = "Keep playing", leave = "Leave the adventure", onKeep = intents::close, onLeave = onMenu,
        )
        PlayScreen.Open.Restarting -> Confirmation(
            if (screen.kept) {
                "Start this adventure again from the beginning? This run stays in your saves as it stands now."
            } else {
                "Start this adventure again from the beginning? Where this run stands isn't saved, so it can't be taken up again from here."
            },
            keep = "Keep playing", leave = "Start again", onKeep = intents::close, onLeave = intents::startAgain,
        )
        is PlayScreen.Open.Details -> when (page?.levelUp) {
            null -> ChoiceDetails(open.choice, width, underTheHeading, onClose = intents::close)
            // The details are put away as the next page comes, so none is open over a page still coming in.
            else -> PickDetails(
                open.choice, width, underTheHeading, onPick = { option -> page.choiceOf(option)?.let(intents::choose) }, onClose = intents::close,
            )
        }
        is PlayScreen.Open.EndingEarly -> Confirmation(
            "End the adventure here? “${open.choice.label}” ends this adventure. Other choices carry the story on.",
            keep = "Keep playing", leave = "End the adventure here", onKeep = intents::close, onLeave = intents::endHere,
        )
    }
}

/**
 * The page the story is read on: the adventure's title with the page's buttons beside it, in a row [heading] is laid on,
 * or under it on a phone, wrapping there when they do not fit on one line, what came of the last save, the lines told,
 * then, kept in view below them, the refusal of the last answer and the choices, or how the story ended, these coming
 * in as [turning] has them; in place of the choices, a step of making a hero, its presses given to [onPick].
 */
@Composable
private fun ColumnScope.Leaf(
    screen: PlayScreen,
    page: Page?,
    width: WidthClass,
    turning: Modifier,
    heading: Modifier,
    onChoose: (ChoiceGroup.Choice) -> Unit,
    onPick: (Option.Id) -> Unit,
    intents: PlayIntents,
    onMenu: () -> Unit,
) {
    val buttons: @Composable () -> Unit = {
        if (page != null && page.party.isNotEmpty()) BookButton(PARTY, intents::toggleParty, description = "The party's sheets")
        if (page != null) BookButton("Journal", intents::toggleJournal, description = "Journal: the story so far and the leads found")
        if (screen.underWay) {
            BookButton("Save", intents::save, description = "Save the game")
            BookButton("Restart", intents::restart, description = "Start the adventure again")
        }
    }
    when (width) {
        // At the largest text a phone's four buttons wrap rather than break their words.
        WidthClass.Phone -> {
            Heading(screen.adventure.title)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) { buttons() }
        }
        WidthClass.Tablet, WidthClass.Desktop -> Row(
            Modifier.fillMaxWidth().then(heading),
            horizontalArrangement = Arrangement.spacedBy(Sizes.near),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Heading(screen.adventure.title, Modifier.weight(1f))
            buttons()
        }
    }
    // A save that failed is told at once, as an error, in plain words, with what the store said under its details.
    when (val note = screen.note) {
        null -> Unit
        PlayScreen.Note.Saved -> SaveNote("✓ Saved")
        is PlayScreen.Note.NotSaved -> NoticeLine(Notice(NOT_SAVED, listOf(note.why)))
        is PlayScreen.Note.AutosaveFailed -> NoticeLine(Notice(AUTOSAVE_FAILED, listOf(note.why)))
    }
    when (val run = screen.run) {
        PlayScreen.Run.Opening -> Unit
        is PlayScreen.Run.Refused -> {
            NoticeLine(run.notice)
            BookButton("Back to the menu", onMenu)
        }
        is PlayScreen.Run.Playing -> if (page != null) {
            StoryAndChoices(
                Modifier.weight(1f).fillMaxWidth().then(turning),
                story = { StoryLines(page.lines, Modifier.verticalScroll(rememberScrollState())) },
                refusal = {
                    screen.refusal?.let {
                        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.accent, style = MaterialTheme.typography.bodyLarge)
                    }
                },
                choices = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                        when (val closing = page.closing) {
                            null -> {
                                page.card?.let { MomentCard(it) }
                                // A ware or a level's pick is taken as the choice that gives its answer.
                                val chosen: (Option.Id) -> Unit = { option -> page.choiceOf(option)?.let(onChoose) }
                                val shop = page.shop
                                val levelUp = page.levelUp
                                val creation = page.making
                                when {
                                    shop != null -> Stall(shop, screen.wares, width, intents::showWares, chosen)
                                    levelUp != null -> LevelUp(levelUp, width, screen.open.details, chosen, intents::showDetails)
                                    creation != null -> CreationStep(creation, screen.making, width, onPick, intents::lookAt, intents::showDetails)
                                    else -> ChoiceList(page.choices, page.endsEarly, onChoose)
                                }
                            }
                            else -> Ending(closing, intents::playAgain, onMenu)
                        }
                    }
                },
            )
        }
    }
}

/**
 * The scene's lines, then the refusal of the last answer, then the choices, one under the other. The choices take all
 * the room they need that the lines leave them, so every one is in view when the page has room; under a long scene they
 * keep at least [CHOICES_SHARE] of the page and scroll in it, and the lines scroll in the rest.
 */
@Composable
private fun StoryAndChoices(
    modifier: Modifier,
    story: @Composable () -> Unit,
    refusal: @Composable () -> Unit,
    choices: @Composable () -> Unit,
) {
    val gap = Sizes.margin
    Layout(listOf(story, refusal, choices), modifier) { (lines, refused, offered), constraints ->
        val space = gap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val told = refused.map { it.measure(loose) }
        val rest = (constraints.maxHeight - told.sumOf { it.height + space } - space).coerceAtLeast(0)
        val wanted = offered.sumOf { it.maxIntrinsicHeight(constraints.maxWidth) }
        val keptForChoices = minOf(wanted, (constraints.maxHeight * CHOICES_SHARE).toInt())
        val read = lines.map { it.measure(loose.copy(maxHeight = (rest - keptForChoices).coerceAtLeast(0))) }
        val shown = offered.map { it.measure(loose.copy(maxHeight = (rest - read.sumOf { it.height }).coerceAtLeast(0))) }
        val stacked = read + told + shown
        val height = stacked.sumOf { it.height } + space * (stacked.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            stacked.forEach {
                it.placeRelative(0, y)
                y += it.height + space
            }
        }
    }
}

/** How the story ended, then Play again, the button to prefer, and the way back to the menu. */
@Composable
private fun Ending(closing: Closing, onPlayAgain: () -> Unit, onMenu: () -> Unit) {
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Heading(closing.title)
        closing.text?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
        BookButton("Play again", onPlayAgain, look = ButtonLook.Filled)
        BookButton("Back to the menu", onMenu)
    }
}

/** The pick whose details are open over the page, if any. */
private val PlayScreen.Open?.details: Creation.Choice?
    get() = when (this) {
        is PlayScreen.Open.Details -> choice
        null, PlayScreen.Open.Party, PlayScreen.Open.Journal, PlayScreen.Open.Leaving, PlayScreen.Open.Restarting, is PlayScreen.Open.EndingEarly -> null
    }

/** How tall the painting across the top of one page is at this width. */
private val WidthClass.banner: Dp
    get() = when (this) {
        WidthClass.Phone, WidthClass.Desktop -> Sizes.banner
        WidthClass.Tablet -> Sizes.tabletBanner
    }

/** The most of the page the choices take before they scroll, leaving the rest to the scene. */
private const val CHOICES_SHARE = 0.6f

/** Whether this is Ctrl+S, or ⌘S on a Mac, pressed: the keys that save the run. */
internal fun KeyEvent.savesTheRun(): Boolean = type == KeyEventType.KeyDown && key == Key.S && (isCtrlPressed || isMetaPressed)

/** Whether this is Ctrl+J, or ⌘J on a Mac, pressed: the keys that open the journal or put it away. */
internal fun KeyEvent.togglesTheJournal(): Boolean = type == KeyEventType.KeyDown && key == Key.J && (isCtrlPressed || isMetaPressed)

/** Whether this is Ctrl+I, or ⌘I on a Mac, pressed: the keys that open the party's sheets or put them away. */
internal fun KeyEvent.togglesTheSheets(): Boolean = type == KeyEventType.KeyDown && key == Key.I && (isCtrlPressed || isMetaPressed)

// The party's drawer holds the keyboard once a control in it is pressed, so the page's keys for the drawers and saving
// are read there too.
private fun drawerKeys(event: KeyEvent, intents: PlayIntents): Boolean {
    when {
        event.togglesTheSheets() -> intents.toggleParty()
        event.togglesTheJournal() -> intents.toggleJournal()
        event.savesTheRun() -> intents.save()
        else -> return false
    }
    return true
}

/** What the player is told of a save of theirs that failed; what the store said is under the notice's details. */
internal const val NOT_SAVED = "Not saved."

/** What the player is told of an autosave that failed; what the store said is under the notice's details. */
internal const val AUTOSAVE_FAILED = "Autosave failed."

/** What came of the player's save, told when the reader is next free. */
@Composable
private fun SaveNote(said: String) {
    Text(said, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.accent, style = MaterialTheme.typography.bodyLarge)
}
