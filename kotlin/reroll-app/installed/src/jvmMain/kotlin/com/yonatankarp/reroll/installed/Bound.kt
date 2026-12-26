package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.output.SystemView
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.save.system.SystemRecords
import com.yonatankarp.reroll.yaml.adventure.SceneLinks

/**
 * What one run of an adventure is played by, made from the content the run read: the rule system that plays it, how
 * the system's own things are stored and how its runs are shown; or why the content cannot be played.
 */
sealed interface Bound<S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>> {
    /**
     * The run is played by [system], its things stored through [records] and shown through [view]; each of its scenes
     * links the library headings [linked] gives of what its story files link, the system's own added after them.
     */
    class Ready<S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>>(
        val system: GameSystem<S, C, N, F, E, P, V, R>,
        val records: SystemRecords<S, F, R, E, V>,
        val view: SystemView<S, F, R, V>,
        val linked: (SceneLinks<C>) -> List<String> = SceneLinks<C>::written,
    ) : Bound<S, C, N, F, E, P, V, R>

    /** The content cannot be played, for each of [issues], in the order found. */
    class Refused<S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>>(
        issues: List<Issue>,
    ) : Bound<S, C, N, F, E, P, V, R> {
        val issues: List<Issue> = issues.toList()
    }
}
