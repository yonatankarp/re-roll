package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.content.Content
import java.nio.file.Path

// The adventure a as the story tests write it, beside the SRD 5.2: a start with one choice, L, and an end it leads to.

private fun startWith(choice: String) = "- id: start\n  text: S\n  choices:\n    - label: L\n$choice\n- id: end\n  text: E\n"

/** The adventure a whose choice L has D&D do the effect [name] with [args] as written, then goes to the end. */
fun doing(name: String, args: String): Path = aShelf(
    mapOf(
        "scenes.yaml" to startWith(
            "      effects:\n        - { kind: system, effect: \"$name\", args: $args }\n        - { kind: goto, scene: end }",
        ),
    ),
)

/** The adventure a whose choice L is open only where D&D's predicate [name] holds, asked with [args] as written. */
fun asking(name: String, args: String): Path = aShelf(
    mapOf(
        "scenes.yaml" to startWith(
            "      when: { kind: system, predicate: \"$name\", args: $args }\n      effects:\n" +
                "        - { kind: goto, scene: end }",
        ),
    ),
)

/**
 * The adventure a whose choice L asks D&D for the check [check], as written; either way it goes to the end. It holds
 * [more] files besides, by their path in its folder.
 */
fun checking(check: String, more: Map<String, String> = emptyMap()): Path = aShelf(
    more + mapOf(
        "scenes.yaml" to startWith(
            "      check: $check\n      results:\n        success: [{ kind: goto, scene: end }]\n" +
                "        failure: [{ kind: goto, scene: end }]",
        ),
    ),
)

/** The adventure a with the [encounters], one a line, which no scene starts. */
fun fighting(vararg encounters: String): Path = aShelf(mapOf("encounters.yaml" to encounters.joinToString("") { "- $it\n" }))

/** What the author of the adventure a in this storage is told, or nothing when it reads well. */
fun Path.told(): List<String> = when (val read = content()) {
    is Content.Read -> emptyList()
    is Content.Refused -> read.issues.map { it.message }
}

/**
 * Each piece of the adventure a in this storage that D&D does not play yet, as its file, place and piece, once the
 * adventure reads well.
 */
fun Path.toldNotPlayed(): List<String> = when (val read = content()) {
    is Content.Read -> read.notPlayed.filter { it.plugin == PluginId.of("a") }.map { "${it.file.removePrefix(A_FOLDER)} ${it.at}: ${it.piece}" }
    is Content.Refused -> error("Refused: ${read.issues}")
}

// Where the adventure a's files are in the storage.
private const val A_FOLDER = "plugins/adventures/a/"

/** D&D's parts of the adventure a in this storage, as it read them, once the adventure reads well. */
fun Path.parts(): RecordedParts = RecordedParts().also { parts ->
    when (val read = content(parts)) {
        is Content.Read -> Unit
        is Content.Refused -> error("Refused: ${read.issues}")
    }
}
