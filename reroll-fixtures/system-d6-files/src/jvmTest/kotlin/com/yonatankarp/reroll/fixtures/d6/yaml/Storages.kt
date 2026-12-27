package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.kernel.content.Issue
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText

@OptIn(ExperimentalPathApi::class)
private val scratch: Path = createTempDirectory("d6-files").also { folder ->
    Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() })
}

/** The folder of the adventure a. */
private const val A = "plugins/adventures/a"

/** The story of the adventure a unless a test writes its own: it starts at the scene start, and ends there. */
private val STORY = mapOf("adventure.yaml" to "title: T\nstartScene: start\n", "scenes.yaml" to "- { id: start, text: S }\n")

/** The file of foes the tests write. */
internal const val FOES = "foes/f.yaml"

/** The file of tricks the tests write. */
internal const val TRICKS = "tricks/t.yaml"

/** A foe of the adventure a that reads well: `a:foe/x`. */
internal const val A_FOE = "{ id: 'a:foe/x', name: X, menace: 2 }"

/**
 * A storage holding the d6 adventure a, written for d6 and SDK ^1, with [files] by their path in its folder: its story,
 * unless they write their own, and whatever else they hold.
 */
internal fun anAdventure(files: Map<String, String>): Path {
    val storage = Files.createTempDirectory(scratch, "storage").toRealPath()
    val manifest = "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: shipped\n"
    for ((name, text) in STORY + files + ("plugin.yaml" to manifest)) {
        val file = storage.resolve("$A/$name")
        file.parent.createDirectories()
        file.writeText(text)
    }
    return storage
}

/** A YAML list of [items], one a line. */
internal fun items(vararg items: String): String = items.joinToString("") { "- $it\n" }

/** The adventure a with one file, [name], a list of [items]. */
internal fun anAdventureWith(name: String, vararg items: String): Path = anAdventure(mapOf(name to items(*items)))

/** What the author of the adventure a is told, each in [file] of its folder. */
internal fun inAdventure(file: String, vararg messages: String): List<Issue> = messages.map { Issue("a", "$A/$file", it) }
