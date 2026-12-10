package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.save.D6Records
import com.yonatankarp.reroll.fixtures.d6.view.D6View
import com.yonatankarp.reroll.fixtures.d6.yaml.D6Files
import com.yonatankarp.reroll.installed.Bound
import com.yonatankarp.reroll.installed.installed
import java.nio.file.Path

/** Where the d6 packs are, under the repository: their rules and their adventures. */
const val D6_PACKS = "kotlin/testing/d6"

/**
 * The d6 adventures in the plugins under [roots] of [storage]: d6 read from its own files, its runs saved as JSON and
 * shown as d6 shows them.
 */
fun d6Adventures(storage: Path, roots: List<String>): ContentSource =
    installed(storage, roots, D6System.definition, D6Files, D6Files) { _, _, _ -> Bound.Ready(D6System, D6Records, D6View) }
