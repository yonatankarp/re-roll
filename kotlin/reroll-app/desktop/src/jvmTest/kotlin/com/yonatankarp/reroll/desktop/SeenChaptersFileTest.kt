package com.yonatankarp.reroll.desktop

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class SeenChaptersFileTest {
    @Test
    fun `what a run has shown is read back after the app is opened again`() {
        val path = Files.createTempDirectory("seen").resolve("seen-chapters")
        SeenChaptersFile(path).markSeen("run", "tale:road")
        SeenChaptersFile(path).markSeen("run", "tale:keep")
        assertEquals(setOf("tale:road", "tale:keep"), SeenChaptersFile(path).seen("run"))
        assertEquals(emptySet(), SeenChaptersFile(path).seen("other"))
    }
}
