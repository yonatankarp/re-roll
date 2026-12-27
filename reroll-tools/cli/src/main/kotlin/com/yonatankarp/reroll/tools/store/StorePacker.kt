package com.yonatankarp.reroll.tools.store

import com.yonatankarp.reroll.tools.ToolError
import com.yonatankarp.reroll.tools.yamlMap
import com.yonatankarp.reroll.yaml.document.documentOf
import com.yonatankarp.reroll.yaml.document.jsonText
import com.yonatankarp.reroll.yaml.install.zipRefusal
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.security.MessageDigest
import java.time.LocalDateTime
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.isSymbolicLink
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.io.path.readText

private val PART_FOLDERS = listOf("adventures", "rules", "worlds", "assets", "library")
private const val GLOSSARY = "library/glossary.json"
private val PLUGIN_PART = Regex("(adventures|rules|worlds)/.*")
private val STORED = Regex(".*\\.(png|jpe?g|webp|gif|mp3|ogg)", RegexOption.IGNORE_CASE)
private val PICTURE = Regex(".*\\.(png|jpe?g|webp|gif)", RegexOption.IGNORE_CASE)
private val TAGS = listOf("monster", "people", "classes", "species", "subjects", "cover", "chapter", "items", "treasure")
private val ID = Regex("[a-z0-9][a-z0-9.-]*")

data class Plugin(val id: String, val kind: String, val version: String, val distribution: String, val requires: List<String>)

data class StorePackage(
    val id: String,
    val title: String,
    val file: String,
    val size: Int,
    val sha256: String,
    val parts: List<String>,
    val plugins: List<Plugin>,
)

class PackedStore(
    val packages: List<StorePackage>,
    val zips: Map<String, ByteArray>,
    val unpacked: List<String>,
    val untagged: List<String>,
) {
    /** What `store.json` holds. */
    val index: String get() = jsonText(mapOf("format" to 1, "packages" to packages.map(::written)))

    private fun written(pack: StorePackage) = mapOf(
        "id" to pack.id,
        "title" to pack.title,
        "file" to pack.file,
        "size" to pack.size,
        "sha256" to pack.sha256,
        "parts" to pack.parts,
        "plugins" to pack.plugins.map {
            mapOf("id" to it.id, "kind" to it.kind, "version" to it.version, "distribution" to it.distribution, "requires" to it.requires)
        },
    )
}

private data class Listed(val id: String, val title: String, val parts: List<String>)

private fun manifest(root: Path): List<Listed> {
    val file = root.resolve("store.yaml")
    val packages = yamlMap(file)["packages"] as? List<*> ?: throw ToolError("$file lists no packages")
    val listed = packages.map { entry ->
        val map = entry as? Map<*, *>
        val id = map?.get("id") as? String
        val title = map?.get("title") as? String
        val parts = (map?.get("parts") as? List<*>)?.filterIsInstance<String>().orEmpty()
        if (id == null || !ID.matches(id) || title.isNullOrEmpty() || parts.isEmpty()) {
            throw ToolError("$file has a package without a valid id, title and parts: ${id ?: entry}")
        }
        Listed(id, title, parts)
    }
    val owner = mutableMapOf<String, String>()
    val ids = mutableSetOf<String>()
    for ((id, _, parts) in listed) {
        if (!ids.add(id)) throw ToolError("Two packages are called $id.")
        for (part in parts) owner.put(part, id)?.let { throw ToolError("$part is in both $it and $id.") }
    }
    for ((id, _, parts) in listed) {
        for (part in parts) {
            val path = root.resolve(part)
            val pieces = part.split('/')
            val inside = pieces.size == 2 && pieces[0] in PART_FOLDERS && !pieces[1].startsWith(".")
            val there = if (part == GLOSSARY) path.isRegularFile(LinkOption.NOFOLLOW_LINKS) else path.isDirectory(LinkOption.NOFOLLOW_LINKS)
            if (!inside || !there) {
                throw ToolError("$part, in $id, isn't a ${if (part == GLOSSARY) "file" else "folder"} in $root.")
            }
        }
    }
    return listed
}

// Paths are written with `/` and sorted, so every system packs the same bytes.
private fun filesUnder(root: Path, path: String): List<String> = root.resolve(path).listDirectoryEntries()
    .filterNot { it.name.startsWith(".") }
    .flatMap {
        val inside = "$path/${it.name}"
        when {
            it.isSymbolicLink() -> throw ToolError("$inside is a symlink, which a package can't hold.")
            it.isDirectory() -> filesUnder(root, inside)
            else -> listOf(inside)
        }
    }
    .sorted()

// The pictures an art index lets the game show, or none where the folder has no index, so all are packed.
private fun taggedPictures(root: Path, part: String): Set<String>? {
    val index = root.resolve(part).resolve("index.json")
    if (!part.startsWith("assets/") || !index.exists()) return null
    val entries = runCatching { documentOf(index.readText()) }.getOrNull() as? List<*> ?: return null
    return entries.filterIsInstance<Map<*, *>>()
        .filter { entry -> TAGS.any { shows(entry[it]) } }
        .mapNotNull { entry -> (entry["file"] as? String)?.let { "$part/$it" } }
        .toSet()
}

private fun shows(tag: Any?): Boolean = when (tag) {
    null, false, "" -> false
    is Number -> tag.toDouble() != 0.0
    is List<*> -> tag.isNotEmpty()
    else -> true
}

private fun zipped(root: Path, paths: List<String>): ByteArray {
    val bytes = ByteArrayOutputStream()
    ZipOutputStream(bytes).use { zip ->
        for (path in paths.sorted()) {
            val content = root.resolve(path).readBytes()
            val entry = ZipEntry(path)
            entry.timeLocal = LocalDateTime.of(2000, 1, 1, 0, 0)
            if (STORED.matches(path)) {
                entry.method = ZipEntry.STORED
                entry.size = content.size.toLong()
                entry.compressedSize = content.size.toLong()
                entry.crc = CRC32().apply { update(content) }.value
            }
            zip.putNextEntry(entry)
            zip.write(content)
            zip.closeEntry()
        }
    }
    return bytes.toByteArray()
}

private fun plugin(root: Path, part: String): Plugin {
    val file = root.resolve(part).resolve("plugin.yaml")
    val map = yamlMap(file)
    fun said(key: String) = map[key]?.toString() ?: throw ToolError("$file has no $key")
    return Plugin(
        said("id"), said("kind"), said("version"), said("distribution"),
        (map["requires"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.get("plugin")?.toString() },
    )
}

internal fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/** The packages `store.yaml` in [root] lists, packed in memory, so a refusal writes nothing. */
fun packStore(root: Path): PackedStore {
    val zips = linkedMapOf<String, ByteArray>()
    val untagged = mutableListOf<String>()
    val listed = manifest(root)
    val packages = listed.map { (id, title, parts) ->
        val paths = parts.flatMap { part ->
            if (part == GLOSSARY) return@flatMap listOf(part)
            val tagged = taggedPictures(root, part)
            filesUnder(root, part).filter { path ->
                (tagged == null || !PICTURE.matches(path) || path in tagged).also { if (!it) untagged += path }
            }
        }
        val plugins = parts.filter(PLUGIN_PART::matches).map { plugin(root, it) }
        val zip = zipped(root, paths)
        zipRefusal(zip)?.let { throw ToolError("$id wouldn't install: $it") }
        val file = "$id.zip"
        zips[file] = zip
        StorePackage(id, title, file, zip.size, sha256(zip), parts, plugins)
    }
    val owned = listed.flatMap { it.parts }.toSet()
    val unpacked = PART_FOLDERS.map(root::resolve).filter { it.isDirectory() }.flatMap { folder ->
        folder.listDirectoryEntries()
            .filter { !it.name.startsWith(".") && (Files.isDirectory(it) || "${folder.name}/${it.name}" == GLOSSARY) }
            .map { "${folder.name}/${it.name}" }
            .filterNot { it in owned }
            .sorted()
    }
    return PackedStore(packages, zips, unpacked, untagged)
}
