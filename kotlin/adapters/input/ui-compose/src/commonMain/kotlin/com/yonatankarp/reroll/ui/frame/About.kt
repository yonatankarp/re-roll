package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.yonatankarp.reroll.ui.look.Sizes

/** What the game is made with, and the credit the book's fonts, the game's own sounds and the code it decodes them with ask for. */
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
        Text("Code", style = MaterialTheme.typography.labelMedium)
        CODE_CREDITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

/** The notice of the code the game is built with that asks to be carried with it: Concentus's, under its BSD licence. */
private val CODE_CREDITS = listOf(
    "The game's sounds are decoded with Concentus (https://github.com/lostromb/concentus), Logan Stromberg's Java port " +
        "of the Opus reference library, under this licence:",
    "Copyright (c) by various holding parties, including (but not limited to): Skype Limited, Xiph.Org Foundation, " +
        "CSIRO, Microsoft Corporation, Jean-Marc Valin, Gregory Maxwell, Mark Borgerding, Timothy B. Terriberry, Logan " +
        "Stromberg. All rights are reserved by their respective holders.",
    "Redistribution and use in source and binary forms, with or without modification, are permitted provided that the " +
        "following conditions are met:",
    "* Redistributions of source code must retain the above copyright notice, this list of conditions and the " +
        "following disclaimer.",
    "* Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the " +
        "following disclaimer in the documentation and/or other materials provided with the distribution.",
    "* Neither the name of Internet Society, IETF or IETF Trust, nor the names of specific contributors, may be used " +
        "to endorse or promote products derived from this software without specific prior written permission.",
    "THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\" AND ANY EXPRESS OR IMPLIED " +
        "WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A " +
        "PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY " +
        "DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, " +
        "PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER " +
        "CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR " +
        "OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH " +
        "DAMAGE.",
)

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
