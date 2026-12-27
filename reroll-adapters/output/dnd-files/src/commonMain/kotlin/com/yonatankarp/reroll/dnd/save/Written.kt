package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

// How the D&D rules' values are written into a save and read from it.

/** The key naming which of several alternatives a nested record is. */
internal const val IS = "is"

/** A record of [fields], leaving out each one that is null, as a field that is absent. */
internal fun fieldsOf(vararg fields: Pair<String, Stored?>): Stored.Record =
    Stored.Record(fields.mapNotNull { (key, value) -> value?.let { key to it } }.toMap())

/** One of several alternatives: [name] under [IS], with [fields]. */
internal fun tagged(name: String, vararg fields: Pair<String, Stored?>): Stored.Record =
    fieldsOf(IS to Stored.Text(name), *fields)

/** What this record reads as, by the reader its [IS] names among [readers]: malformed for a name none has. */
internal fun <T> Fields.oneOf(readers: Map<String, (Fields) -> T>): T = value(IS, readers::get)(this)

internal val Int.stored: Stored.Whole get() = Stored.Whole(this)

internal val Boolean.stored: Stored.Truth get() = Stored.Truth(this)

internal val String.stored: Stored.Text get() = Stored.Text(this)

/** The text each of [items] is written as. */
internal fun <T> texts(items: Iterable<T>): Stored.Listed = Stored.Listed(items.map { Stored.Text(it.toString()) })

/** The object each of [items] is written as by [write]. */
internal fun <T> objects(items: Iterable<T>, write: (T) -> Stored): Stored.Listed = Stored.Listed(items.map(write))

internal val Square.stored: Stored.Record get() = fieldsOf("x" to x.stored, "y" to y.stored)

internal fun Fields.square(): Square = Square(whole("x"), whole("y"))

internal fun squares(squares: Iterable<Square>): Stored.Listed = objects(squares) { it.stored }

/** The squares in the list under [key]. */
internal fun Fields.squares(key: String): List<Square> = list(key, Item.record { it.square() })

/** A move's path, the squares it went through: none where a save written before moves kept their paths has none. */
internal fun Fields.pathOrNone(): List<Square> = listOrNull("path", Item.record { it.square() }).orEmpty()

/** The entry of [entries] named [name], as an enum's are written: none for a name it does not have. */
internal fun <T : Enum<T>> named(entries: List<T>, name: String): T? = entries.find { it.name == name }

/** The names of [entries], as an enum's are written. */
internal fun <T : Enum<T>> names(entries: Iterable<T>): Stored.Listed = Stored.Listed(entries.map { Stored.Text(it.name) })

internal fun ability(name: String): Ability? = named(Ability.entries, name)

internal fun skill(name: String): Skill? = named(Skill.entries, name)
