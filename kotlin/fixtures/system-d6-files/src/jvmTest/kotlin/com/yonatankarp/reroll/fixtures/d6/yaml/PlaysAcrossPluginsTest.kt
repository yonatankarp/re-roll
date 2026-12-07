package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

private fun content(id: String) = requireNotNull(ContentId.parse(id))

// The rules b, whose foe b:foe/x has a menace of 2 and whose trick is b:trick/t, the rules c, whose foe c:foe/k plays as
// b's foe, then [alsoInC], and the adventure a, whose foe a:foe/k plays as c's and a:foe/j as b's; a requires b and c,
// or, where c [requiresB], only c.
private fun aShelfOfTwins(requiresB: Boolean, vararg alsoInC: String): Path {
    val storage = Files.createTempDirectory("shelf").toRealPath()
    fun write(path: String, text: String) = storage.resolve(path).also { it.parent.createDirectories() }.writeText(text)
    fun manifest(id: String, kind: String, vararg requires: String) = "id: $id\nkind: $kind\nversion: 1.0.0\nsdk: ^1\n" +
        "system: d6@^1\n" + (if (requires.isEmpty()) "" else "requires:\n" + requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }) +
        "distribution: shipped\n"
    write("plugins/rules/b/plugin.yaml", manifest("b", "rules"))
    write("plugins/rules/b/foes/f.yaml", items("{ id: 'b:foe/x', name: X, menace: 2 }"))
    write("plugins/rules/b/tricks/t.yaml", items("{ id: 'b:trick/t', name: T }"))
    write("plugins/rules/c/plugin.yaml", if (requiresB) manifest("c", "rules", "b") else manifest("c", "rules"))
    write("plugins/rules/c/foes/f.yaml", items("{ id: 'c:foe/k', name: K, playsAs: 'b:foe/x' }", *alsoInC))
    write("plugins/adventures/a/plugin.yaml", if (requiresB) manifest("a", "adventure", "c") else manifest("a", "adventure", "b", "c"))
    write("plugins/adventures/a/adventure.yaml", "title: T\nstartScene: start\n")
    write("plugins/adventures/a/scenes.yaml", "- { id: start, text: S }\n")
    write(
        "plugins/adventures/a/foes/f.yaml",
        items("{ id: 'a:foe/k', name: K, playsAs: 'c:foe/k' }", "{ id: 'a:foe/j', name: J, playsAs: 'b:foe/x' }"),
    )
    return storage
}

// An entry may play as one of a plugin its own requires, directly or through another, and of no other plugin.
class PlaysAcrossPluginsTest {
    @Test
    fun `an entry that plays as one of a plugin its own does not require is told so and none plays as it`() {
        // Given
        val expected = listOf(
            Issue("c", "plugins/rules/c/foes/f.yaml", "c:foe/k: plays as \"b:foe/x\" without requiring its plugin"),
            Issue("a", "plugins/adventures/a/foes/f.yaml", "a:foe/k: plays as unknown entry \"c:foe/k\""),
        )

        // When
        val actual = aShelfOfTwins(requiresB = false).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as one of another kind of a plugin its own does not require is told only the plugin`() {
        // Given
        val expected = listOf(
            Issue("c", "plugins/rules/c/foes/f.yaml", "c:foe/k: plays as \"b:foe/x\" without requiring its plugin"),
            Issue("c", "plugins/rules/c/foes/f.yaml", "c:foe/m: plays as \"b:trick/t\" without requiring its plugin"),
            Issue("a", "plugins/adventures/a/foes/f.yaml", "a:foe/k: plays as unknown entry \"c:foe/k\""),
        )

        // When
        val actual = aShelfOfTwins(requiresB = false, "{ id: 'c:foe/m', name: M, playsAs: 'b:trick/t' }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as one of a plugin its own requires through another is read`() {
        // Given
        val expected = listOf("a:foe/k", "a:foe/j", "c:foe/k").map { D6Entry.Foe(content(it), null, null) }

        // When
        val actual = aShelfOfTwins(requiresB = true).playing("a:foe/k", "a:foe/j", "c:foe/k")

        // Then
        assertEquals(expected, actual)
    }
}
