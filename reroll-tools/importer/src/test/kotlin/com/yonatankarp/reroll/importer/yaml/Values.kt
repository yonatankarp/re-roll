package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.value.Value

// Values written the way a draft holds them, built for the tests.

fun mappingOf(vararg entries: Pair<String, Value>): Value.Mapping = Value.Mapping(entries.toList())

fun sequenceOf(vararg items: Value): Value.Sequence = Value.Sequence(items.toList())

fun textOf(text: String): Value.Text = Value.Text(text)

fun numberOf(number: Double): Value.Number = Value.Number(number)

/** An invented creature's description, long enough to fold. */
const val MOTH = "The gloomwing moth circles its prey in widening spirals, shedding a fine silver dust that dulls the senses of anything breathing it."
