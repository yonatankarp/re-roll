package com.yonatankarp.reroll.headless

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
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.run.YamlContentSource
import java.nio.file.Path

/**
 * The adventures in the plugins under [roots] of [storage], played under the rule system [definition] declares: its
 * content read through [files], its parts of an adventure through [story], and each run played by what [bound] makes
 * of the content that run read, its rule system, its own things stored through records and its runs shown through a
 * view, or refused for what keeps the content from playing; its runs are saved as JSON. A system that plays the same
 * whatever content it reads is bound the same for every run, and one whose rules are put together from that content,
 * as D&D's, is made anew for each. Here, where every class of the system is known, the compiler binds all of its type
 * parameters.
 */
fun <S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>, T : ContentEntry> installed(
    storage: Path,
    roots: List<String>,
    definition: SystemDefinition,
    files: SystemFiles<T>,
    story: StoryFiles<E, P, C, N>,
    bound: (PluginId, Adventure<E, P, C, N>, Content.Read<T, E, P, C, N>) -> Bound<S, C, N, F, E, P, V, R>,
): ContentSource = YamlContentSource(storage, roots, definition, files, story) { id, adventure, content ->
    when (val played = bound(id, adventure, content)) {
        is Bound.Ready -> Opened.Ready(
            BoundTable(id, Game(played.system, adventure), JsonSaveFormat(played.records), played.view, content.presentations.getValue(id)),
        )
        is Bound.Refused -> Opened.Refused(played.issues)
    }
}
