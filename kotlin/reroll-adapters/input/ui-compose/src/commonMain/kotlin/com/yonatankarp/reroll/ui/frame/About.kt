package com.yonatankarp.reroll.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.yonatankarp.reroll.ui.look.BookButton
import com.yonatankarp.reroll.ui.look.ButtonLook
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.resources.Res

/**
 * What the game is made with, and the credit the [content] of the run being played asks to be given, its plugins'
 * attributions and the credits of their pictures and sounds, none off a run; then the credit the book library's SRD
 * 5.2.1, the book's fonts, the game's own sounds, the code it decodes them with and
 * the native code it draws with ask for. Each licence text the native code asks to be carried is folded under its
 * name, so the list stays short on a phone.
 */
@Composable
fun About(content: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.near)) {
        Text("A game of solo adventures, played one choice at a time.", style = MaterialTheme.typography.bodyLarge)
        if (content.isNotEmpty()) {
            Text(CONTENT, style = MaterialTheme.typography.labelMedium)
            content.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
        Text(LIBRARY, style = MaterialTheme.typography.labelMedium)
        Text(SRD_CREDIT, style = MaterialTheme.typography.bodyMedium)
        Text("Fonts", style = MaterialTheme.typography.labelMedium)
        Text(
            "Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps are Solbera's " +
                "recreations of the fonts of the books the game is played from, with fixes by Ryrok, Ners and " +
                "LUCASTUCIOUS, shared under the CC BY-SA 4.0 licence, which comes with the game. The game's copies of " +
                "Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set one OS/2 flag, " +
                "USE_TYPO_METRICS (modified 2026-12-11), so Windows sets their lines as other systems do. Mr Eaves Small " +
                "Caps is unchanged.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Sounds", style = MaterialTheme.typography.labelMedium)
        SOUND_CREDITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text("Code", style = MaterialTheme.typography.labelMedium)
        CODE_CREDITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        NATIVE_CREDITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        NATIVE_LICENCES.forEach { (name, file) -> Licence(name, file) }
        Text(KEYCHAIN_CREDIT, style = MaterialTheme.typography.bodyMedium)
        KEYCHAIN_LICENCES.forEach { (name, file) -> Licence(name, file) }
        Text(
            "The Java libraries the game runs on are listed with their licences in THIRD_PARTY_LIBRARIES.md, which comes " +
                "with the game; those under the Apache License 2.0 are under this text:",
            style = MaterialTheme.typography.bodyMedium,
        )
        Licence(APACHE, APACHE_FILE)
    }
}

/**
 * A licence's [name], pressed to unfold its text, read from [file] in the game's licences and shown flowing to the
 * page's width, and pressed again to fold it, read out as shown or hidden. Whether it is unfolded is About's own,
 * like a scroll.
 */
@Composable
private fun Licence(name: String, file: String) {
    var unfolded by rememberSaveable(name) { mutableStateOf(false) }
    BookButton(
        name,
        { unfolded = !unfolded },
        Modifier.semantics { stateDescription = if (unfolded) SHOWN else HIDDEN },
        look = ButtonLook.Quiet,
    )
    if (unfolded) {
        val text by produceState("", file) { value = flowing(Res.readBytes("files/licences/$file.txt").decodeToString()) }
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The heading of the credit the run's content asks to be given. */
internal const val CONTENT = "Adventure and rules"

/** The licence most of the Java libraries and two of the native ones are under. */
private const val APACHE = "Apache License 2.0"

/** The file the Apache License 2.0's text is in. */
private const val APACHE_FILE = "apache-2.0"

/** The native code the game draws its pages with, and the credit sentences its licences ask for in so many words. */
private val NATIVE_CREDITS = listOf(
    "The game draws its pages with Skia, through skiko, built with the libraries below; each name opens its licence.",
    "Portions of this software are copyright © 1996-2026 The FreeType Project (https://freetype.org). All rights " +
        "reserved.",
    "This software is based in part on the work of the Independent JPEG Group.",
    "This product includes DNG technology under license by Adobe Systems Incorporated.",
)

/** Each native library the game carries, by name, and the file in the game's licences its licence text is in. */
private val NATIVE_LICENCES = listOf(
    "Skia" to "skia",
    "ICU" to "icu",
    "HarfBuzz" to "harfbuzz",
    "FreeType" to "freetype",
    "libpng" to "libpng",
    "zlib" to "zlib",
    "libjpeg-turbo" to "libjpeg-turbo",
    "libwebp" to "libwebp",
    "Expat" to "expat",
    "Wuffs" to APACHE_FILE,
    "Piex" to APACHE_FILE,
    "DNG SDK" to "dng-sdk",
    "Spider Symbol, a font Skia embeds" to "spider-symbol",
)

/** What keeps the Store's tokens in the system's keychain, whose licences ask to be carried with the game. */
internal const val KEYCHAIN_CREDIT =
    "The Store keeps tokens in the system's keychain with java-keyring, jkeychain, dbus-java and secret-service, which " +
        "log through SLF4J; each name opens its licence."

/** Each of those libraries, by name, and the file in the game's licences its licence text is in. */
private val KEYCHAIN_LICENCES = listOf(
    "java-keyring" to "java-keyring",
    "jkeychain" to "jkeychain",
    "dbus-java" to "dbus-java",
    "secret-service" to "secret-service",
    "SLF4J" to "slf4j",
)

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
    "Audio: “Five Armies” by Kevin MacLeod (incompetech.com), from " +
        "https://incompetech.com/music/royalty-free/index.html?isrc=USUAN1100875, under the Creative Commons Attribution " +
        "4.0 licence (https://creativecommons.org/licenses/by/4.0/); the first 100 seconds, loudness-normalised and faded " +
        "in and out, re-encoded to Opus.",
    "Sounds from https://kenney.nl/assets/music-jingles by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sounds from https://kenney.nl/assets/rpg-audio by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sounds from https://kenney.nl/assets/casino-audio by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sounds from https://kenney.nl/assets/impact-sounds by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sounds from https://kenney.nl/assets/interface-sounds by Kenney (kenney.nl), under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sound from https://opengameart.org/node/78965 (Just a random fanfare) by Spring Spring, under CC0 1.0 (public " +
        "domain, https://creativecommons.org/publicdomain/zero/1.0/).",
    "Sound from https://opengameart.org/node/69666 (Triumphant) by Emma_MA, under CC0 1.0 (public domain, " +
        "https://creativecommons.org/publicdomain/zero/1.0/).",
)

/** The heading of the book library's credit, and the credit its SRD 5.2.1 asks to be given, with what was changed. */
internal const val LIBRARY = "Book library"
internal const val SRD_CREDIT =
    "This work includes material from the System Reference Document 5.2.1 (\u201cSRD 5.2.1\u201d) by Wizards of the " +
        "Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons " +
        "Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode. " +
        "The book library's copy was extracted from the PDF as text and cut into one section a heading; its layout, " +
        "tables and art are lost."
