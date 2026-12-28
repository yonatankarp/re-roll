package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.store.GitHub
import com.yonatankarp.reroll.tools.store.packStore
import com.yonatankarp.reroll.tools.store.runStorePack
import com.yonatankarp.reroll.yaml.install.zipRefusal
import java.io.ByteArrayInputStream
import java.nio.file.Path
import java.util.zip.ZipInputStream
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.exists
import kotlin.io.path.name
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeGitHub(
    private val private: Boolean = true,
    private var failures: Int = 0,
    private val digests: Map<String, String> = emptyMap(),
) : GitHub {
    var calls = 0
    val uploads = mutableListOf<String>()
    override fun isPrivate(repo: String) = private.also { calls++ }
    override fun releaseExists(repo: String, tag: String) = true
    override fun createRelease(repo: String, tag: String) = Unit
    override fun assetDigests(repo: String, tag: String) = digests
    override fun upload(repo: String, tag: String, file: Path) {
        if (failures-- > 0) throw ToolError("stalled")
        uploads += file.name
    }
}

private fun Path.file(path: String, text: String = "x") = resolve(path).also { it.parent.createDirectories() }.writeText(text)

private fun aStore(secondPart: String = "rules/r", secondId: String = "two"): Path {
    val root = createTempDirectory("store")
    for ((part, kind) in listOf("adventures/a" to "adventure", "rules/r" to "rules")) {
        root.file("$part/plugin.yaml", "id: ${part.substringAfter('/')}\nkind: $kind\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
    }
    root.file("adventures/a/.DS_Store")
    root.file("assets/art/index.json", """[{"file": "shown.png", "monster": "goblin"}, {"file": "hidden.png"}]""")
    root.file("assets/art/shown.png")
    root.file("assets/art/hidden.png")
    root.file(
        "store.yaml",
        "packages:\n  - {id: one, title: One, parts: [adventures/a, assets/art]}\n  - {id: $secondId, title: Two, parts: [$secondPart]}\n",
    )
    return root
}

private fun entries(zip: ByteArray): List<String> = ZipInputStream(ByteArrayInputStream(zip)).use { stream ->
    generateSequence { stream.nextEntry }.map { it.name }.toList()
}

class StorePackTest {
    private val said = mutableListOf<String>()

    private fun run(root: Path, out: Path, vararg more: String, gh: GitHub = FakeGitHub()) =
        runStorePack(listOf(root.toString(), "--out", out.toString(), *more), gh, said::add, said::add)

    @Test
    fun `packages install, pack the same twice, and leave out hidden files and untagged pictures`() {
        val root = aStore()
        val first = packStore(root)
        val second = packStore(root)

        assertEquals(listOf("one.zip", "two.zip"), first.zips.keys.toList())
        first.zips.forEach { (file, zip) ->
            assertNull(zipRefusal(zip))
            assertContentEquals(zip, second.zips[file])
        }
        assertEquals(
            listOf("adventures/a/plugin.yaml", "assets/art/index.json", "assets/art/shown.png"),
            entries(first.zips.getValue("one.zip")),
        )
        assertEquals(listOf("assets/art/hidden.png"), first.untagged)
        assertTrue("\"sha256\": \"${first.packages[0].sha256}\"" in first.index)
    }

    @Test
    fun `a book's pictures of people and of heroes of a class or species are packed`() {
        // Given
        val root = aStore()
        root.file(
            "assets/art/index.json",
            """[{"file": "npc.png", "people": ["a:npc/elder"]}, {"file": "class.png", "classes": ["r:class/fighter"]},
               {"file": "species.png", "species": ["r:species/elf"]}, {"file": "hidden.png"}]""",
        )
        for (picture in listOf("npc.png", "class.png", "species.png")) root.file("assets/art/$picture")
        val expected = listOf(
            "adventures/a/plugin.yaml", "assets/art/class.png", "assets/art/index.json", "assets/art/npc.png", "assets/art/species.png",
        )

        // When
        val actual = entries(packStore(root).zips.getValue("one.zip"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bad manifest writes nothing`() {
        for ((part, id, message) in listOf(
            Triple("rules/r", "one", "Two packages are called one."),
            Triple("adventures/a", "two", "adventures/a is in both one and two."),
            Triple("rules/gone", "two", "rules/gone, in two, isn't a folder"),
        )) {
            val out = createTempDirectory("out").resolve("made")
            assertEquals(1, run(aStore(part, id), out))
            assertFalse(out.exists())
            assertTrue(said.last().startsWith(message), said.last())
        }
    }

    @Test
    fun `a folder in no package is warned about`() {
        val root = aStore()
        root.file("adventures/z/plugin.yaml")
        run(root, createTempDirectory("out"))
        assertTrue("In no package: adventures/z" in said)
        assertTrue("Left out 1 pictures no art index tag shows." in said)
    }

    @Test
    fun `private plugins never go to a public repository, and a bad name calls nothing`() {
        val public = FakeGitHub(private = false)
        assertEquals(1, run(aStore(), createTempDirectory("out"), "--publish", "me/repo", gh = public))
        assertTrue("a, r are marked distribution: private" in said.last(), said.last())
        assertEquals(emptyList(), public.uploads)

        val untouched = FakeGitHub()
        assertEquals(1, run(aStore(), createTempDirectory("out"), "--publish", "not-a-repo", gh = untouched))
        assertEquals(0, untouched.calls)
    }

    @Test
    fun `only changed zips are uploaded, retried, with the index last`() {
        val root = aStore()
        val same = packStore(root).packages[0]
        val gh = FakeGitHub(failures = 2, digests = mapOf(same.file to "sha256:${same.sha256}"))

        assertEquals(0, run(root, createTempDirectory("out"), "--publish", "me/repo", gh = gh))
        assertEquals(listOf("two.zip", "store.json"), gh.uploads)
        assertEquals(1, run(root, createTempDirectory("out"), "--publish", "me/repo", gh = FakeGitHub(failures = 3)))
    }
}
