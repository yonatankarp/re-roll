package com.yonatankarp.reroll.yaml.plugin

/** The manifest of a rules plugin, tome, as an author writes one: every key it must have and no other. */
internal const val TOME = "id: tome\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: shipped\n"

/** [TOME] with the line of [key] written as [line] in its place. */
internal fun tomeWith(key: String, line: String) =
    TOME.lines().joinToString("\n") { if (it.startsWith("$key:")) line else it }

/** [TOME] without its line for [key]. */
internal fun tomeWithout(key: String) = TOME.lines().filterNot { it.startsWith("$key:") }.joinToString("\n")

/** What a manifest written as [text] reads as. */
internal fun manifestOf(text: String): ManifestRead = when (val document = YamlDocument.of(text)) {
    is YamlDocument.Read -> ManifestRead.of(document.yaml)
    is YamlDocument.Unreadable -> error("Not one YAML document: ${document.reason}")
}

/** What its author is told is wrong with a manifest written as [text], in order: nothing when it reads. */
internal fun flawsOf(text: String): List<String> = when (val read = manifestOf(text)) {
    is ManifestRead.Refused -> read.flaws.map { it.message }
    is ManifestRead.Written -> emptyList()
}

/** The manifest written as [text], as its parts print: id, kind, version, SDK, system (a world names none) and each requirement. */
internal fun keptOf(text: String): List<String> = when (val read = manifestOf(text)) {
    is ManifestRead.Written -> with(read.manifest) {
        listOf(id.value, read.kind.word, version.toString(), sdk.toString()) +
            listOfNotNull(system?.let { "${it.system}@${it.range}" }) + requires.map { "${it.plugin} ${it.range}" }
    }
    is ManifestRead.Refused -> error("Refused: ${read.flaws.map { it.message }}")
}

/** The attribution the manifest written as [text] asks for, or null when it asks none. */
internal fun attributionOf(text: String): String? = when (val read = manifestOf(text)) {
    is ManifestRead.Written -> read.attribution
    is ManifestRead.Refused -> error("No manifest of a rules or adventure plugin: $text")
}

/** The licence the manifest written as [text] names, or null when it names none. */
internal fun licenceOf(text: String): String? = when (val read = manifestOf(text)) {
    is ManifestRead.Written -> read.licence
    is ManifestRead.Refused -> error("Refused: ${read.flaws.map { it.message }}")
}

/** The manifest of an adventure, tale, as an author writes one, naming no licence. */
internal val TALE = tomeWith("kind", "kind: adventure").replace("id: tome", "id: tale")

/** The precedence of the manifest written as [text], each plugin by id as written, or null when it sets none. */
internal fun precedenceOf(text: String): List<String>? = when (val read = manifestOf(text)) {
    is ManifestRead.Written -> read.precedence?.map { it.value }
    is ManifestRead.Refused -> error("No manifest of a rules or adventure plugin: $text")
}
