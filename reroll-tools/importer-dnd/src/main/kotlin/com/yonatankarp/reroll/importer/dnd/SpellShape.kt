package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonLine
import com.yonatankarp.reroll.importer.value.Value

/**
 * What a spell's activation does, field by field, so an encoding can be compared with one written by hand: what it
 * costs, whom it targets and how many, the roll that resolves it, its damage, the save's ability and what a success
 * saves, and the effects of one that needs no roll. A field the activation leaves out has no value; a spell with no
 * activation is told as not encoded.
 */
internal class SpellShape private constructor(private val fields: List<Pair<String, Value?>>) {
    /** The fields in which [other] differs from this shape: this one's in its order, then those only [other] has. */
    fun differing(other: SpellShape): List<String> =
        (fields.map { it.first } + other.fields.map { it.first }).distinct().filter { other.json(it) != json(it) }

    /** The shape on one line of JSON, the fields with no value left out. */
    fun json(): String = jsonLine(Value.Mapping(fields.mapNotNull { (name, value) -> value?.let { name to it } }))

    private fun json(name: String): String? = fields.firstOrNull { it.first == name }?.second?.let(::jsonLine)

    companion object {
        /** The shape of [activation], or that of a spell not encoded where there is none. */
        fun of(activation: Value.Mapping?): SpellShape {
            if (activation == null) return SpellShape(listOf("encoded" to Value.Flag(false)))
            val targeting = activation.mapAt("targeting") ?: NOTHING
            val resolution = activation.mapAt("resolution") ?: NOTHING
            val kind = resolution["kind"]
            val aimed = when {
                targeting["self"] != null -> "self"
                targeting["area"] != null -> "area"
                else -> "creatures"
            }
            return SpellShape(
                listOf(
                    "cost" to activation["cost"],
                    "targeting" to Value.Text(aimed),
                    "count" to (targeting["creatures"] ?: Value.Null),
                    "side" to (targeting["side"] ?: Value.Null),
                    "resolution" to kind,
                    "damage" to Value.Sequence(resolution.itemsAt("damage").filterIsInstance<Value.Mapping>().map(::damageText)),
                    "ability" to if (kind == SAVE) resolution["ability"] else Value.Null,
                    "onSuccessDamage" to if (kind == SAVE) resolution["onSuccessDamage"] else Value.Null,
                    "effects" to Value.Sequence(
                        if (kind == AUTOMATIC) resolution.itemsAt("effects").map { ((it as? Value.Mapping)?.get("kind")) ?: Value.Null } else emptyList(),
                    ),
                ),
            )
        }

        // A damage as its dice and type, as the oracle wrote them in a string, the dice left blank where its amount has
        // none or null.
        private fun damageText(damage: Value.Mapping): Value =
            Value.Text("${damage.mapAt("amount")?.get("dice")?.takeUnless { it == Value.Null }?.let(::jsString).orEmpty()} ${jsString(damage["type"])}")

        private val NOTHING = Value.Mapping(emptyList())
        private val SAVE = Value.Text("save")
        private val AUTOMATIC = Value.Text("automatic")
    }
}
