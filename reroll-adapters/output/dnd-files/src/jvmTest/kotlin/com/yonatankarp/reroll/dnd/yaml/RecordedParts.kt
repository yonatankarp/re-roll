package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndPredicate
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml

/** D&D's parts of an adventure, as [DndFiles] reads them, with each one it read well kept in the order asked. */
class RecordedParts : StoryFiles<DndEffect, DndPredicate, DndCheck, DndEncounter> {
    val effects = mutableListOf<DndEffect>()
    val predicates = mutableListOf<DndPredicate>()
    val checks = mutableListOf<DndCheck>()
    val encounters = mutableListOf<DndEncounter>()

    override fun effect(name: String, args: Yaml): Decoded<DndEffect>? = DndFiles.effect(name, args)?.kept(effects)

    override fun predicate(name: String, args: Yaml): Decoded<DndPredicate>? =
        DndFiles.predicate(name, args)?.kept(predicates)

    override fun check(check: Yaml): Decoded<DndCheck> = DndFiles.check(check).kept(checks)

    override fun encounter(encounter: Yaml.Mapping): Decoded<DndEncounter> = DndFiles.encounter(encounter).kept(encounters)

    private fun <T> Decoded<T>.kept(into: MutableList<T>): Decoded<T> = also {
        when (it) {
            is Decoded.Read -> into += it.value
            is Decoded.Refused -> Unit
        }
    }
}
