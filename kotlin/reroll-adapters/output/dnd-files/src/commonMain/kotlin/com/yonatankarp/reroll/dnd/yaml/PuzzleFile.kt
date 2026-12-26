package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A puzzle the DM runs, which nothing plays: its name, its difficulty, its setup (`text`), its answer (`solution`), the
 * checks that earn a hint and how to change it, checked, and kept by its id.
 */
internal fun readPuzzle(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    optional("difficulty", Values.oneOf(listOf("easy", "medium", "hard").associateWith { }))
    val text = required("text", Values.words)
    val solution = required("solution", Values.words)
    optional("hints", Values.list(HINT))
    optional("customizing", Values.words)
    if (id != null && name != null && text != null && solution != null) UnplayedEntry(id, replaces, library) else null
}

// A hint: the ability checked, the skills either of which serves, its DC, 1 or more, and what it tells.
private val HINT: Reads<Unit> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    optional("skills", Values.list(Values.oneOf(Words.skills)))
    val dc = required("dc", Values.whole(least = 1))
    val text = required("text", Values.words)
    if (ability != null && dc != null && text != null) Unit else null
}
