package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.run.YamlContentSource

/**
 * The adventures in the plugins under [roots] of [storage], played under the rule [system]: its content read through
 * its files and its parts of an adventure through its story files, and each run played by what the system binds of the
 * content that run read, its rule system, its own things stored through records and its runs shown through a view, or
 * refused for what keeps the content from playing; its runs are saved as JSON, each save with the plugins it was played
 * with, and its sessions give the credit those plugins ask for. A system that plays the same whatever content it reads
 * is bound the same for every run, and one whose rules are put together from that content, as D&D's, is made anew for
 * each. Here, where every class of the system is
 * known, the compiler binds all of its type parameters.
 */
fun <S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>, T : ContentEntry> installed(
    storage: Folders,
    roots: List<String>,
    system: InstalledSystem<S, C, N, F, E, P, V, R, T>,
): ContentSource {
    val sections = BookSections.under(storage, roots)
    return YamlContentSource(storage, roots, system.definition, system.files, system.story) { id, adventure, content ->
        when (val played = system.bound(id, adventure, content, sections)) {
            is Bound.Ready -> {
                val links = content.links[id].orEmpty()
                val presentation = content.presentations.getValue(id).linking(scenesLinking(sections) { scene -> links[scene]?.let(played.linked).orEmpty() })
                Opened.Ready(BoundTable(id, played.system, adventure, JsonSaveFormat(played.records), played.view, presentation, content.plugins, content.credits))
            }
            is Bound.Refused -> Opened.Refused(played.issues)
        }
    }
}
