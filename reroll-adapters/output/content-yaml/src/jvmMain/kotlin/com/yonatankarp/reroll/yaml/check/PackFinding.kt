package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.art.CREDITS
import com.yonatankarp.reroll.yaml.art.NO_BORROWED_PICTURE
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.library.LibraryFault
import com.yonatankarp.reroll.yaml.plugin.Catalog

/**
 * What checking the plugins under the roots of a storage finds, told as an [issue]: something [Broken], for the
 * content's author to fix, or something the game reads and does not play yet ([NotPlayedYet]), which is the game's to
 * play and no fault of the content.
 */
sealed interface PackFinding {
    val issue: Issue

    /** Something wrong with a plugin, for its author to fix. */
    sealed interface Broken : PackFinding

    /** Content the game does not play yet, told so what is left to play is seen and never dropped unseen. */
    sealed interface NotPlayedYet : PackFinding

    /** What the scan found wrong with a plugin's folder. */
    data class Scanned(val finding: Catalog.Finding) : Broken {
        override val issue: Issue get() = finding.issue
    }

    /** Why a plugin, read with everything it requires, does not load: the [issue] its run is refused for. */
    data class Refused(override val issue: Issue) : Broken

    /** A plugin's art index (`assets/index.json`) at [file] is not a list of pictures. */
    data class IndexNotAList(val plugin: PluginId, val file: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "isn't a list of pictures")
    }

    /** The art index at [file] lists a [picture] that is not in the plugin's `assets/`. */
    data class NoSuchPicture(val plugin: PluginId, val file: String, val picture: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$picture: no such file in assets/")
    }

    /** The art index at [file] lists a file, [picture], that is no picture. */
    data class NotAPicture(val plugin: PluginId, val file: String, val picture: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$picture: isn't a picture")
    }

    /** The art index at [file] makes its [picture] the cover of [covered], which is no plugin. */
    data class CoverOfNoPlugin(val plugin: PluginId, val file: String, val picture: String, val covered: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$picture: cover of \"$covered\", which isn't a plugin")
    }

    /** The art index at [file] makes its [picture] a [chapter]'s, `<adventure>:<scene>`, which names no scene loaded. */
    data class ChapterOfNoScene(val plugin: PluginId, val file: String, val picture: String, val chapter: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$picture: chapter \"$chapter\" names no scene")
    }

    /** The art index at [file] has its [picture] show [shown], a monster or an item that is no content loaded. */
    data class NotLoadedContent(val plugin: PluginId, val file: String, val picture: String, val shown: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$picture: \"$shown\" isn't loaded content")
    }

    /**
     * The art index at [file], of the plugin or the book [owner], has its [picture] show [person] in its `people`, an
     * npc (`<adventure>:npc/<id>`) that no adventure has; or lists as borrowing no picture, under the key given as
     * [picture], one that is no npc of the adventure's own.
     */
    data class NoSuchNpc(val owner: String, val file: String, val picture: String, val person: String) : Broken {
        override val issue: Issue get() = Issue(owner, file, "$picture: \"$person\" names no npc")
    }

    /** The adventure's art index at [file] lists [fighter] as borrowing no picture, whom none of its encounters fields. */
    data class NoSuchFighter(val plugin: PluginId, val file: String, val fighter: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$NO_BORROWED_PICTURE: \"$fighter\" names no fighter of the adventure's encounters")
    }

    /**
     * The art index at [file] of [owner], a plugin or a book, has its [picture] show heroes of [shown], which names no
     * loaded content of the [kind] it is listed as, a class or a species, so no hero is ever shown by it.
     */
    data class HeroOfNothing(val owner: String, val file: String, val picture: String, val shown: String, val kind: String) : Broken {
        override val issue: Issue get() = Issue(owner, file, "$picture: \"$shown\" names no $kind loaded")
    }

    /**
     * The art index at [file], of the plugin or the book [owner], gives a face in its [picture] whose numbers cannot be
     * one: its middle outside the picture, or its size not above 0 or over the picture's width.
     */
    data class NotAFace(val owner: String, val file: String, val picture: String) : Broken {
        override val issue: Issue get() = Issue(owner, file, "$picture: its face isn't in the picture: x and y must be from 0 to 1, and size over 0 and at most 1")
    }

    /** The art index at [file], of the plugin or the book [owner], names [shown] in more than one entry, those of [pictures]. */
    data class ShownTwice(val owner: String, val file: String, val shown: String, val pictures: List<String>) : Broken {
        override val issue: Issue get() = Issue(owner, file, "\"$shown\" is in more than one entry: ${pictures.joinToString(", ")}")
    }

    /** A book's own art index (`<root>/assets/<book>/index.json`) at [file] is not a list of pictures. */
    data class BookIndexNotAList(val book: String, val file: String) : Broken {
        override val issue: Issue get() = Issue(book, file, "isn't a list of pictures")
    }

    /** A book's own art index at [file] lists a [picture] that is not in its folder. */
    data class BookIndexPictureMissing(val book: String, val file: String, val picture: String) : Broken {
        override val issue: Issue get() = Issue(book, file, "$picture: no such file beside the index")
    }

    /** A book's own art index at [file] lists a file, [picture], that is no picture. */
    data class BookIndexNotAPicture(val book: String, val file: String, val picture: String) : Broken {
        override val issue: Issue get() = Issue(book, file, "$picture: isn't a picture")
    }

    /** A book's own art index at [file] lists who borrows no picture, which only an adventure's own index is read for. */
    data class BookIndexBorrowers(val book: String, val file: String) : Broken {
        override val issue: Issue get() = Issue(book, file, "$NO_BORROWED_PICTURE: only an adventure's own index may list who borrows no picture")
    }

    /** A book's own art index at [file] has its [picture] show [shown], a monster, an item or a pregen no run loads. */
    data class BookIndexNotLoaded(val book: String, val file: String, val picture: String, val shown: String) : Broken {
        override val issue: Issue get() = Issue(book, file, "$picture: \"$shown\" isn't loaded content")
    }

    /** The [scene]'s art, the [file] it names, is no picture. */
    data class SceneArtNotAPicture(val plugin: PluginId, val file: String, val scene: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "scene $scene: isn't a picture")
    }

    /** An encounter names a picture, [file], that the plugin does not hold. */
    data class EncounterPictureMissing(val plugin: PluginId, val file: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "an encounter names this picture, which isn't there")
    }

    /** The credits at [file] are not a list of credits: the first [problem], [at] its place, "" for all of them. */
    data class CreditsMalformed(val plugin: PluginId, val file: String, val at: String, val problem: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "$at: $problem")
    }

    /** A shipped plugin holds a picture or a sound, [file], that its credits do not name. */
    data class Uncredited(val plugin: PluginId, val file: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "shipped with no entry in $CREDITS")
    }

    /** A shipped adventure, [plugin], whose manifest at [file] names no `licence`. */
    data class NoLicence(val plugin: PluginId, val file: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "a shipped adventure must name its licence, an SPDX expression such as GPL-3.0-or-later")
    }

    /** The credits at [file] name a [credited] file the plugin does not hold. */
    data class CreditedNotThere(val plugin: PluginId, val file: String, val credited: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "credits $credited, which isn't there")
    }

    /** The [plugin]'s [entry] names a [picture] of the books, by its path from the storage, that is not there. */
    data class BookPictureMissing(val plugin: PluginId, val entry: String, val picture: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, null, "$entry: names the picture $picture, which isn't there")
    }

    /** An entry in the [plugin]'s [file] of a kind not read yet names [reference], which its run does not hold. */
    data class UnknownReference(val plugin: PluginId, val file: String, val reference: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, file, "unknown reference \"$reference\"")
    }

    /** What is wrong with an entry, or a file of them, of a kind no rule reads, held to its kind's shape: the [issue]. */
    data class Misshapen(override val issue: Issue) : Broken

    /** The rule system finds the [entry] of the [plugin] loads and would play wrong, for the [reason] it gives. */
    data class Lint(val plugin: PluginId, val entry: String, val reason: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, null, "$entry: $reason")
    }

    /** A book a rules plugin ships that cannot be opened, or an entry of its index with no section to read: the [fault]. */
    data class LibraryBroken(val fault: LibraryFault) : Broken {
        override val issue: Issue get() = with(fault) { Issue(book, file, message) }
    }

    /**
     * A heading the [scene] of the adventure [plugin], at [root], links for its DM, as written ([link]), that the game
     * cannot open for the [why] given.
     */
    data class LinkToNoSection(val plugin: PluginId, val root: String, val scene: String, val link: String, val why: String) : Broken {
        override val issue: Issue get() = Issue(plugin.value, root, "scene $scene links \"$link\": $why")
    }

    /** A content [folder] of the [plugin] whose kind the game does not read yet, so its entries are held to their shape and left out of the rest of the check. */
    data class UnplayedFolder(val plugin: PluginId, val folder: String) : NotPlayedYet {
        override val issue: Issue get() = Issue(plugin.value, folder, "content of this kind is not played yet, so it is checked only for its shape")
    }

    /** A piece of content the rule system reads and does not play yet. */
    data class Piece(val notPlayed: Content.NotPlayed) : NotPlayedYet {
        override val issue: Issue
            get() = with(notPlayed) { Issue(plugin.value, file, listOf(at, "$piece is not played yet").filter { it.isNotEmpty() }.joinToString(": ")) }
    }
}
