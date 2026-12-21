package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/**
 * A deliberate difference: a spell the rules mark for outside a fight is no action, even where it acts, and is told "no
 * combat use" among the notes [before] the note named (last where none is). [read] holds its actions itself or in its
 * "entry".
 */
internal fun toldNoCombatUse(read: Value.Mapping, spell: String, before: String? = null): Value.Mapping {
    val entry = read["entry"] as? Value.Mapping
    val holder = entry ?: read
    val actions = holder.with("actions" to Value.Sequence(holder.itemsAt("actions").filterNot { (it as? Value.Mapping)?.textAt("name") == spell }))
    val notes = read.itemsAt("notes").toMutableList()
    notes.add(before?.let { notes.indexOf(Value.Text(it)) }?.takeIf { it >= 0 } ?: notes.size, Value.Text("no combat use: $spell"))
    return (if (entry == null) actions else read.with("entry" to actions)).with("notes" to Value.Sequence(notes))
}
