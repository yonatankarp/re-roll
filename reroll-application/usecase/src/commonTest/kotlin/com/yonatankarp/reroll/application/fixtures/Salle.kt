package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.usecase.BoundTable
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Scene

/** A bout in the salle: the fencer lunges before anything else, then may bow out. */
internal val salle: Adventure<Nothing, Nothing, Nothing, Nothing> = when (
    val result = Adventure.of<Nothing, Nothing, Nothing, Nothing>(
        Fencing(tactics = false).definition.outcomes, sceneId("salle"), emptyMap(),
        listOf(
            Scene(sceneId("salle"), "The piste is chalked.", emptyList(), listOf(Choice.Direct(null, "Bow out", null, effects(goto("street"))))),
            Scene(sceneId("street"), "The street is quiet.", emptyList(), emptyList()),
        ),
        emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), Party(),
    )
) {
    is AdventureResult.Built -> result.adventure
    is AdventureResult.Refused -> error("The salle does not hold together: ${result.findings}")
}

/** The salle set out under fencing, with tactics or without, its tactics [faulting] or its lunge [refusing] where given. */
internal fun theSalle(tactics: Boolean, faulting: Throwable? = null, refusing: Refusal? = null) = BoundTable(
    PluginId.of("salle"), Fencing(tactics, faulting, refusing), salle, KeptSaves<Bout, Lunge, OnGuard, Nothing, Lunged>(),
    ShowsNothing<Bout, Lunge, OnGuard, Lunged>(), NOTHING_SHOWN,
)
