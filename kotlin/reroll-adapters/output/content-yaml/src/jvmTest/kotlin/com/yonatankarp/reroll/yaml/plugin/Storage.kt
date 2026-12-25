package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Catalog.Finding
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.writeText

@OptIn(ExperimentalPathApi::class)
private val scratch: Path = createTempDirectory("plugin-scan").also { folder ->
    Runtime.getRuntime().addShutdownHook(Thread { folder.deleteRecursively() })
}

/** A folder of plugin roots written for one test, which a scan reads. */
internal class Storage(val folder: Path) {
    /** A plugin's `plugin.yaml` in [at], whose id is the folder's name: written for [system]@^1 and SDK ^1. */
    fun plugin(
        at: String,
        kind: String = "rules",
        version: String = "1.0.0",
        requires: List<String> = emptyList(),
        system: String = "d6",
    ) {
        val id = at.substringAfterLast('/')
        val requirements = requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }
        val listed = if (requires.isEmpty()) "" else "requires:\n$requirements"
        val manifest = "id: $id\nkind: $kind\nversion: $version\nsdk: ^1\nsystem: $system@^1\n" +
            "${listed}distribution: shipped\n"
        file("$at/plugin.yaml", manifest)
    }

    /** A world plugin's `plugin.yaml` in [at], whose id is the folder's name: naming no rule system, for SDK ^1. */
    fun world(at: String, version: String = "1.0.0", requires: List<String> = emptyList()) {
        val requirements = requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }
        val listed = if (requires.isEmpty()) "" else "requires:\n$requirements"
        file("$at/plugin.yaml", "id: ${at.substringAfterLast('/')}\nkind: world\nversion: $version\nsdk: ^1\n${listed}distribution: private\n")
    }

    fun file(path: String, text: String = "x") {
        val file = folder.resolve(path)
        file.parent.createDirectories()
        file.writeText(text)
    }

    fun emptyFolder(path: String) {
        folder.resolve(path).createDirectories()
    }

    /** A symlink at [path] to [target], as written: relative to the link's own folder, or absolute. */
    fun link(path: String, target: String) {
        val link = folder.resolve(path)
        link.parent.createDirectories()
        Files.createSymbolicLink(link, Path.of(target))
    }

    fun scan(vararg roots: String): Catalog = scanPlugins(Folders(folder), roots.toList())
}

internal fun aStorage(write: Storage.() -> Unit): Storage =
    Storage(Files.createTempDirectory(scratch, "storage").toRealPath()).apply(write)

/** A file outside every storage, for a link to lead out to. */
internal val outside: Path = Files.createTempDirectory(scratch, "outside").toRealPath().resolve("plugin.yaml").also {
    it.writeText("id: x\n")
}

/**
 * What a plugin's author is told, as issues. Why a file could not be read is in the YAML reader's own words, so it
 * is compared only as "cannot read".
 */
internal fun Catalog.issues(): List<Issue> = findings.map { finding ->
    when (finding) {
        is Finding.Unreadable -> Issue(finding.plugin, finding.file, "cannot read")
        is Finding.Symlink, is Finding.StrayFile, is Finding.FileTypeNotAllowed, is Finding.NoManifest,
        is Finding.Malformed, is Finding.IdNotFolder, is Finding.KindNotFolder, is Finding.InstalledTwice,
        -> finding.issue
    }
}

/** Each manifest handed on, as its id and version. */
internal fun Catalog.installedSeen(): List<String> = installed.map { "${it.id} ${it.version}" }

internal fun issue(plugin: String, file: String, message: String) = Issue(plugin, file, message)
