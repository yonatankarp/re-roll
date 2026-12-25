package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.ui.fixtures.APACHE_LICENCE
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.SKIA
import com.yonatankarp.reroll.ui.fixtures.SKIAS_COPYRIGHT
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.openAbout
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

// About, in the bar's Menu: the credits the licences of what the game carries ask for in so many words, and the
// licence texts the native code it draws with and the libraries the Store's keychain is reached through ask to be
// carried with it, each folded under its name.
@OptIn(ExperimentalTestApi::class)
class AboutTest {
    @Test
    fun `about gives each credit sentence the licences ask for and says which of the book's fonts are modified`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = CREDITS

        // When
        openAbout()
        settled()
        val actual = CREDITS.filter { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each name of Skia and the first libraries it is built with opens the licence it asks to be carried with the game`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = SKIA_LICENCES.keys.toList()

        // When
        openAbout()
        settled()
        val actual = SKIA_LICENCES.filter { (name, line) -> opens(name, line) }.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each name of the rest of the native code opens the licence it asks to be carried with the game`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = NATIVE_LICENCES.keys.toList()

        // When
        openAbout()
        settled()
        val actual = NATIVE_LICENCES.filter { (name, line) -> opens(name, line) }.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each name of the Java libraries opens the licence they ask to be carried with the game`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = JAVA_LICENCES.keys.toList()

        // When
        openAbout()
        settled()
        val actual = JAVA_LICENCES.filter { (name, line) -> opens(name, line) }.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence's text is folded away until its name is pressed`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 0

        // When
        openAbout()
        settled()
        val actual = onAllNodesWithText(SKIAS_COPYRIGHT, substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a licence unfolded is read as shown on its name`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = SHOWN

        // When
        openAbout()
        settled()
        onNodeWithText(SKIA).performScrollTo().performClick()
        settled()
        val actual = onNodeWithText(SKIA).fetchSemanticsNode().config[SemanticsProperties.StateDescription]

        // Then
        assertEquals(expected, actual)
    }

    /**
     * Presses the licence's [name], tells whether a [line] of its text is then shown, and presses it again, folding it
     * away so the next licence's text is the only one shown.
     */
    private fun ComposeUiTest.opens(name: String, line: String): Boolean {
        onNodeWithText(name).performScrollTo().performClick()
        val shown = runCatching {
            waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(line, substring = true).fetchSemanticsNodes().isNotEmpty() }
        }.isSuccess
        onNodeWithText(name).performScrollTo().performClick()
        settled()
        return shown
    }

    private companion object {
        /**
         * The sentences the licences ask the game to say: the font's change, by CC BY-SA, and FreeType's, the
         * Independent JPEG Group's and the DNG SDK's credits.
         */
        val CREDITS = listOf(
            "This work includes material from the System Reference Document 5.2.1 (“SRD 5.2.1”) by Wizards of the Coast " +
                "LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons " +
                "Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.",
            "The game's copies of Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set one OS/2 " +
                "flag, USE_TYPO_METRICS (modified 2026-12-11), so Windows sets their lines as other systems do. Mr Eaves " +
                "Small Caps is unchanged.",
            "Portions of this software are copyright © 1996-2026 The FreeType Project (https://freetype.org). All " +
                "rights reserved.",
            "This software is based in part on the work of the Independent JPEG Group.",
            "This product includes DNG technology under license by Adobe Systems Incorporated.",
            KEYCHAIN_CREDIT,
        )

        // Each name About lists, and a line of the licence text it opens: a copyright holder's or the licence's title. Three
        // lists, each one test, so that no test presses so many that it outlasts a test's minute on a loaded machine.

        /** Skia and the first of the libraries it is built with. */
        val SKIA_LICENCES = linkedMapOf(
            SKIA to SKIAS_COPYRIGHT,
            "ICU" to "Copyright © 2016-2025 Unicode, Inc.",
            "HarfBuzz" to "Ebrahim Byagowi",
            "FreeType" to "David Turner, Robert Wilhelm, and Werner Lemberg",
            "libpng" to "Copyright (c) 1995-2026 The PNG Reference Library Authors.",
            "zlib" to "Copyright (C) 1995-2022 Jean-loup Gailly and Mark Adler",
        )

        /** The rest of the native code. */
        val NATIVE_LICENCES = linkedMapOf(
            "libjpeg-turbo" to "Copyright (C)2009-2024 D. R. Commander.",
            "libwebp" to "Copyright (c) 2010, Google Inc. All rights reserved.",
            "Expat" to "Copyright (c) 1998-2000 Thai Open Source Software Center Ltd and Clark Cooper",
            "Wuffs" to APACHE_TITLE,
            "Piex" to APACHE_TITLE,
            "DNG SDK" to "DNG SDK License Agreement",
            "Spider Symbol, a font Skia embeds" to "Copyright (c) 2015, Google.",
        )

        /** The Java libraries: those the Store's keychain is reached through, then the Apache License the rest are under. */
        val JAVA_LICENCES = linkedMapOf(
            "java-keyring" to "Copyright (c) 2016-2023, Rex Hoffman and contributors",
            "jkeychain" to "Copyright (c) 2011, Conor McDermottroe",
            "dbus-java" to "Copyright (c) 2005-2006 Matthew Johnson",
            "secret-service" to "Copyright (c) 2019 Sebastian Wiesendahl",
            "SLF4J" to "Copyright (c) 2004-2023 QOS.ch",
            APACHE_LICENCE to APACHE_TITLE,
        )

        /** The Apache License 2.0's own heading. */
        const val APACHE_TITLE = "Version 2.0, January 2004"
    }
}
