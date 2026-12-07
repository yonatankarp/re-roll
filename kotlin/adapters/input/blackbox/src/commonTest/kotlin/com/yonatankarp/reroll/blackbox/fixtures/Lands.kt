package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.blackbox.Screen
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason

/** A way on from a crossing: the option [id] with its [label], to the place [to], telling [telling] on the way. */
internal data class Way(val id: String, val label: String, val to: String, val telling: List<String>)

/** A place a made-up run can stand: what its scene reads, and what comes next. */
internal sealed interface Ground {
    val text: String

    /** A decision, asking [prompt], between its [ways] in the order offered. */
    data class Crossing(override val text: String, val prompt: String, val ways: List<Way>) : Ground

    /** The story ends here for [reason]. */
    data class End(override val text: String, val reason: EndReason) : Ground
}

/** A made-up adventure: each place by name, the first where a run starts. */
internal class Lands(val places: Map<String, Ground>) {
    val start: String get() = places.keys.first()

    fun at(name: String): Ground = places.getValue(name)

    /** The screen of a run standing at [name], having told [told] since the command before. */
    fun screenAt(name: String, told: List<String>): Screen = when (val ground = at(name)) {
        is Ground.Crossing -> Screen(
            ground.text, told, "scene:$name", ActorId.PLAYER, ground.prompt,
            ground.ways.map { Option(Option.Id(it.id), it.label) }, null,
        )
        is Ground.End -> Screen(ground.text, told, null, null, null, emptyList(), ground.reason)
    }
}

/** A way that tells only of where it leads, as [lands] has it read. */
private fun way(id: String, label: String, to: String, text: String) = Way(id, label, to, listOf(text))

private const val GATE = "The gate stands open."
private const val ROAD = "The road winds on."
private const val INN = "The inn is warm."

/**
 * The gate, whose ways are numbered `0`, `1` and `2`: the road, which leads to the inn, where the story ends; waiting
 * for dawn, which tells of the dawn and then of the gate again; and the river, the way on whose label has spaces in it.
 */
internal fun theGate(): Lands = Lands(
    linkedMapOf(
        "gate" to Ground.Crossing(
            GATE, "Which way?",
            listOf(
                way("0", "Take the road", "road", ROAD),
                Way("1", "Wait for dawn", "gate", listOf("Dawn breaks.", GATE)),
                way("2", "Follow the river", "inn", INN),
            ),
        ),
        "road" to Ground.Crossing(ROAD, "On or back?", listOf(way("on", "Walk on", "inn", INN), way("back", "Go back", "gate", GATE))),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)

/** The gate with its ways offered in another [order], by their places among the gate's as written. */
internal fun theGateReordered(vararg order: Int): Lands {
    val gate = theGate()
    val crossing = when (val ground = gate.at("gate")) {
        is Ground.Crossing -> ground
        is Ground.End -> error("The gate is a crossing")
    }
    return Lands(gate.places + ("gate" to crossing.copy(ways = order.map { crossing.ways[it] })))
}

/** A camp whose two ways are both labelled to rest, in another case: a short rest and a long one, which tells of the night. */
internal fun theCamp(): Lands = Lands(
    linkedMapOf(
        "camp" to Ground.Crossing(
            "The fire is low.", "Rest?",
            listOf(way("short", "Rest", "inn", INN), Way("long", "REST", "inn", listOf("The night is long.", INN))),
        ),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)

/** A hut whose way `rest` is labelled Sleep and whose way `sleep` is labelled Rest. */
internal fun theHut(): Lands = Lands(
    linkedMapOf(
        "hut" to Ground.Crossing(
            "The hut is dry.", "Now what?",
            listOf(way("rest", "Sleep", "inn", INN), way("sleep", "Rest", "road", ROAD)),
        ),
        "road" to Ground.Crossing(ROAD, "On?", listOf(way("on", "Walk on", "inn", INN))),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)

/** A pass whose one way is labelled [label]. */
internal fun aPassLabelled(label: String): Lands = Lands(
    linkedMapOf(
        "pass" to Ground.Crossing("The pass is narrow.", "Climb?", listOf(way("climb", label, "inn", INN))),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)
