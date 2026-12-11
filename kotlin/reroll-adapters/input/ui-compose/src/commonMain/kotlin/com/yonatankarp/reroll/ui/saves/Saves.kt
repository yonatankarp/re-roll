package com.yonatankarp.reroll.ui.saves

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.frame.Letter
import com.yonatankarp.reroll.ui.frame.NoticeLine
import com.yonatankarp.reroll.ui.frame.NumberKeys
import com.yonatankarp.reroll.ui.frame.ONE_MOMENT
import com.yonatankarp.reroll.ui.frame.TRY_AGAIN
import com.yonatankarp.reroll.ui.frame.Waiting
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.frame.holdsTheKeyboard
import com.yonatankarp.reroll.ui.frame.movedByArrows
import com.yonatankarp.reroll.ui.look.Book
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.KeyHint
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Pinned
import com.yonatankarp.reroll.ui.look.Plate
import com.yonatankarp.reroll.ui.look.Seal
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.paper

/** The tag of a scene's painting drawn on a save's row, for the tests that look for it. */
const val SAVE_PAINTING = "save painting"

/**
 * The saved games, shelved under their adventures, each a row: the wax seal of its number key, its scene's painting,
 * the scene, and who it shows and when it was kept, the autosave of the run being played marked Current. Pressing a
 * row, its number key, or moving the keyboard's focus to it with the arrows selects it ([onSelect]); Return on it loads it. The save selected is laid out with its painting,
 * its adventure and its words, with Load this game ([onLoad]) and Delete, which asks first ([onDelete]), the save kept
 * unless the player says to delete it ([onKeep], [onConfirmDelete]); kept, the focus goes back to Delete, and deleted,
 * to the save that takes its place, or with none left, to Back ([onBack]), read as back to the game when the saves were
 * opened from a run ([fromARun]), else to the menu. A save whose card cannot be read can only be
 * deleted. On a desktop the open book: the save selected on the left page, the list on the right with Back and the
 * keys at its foot; on a tablet or a phone one page, Back at its top, and Load and Delete pinned at its foot. While a
 * save is thrown away, Load and Delete cannot be pressed; where the saves cannot be listed, the list says so, with Try
 * again ([onRetry]).
 */
@Composable
fun Saves(
    screen: SavesScreen,
    width: WidthClass,
    onSelect: (SaveEntry) -> Unit,
    onLoad: (SaveEntry.Loadable) -> Unit,
    onDelete: (SaveEntry) -> Unit,
    onKeep: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    fromARun: Boolean = false,
) {
    val listed = when (screen) {
        SavesScreen.Listing, is SavesScreen.Failed -> null
        is SavesScreen.Listed -> screen
    }
    val busy = listed?.busy == true
    val selected = listed?.let { it.saves.firstOrNull { save -> save.name == it.selected } }
    val rows = remember { mutableMapOf<SaveName, FocusRequester>() }
    val backButton = remember { FocusRequester() }
    // The letter put away gives the focus back to Delete, which pressed it; once the save asked about is gone, Delete
    // may be gone with it, so the focus goes on to the row that takes its place.
    var asked by remember { mutableStateOf<SaveName?>(null) }
    LaunchedEffect(listed?.saves, listed?.refusal) {
        val gone = asked ?: return@LaunchedEffect
        when {
            listed?.refusal != null -> asked = null
            listed != null && listed.saves.none { it.name == gone } -> {
                asked = null
                withFrameNanos {}
                (listed.selected?.let { rows[it] } ?: backButton).requestFocus()
            }
        }
    }
    val numbers = remember { NumberKeys() }
    val keys = Modifier.onKeyEvent { event ->
        val save = numbers.picked(event)?.let { listed?.saves?.getOrNull(it - 1) }
        save?.let {
            onSelect(it)
            rows[it.name]?.requestFocus()
        }
        save != null
    }.holdsTheKeyboard(listed != null, fromTheTop = true)
    val list = @Composable { modifier: Modifier ->
        when (screen) {
            SavesScreen.Listing -> Waiting(ONE_MOMENT, modifier)
            // A phone's page pins its Try again at its foot.
            is SavesScreen.Failed -> key(screen.attempt) { NoticeLine(screen.notice, modifier, onRetry.takeIf { width == WidthClass.Desktop }) }
            // While a save is being deleted, Return on a row loads nothing, as Load this game is not pressable.
            is SavesScreen.Listed -> SaveList(screen, onSelect, { if (!screen.busy) onLoad(it) }, rows, modifier)
        }
    }
    val back = @Composable {
        BookButton("Back", onBack, Modifier.focusRequester(backButton), look = ButtonLook.Text, description = if (fromARun) "Back to the game" else "Back to the menu", glyph = Glyph.Back)
    }
    val delete = @Composable { save: SaveEntry, modifier: Modifier ->
        BookButton(
            "Delete", { asked = save.name; onDelete(save) }, modifier,
            look = ButtonLook.Destructive, enabled = !busy, description = "Delete ${save.label}", glyph = Glyph.Trash,
        )
    }
    val load = @Composable { save: SaveEntry, modifier: Modifier ->
        when (save) {
            is SaveEntry.Loadable -> BookButton(LOAD, { onLoad(save) }, modifier, look = ButtonLook.Filled, enabled = !busy)
            // A damaged save cannot be opened, as the words beside it say.
            is SaveEntry.Damaged -> BookButton(LOAD, {}, modifier, look = ButtonLook.Filled, enabled = false)
        }
    }
    when (width) {
        WidthClass.Desktop -> Book(
            left = { if (listed != null && selected != null) Selected(selected, listed.pictures, load, delete) },
            right = {
                Heading(TITLE)
                Column(Modifier.weight(1f).padding(top = Sizes.margin), verticalArrangement = Arrangement.spacedBy(Sizes.margin)) {
                    list(Modifier.fillMaxWidth())
                }
                Row(Modifier.padding(top = Sizes.margin), verticalAlignment = Alignment.CenterVertically) {
                    back()
                    Spacer(Modifier.weight(1f))
                    if (!listed?.saves.isNullOrEmpty()) KeyHint(listOf(Glyph.ArrowUp, Glyph.ArrowDown), "load", ROWS_SAID)
                }
            },
            modifier = keys,
        )
        WidthClass.Tablet, WidthClass.Phone -> Column(Modifier.fillMaxSize().paper().then(keys)) {
            Column(
                Modifier.weight(1f).padding(horizontal = Sizes.phoneMargin, vertical = Sizes.margin),
                verticalArrangement = Arrangement.spacedBy(Sizes.margin),
            ) {
                back()
                Heading(TITLE)
                list(Modifier.weight(1f))
            }
            selected?.let { save ->
                Pinned {
                    load(save, Modifier.weight(1f))
                    delete(save, Modifier)
                }
            }
            if (screen is SavesScreen.Failed) Pinned { BookButton(TRY_AGAIN, onRetry, Modifier.weight(1f), look = ButtonLook.Filled) }
        }
    }
    listed?.deleting?.let { deleting ->
        val keep = { asked = null; onKeep() }
        Letter(
            "Delete this save?",
            keep,
            body = { Text("${deleting.label}. A deleted save can't be brought back.", style = MaterialTheme.typography.bodyLarge) },
        ) { first ->
            BookButton("Keep it", keep, first, keycap = ESC)
            BookButton("Delete", onConfirmDelete, look = ButtonLook.Destructive, glyph = Glyph.Trash)
        }
    }
}

/** The save selected: its painting in its plate, its adventure, who it shows, its scene and when it was kept, then Load and Delete. */
@Composable
private fun ColumnScope.Selected(
    save: SaveEntry,
    pictures: Map<PicturePath, ImageBitmap>,
    load: @Composable (SaveEntry, Modifier) -> Unit,
    delete: @Composable (SaveEntry, Modifier) -> Unit,
) {
    val picture = when (save) {
        is SaveEntry.Loadable -> save.picture?.let { pictures[it] }
        is SaveEntry.Damaged -> null
    }
    if (picture != null) {
        Plate(Modifier.weight(1f).fillMaxWidth()) { Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    } else {
        Spacer(Modifier.weight(1f))
    }
    Column(Modifier.padding(top = Sizes.wide), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        when (save) {
            is SaveEntry.Loadable -> {
                Heading(save.adventure.title)
                save.adventureTitle?.let { Text(save.heading, style = MaterialTheme.typography.bodyLarge) }
                Text(listOfNotNull(save.scene, save.kept).joinToString(", "), style = MaterialTheme.typography.bodyMedium)
            }
            is SaveEntry.Damaged -> {
                Heading(DAMAGED)
                Text("${save.label}: it can't be opened, but you can delete it.", style = MaterialTheme.typography.bodyLarge)
                Text(save.why, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = Sizes.wide), verticalAlignment = Alignment.CenterVertically) {
        load(save, Modifier)
        Spacer(Modifier.weight(1f))
        delete(save, Modifier)
    }
}

/**
 * The saves, each adventure's under its title, a row each, numbered in order; or where there are none, words saying
 * so; above them why the last could not be deleted. It scrolls where it runs past its page.
 */
@Composable
private fun SaveList(
    screen: SavesScreen.Listed,
    onSelect: (SaveEntry) -> Unit,
    onLoad: (SaveEntry.Loadable) -> Unit,
    rows: MutableMap<SaveName, FocusRequester>,
    modifier: Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        screen.refusal?.let { NoticeLine(it) }
        // Told as each comes, when the reader is free: a save just deleted, and that none is left.
        val told = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        screen.deleted?.let { Text("${it.label} deleted.", told, style = MaterialTheme.typography.bodyMedium) }
        if (screen.saves.isEmpty()) {
            Text(NONE_KEPT, told, style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Column(Modifier.selectableGroup().movedByArrows(), verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
            screen.saves.forEachIndexed { place, save ->
                if (screen.saves.getOrNull(place - 1)?.name?.adventure != save.name.adventure) {
                    Text(save.shelf, if (place > 0) Modifier.padding(top = Sizes.margin) else Modifier, style = MaterialTheme.typography.titleSmall, color = Palette.label)
                }
                val picture = when (save) {
                    is SaveEntry.Loadable -> save.picture?.let { screen.pictures[it] }
                    is SaveEntry.Damaged -> null
                }
                SaveRow(save, place + 1, picture, save.name == screen.selected, onSelect, onLoad, rows.getOrPut(save.name) { FocusRequester() })
            }
        }
    }
}

/**
 * A save's row: the seal of its [number], its scene's [picture], its scene, and who it shows and when it was kept,
 * deep oxblood where it is [selected]. Pressed, or reached by the keyboard, it is selected; Return on it loads it.
 */
@Composable
private fun SaveRow(
    save: SaveEntry,
    number: Int,
    picture: ImageBitmap?,
    selected: Boolean,
    onSelect: (SaveEntry) -> Unit,
    onLoad: (SaveEntry.Loadable) -> Unit,
    focus: FocusRequester,
) {
    val loads = Modifier.onPreviewKeyEvent { event ->
        val enter = event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter)
        when (save) {
            is SaveEntry.Loadable -> enter.also { if (it) onLoad(save) }
            is SaveEntry.Damaged -> false
        }
    }
    BookCard(
        { onSelect(save) },
        Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { if (it.isFocused && !selected) onSelect(save) }.then(loads),
        chosen = selected,
    ) {
        Row(
            Modifier.heightIn(min = Sizes.choice).padding(start = Sizes.apart, top = Sizes.near, end = Sizes.wide + Sizes.apart, bottom = Sizes.near),
            horizontalArrangement = Arrangement.spacedBy(Sizes.margin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // On the selected row's leather the wax is ringed in the page's colour, as a tile's corner seal is.
            Seal(number, if (selected) Modifier.border(Sizes.rule, Palette.parchment, CircleShape).padding(Sizes.rule) else Modifier)
            picture?.let {
                Image(it, null, Modifier.width(Sizes.thumbWidth).aspectRatio(SCENE).clip(MaterialTheme.shapes.small).testTag(SAVE_PAINTING), contentScale = ContentScale.Crop)
            }
            val (title, words) = when (save) {
                is SaveEntry.Loadable -> (save.scene ?: save.heading) to listOfNotNull(save.heading.takeIf { save.adventureTitle != null }, save.kept)
                is SaveEntry.Damaged -> DAMAGED to listOf(save.label)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (selected) Palette.foil else Color.Unspecified)
                Text(words.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = if (selected) Palette.accentInk else Color.Unspecified)
                // On its own line, so it never crowds the words on a phone or in large text.
                if (save is SaveEntry.Loadable && save.current) CurrentMark(selected)
            }
        }
    }
}

/** The mark on the autosave of the run being played, a wax-red pill, ringed in the page's colour on the selected row's leather. */
@Composable
private fun CurrentMark(selected: Boolean) {
    Surface(shape = CircleShape, color = Palette.fill, border = BorderStroke(Sizes.line, if (selected) Palette.parchment else Palette.fillEdge)) {
        Text(CURRENT, Modifier.padding(horizontal = Sizes.near), style = MaterialTheme.typography.labelMedium, color = Palette.accentInk)
    }
}

/** The screen's title, the primary step, a damaged save's heading, and what the keys' hint is read out as. */
private const val TITLE = "Load a game"
private const val LOAD = "Load this game"
private const val DAMAGED = "Damaged save"
private const val NONE_KEPT = "No saved games yet."
private const val ROWS_SAID = "Arrow keys move between saves; Return loads the chosen one; each save's number key chooses it directly"

/** A scene's painting on a row, sixteen wide to nine tall. */
private const val SCENE = 16f / 9f
