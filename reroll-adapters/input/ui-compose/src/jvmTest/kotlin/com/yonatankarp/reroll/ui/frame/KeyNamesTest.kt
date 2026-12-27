package com.yonatankarp.reroll.ui.frame

import com.yonatankarp.reroll.ui.look.KeyNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KeyNamesTest {
    @Test
    fun `a modifier is written as the system writes it`() {
        assertEquals("⌘S", KeyNames(mac = true).command("S"))
        assertEquals("Ctrl+S", KeyNames(mac = false).command("S"))
        assertNull(KeyNames(mac = null).command("S"))
    }
}
