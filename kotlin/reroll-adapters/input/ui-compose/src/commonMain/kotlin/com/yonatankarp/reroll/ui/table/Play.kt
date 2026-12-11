package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.creation.ChoiceDetails
import com.yonatankarp.reroll.ui.creation.CreationStep
import com.yonatankarp.reroll.ui.creation.HeroCard
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Display
import com.yonatankarp.reroll.ui.look.Divider
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Medallion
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
 * row, whose buttons stay in view and pressable. Menu, whenever a page is shown, sends [onLeave] up, the way the
 * platform's back leaves. While the story goes on the run is saved by Save or Ctrl+S (⌘S on a Mac), what came of it, or of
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
    onLeave: () -> Unit,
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
        Leaf(screen, page, width, Modifier.turnedBy(turn), heading, pick, give, intents, onMenu, onLeave)
    }
    // The page takes the keyboard back as a drawer, which may have taken it, is put away.
    Box(
        Modifier.fillMaxSize().onGloballyPositioned { screenTop = it.positionInRoot().y }.then(keys)
            .holdsTheKeyboard(leaf to (screen.open == PlayScreen.Open.Journal || screen.open == PlayScreen.Open.Party)),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (width) {
            WidthClass.Desktop -> Book(
                // A hero being made takes the left page while it is; else the painting, with the party under it.
                left = {
                    when (val hero = page?.making?.hero) {
                        null -> {
                            LeftPage(screen, Modifier.weight(1f).fillMaxWidth())
                            page?.party?.takeIf { it.isNotEmpty() }?.let { PartyRow(it, Modifier.padding(top = Sizes.wide)) }
                        }
                        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { HeroCard(hero) }
                    }
                },
                right = { Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Sizes.margin), content = leafContent) },
            )
            WidthClass.Tablet, WidthClass.Phone -> BoxWithConstraints(Modifier.fillMaxSize()) {
                // A short window keeps the page its room to read and choose in: the band gives up what the page needs,
                // and is left out when too little of it is left to show.
                val band = minOf(width.banner, maxHeight - with(LocalDensity.current) { Sizes.readingRoom.toDp() })
                Column(Modifier.fillMaxSize()) {
                    if (band >= Sizes.leastBanner) {
                        Painting(screen, Modifier.padding(start = Sizes.margin, top = Sizes.near, end = Sizes.margin).fillMaxWidth().height(band))
                    }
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
            // A pick's details can be opened on a page still coming in, so its Choose waits for the page as a press on it does.
            else -> PickDetails(open.choice, width, underTheHeading, onPick = { option -> page.choiceOf(option)?.let(pick) }, onClose = intents::close)
        }
        is PlayScreen.Open.EndingEarly -> Confirmation(
            "End the adventure here? “${open.choice.label}” ends this adventure. Other choices carry the story on.",
            keep = "Keep playing", leave = "End the adventure here", onKeep = intents::close, onLeave = intents::endHere,
        )
    }
}

/**
 * The page the story is read on, from the top down.
 *
 * - The heading: on a desktop or tablet, the adventure's title with the page's buttons beside it, in the row [heading]
 *   is laid on. The buttons move under the title, together, when the title would otherwise break inside a word. On a
 *   phone, the page's title, with the buttons under it, wrapping when they do not fit on one line.
 * - What came of the last save.
 * - The lines told.
 * - Kept in view below them: the refusal of the last answer, then the choices or how the story ended. These come in as
 *   [turning] has them.
 * - In place of the choices, a step of making a hero. Its presses go to [onPick].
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
    onLeave: () -> Unit,
) {
    val buttons: @Composable () -> Unit = {
        if (page != null && page.party.isNotEmpty()) BookButton(PARTY, intents::toggleParty, description = "The party's sheets")
        if (page != null) BookButton("Journal", intents::toggleJournal, description = "Journal: the story so far and the leads found")
        if (page != null) BookButton("Menu", onLeave, description = "Leave for the menu")
        if (screen.underWay) {
            BookButton("Save", intents::save, description = "Save the game")
            BookButton("Restart", intents::restart, description = "Start the adventure again")
        }
    }
    // On a desktop or a tablet the adventure's title runs at the head of the page, as a book's does, beside the page's
    // buttons, and under them the page's own title: the scene's while the story goes on, the ending's once it has
    // ended, over a fleuron on a desktop. A phone, short of room, heads its page with the page's title alone, or the
    // adventure's where the page has none, its buttons under it.
    val phone = width == WidthClass.Phone
    val closing = page?.closing
    val title = closing?.title ?: page?.title
    val told = if (closing != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
    when (width) {
        // At the largest text a phone's five buttons wrap rather than break their words.
        WidthClass.Phone -> {
            Display(title ?: screen.adventure.title, phone, told)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) { buttons() }
        }
        WidthClass.Tablet, WidthClass.Desktop -> {
            // The buttons go under the running head together when the head would not stand on one line beside them.
            FlowRow(
                Modifier.fillMaxWidth().then(heading),
                horizontalArrangement = Arrangement.spacedBy(Sizes.near, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(Sizes.near),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                RunningHead(screen.adventure.title, Modifier.weight(1f).width(IntrinsicSize.Max))
                // At the larger text sizes the buttons wrap among themselves rather than squeeze the last below a fingertip.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near, Alignment.End), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
                    buttons()
                }
            }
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
                story = { StoryLines(page.lines, phone, Modifier.verticalScroll(rememberScrollState())) },
                refusal = {
                    screen.refusal?.let {
                        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.accent, style = MaterialTheme.typography.titleSmall)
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
        BookButton("Play again", onPlayAgain, look = ButtonLook.Filled)
        BookButton("Back to the menu", onMenu)
    }
}

/** The adventure's title at the head of the page, in small capitals, as a book's running head. */
@Composable
private fun RunningHead(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier, style = MaterialTheme.typography.titleSmall, color = Palette.label)
}

/**
 * Who travels, under the plate: each of the [party] as a medallion, with their name and the first figure their sheet
 * keeps in view beside it, such as hit points, a party too large for one line going on to the next; each read out as
 * one, its figure by its label.
 */
@Composable
private fun PartyRow(party: List<Sheet>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Sizes.wide, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Sizes.near),
    ) {
        party.forEach { member ->
            val figure = member.summary.firstOrNull()
            Row(
                Modifier.clearAndSetSemantics { contentDescription = listOfNotNull(member.title, figure?.let { "${it.label} ${it.value}" }).joinToString(", ") },
                horizontalArrangement = Arrangement.spacedBy(Sizes.apart),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Medallion(member.title, Sizes.medallion)
                Column {
                    Text(member.title, style = MaterialTheme.typography.bodyMedium, color = Palette.ink)
                    figure?.let { Text(it.value, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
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

/** What came of the player's save, told when the reader is next free: a check, then the words. */
@Composable
private fun SaveNote(said: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Sizes.near),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Glyph.Check.vector, null, Modifier.size(Sizes.icon), tint = Palette.success)
        Text(said, style = MaterialTheme.typography.titleSmall)
    }
}
