package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A trap or a hazard, which the rules do not play yet: its name, its severity, the bands of character levels it is meant
 * for (each with a severity of its own where the book gives one), its trigger and duration, how its numbers change with
 * level (`scaling`, a row for each band of levels), every DC its text prints (`dcs`) and its text, checked, and kept by
 * its id.
 */
internal fun readDanger(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    optional("severity", Values.oneOf(SEVERITIES))
    optional("levels", Values.list(LEVELS, atLeastOne = true))
    optional("trigger", Values.text)
    optional("duration", Values.text)
    optional("scaling", Values.list(DANGER_SCALING))
    val dcs = required("dcs", Values.list(Values.whole()))
    val text = required("text", Values.words)
    if (id != null && name != null && dcs != null && text != null) UnplayedEntry(id, replaces, library) else null
}

// A 2024 trap's severity, a 2014 trap's threat in its place.
private val SEVERITIES = listOf("nuisance", "deadly", "setback", "moderate", "dangerous").associateWith { }

// A band of character levels the danger is meant for, with the severity it has for them.
private val LEVELS: Reads<Unit> = Keys.map {
    val band = levelBand()
    optional("severity", Values.oneOf(listOf("nuisance", "deadly").associateWith { }))
    band
}

// A row of the danger's scaling table: its band of levels, its DC and damage as printed, and every column of the row.
private val DANGER_SCALING: Reads<Unit> = Keys.map {
    val levels = required("levels", Keys.map { levelBand() })
    optional("dc", Values.whole())
    optional("damage", Values.text)
    val values = required("values", TEXTS)
    if (levels != null && values != null) Unit else null
}

// The least and the most character level of a band, each 1 or more.
private fun Keys.levelBand(): Unit? {
    val min = required("min", Values.whole(least = 1))
    val max = required("max", Values.whole(least = 1))
    return if (min != null && max != null) Unit else null
}
