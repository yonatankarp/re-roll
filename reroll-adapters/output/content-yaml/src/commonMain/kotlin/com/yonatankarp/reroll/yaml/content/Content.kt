package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.adventure.SceneLinks
import com.yonatankarp.reroll.yaml.art.ClassPictures
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet

/** What comes of reading the content of a run's plugins: its library and its adventures, or everything in the way. */
sealed interface Content<
    out T : ContentEntry,
    out E : SystemEffect,
    out P : SystemPredicate,
    out C : Check,
    out N : Encounter,
    > {
    /**
     * [adventures] holds the adventure of each adventure plugin of the run, by its id, in the order they load, and
     * [presentations] how each shows its scenes, by the same id. [tokens] holds the picture, with the face to show in it, of each monster the art
     * indexes of the run's plugins draw, by the monster's id: the last plugin to load that names it gives it, so an
     * adventure's own art, loaded after the rules it requires, draws a monster in place of the rules'; then the books'
     * own art indexes, for a monster no plugin of the run draws. [portraits] holds the picture of each person, an
     * adventure's npc (`<adventure>:npc/<id>`) or a pregen, by their id: the one an art index names them in (`people`),
     * in the order [tokens] reads the indexes, else, for an npc, the token of the monster its stats are. [roots] holds the
     * folder of each plugin of the run in the content's storage, by its id, so what a plugin names of its own files is
     * found there.
     *
     * [entries] holds every entry that plays under its own id, so none another replaces: the entries of the plugin
     * that comes first in the run's precedence, then the next one's, and each plugin's by id, code unit by code unit.
     * The precedence is the adventure played, then the plugins its manifest's `precedence` names, in that order, then
     * the rest by the rule system's rank of each, lower first, and by id. Where entries of two plugins share a name,
     * the first of them in this order is the one that wins. An entry the rule system makes from a declared one, as a
     * version of an item, is found in the [library] by its id and held in [derived], in the same order, not in
     * [entries].
     *
     * [notPlayed] holds each piece of the content its rule system reads and does not play yet: plugin by plugin as
     * they load, each one's entries file by file and item by item, then its adventure's story, in the order the system
     * is asked for its parts; then those of the entries that play as another, in the order they are read, and of the
     * versions made; last, those of each adventure's encounters weighed against the entries that play, adventure by
     * adventure, encounter by encounter.
     *
     * [plugins] stamps each plugin of the run, in the order they load, worked out the first time it is asked for, as
     * only a run that is played records them, and [credits] the credit they ask to be given, plugin by plugin as they
     * load, worked out the first time it is asked for, as only a run that is played shows it.
     *
     * [links] holds what each scene of each adventure links of the books, by the adventure's id, then the scene's.
     *
     * [classPictures] holds the pictures the art indexes, in the order [tokens] reads them, show heroes of a class by.
     *
     * [borrowingNone] holds those the adventure's own art index lists as showing no picture borrowed from the monster
     * whose stats they use, as written: npcs, whom [portraits] gives none for it, and fighters, by their id in a fight.
     *
     * [encounters] holds the encounters of each adventure, by its id, in the order its file lists them.
     *
     * [headingsIn] gives the library headings of each entry of a rules plugin's folder the system leaves unread, by
     * id, as its file writes them, plugin by plugin as they load: read the first time each folder is asked for, as only
     * what a run links of its books needs them, and none for a folder no plugin holds.
     */
    class Read<
        out T : ContentEntry,
        out E : SystemEffect,
        out P : SystemPredicate,
        out C : Check,
        out N : Encounter,
        > internal constructor(
        val library: Library<T>,
        adventures: Map<PluginId, Adventure<E, P, C, N>>,
        presentations: Map<PluginId, Presentation>,
        tokens: Map<ContentId, Likeness>,
        portraits: Map<ContentId, Likeness>,
        roots: Map<PluginId, String>,
        entries: List<T>,
        derived: List<T>,
        notPlayed: List<NotPlayed>,
        stamps: () -> List<PluginStamp>,
        credits: () -> List<String>,
        links: Map<PluginId, Map<Scene.Id, SceneLinks<C>>> = emptyMap(),
        val classPictures: ClassPictures = ClassPictures.NONE,
        val borrowingNone: Set<String> = emptySet(),
        encounters: Map<PluginId, List<N>> = emptyMap(),
        private val unreadHeadings: (String) -> Map<ContentId, List<String>> = { emptyMap() },
    ) : Content<T, E, P, C, N> {
        private val headings = mutableMapOf<String, Map<ContentId, List<String>>>()

        /** The library headings of each entry in the unread [folder] of the run's rules plugins, by id. */
        fun headingsIn(folder: String): Map<ContentId, List<String>> = synchronized(headings) { headings.getOrPut(folder) { unreadHeadings(folder) } }

        val plugins: List<PluginStamp> by lazy(stamps)
        val credits: List<String> by lazy(credits)
        val adventures: Map<PluginId, Adventure<E, P, C, N>> = adventures.toMap()
        val presentations: Map<PluginId, Presentation> = presentations.toMap()
        val links: Map<PluginId, Map<Scene.Id, SceneLinks<C>>> = links.mapValues { it.value.toMap() }
        val tokens: Map<ContentId, Likeness> = tokens.toMap()
        val portraits: Map<ContentId, Likeness> = portraits.toMap()
        val roots: Map<PluginId, String> = roots.toMap()
        val encounters: Map<PluginId, List<N>> = encounters.mapValues { it.value.toList() }
        val entries: List<T> = entries.toList()
        val derived: List<T> = derived.toList()
        val notPlayed: List<NotPlayed> = notPlayed.toList()
    }

    /** [issues] is never empty, each in the order it was found. */
    class Refused internal constructor(issues: List<Issue>) : Content<Nothing, Nothing, Nothing, Nothing, Nothing> {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "Content is refused for something" }
        }
    }

    /**
     * A piece of [plugin]'s content that its rule system reads and does not play yet, told and refusing nothing: the
     * [piece], in the content's own word for it, [at] its place in the [file], as `3.levels.0` for the fourth item of
     * a content file, or as the system's part of a story file is placed when it is refused.
     */
    data class NotPlayed(val plugin: PluginId, val file: String, val at: String, val piece: String) {
        init {
            require(piece.isNotBlank()) { "A piece not played yet is named" }
        }

        internal companion object {
            /** [notPlayed], a piece of a value at its place in the [file] of [plugin]. */
            fun of(plugin: PluginId, file: String, notPlayed: NotPlayedYet) =
                NotPlayed(plugin, file, notPlayed.at, notPlayed.piece)
        }
    }
}
