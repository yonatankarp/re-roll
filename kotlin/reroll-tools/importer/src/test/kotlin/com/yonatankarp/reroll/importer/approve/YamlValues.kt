package com.yonatankarp.reroll.importer.approve

import com.yonatankarp.reroll.importer.value.Value
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import it.krzeminski.snakeyaml.engine.kmp.api.LoadSettings
import it.krzeminski.snakeyaml.engine.kmp.schema.CoreSchema

/** [yaml], a value written for a test as YAML text, as the importer's value. */
fun valueOf(yaml: String): Value = valueOf(Load(LoadSettings(schema = CoreSchema())).loadOne(yaml))

private fun valueOf(loaded: Any?): Value = when (loaded) {
    null -> Value.Null
    is String -> Value.Text(loaded)
    is Boolean -> Value.Flag(loaded)
    is Number -> Value.Number(loaded.toDouble())
    is Map<*, *> -> Value.Mapping(loaded.map { (name, value) -> name.toString() to valueOf(value) })
    is List<*> -> Value.Sequence(loaded.map(::valueOf))
    else -> error("Not a value a test writes: $loaded")
}
