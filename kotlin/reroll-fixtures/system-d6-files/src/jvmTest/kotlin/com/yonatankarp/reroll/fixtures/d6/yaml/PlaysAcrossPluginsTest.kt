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

// The manifest of the plugin [id] of [kind] under d6, requiring [requires].
private fun manifest(id: String, kind: String, vararg requires: String) = "id: $id\nkind: $kind\nversion: 1.0.0\nsdk: ^1\n" +
    "system: d6@^1\n" + (if (requires.isEmpty()) "" else "requires:\n" + requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }) +
    "distribution: shipped\n"

// A storage of [files], each written at its path.
private fun aStorageOf(vararg files: Pair<String, String>): Path {
    val storage = Files.createTempDirectory("shelf").toRealPath()
    files.forEach { (path, text) -> storage.resolve(path).also { it.parent.createDirectories() }.writeText(text) }
    return storage
}

// The rules c, whose foe c:foe/k plays as none and c:foe/y is too strong, and the adventure a, requiring c, whose foe
// a:foe/x is too strong and a:foe/j plays as none, and whose one scene goes to a scene it does not have.
private fun aShelfOfFlaws(): Path = aStorageOf(
    "plugins/rules/c/plugin.yaml" to manifest("c", "rules"),
    "plugins/rules/c/foes/f.yaml" to items("{ id: 'c:foe/k', name: K, playsAs: 'c:foe/none' }", "{ id: 'c:foe/y', name: Y, menace: 7 }"),
    "plugins/adventures/a/plugin.yaml" to manifest("a", "adventure", "c"),
    "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: start\n",
    "plugins/adventures/a/scenes.yaml" to "- id: start\n  text: S\n  choices:\n    - { label: L, effects: [{ kind: goto, scene: nowhere }] }\n",
    "plugins/adventures/a/foes/f.yaml" to items("{ id: 'a:foe/x', name: X, menace: 9 }", "{ id: 'a:foe/j', name: J, playsAs: 'a:foe/none' }"),
)

// The rules b, whose foe b:foe/x has a menace of 2 and whose trick is b:trick/t, the rules c, whose foe c:foe/k plays as
// b's foe, then [alsoInC], and the adventure a, whose foe a:foe/k plays as c's and a:foe/j as b's; a requires b and c,
// or, where c [requiresB], only c.
private fun aShelfOfTwins(requiresB: Boolean, vararg alsoInC: String): Path = aStorageOf(
    "plugins/rules/b/plugin.yaml" to manifest("b", "rules"),
    "plugins/rules/b/foes/f.yaml" to items("{ id: 'b:foe/x', name: X, menace: 2 }"),
    "plugins/rules/b/tricks/t.yaml" to items("{ id: 'b:trick/t', name: T }"),
    "plugins/rules/c/plugin.yaml" to if (requiresB) manifest("c", "rules", "b") else manifest("c", "rules"),
    "plugins/rules/c/foes/f.yaml" to items("{ id: 'c:foe/k', name: K, playsAs: 'b:foe/x' }", *alsoInC),
    "plugins/adventures/a/plugin.yaml" to if (requiresB) manifest("a", "adventure", "c") else manifest("a", "adventure", "b", "c"),
    "plugins/adventures/a/adventure.yaml" to "title: T\nstartScene: start\n",
    "plugins/adventures/a/scenes.yaml" to "- { id: start, text: S }\n",
    "plugins/adventures/a/foes/f.yaml" to
        items("{ id: 'a:foe/k', name: K, playsAs: 'c:foe/k' }", "{ id: 'a:foe/j', name: J, playsAs: 'b:foe/x' }"),
)

// An entry may play as one of a plugin its own requires, directly or through another, and of no other plugin.
class PlaysAcrossPluginsTest {
    @Test
    fun `entries that play as none are told after what every plugin and the adventures story are told`() {
        // Given
        val expected = listOf(
            Issue("c", "plugins/rules/c/foes/f.yaml", "1.menace: Too big: expected number to be <=6"),
            Issue("a", "plugins/adventures/a/foes/f.yaml", "0.menace: Too big: expected number to be <=6"),
            Issue("a", "plugins/adventures/a/scenes.yaml", "unknown scene \"nowhere\""),
            Issue("a", "plugins/adventures/a/scenes.yaml", "no reachable ending: at least one scene must have no choices"),
            Issue("c", "plugins/rules/c/foes/f.yaml", "c:foe/k: plays as unknown entry \"c:foe/none\""),
            Issue("a", "plugins/adventures/a/foes/f.yaml", "a:foe/j: plays as unknown entry \"a:foe/none\""),
        )

        // When
        val actual = aShelfOfFlaws().told()

        // Then
        assertEquals(expected, actual)
    }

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
