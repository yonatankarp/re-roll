package com.yonatankarp.reroll.ui.frame

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A licence's hard-wrapped text shown flowing: its paragraphs joined up, its list items, headings and quoted comments
// on lines of their own, and never a word changed.
class FlowingTest {
    @Test
    fun `a hard-wrapped paragraph flows into one line`() {
        // Given
        val licence = """
            |Redistribution and use in source and binary forms, with or without
            |modification, are permitted provided that the following conditions are
            |met:
        """.trimMargin()
        val expected = "Redistribution and use in source and binary forms, with or without modification, are permitted " +
            "provided that the following conditions are met:"

        // When
        val actual = flowing(licence)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blank line still parts paragraphs`() {
        // Given
        val licence = """
            |Copyright (c) 2011 Google Inc. All rights reserved. Redistribution is
            |permitted.
            |
            |
            |THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
            |"AS IS".
        """.trimMargin()
        val expected = "Copyright (c) 2011 Google Inc. All rights reserved. Redistribution is permitted.\n\n" +
            "THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\"."

        // When
        val actual = flowing(licence)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each list item keeps a line of its own and its wrapped lines flow into it`() {
        // Given
        val licence = """
            |provided that the following conditions are met, as numbered below:
            |  * Redistributions of source code must retain the above copyright
            |    notice, this list of conditions and the following disclaimer.
            |  - Redistributions in binary form must reproduce the above copyright
            |    notice.
            |1. The origin of this software must not be misrepresented; you must not
            |   claim that you wrote the original software.
            |(a) You must give any other recipients of the Work or Derivative Works
            |    a copy of this License; and
            |  o You can use this software for whatever you want, in parts or full
            |    form.
        """.trimMargin()
        val expected = listOf(
            "provided that the following conditions are met, as numbered below:",
            "* Redistributions of source code must retain the above copyright notice, this list of conditions and the " +
                "following disclaimer.",
            "- Redistributions in binary form must reproduce the above copyright notice.",
            "1. The origin of this software must not be misrepresented; you must not claim that you wrote the original " +
                "software.",
            "(a) You must give any other recipients of the Work or Derivative Works a copy of this License; and",
            "o You can use this software for whatever you want, in parts or full form.",
        ).joinToString("\n")

        // When
        val actual = flowing(licence)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line after a short one keeps its own line, as under a heading`() {
        // Given
        val licence = """
            |DNG SDK License Agreement
            |NOTICE TO USER:
            |Adobe Systems Incorporated provides the Software and Documentation for use under
            |the terms of this Agreement.
        """.trimMargin()
        val expected = "DNG SDK License Agreement\nNOTICE TO USER:\nAdobe Systems Incorporated provides the Software " +
            "and Documentation for use under the terms of this Agreement."

        // When
        val actual = flowing(licence)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rule of dashes and a quoted comment's lines keep their own lines`() {
        // Given
        val licence = """
            |Chinese/Japanese Word Break Dictionary Data (cjdict.txt), as the licence quotes it here
            |----------------------------------------------------------------------
            |#     The Google Chrome software developed by Google is licensed under
            |# the BSD license. Other software included in this distribution is
        """.trimMargin()
        val expected = "Chinese/Japanese Word Break Dictionary Data (cjdict.txt), as the licence quotes it here\n" +
            "----------------------------------------------------------------------\n" +
            "# The Google Chrome software developed by Google is licensed under\n" +
            "# the BSD license. Other software included in this distribution is"

        // When
        val actual = flowing(licence)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every licence the game carries flows with exactly its file's words`() {
        // Given
        val licences = File(LICENCES).listFiles { file -> file.extension == "txt" }.orEmpty().map { it.readText() }
        val expected = licences.map(::wordsOf)

        // When
        val actual = licences.map { wordsOf(flowing(it)) }

        // Then
        assertEquals(expected, actual)
    }

    private fun wordsOf(text: String): List<String> = text.split(WHITESPACE).filter(String::isNotEmpty)

    private companion object {
        /** The licence texts About shows, from this module's folder, where the tests run. */
        const val LICENCES = "src/commonMain/composeResources/files/licences"

        val WHITESPACE = Regex("\\s+")
    }
}
