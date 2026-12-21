package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.runNarrate
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.exists
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NarrationBadInputTest {
    @Test
    fun `a scenes file that doesn't parse is named in plain words and nothing is written`() {
        val repository = createTempDirectory("narrate")
        val root = repository.resolve("plugins/adventures/x").createDirectories()
        root.resolve("plugin.yaml").writeText("id: x\n")
        root.resolve("scenes.yaml").writeText("- id: a\n  text: [unclosed\n")
        val said = mutableListOf<String>()

        val code = runNarrate(listOf("x"), repository, { _, _ -> FloatArray(0) }, { _, _ -> }, said::add, said::add)

        assertEquals(1, code)
        assertTrue("scenes.yaml can't be read" in said.single(), "$said")
        assertFalse(root.resolve("narration").exists())
    }
}
