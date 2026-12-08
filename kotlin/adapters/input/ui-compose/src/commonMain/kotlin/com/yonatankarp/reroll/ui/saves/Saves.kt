package com.yonatankarp.reroll.ui.saves

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.yonatankarp.reroll.ui.frame.Confirmation
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookCard
import com.yonatankarp.reroll.ui.look.Heading
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** The tag of a scene's painting drawn on a save's card, for the tests that look for it. */
const val SAVE_PAINTING = "save painting"

/**
 * The saved games, newest first, a card each: the scene's painting, who the save shows, the adventure, the scene, and
 * who kept it and when. Pressing a card loads it ([onLoad]); each has its own Delete ([onDelete]), asked first, the
 * save kept unless the player says to delete it ([onKeep], [onConfirmDelete]). A save whose card cannot be read can
 * only be deleted. On a phone the title stands above the way back to the menu ([onBack]); wider, beside it.
 */
@Composable
fun Saves(
    screen: SavesScreen,
    width: WidthClass,
    onLoad: (SaveEntry.Loadable) -> Unit,
    onDelete: (SaveEntry) -> Unit,
    onKeep: () -> Unit,
    onConfirmDelete: () -> Unit,
    onBack: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(Sizes.margin), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = Sizes.column).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Sizes.margin),
        ) {
            when (width) {
                WidthClass.Phone -> {
                    Heading("Load a game")
                    BookButton("Back to the menu", onBack)
                }
                WidthClass.Tablet, WidthClass.Desktop -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Heading("Load a game", Modifier.weight(1f))
                    BookButton("Back to the menu", onBack)
                }
            }
            when (screen) {
                SavesScreen.Listing -> Unit
                is SavesScreen.Listed -> Listed(screen, onLoad, onDelete)
            }
        }
    }
    val deleting = when (screen) {
        SavesScreen.Listing -> null
        is SavesScreen.Listed -> screen.deleting
    }
    if (deleting != null) {
        Confirmation(
            "Delete this save? ${deleting.label}. It can't be brought back.",
            keep = "Keep it", leave = "Delete", onKeep = onKeep, onLeave = onConfirmDelete,
        )
    }
}

@Composable
private fun Listed(screen: SavesScreen.Listed, onLoad: (SaveEntry.Loadable) -> Unit, onDelete: (SaveEntry) -> Unit) {
    screen.refusal?.let {
        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Palette.accent, style = MaterialTheme.typography.bodyLarge)
    }
    if (screen.saves.isEmpty()) {
        Text("No saved games yet.", style = MaterialTheme.typography.bodyLarge)
        return
    }
    screen.saves.forEach { save ->
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalAlignment = Alignment.CenterVertically) {
            when (save) {
                is SaveEntry.Loadable -> Loadable(save, save.picture?.let { screen.pictures[it] }, Modifier.weight(1f), onLoad)
                is SaveEntry.Damaged -> Damaged(save, Modifier.weight(1f))
            }
            BookButton("Delete", { onDelete(save) }, description = "Delete ${save.label}")
        }
    }
}

@Composable
private fun Loadable(save: SaveEntry.Loadable, picture: ImageBitmap?, modifier: Modifier, onLoad: (SaveEntry.Loadable) -> Unit) {
    BookCard({ onLoad(save) }, modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(Sizes.apart), verticalAlignment = Alignment.CenterVertically) {
            picture?.let { Image(it, null, Modifier.size(Sizes.sceneWidth, Sizes.sceneHeight).testTag(SAVE_PAINTING), contentScale = ContentScale.Crop) }
            Column(Modifier.padding(Sizes.apart), verticalArrangement = Arrangement.spacedBy(Sizes.near / 2)) {
                Text(save.heading, style = MaterialTheme.typography.titleMedium)
                save.adventureTitle?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                save.scene?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(save.kept, style = MaterialTheme.typography.labelMedium, color = Palette.muted)
            }
        }
    }
}

@Composable
private fun Damaged(save: SaveEntry.Damaged, modifier: Modifier) {
    Column(
        modifier.border(Sizes.line, Palette.edge, MaterialTheme.shapes.medium).background(Palette.panel, MaterialTheme.shapes.medium).padding(Sizes.apart),
        verticalArrangement = Arrangement.spacedBy(Sizes.near / 2),
    ) {
        Text("Damaged save", style = MaterialTheme.typography.titleMedium)
        Text("${save.label}: it can't be opened, but you can delete it.", style = MaterialTheme.typography.bodyMedium)
        Text(save.why, style = MaterialTheme.typography.labelMedium, color = Palette.muted)
    }
}
