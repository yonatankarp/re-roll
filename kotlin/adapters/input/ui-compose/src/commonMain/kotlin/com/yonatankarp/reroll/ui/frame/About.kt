package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.Sizes

/** What the game is made with, and the credit the book's fonts and the game's own sounds ask for. */
@Composable
fun About() {
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text("A game of solo adventures, played one choice at a time.", style = MaterialTheme.typography.bodyLarge)
        Text("Fonts", style = MaterialTheme.typography.labelMedium)
        Text(
            "Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps are Solbera's " +
                "recreations of the fonts of the books the game is played from, with fixes by Ryrok, Ners and " +
                "LUCASTUCIOUS, shared under the CC BY-SA 4.0 licence, which comes with the game.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Sounds", style = MaterialTheme.typography.labelMedium)
        SOUND_CREDITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

/** A line for each work under a licence that asks to be credited, then one for each pack given away freely. */
private val SOUND_CREDITS = listOf(
    "Audio: “Suonatore di Liuto” by Kevin MacLeod (incompetech.com), from " +
        "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1400023, under the Creative Commons Attribution " +
        "4.0 licence (https://creativecommons.org/licenses/by/4.0/); the first 100 seconds, loudness-normalised and faded " +
        "in and out, re-encoded to Opus.",
    "Audio: “Gathering Darkness” by Kevin MacLeod (incompetech.com), from " +
        "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100849, under the Creative Commons Attribution " +
        "4.0 licence (https://creativecommons.org/licenses/by/4.0/); the first 100 seconds, loudness-normalised and faded " +
        "in and out, re-encoded to Opus.",
    "Sounds from https://kenney.nl/assets/music-jingles by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sounds from https://kenney.nl/assets/rpg-audio by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
)
