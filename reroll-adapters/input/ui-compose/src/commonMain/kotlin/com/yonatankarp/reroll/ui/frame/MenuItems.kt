package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.BookSlider
import com.yonatankarp.reroll.ui.look.FrameShortcut
import com.yonatankarp.reroll.ui.look.Glyph
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Ribbons
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.SwitchRow
import kotlin.math.roundToInt

/**
 * What the bar's Menu holds. During a [game], at its top: the saved games, to load one or come back (Ctrl+L, ⌘L on a
 * Mac); Undo, which takes back the last choice (Ctrl+Z, ⌘Z on a Mac) and is unavailable where it cannot be; Restart,
 * while the story goes on; and the way back to the menu, asked first where the run would be lost. Then, always, three
 * ribbons: Sound & text, what the player hears ([sound], [onSound]) and the text size ([onTextSize]); At the table, the
 * switch of the odds written in words beside the choices ([oddsInWords], [onOddsInWords]); and About, with the
 * credit the game's content asks to be given. Which
 * ribbon is open is the Menu's own, like a scroll: the game does not wait on it.
 */
@Composable
internal fun MenuItems(
    game: GameBar?,
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    sound: SoundSettings,
    onSound: (SoundSettings) -> Unit,
    oddsInWords: Boolean = true,
    onOddsInWords: (Boolean) -> Unit = {},
) {
    game?.let {
        Row {
            // A desktop's menu saves too, naming its key. A phone saves from More.
            if (LocalKeyNames.current?.spoken == true) {
                BookButton(SAVE_GAME, it.intents::save, enabled = it.underWay, glyph = Glyph.Save, command = FrameShortcut.Save)
            }
            BookButton(LOAD_A_GAME, it.onSaves, description = "Load a saved game", command = FrameShortcut.Saves)
            // A difficulty that takes nothing back offers no Undo, and so names no key for it.
            if (!it.undoForbidden) {
                BookButton(UNDO, it.intents::undo, enabled = it.undoable, glyph = Glyph.Undo, command = FrameShortcut.Undo)
            }
            BookButton("Restart", it.intents::restart, enabled = it.underWay, description = "Start the adventure again")
            BookButton("Back to the menu", it.onLeave, description = "Leave for the menu")
        }
    }
    var open by rememberSaveable { mutableStateOf(MenuTab.Sound) }
    Ribbons(MenuTab.entries, open, { it.label }, { open = it })
    when (open) {
        MenuTab.Sound -> {
            SoundPanel(sound, onSound)
            TextSizeSlider(textSize, onTextSize)
        }
        MenuTab.Table -> {
            SwitchRow(ODDS_IN_WORDS, oddsInWords, Glyph.D20, onOddsInWords)
            HorizontalDivider(thickness = Sizes.line, color = Palette.edge)
            Text(ODDS_NOTE, color = Palette.muted, style = MaterialTheme.typography.bodyMedium)
        }
        MenuTab.About -> About(game?.credits.orEmpty())
    }
}

/** The Menu's ribbons, by their [label]. */
internal enum class MenuTab(val label: String) {
    /** What the player hears and how large the words are. */
    Sound("Sound & text"),

    /** How the game talks at the table. */
    Table("At the table"),

    /** What the game is made with. */
    About("About"),
}

/**
 * The text size as a slider, a step at a time, its name and share printed, with A− and A+ at its ends, each
 * unavailable at its end, a step down and up as the slider's arrows are ([onTextSize]).
 */
@Composable
private fun TextSizeSlider(textSize: TextSize, onTextSize: (TextSize) -> Unit) {
    val smaller = textSize.smaller
    val larger = textSize.larger
    val words = "${textSize.name}, ${textSize.percent}%"
    BookSlider(
        TEXT_SIZE,
        textSize.ordinal.toFloat(),
        0f..TextSize.entries.lastIndex.toFloat(),
        keyStep = 1f,
        printed = words,
        said = "${textSize.name}, ${textSize.percent} percent",
        onChange = { at -> TextSize.entries[at.roundToInt()].takeIf { it != textSize }?.let(onTextSize) },
        low = { BookButton("A−", { smaller?.let(onTextSize) }, enabled = smaller != null, description = "A− Smaller text", command = FrameShortcut.Smaller) },
        high = { BookButton("A+", { larger?.let(onTextSize) }, enabled = larger != null, description = "A+ Larger text", command = FrameShortcut.Larger) },
        steps = TextSize.entries.size - 2,
    )
}

/** The switch of the odds written in words beside the choices. */
internal const val ODDS_IN_WORDS = "Odds in words"

/** What the Menu says under the switch of the odds in words. */
private const val ODDS_NOTE =
    "\"Likely\", \"even odds\" or \"a long shot\" beside your choices. The DM never tells you a foe's armour or a target."

/** The text size slider's name. */
internal const val TEXT_SIZE = "Text size"

/** What the phone's More holds during a [game]: Rest, faded where the scene offers none, and Save. */
@Composable
internal fun MoreItems(game: GameBar) {
    Row {
        BookButton("Rest", game.intents::camp, glyph = Glyph.Rest, unoffered = NONE_NOW.takeUnless { game.rests })
        BookButton("Save", game.intents::save, enabled = game.underWay, description = "Save the game", glyph = Glyph.Save, command = FrameShortcut.Save)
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
internal const val SAVE_GAME = "Save game"
internal const val UNDO = "Undo last choice"
