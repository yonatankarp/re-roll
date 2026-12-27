package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** A value of the content as its file holds it, as the importer's value. */
internal fun valueOf(yaml: Yaml): Value = when (yaml) {
    is Yaml.Mapping -> valueOf(yaml)
    is Yaml.Sequence -> Value.Sequence(yaml.items.map(::valueOf))
    is Yaml.Text -> Value.Text(yaml.text)
    is Yaml.Number -> Value.Number(yaml.value)
    is Yaml.TrueOrFalse -> Value.Flag(yaml.value)
    Yaml.Nothing -> Value.Null
}

/** The importer's value as the content's files hold it. */
internal fun yamlOf(value: Value): Yaml = when (value) {
    is Value.Mapping -> yamlOf(value)
    is Value.Sequence -> Yaml.Sequence.of(value.items.map(::yamlOf))
    is Value.Text -> Yaml.Text(value.text)
    is Value.Number -> Yaml.Number(value.number)
    is Value.Flag -> Yaml.TrueOrFalse(value.flag)
    Value.Null -> Yaml.Nothing
}

/** A map of the content as its file holds it, as the importer's. */
internal fun valueOf(mapping: Yaml.Mapping): Value.Mapping = Value.Mapping(mapping.entries.map { (key, value) -> key to valueOf(value) })

/** The importer's map as the content's files hold it. */
internal fun yamlOf(mapping: Value.Mapping): Yaml.Mapping = Yaml.Mapping.of(mapping.entries.map { (key, item) -> key to yamlOf(item) })
