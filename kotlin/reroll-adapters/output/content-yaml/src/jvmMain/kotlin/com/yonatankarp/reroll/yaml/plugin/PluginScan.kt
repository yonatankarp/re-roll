package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.yaml.plugin.Catalog.Finding
import java.io.IOException
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.file.FileSystemException
import java.nio.file.InvalidPathException
import java.nio.file.NoSuchFileException
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.isSymbolicLink
import kotlin.io.path.listDirectoryEntries

private const val MANIFEST = "plugin.yaml"

// An allowlist, since a list of what is refused would miss a new kind of file that runs. JSON is data.
private val ALLOWED_EXTENSIONS =
    setOf(".yaml", ".md", ".txt", ".png", ".jpg", ".jpeg", ".webp", ".mp3", ".ogg", ".wav", ".json")

/**
 * Refuses any of [roots] that is empty, outside the storage, or written from the top of the file system, which would
 * read outside it. The path is read as written, so a root that leads out of the storage and back in is refused too.
 */
internal fun checkRoots(roots: List<String>) {
    for (written in roots) {
        val path = Path.of(written).normalize()
        require(written.isNotEmpty() && path.root == null && !path.startsWith("..")) {
            "path escapes storage root: $written/${KindFolder.entries.first().word}"
        }
    }
}

/**
 * Scans the [roots], folders of [storage] named by their paths in it, for plugins. Every file a finding names is written
 * relative to [storage], with `/` between folders, whatever the platform. A root is the folder its path leads to, so
 * `y/`, `./y` and `z/../y` are the root `y`; a root given twice is scanned twice, and a root that is no folder holds
 * no plugin. Every root is checked before any is scanned: none is empty, outside the storage, nor written from the
 * top of the file system, which would read outside it. The check reads the path as written, so a root that leads out
 * of the storage and back in (`../storage/y`) is refused too.
 */
fun scanPlugins(storage: Folders, roots: List<String>): Catalog {
    checkRoots(roots)
    val met = mutableListOf<Catalog.Plugin>()
    val firstAt = mutableMapOf<String, String>()
    val findings = mutableListOf<Finding>()
    for (written in roots) {
        val root = Path.of(written).normalize().invariantSeparatorsPathString
        for (folder in KindFolder.entries) {
            val prefix = listOf(root, folder.word).filter { it.isNotEmpty() }.joinToString("/")
            val plugins = linkedMapOf<String, MutableList<String>>()
            for (entry in listed(storage, prefix)) {
                val relative = entry.path.drop(prefix.length + 1)
                val name = relative.substringBefore('/')
                if (name == relative) {
                    findings += if (entry.symlink) Finding.Symlink(name, entry.path)
                    else Finding.StrayFile(name, entry.path)
                    continue
                }
                val inside = relative.substringAfter('/')
                if (entry.symlink) findings += Finding.Symlink(name, entry.path)
                else if (extensionOf(inside) !in ALLOWED_EXTENSIONS) {
                    findings += Finding.FileTypeNotAllowed(name, entry.path)
                }
                plugins.getOrPut(name) { mutableListOf() } += inside
            }
            for ((name, files) in plugins) {
                val pluginRoot = "$prefix/$name"
                val written = read(storage, name, "$pluginRoot/$MANIFEST", folder, findings) ?: continue
                val first = firstAt[name]
                if (first != null) findings += Finding.InstalledTwice(name, "$pluginRoot/$MANIFEST", first)
                else firstAt[name] = pluginRoot
                met += Catalog.Plugin(folder, pluginRoot, written.manifest, files, written.precedence, written.attribution, written.licence)
            }
        }
    }
    return Catalog(met, findings)
}

// The manifest of the plugin [name], when it is one of [folder]'s kind and its id is its folder's name.
private fun read(
    storage: Folders,
    name: String,
    path: String,
    folder: KindFolder,
    findings: MutableList<Finding>,
): ManifestRead.Written? {
    // What cannot be read gives no manifest either, which is told too.
    fun unreadable(reason: String): ManifestRead.Written? = null.also {
        findings += Finding.Unreadable(name, path, reason)
        findings += Finding.Malformed(name, path, Flaw("", Problem.WrongShape(Shape.Map, Shape.Absent)))
    }
    val text = when (val file = fileText(storage, path)) {
        FileText.Missing -> return null.also { findings += Finding.NoManifest(name, path) }
        is FileText.Failed -> return unreadable(file.reason)
        is FileText.Read -> file.text
    }
    val yaml = when (val document = YamlDocument.of(text)) {
        is YamlDocument.Read -> document.yaml
        is YamlDocument.Unreadable -> return unreadable(document.reason)
    }
    val written = when (val read = ManifestRead.of(yaml)) {
        is ManifestRead.Refused -> return null.also { findings += read.flaws.map { Finding.Malformed(name, path, it) } }
        is ManifestRead.Written -> read
    }
    val id = written.manifest.id
    return when {
        id.value != name -> null.also { findings += Finding.IdNotFolder(name, path, id) }
        written.kind != folder.kind -> null.also { findings += Finding.KindNotFolder(name, path, written.kind, folder) }
        else -> written
    }
}

internal fun extensionOf(path: String): String {
    val name = path.substringAfterLast('/')
    val dot = name.lastIndexOf('.')
    return if (dot > 0) name.substring(dot).lowercase() else ""
}

private class Listed(val path: String, val symlink: Boolean)

// Every file under [prefix], a symlink reported and not followed, ordered by path code unit by code unit so what
// is met first never depends on the machine. macOS Finder's .DS_Store files are never read, so never listed.
private fun listed(storage: Folders, prefix: String): List<Listed> {
    val start = storage.locate(prefix).file
    if (start.isSymbolicLink()) return listOf(Listed(prefix, symlink = true))
    if (!start.isDirectory(NOFOLLOW_LINKS)) return emptyList()
    val found = mutableListOf<Listed>()
    fun walk(folder: Path, path: String) {
        for (item in folder.listDirectoryEntries()) {
            val itemPath = "$path/${item.fileName}"
            when {
                item.isSymbolicLink() -> found += Listed(itemPath, symlink = true)
                item.isDirectory(NOFOLLOW_LINKS) -> walk(item, itemPath)
                item.isRegularFile(NOFOLLOW_LINKS) && item.fileName.toString() != ".DS_Store" ->
                    found += Listed(itemPath, symlink = false)
            }
        }
    }
    walk(start, prefix)
    return found.sortedBy { it.path }
}

/** What a file of a storage holds, or why there is nothing to read. */
internal sealed interface FileText {
    data object Missing : FileText
    class Failed(val reason: String) : FileText

    /** The file's [bytes], read as they are; its [text] is them in UTF-8. */
    class Read(val bytes: ByteArray) : FileText {
        val text: String get() = String(bytes, Charsets.UTF_8)
    }
}

/** The most bytes a file of a storage may hold to be read: room for any picture or YAML file of the content. */
internal const val MOST_BYTES_READ = 16 * 1024 * 1024

// A file is read through a symlink only when what it leads to is inside the storage, and it is read at the real path
// that was checked, so a link put in that file's place after the check is not followed (a folder above it swapped for
// a link in between is not guarded). A symlink that leads nowhere is no file; one that leads back to itself cannot be
// read. A path the file system cannot name (a NUL in it) names no file. A file
// larger than the most read is refused before it is read, and one that grows past it while read is refused too.
internal fun fileText(storage: Folders, path: String): FileText = try {
    val (file, folder) = storage.locate(path)
    val real = file.toRealPath()
    if (!real.startsWith(folder.toRealPath())) {
        FileText.Failed("path escapes storage root: $path")
    } else {
        FileChannel.open(real, NOFOLLOW_LINKS).use { file ->
            val bytes = if (file.size() > MOST_BYTES_READ) null
            else Channels.newInputStream(file).readNBytes(MOST_BYTES_READ + 1).takeIf { it.size <= MOST_BYTES_READ }
            if (bytes == null) FileText.Failed("larger than $MOST_BYTES_READ bytes: $path") else FileText.Read(bytes)
        }
    }
} catch (_: InvalidPathException) {
    FileText.Missing
} catch (_: NoSuchFileException) {
    FileText.Missing
} catch (problem: FileSystemException) {
    // The library's message names the file by its whole path on this machine; the storage's path is enough.
    FileText.Failed("${problem.reason ?: "cannot be opened"}: $path")
} catch (problem: IOException) {
    FileText.Failed(problem.message.orEmpty())
}

/** The YAML document a file of a storage holds, or why it cannot be read as one; null when there is no file there. */
internal fun documentAt(storage: Folders, path: String): YamlDocument? = when (val read = fileText(storage, path)) {
    FileText.Missing -> null
    is FileText.Failed -> YamlDocument.Unreadable(read.reason)
    is FileText.Read -> YamlDocument.of(read.text)
}

/** The YAML document a file of a storage holds, or null when there is none there or it cannot be read as one. */
internal fun yamlAt(storage: Folders, path: String): Yaml? = (documentAt(storage, path) as? YamlDocument.Read)?.yaml
