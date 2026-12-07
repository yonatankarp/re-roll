package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.Sizes

/** What the game is made with, and the credit the book's fonts ask for. */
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
    }
}
