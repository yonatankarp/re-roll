package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.save.system.SystemRecords
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.run.YamlContentSource
import java.nio.file.Path

/**
 * The adventures in the plugins under [roots] of [storage], played under one rule [system]: its content read through
 * [files], its parts of an adventure through [story], its runs saved as JSON, its own things stored through
 * [records], and shown through its [view]. The plugins are chosen
 * for the system's own definition and every run is played by the system itself, so the two are one object; here, where
 * every class of the system is known, the compiler binds all of its type parameters.
 */
fun <S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>, T : ContentEntry> installed(
    storage: Path,
    roots: List<String>,
    system: GameSystem<S, C, N, F, E, P, V, R>,
    files: SystemFiles<T>,
    story: StoryFiles<E, P, C, N>,
    records: SystemRecords<S, F, R, E, V>,
    view: SystemView<S, F, R, V>,
): ContentSource = YamlContentSource(storage, roots, system.definition, files, story) { id, adventure, content ->
    Opened.Ready(BoundTable(id, Game(system, adventure), JsonSaveFormat(records), view, content.presentations.getValue(id)))
}
