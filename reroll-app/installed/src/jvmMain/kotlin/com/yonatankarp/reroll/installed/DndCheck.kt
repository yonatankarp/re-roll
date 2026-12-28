package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.rulebook.leftOutAtAssembly
import com.yonatankarp.reroll.dnd.yaml.UNREAD_KINDS
import com.yonatankarp.reroll.dnd.yaml.lintEntry
import com.yonatankarp.reroll.yaml.check.PackReport
import com.yonatankarp.reroll.yaml.check.RunBound
import com.yonatankarp.reroll.yaml.check.UnreadReference
import com.yonatankarp.reroll.yaml.check.checkPack
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Path

/**
 * Where D&D content of a kind the rules do not read yet names other entries: a sidekick class's features, level by
 * level, a monster family's members and a lair's owners.
 */
private val DND_UNREAD_REFERENCES = listOf(
    UnreadReference("sidekick-classes", listOf("levels", "features")),
    UnreadReference("monster-families", listOf("members")),
    UnreadReference("lairs", listOf("owners")),
)

/**
 * The plugins under [roots] of [storage] checked for D&D: each adventure refused for what keeps [InstalledDnd] from
 * binding its run, or else each heading its scenes link held to the books as D&D's run links them, each folder of a kind D&D does not read
 * yet left out but its entries held to their shape and the ids a sidekick class, a monster family or a lair names held to the run, each entry held to what D&D finds would play wrong in it, and each book's library and manifest held
 * to the entities as D&D reads them. Each save or sure action an adventure's run leaves out at assembly, unmarked and named as
 * a spell, goes into [leftOut] as its stat block's id and place.
 */
fun dndCheck(storage: Path, roots: List<String>, leftOut: MutableSet<String> = mutableSetOf()): PackReport {
    val sections = BookSections.under(Folders(storage), roots)
    return checkPack(Folders(storage), roots, InstalledDnd.definition, InstalledDnd.files, InstalledDnd.story, { id, adventure, content ->
        leftOutAtAssembly(content.entries + content.derived).forEach { (monster, places) -> places.forEach { leftOut += "$monster#$it" } }
        when (val bound = InstalledDnd.bound(id, adventure, content, sections)) {
            is Bound.Ready -> RunBound.Linking(content.encounters.getValue(id).flatMap(::fightersOf).toSet(), bound.linked)
            is Bound.Refused -> RunBound.Refused(bound.issues)
        }
    }, UNREAD_KINDS, DND_UNREAD_REFERENCES, ::lintEntry, dndCoverage)
}

// Each fighter [encounter] fields, by the id its fight gives it as it starts; no two alike, as an encounter fields the
// monsters of one name on one line only.
private fun fightersOf(encounter: DndEncounter): List<String> =
    encounter.fielded.flatMap { line -> (1..line.count).map { "${encounter.id}:${line.monster.name}-$it" } }
