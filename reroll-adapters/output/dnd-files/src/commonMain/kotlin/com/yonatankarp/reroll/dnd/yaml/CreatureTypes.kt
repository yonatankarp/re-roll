package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml

private val ON_THEIR_OWN = setOf("creatureTypes", "exceptTypes", "attackers")

private val OF_FORMS = setOf("types", "except")

/**
 * Each word of a D&D content [item] of [folder] written where a creature type goes that is none of the fourteen, at its
 * place: wherever the item writes them, read or not, so a misspelt one is refused. The entry's own `creatureType`, as a
 * stat block or species prints it, is read in any case; every other is lowercase: `creatureType`, `creatureTypes`,
 * `exceptTypes` and `attackers` anywhere, the `types` and `except` of the forms a shape change allows, and the types an
 * environmental effect spares. Lists that name a creature type or a people, as a save's edges and a hit's `vs`, are
 * left to the rules.
 */
internal fun creatureTypeFlaws(item: Yaml, folder: String): List<Flaw> {
    val found = mutableListOf<Flaw>()
    fun check(value: Yaml, at: String, anyCase: Boolean) {
        val words = (value as? Yaml.Sequence)?.items?.mapIndexed { place, word -> word to "$at.$place" } ?: listOf(value to at)
        words.forEach { (word, place) ->
            val written = (word as? Yaml.Text)?.text?.let { if (anyCase) it.lowercase() else it }
            if (written !in Words.creatureTypes) found += Flaw(place, Problem.NotOneOf(Words.creatureTypes.keys.toList()))
        }
    }
    fun walk(value: Yaml, path: List<String>) {
        when (value) {
            is Yaml.Sequence -> value.items.forEachIndexed { place, each -> walk(each, path + "$place") }
            is Yaml.Mapping -> value.entries.forEach { (key, child) ->
                val at = (path + key).joinToString(".")
                val parent = path.lastOrNull()
                val typeOrPeople = parent == "vs" || path.getOrNull(path.size - 2) == "edges"
                when {
                    key == "creatureType" -> check(child, at, anyCase = path.isEmpty())
                    key in ON_THEIR_OWN && !typeOrPeople -> check(child, at, anyCase = false)
                    key in OF_FORMS && parent == "forms" -> check(child, at, anyCase = false)
                    key == "except" && path.isEmpty() && folder == "environmental-effects" -> check(child, at, anyCase = false)
                }
                walk(child, path + key)
            }
            is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> Unit
        }
    }
    walk(item, emptyList())
    return found
}
