package com.yonatankarp.reroll.notices

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import java.nio.file.Path
import kotlin.io.path.readText

/**
 * A bundled file's credit, as its `credits.json` lists it: the [file], from the repository, its [title], [author],
 * [source], [licence] (SPDX) and what was done to it ([changes]), empty when nothing was.
 */
data class Credit(
    val file: String,
    val title: String,
    val author: String,
    val source: String,
    val licence: String,
    val changes: String,
)

/**
 * The credits the `credits.json` at [file], a path from the [repository], lists, each file named from the repository. A
 * credit whose fields are not text, or that leaves one out (but its changes, which may be missing or null), is refused.
 */
fun creditsIn(repository: Path, file: String): List<Credit> {
    val folder = file.substringBeforeLast('/')
    val listed = readYaml(repository.resolve(file).readText()) as? Yaml.Sequence ?: error("$file is not a list of credits")
    return listed.items.map { item ->
        val credit = item as? Yaml.Mapping ?: error("$file lists a credit that is not a map")
        fun field(name: String): String? = (credit[name] as? Yaml.Text)?.text
        fun required(name: String): String = field(name) ?: error("$file lists a credit with no $name")
        Credit(
            file = "$folder/${required("file")}",
            title = required("title"),
            author = required("author"),
            source = required("source"),
            licence = required("licence"),
            changes = credit["changes"].let { changes ->
                if (changes == null || changes == Yaml.Nothing) "" else (changes as? Yaml.Text)?.text ?: error("$file lists a credit whose changes are not text")
            },
        )
    }
}
