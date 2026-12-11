package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.Subheading

/**
 * What the bar's Menu holds. During a [game]: the saved games, to load one or come back (Ctrl+L, ⌘L on a Mac); Undo, which takes back the last choice (Ctrl+Z, ⌘Z on a Mac) and is
 * unavailable where it cannot be; Restart, while the story goes on; and the way back to the menu, asked first where the
 * run would be lost. Then, always: the text size a step down and up ([onTextSize]), each unavailable at its end; what
 * the player hears ([sound], [onSound]); and about the game.
 */
@Composable
internal fun MenuItems(
    game: GameBar?,
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    sound: SoundSettings,
    onSound: (SoundSettings) -> Unit,
) {
    game?.let {
        Row {
            BookButton(LOAD_A_GAME, it.onSaves, description = "Load a saved game")
            BookButton(UNDO, it.intents::undo, enabled = it.undoable, glyph = Glyph.Undo)
            BookButton("Restart", it.intents::restart, enabled = it.underWay, description = "Start the adventure again")
            BookButton("Back to the menu", it.onLeave, description = "Leave for the menu")
        }
    }
    Subheading("Text size")
    Row {
        val smaller = textSize.smaller
        val larger = textSize.larger
        BookButton("A−", { smaller?.let(onTextSize) }, enabled = smaller != null, description = "A− Smaller text")
        BookButton("A+", { larger?.let(onTextSize) }, enabled = larger != null, description = "A+ Larger text")
    }
    Subheading("Sound")
    SoundPanel(sound, onSound)
    Subheading("About")
    About()
}

/** What the phone's More holds during a [game]: Rest, faded where the scene offers none, and Save. */
@Composable
internal fun MoreItems(game: GameBar) {
    Row {
        BookButton("Rest", game.intents::camp, glyph = Glyph.Rest, unoffered = NONE_NOW.takeUnless { game.rests })
        BookButton("Save", game.intents::save, enabled = game.underWay, description = "Save the game", glyph = Glyph.Save)
    }
}

/** A row of the Menu's buttons, going on to another line where they do not fit. */
@Composable
private fun Row(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Sizes.near), verticalArrangement = Arrangement.spacedBy(Sizes.near)) { content() }
}

/** The Menu's button that opens the saved games. */
internal const val LOAD_A_GAME = "Load a game"

/** The Menu's button that takes back the last choice. */
internal const val UNDO = "Undo last choice"
