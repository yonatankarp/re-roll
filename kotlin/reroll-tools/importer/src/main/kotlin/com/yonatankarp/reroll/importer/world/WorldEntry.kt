package com.yonatankarp.reroll.importer.world

import com.yonatankarp.reroll.importer.value.Value

/**
 * A world entity drafted from a library heading: its [id], its [name], the book's title it comes from ([source]), what
 * the book prints under it ([text]), the headings it describes ([library]), and the place, pantheon or faction it sits
 * in, where it has one.
 */
data class WorldEntry(
    val id: String,
    val name: String,
    val source: String,
    val text: String,
    val library: List<String>,
    val place: String? = null,
    val pantheon: String? = null,
    val faction: String? = null,
) {
    /** The entry as its file holds it, with [more] after its own fields. */
    fun value(more: List<Pair<String, Value>> = emptyList()): Value.Mapping = Value.Mapping(
        listOf(
            "id" to Value.Text(id),
            "name" to Value.Text(name),
            "source" to Value.Text(source),
            "text" to Value.Text(text),
            "library" to Value.Sequence(library.map(Value::Text)),
        ) + listOfNotNull(
            place?.let { "place" to Value.Text(it) },
            pantheon?.let { "pantheon" to Value.Text(it) },
            faction?.let { "faction" to Value.Text(it) },
        ) + more,
    )
}
