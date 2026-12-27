package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.store.GhCli
import com.yonatankarp.reroll.tools.store.packStore
import com.yonatankarp.reroll.tools.store.runStorePack
import com.yonatankarp.reroll.yaml.document.documentOf
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StoreOutputTest {
    private val root = createTempDirectory("store").also { root ->
        root.resolve("assets/art").createDirectories()
        root.resolve("assets/art/one.png").writeText("x")
        root.resolve("assets/art/two.png").writeText("x")
        root.resolve("store.yaml").writeText("packages:\n  - {id: art, title: Art, parts: [assets/art]}\n")
    }

    @Test
    fun `a folder with no art index packs every picture, and store json lists every field`() {
        val out = createTempDirectory("out")

        assertEquals(0, runStorePack(listOf("$root", "--out", "$out"), GhCli(), {}, {}))

        assertEquals(emptyList(), packStore(root).untagged)
        val index = documentOf(out.resolve("store.json").readText()) as Map<*, *>
        val entry = (index["packages"] as List<*>).single() as Map<*, *>
        assertEquals(1, (index["format"] as Number).toInt())
        assertEquals(listOf("id", "title", "file", "size", "sha256", "parts", "plugins"), entry.keys.toList())
    }

    @Test
    fun `a missing root or out folder prints the usage and fails`() {
        for (args in listOf(emptyList(), listOf("$root"), listOf("--out", "x"))) {
            val said = mutableListOf<String>()

            assertEquals(1, runStorePack(args, GhCli(), said::add, said::add))
            assertTrue(said.single().startsWith("Usage: "))
        }
    }
}
