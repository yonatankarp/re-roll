package com.yonatankarp.reroll.tools.store

import com.yonatankarp.reroll.tools.ToolError
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.system.exitProcess

private const val TAG = "store"
private val REPO = Regex("[A-Za-z0-9-]+/[A-Za-z0-9._-]+")
private const val USAGE = "Usage: ./gradlew :reroll-tools:cli:storePack --args=\"<root> --out <dir> [--publish <owner/repo>]\""

/** What publishing asks of GitHub. */
interface GitHub {
    fun isPrivate(repo: String): Boolean
    fun releaseExists(repo: String, tag: String): Boolean
    fun createRelease(repo: String, tag: String)

    /** Each uploaded file of the release by name, with its `sha256:<hex>` digest. */
    fun assetDigests(repo: String, tag: String): Map<String, String>
    fun upload(repo: String, tag: String, file: Path)
}

class GhCli : GitHub {
    private fun gh(vararg args: String): String {
        val process = try {
            ProcessBuilder("gh", *args).start()
        } catch (failed: IOException) {
            throw ToolError("gh is needed to publish: ${failed.message}")
        }
        var errors = ""
        val reader = Thread { errors = process.errorStream.bufferedReader().readText() }.apply { start() }
        val output = process.inputStream.bufferedReader().readText()
        val code = process.waitFor()
        reader.join()
        if (code != 0) throw ToolError("gh ${args.joinToString(" ")} failed: ${errors.lineSequence().first()}")
        return output
    }

    override fun isPrivate(repo: String) = gh("api", "repos/$repo", "-q", ".private").trim() == "true"

    // Only a release GitHub says isn't there is missing; a sign-in or network failure is told as it is.
    override fun releaseExists(repo: String, tag: String) = try {
        gh("release", "view", tag, "-R", repo)
        true
    } catch (failed: ToolError) {
        if ("release not found" !in failed.message.orEmpty()) throw failed
        false
    }

    override fun createRelease(repo: String, tag: String) {
        gh(
            "release", "create", tag, "-R", repo, "--title", "Store", "--notes",
            "Content packages for the Re-roll Store, made by the storePack task.",
        )
    }

    override fun assetDigests(repo: String, tag: String) =
        gh("api", "repos/$repo/releases/tags/$tag", "-q", ".assets[] | select(.state == \"uploaded\") | [.name, .digest] | @tsv")
            .lineSequence().filter { it.isNotEmpty() }.associate { it.substringBefore('\t') to it.substringAfter('\t') }

    override fun upload(repo: String, tag: String, file: Path) {
        gh("release", "upload", tag, "-R", repo, "--clobber", file.toString())
    }
}

private fun publish(store: PackedStore, folder: Path, repo: String, gh: GitHub, out: (String) -> Unit, err: (String) -> Unit) {
    val private = store.packages.flatMap { it.plugins }.filter { it.distribution == "private" }.map { it.id }
    if (!gh.isPrivate(repo) && private.isNotEmpty()) {
        throw ToolError(
            "$repo is public, and ${private.joinToString(", ")} ${if (private.size == 1) "is" else "are"} " +
                "marked distribution: private. Publish those to a private repo.",
        )
    }
    if (!gh.releaseExists(repo, TAG)) gh.createRelease(repo, TAG)
    val published = gh.assetDigests(repo, TAG)
    fun upload(name: String) {
        for (attempt in 1..3) {
            try {
                return gh.upload(repo, TAG, folder.resolve(name))
            } catch (failed: ToolError) {
                if (attempt == 3) throw failed
                err("Retrying $name after: ${failed.message}")
            }
        }
    }
    val changed = store.packages.filter { published[it.file] != "sha256:${it.sha256}" }
    changed.forEach { upload(it.file) }
    // Last, so it never lists a zip that isn't there yet.
    upload("store.json")
    out("Published to $repo's $TAG release: ${changed.size} of ${store.packages.size} packages changed")
}

fun runStorePack(args: List<String>, gh: GitHub, out: (String) -> Unit, err: (String) -> Unit): Int = try {
    var root: String? = null
    var target: String? = null
    var repo: String? = null
    var usable = true
    val words = args.iterator()
    while (words.hasNext()) {
        when (val word = words.next()) {
            "--out" -> target = if (words.hasNext()) words.next() else null
            "--publish" -> repo = if (words.hasNext()) words.next() else "".also { usable = false }
            else -> if (root == null && !word.startsWith("--")) root = word else usable = false
        }
    }
    val from = root
    val to = target
    if (!usable || from == null || to == null) {
        err(USAGE)
        1
    } else {
        if (repo != null && !REPO.matches(repo)) throw ToolError("$repo isn't owner/repo")
        val store = packStore(Path.of(from))
        val folder = Path.of(to).createDirectories()
        store.zips.forEach { (file, zip) -> folder.resolve(file).writeBytes(zip) }
        folder.resolve("store.json").writeText(store.index)
        for (pack in store.packages) {
            val plugins = pack.plugins.joinToString(", ") { it.id }
            out("${pack.id}: ${"%.1f".format(java.util.Locale.ROOT, pack.size / (1024.0 * 1024))} MB${if (plugins.isEmpty()) "" else ", plugins $plugins"}")
        }
        if (store.unpacked.isNotEmpty()) err("In no package: ${store.unpacked.joinToString(", ")}")
        if (store.untagged.isNotEmpty()) out("Left out ${store.untagged.size} pictures no art index tag shows.")
        out("Wrote ${store.packages.size} packages and store.json to $folder")
        repo?.let { publish(store, folder, it, gh, out, err) }
        0
    }
} catch (failed: ToolError) {
    err(failed.message.orEmpty())
    1
} catch (failed: IOException) {
    err("Can't read or write: ${failed.message}")
    1
}

fun main(args: Array<String>) {
    exitProcess(runStorePack(args.toList(), GhCli(), ::println, System.err::println))
}
