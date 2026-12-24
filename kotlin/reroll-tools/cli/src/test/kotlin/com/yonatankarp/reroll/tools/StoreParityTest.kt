package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.store.GhCli
import com.yonatankarp.reroll.tools.store.packStore
import com.yonatankarp.reroll.tools.store.runStorePack
import java.io.ByteArrayInputStream
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// Each package's files and whether each is stored as it is or deflated. Hidden files and untagged pictures stay out.
private val PACKED = mapOf(
    "one" to mapOf(
        "adventures/a/map.png" to ZipEntry.STORED,
        "adventures/a/plugin.yaml" to ZipEntry.DEFLATED,
        "adventures/a/scenes/one.yaml" to ZipEntry.DEFLATED,
        "assets/art/index.json" to ZipEntry.DEFLATED,
        "assets/art/shown.png" to ZipEntry.STORED,
    ),
    "two" to mapOf(
        "rules/r/plugin.yaml" to ZipEntry.DEFLATED,
        "library/glossary.json" to ZipEntry.DEFLATED,
    ),
)

// store.json, each package's size and hash, which follow from its zip's bytes, left as placeholders.
private val INDEX = """
{
  "format": 1,
  "packages": [
    {
      "id": "one",
      "title": "Ünë & Two",
      "file": "one.zip",
      "size": SIZE_one,
      "sha256": "SHA_one",
      "parts": [
        "adventures/a",
        "assets/art"
      ],
      "plugins": [
        {
          "id": "a",
          "kind": "adventure",
          "version": "1.2.0",
          "distribution": "shipped",
          "requires": [
            "r"
          ]
        }
      ]
    },
    {
      "id": "two",
      "title": "Two",
      "file": "two.zip",
      "size": SIZE_two,
      "sha256": "SHA_two",
      "parts": [
        "rules/r",
        "library/glossary.json"
      ],
      "plugins": [
        {
          "id": "r",
          "kind": "rules",
          "version": "2.0.0",
          "distribution": "private",
          "requires": []
        }
      ]
    }
  ]
}
""".trimStart()

private fun Path.file(path: String, text: String) = resolve(path).also { it.parent.createDirectories() }.writeText(text)

private fun aRoot(): Path = createTempDirectory("parity").apply {
    file(
        "adventures/a/plugin.yaml",
        "id: a\nkind: adventure\nversion: 1.2.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\nrequires:\n  - plugin: r\n    version: ^1\n",
    )
    file("adventures/a/.hidden", "x")
    file("adventures/a/scenes/one.yaml", "scene: one\n")
    file("adventures/a/map.png", "PNGDATA")
    file("rules/r/plugin.yaml", "id: r\nkind: rules\nversion: 2.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
    file("assets/art/index.json", """[{"file": "shown.png", "monster": "goblin"}, {"file": "hidden.png"}]""")
    file("assets/art/shown.png", "a")
    file("assets/art/hidden.png", "b")
    file("library/glossary.json", """{"terms": []}""")
    file(
        "store.yaml",
        "packages:\n  - {id: one, title: \"Ünë & Two\", parts: [adventures/a, assets/art]}\n" +
            "  - {id: two, title: Two, parts: [rules/r, library/glossary.json]}\n",
    )
}

private fun unzipped(zip: ByteArray): Map<String, Pair<Int, List<Byte>>> = ZipInputStream(ByteArrayInputStream(zip)).use { stream ->
    generateSequence { stream.nextEntry }.associate { it.name to (it.method to stream.readBytes().toList()) }
}

class StoreParityTest {
    @Test
    fun `each package holds its files byte for byte, pictures and sounds stored and the rest deflated`() {
        // Given
        val root = aRoot()
        val expected = PACKED.mapValues { (_, entries) ->
            entries.mapValues { (path, method) -> method to root.resolve(path).readBytes().toList() }
        }

        // When
        val actual = packStore(root).zips.mapKeys { it.key.removeSuffix(".zip") }.mapValues { unzipped(it.value) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `store json lists every package two spaces to a level`() {
        // Given
        val store = packStore(aRoot())
        val expected = store.packages.fold(INDEX) { text, pack ->
            text.replace("SIZE_${pack.id}", pack.size.toString()).replace("SHA_${pack.id}", pack.sha256)
        }

        // When
        val actual = store.index

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package's size is told in mebibytes`() {
        // Given: 1,100,000 bytes stored, 1.0 in mebibytes where it would be 1.1 in megabytes
        val root = createTempDirectory("sized").apply {
            resolve("assets/art").createDirectories()
            resolve("assets/art/map.png").writeBytes(ByteArray(1_100_000))
            resolve("store.yaml").writeText("packages:\n  - {id: art, title: Art, parts: [assets/art]}\n")
        }
        val expected = "art: 1.0 MB"
        val said = mutableListOf<String>()

        // When
        runStorePack(listOf("$root", "--out", "${createTempDirectory("out")}"), GhCli(), said::add, said::add)
        val actual = said.first()

        // Then
        assertEquals(expected, actual)
    }
}
