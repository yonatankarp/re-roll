package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.yaml.UNPLAYED_FOLDERS
import com.yonatankarp.reroll.dnd.yaml.lintEntry
import com.yonatankarp.reroll.yaml.check.PackReport
import com.yonatankarp.reroll.yaml.check.checkPack
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Path

/**
 * The plugins under [roots] of [storage] checked for D&D: each adventure refused for what keeps [InstalledDnd] from
 * binding its run, each folder of a kind D&D does not read
 * yet left out, each entry held to what D&D finds would play wrong in it, and each book's library and manifest held
 * to the entities as D&D reads them.
 */
fun dndCheck(storage: Path, roots: List<String>): PackReport =
    checkPack(Folders(storage), roots, InstalledDnd.definition, InstalledDnd.files, InstalledDnd.story, { id, adventure, content ->
        when (val bound = InstalledDnd.bound(id, adventure, content)) {
            is Bound.Ready -> emptyList()
            is Bound.Refused -> bound.issues
        }
    }, UNPLAYED_FOLDERS, ::lintEntry, dndCoverage)
