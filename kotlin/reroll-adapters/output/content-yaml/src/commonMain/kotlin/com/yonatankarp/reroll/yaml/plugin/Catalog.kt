package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest

/**
 * The plugins found under the roots of a storage, and what was found wrong there, each in the order the scan met
 * it: root by root as given, in each root `rules/`, then `adventures/`, then `worlds/`, in each of those by path.
 */
class Catalog internal constructor(
    private val met: List<Plugin>,
    val findings: List<Finding>,
) {
    /** Every manifest that was read, a later copy of an id too: what the choice of a run's plugins is handed. */
    val installed: List<PluginManifest> get() = met.map { it.manifest }

    /** The adventures there are to play: each id once, whose first copy is in an `adventures/` folder. */
    val adventures: List<PluginId>
        get() = met.distinctBy { it.manifest.id }.filter { it.folder == KindFolder.Adventures }.map { it.manifest.id }

    /** The first copy met of each plugin, the one a run reads, in the order met. */
    internal val plugins: List<Plugin> get() = met.distinctBy { it.manifest.id }

    /** The first copy met of the plugin [id], the one a run reads, or null when none was. */
    internal fun plugin(id: PluginId): Plugin? = met.firstOrNull { it.manifest.id == id }

    /** This catalog without the plugins met in a `worlds/` folder, its findings the same. */
    internal fun withoutWorlds(): Catalog = Catalog(met.filter { it.folder != KindFolder.Worlds }, findings)

    /** This catalog with only the files of each plugin that [kept] keeps, its findings the same. */
    internal fun keeping(kept: (Plugin, String) -> Boolean): Catalog =
        Catalog(met.map { plugin -> Plugin(plugin.folder, plugin.root, plugin.manifest, plugin.files.filter { kept(plugin, it) }, plugin.precedence, plugin.attribution) }, findings)

    /**
     * A plugin as the scan met it: in a [folder] of a root, at [root], with its [manifest] and every file it holds,
     * named from its own folder, in the order listed, its manifest's [precedence], as written, or null, and its
     * manifest's [attribution], or null.
     */
    internal class Plugin(
        val folder: KindFolder,
        val root: String,
        val manifest: PluginManifest,
        val files: List<String>,
        val precedence: List<PluginId>?,
        val attribution: String?,
    )

    /** What is wrong with a [file] of a [plugin], named by its folder, which may be no valid id. */
    sealed interface Finding {
        val plugin: String
        val file: String
        val issue: Issue

        data class Symlink(override val plugin: String, override val file: String) : Finding {
            override val issue: Issue get() = Issue(plugin, file, "symlinks are not allowed")
        }

        /** A file in a kind folder itself, outside any plugin's folder. */
        data class StrayFile(override val plugin: String, override val file: String) : Finding {
            override val issue: Issue get() = Issue(plugin, file, "stray file outside a plugin")
        }

        /** A plugin holds only data, so a file of a type that could run, or of no type, is refused. */
        data class FileTypeNotAllowed(override val plugin: String, override val file: String) : Finding {
            override val issue: Issue get() = Issue(plugin, file, "file type is not allowed")
        }

        data class NoManifest(override val plugin: String, override val file: String) : Finding {
            override val issue: Issue get() = Issue(plugin, file, "missing plugin.yaml")
        }

        /** The manifest is not one YAML document, or cannot be read at all. The [reason] is the reader's own. */
        data class Unreadable(override val plugin: String, override val file: String, val reason: String) : Finding {
            override val issue: Issue get() = Issue(plugin, file, "cannot read: $reason")
        }

        data class Malformed(override val plugin: String, override val file: String, val flaw: Flaw) : Finding {
            override val issue: Issue get() = Issue(plugin, file, flaw.message)
        }

        data class IdNotFolder(override val plugin: String, override val file: String, val id: PluginId) : Finding {
            init {
                require(id.value != plugin) { "A manifest whose id is its folder's name is of its folder" }
            }

            override val issue: Issue get() = Issue(plugin, file, "manifest id \"$id\" must match its folder name")
        }

        data class KindNotFolder(
            override val plugin: String,
            override val file: String,
            val kind: Kind,
            val folder: KindFolder,
        ) : Finding {
            init {
                require(kind != folder.kind) { "A manifest of its folder's kind belongs there" }
            }

            override val issue: Issue
                get() = Issue(plugin, file, "kind \"${kind.word}\" does not belong in ${folder.word}/")
        }

        /** A later copy of a plugin, [alsoAt] the folder of the first. */
        data class InstalledTwice(
            override val plugin: String,
            override val file: String,
            val alsoAt: String,
        ) : Finding {
            override val issue: Issue get() = Issue(plugin, file, "duplicate plugin id, also at $alsoAt")
        }
    }
}
