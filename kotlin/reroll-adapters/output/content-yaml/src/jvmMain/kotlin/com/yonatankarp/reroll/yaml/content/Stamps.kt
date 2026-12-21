package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.extensionOf
import com.yonatankarp.reroll.yaml.plugin.fileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.security.MessageDigest

// The clips that read an adventure aloud are listed in its narration folder, whose index changes as clips are made
// without changing the story.
private const val NARRATION = "narration/"

/**
 * The stamp of each plugin of [order], in [catalog], in [storage]: its id, its version and a fingerprint of its YAML
 * files but its narration's, each by its path, in order of path, and what it says, so comments, the order of a map's
 * keys and how the file is laid out change nothing. A file that is not one YAML document is fingerprinted as written,
 * and one that cannot be read as nothing.
 */
internal fun stampsOf(storage: Folders, catalog: Catalog, order: List<PluginManifest>): List<PluginStamp> = order.map { manifest ->
    val plugin = requireNotNull(catalog.plugin(manifest.id)) { "The plugin ${manifest.id} is not in the catalog" }
    val digest = MessageDigest.getInstance("SHA-256")
    plugin.files.filter { extensionOf(it) == ".yaml" && !it.startsWith(NARRATION) }.sorted().forEach { file ->
        digest.update("$file\u0000${said(fileText(storage, "${plugin.root}/$file"))}\u0000".toByteArray(Charsets.UTF_8))
    }
    PluginStamp(manifest.id, manifest.version, digest.digest().joinToString("") { "%02x".format(it) })
}

// What a file says, written one way whatever way it was.
private fun said(read: FileText): String = when (read) {
    FileText.Missing, is FileText.Failed -> ""
    is FileText.Read -> when (val document = YamlDocument.of(read.text)) {
        is YamlDocument.Read -> canonical(document.yaml)
        is YamlDocument.Unreadable -> read.text
    }
}

// Each value tagged with its shape, so text that reads as a number is not the number, and each map by its keys in
// order, each text quoted so no key or text runs into the next.
private fun canonical(yaml: Yaml): String = when (yaml) {
    is Yaml.Mapping -> yaml.entries.sortedBy { it.first }.joinToString(",", "{", "}") { (key, value) -> "${quoted(key)}:${canonical(value)}" }
    is Yaml.Sequence -> yaml.items.joinToString(",", "[", "]", transform = ::canonical)
    is Yaml.Text -> quoted(yaml.text)
    is Yaml.Number -> "n${yaml.value}"
    is Yaml.TrueOrFalse -> "${yaml.value}"
    Yaml.Nothing -> "null"
}

private fun quoted(text: String): String = "\"${text.replace("\\", "\\\\").replace("\"", "\\\"")}\""
