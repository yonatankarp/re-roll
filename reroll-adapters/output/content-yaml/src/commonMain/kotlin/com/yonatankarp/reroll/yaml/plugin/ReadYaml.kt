package com.yonatankarp.reroll.yaml.plugin

/**
 * The [text] of one YAML file read as a plugin's files are, with YAML 1.2's core schema; null where it is not one
 * document that can be read.
 */
fun readYaml(text: String): Yaml? = when (val document = YamlDocument.of(text)) {
    is YamlDocument.Read -> document.yaml
    is YamlDocument.Unreadable -> null
}
