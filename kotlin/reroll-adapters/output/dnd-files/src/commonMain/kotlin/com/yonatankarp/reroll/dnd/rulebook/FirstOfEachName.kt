package com.yonatankarp.reroll.dnd.rulebook

/** Of these, each by its name, the first of each name, in their order. */
internal fun <T> List<Pair<String, T>>.firstOfEachName(): List<T> = distinctBy { (name, _) -> name }.map { (_, made) -> made }
