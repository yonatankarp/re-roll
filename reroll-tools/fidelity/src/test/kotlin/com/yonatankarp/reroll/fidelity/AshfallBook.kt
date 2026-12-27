package com.yonatankarp.reroll.fidelity

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

/**
 * A made-up book, Ashfall, under `books`: its rules with a spell that names two library headings, its world plugin
 * with a god, a chapter whose first heading's body has a quote, a tab and a backslash, a god's heading over two lines, a place no
 * entity has, and its coverage rules, which link the chapter of spells to the god too.
 */
fun anAshfallStorage(): Path = Files.createTempDirectory("ashfall").also { storage ->
    fun file(path: String, text: String) {
        storage.resolve(path).parent.createDirectories()
        storage.resolve(path).writeText(text)
    }
    file(
        "books/rules/ashfall/plugin.yaml",
        "id: ashfall\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\nrequires:\n  - plugin: ashfall-world\n    version: ^1\ndistribution: private\n",
    )
    file("books/worlds/ashfall-world/plugin.yaml", "id: ashfall-world\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
    file(
        "books/rules/ashfall/spells/cinder-bolt.yaml",
        "- id: ashfall:spell/cinder-bolt\n  name: Cinder Bolt\n  library: [ashfall/0002-spells#cinder-bolt, ashfall/0002-spells]\n",
    )
    file("books/worlds/ashfall-world/deities/all.yaml", "- id: ashfall-world:deity/the-ember\n  name: The Ember\n")
    file("books/library/ashfall/0001-intro.md", "# Chapter 1: Ashfall\n\nThe sky \"burns\"\tat dusk.\\\n## The Ember\nA god of coals.\nHis altars smoke.\n## Old Roads\n")
    file("books/library/ashfall/0002-spells.md", "# Spells\n### Cinder Bolt\nA bolt of cinders.\n")
    file("books/coverage/ashfall.yaml", "rules:\n  - { levels: [2], heading: \"Roads\", is: place }\n  - { match: [deity], is: structural }\nlinks:\n  ashfall/0002-spells: [ashfall-world:deity/the-ember]\n")
}

/** What dumping Ashfall's headings should give, kept beside the tests. */
fun ashfallHeadings(): String = requireNotNull(HeadingsTest::class.java.getResource("/ashfall-headings.json")).readText()
