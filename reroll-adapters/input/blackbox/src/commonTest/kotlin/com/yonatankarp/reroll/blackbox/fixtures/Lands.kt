package com.yonatankarp.reroll.blackbox.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.blackbox.Screen
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason

/**
 * A way on from a crossing: the option [id] with its [label] and its small print, if any ([detail]), to the place
 * [to], telling [telling] on the way, drawn under the heading [group], none for a plain list. The rule system labels
 * the option [ruled] where its view words it otherwise, as [label].
 */
internal data class Way(
    val id: String,
    val label: String,
    val to: String,
    val telling: List<Line>,
    val detail: String? = null,
    val group: String? = null,
    val ruled: String = label,
)

/** A place a made-up run can stand: what its scene reads, and what comes next. */
internal sealed interface Ground {
    val text: String

    /**
     * A decision, asking [prompt], between its [ways] in the order offered and then the [actions] a sheet's rows answer,
     * with the moment shown above them ([card]) and the fight going on ([fight]), none unless given. The rule system asks
     * it as [ruled], by its ids, where the view words it otherwise.
     */
    data class Crossing(
        override val text: String,
        val prompt: String,
        val ways: List<Way>,
        val card: Card? = null,
        val fight: Combat? = null,
        val actions: List<Way> = emptyList(),
        val ruled: String = prompt,
    ) : Ground {
        /** Every way it offers, its choices then its actions. */
        val offered: List<Way> get() = ways + actions
    }

    /** The story ends here for [reason], with the player's hero dead or not ([playerDied]). */
    data class End(override val text: String, val reason: EndReason, val playerDied: Boolean = false) : Ground
}

/** A made-up adventure: each place by name, the first where a run starts, and the sheets of its [party]. */
internal class Lands(val places: Map<String, Ground>, val party: List<Sheet> = emptyList()) {
    val start: String get() = places.keys.first()

    fun at(name: String): Ground = places.getValue(name)

    /** The screen of a run standing at [name], having told of the scenes [told] alone since the command before. */
    fun screenAt(name: String, told: List<String>): Screen = screenTelling(name, told.map(::scene))

    /** The screen of a run standing at [name], having told [log] since the command before. */
    fun screenTelling(name: String, log: List<Line>): Screen {
        val told = log.filter { it.kind == Line.Kind.Scene }.map { it.text }
        return when (val ground = at(name)) {
            is Ground.Crossing -> Screen(
                ground.text, told, "scene:$name", ActorId.PLAYER, ground.prompt,
                ground.offered.map { Option(Option.Id(it.id), it.label) }, null,
                log, ground.ways.mapNotNull { way -> way.detail?.let { Option.Id(way.id) to it } }.toMap(), party, false, emptySet(), null, null, null,
            )
            is Ground.End -> Screen(ground.text, told, null, null, null, emptyList(), ground.reason, log, emptyMap(), party, ground.playerDied, emptySet(), null, null, null)
        }
    }
}

/** A way that tells only of where it leads, as [lands] has it read. */
private fun way(id: String, label: String, to: String, text: String) = Way(id, label, to, listOf(scene(text)))

/** A line telling of a scene that reads as [text]. */
internal fun scene(text: String) = Line(Line.Kind.Scene, text)

/** A line of what happened, in the rule system's words, [text]. */
internal fun said(text: String) = Line(Line.Kind.Event, text)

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
                Way("1", "Wait for dawn", "gate", listOf(scene("Dawn breaks."), scene(GATE))),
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
            listOf(way("short", "Rest", "inn", INN), Way("long", "REST", "inn", listOf(scene("The night is long."), scene(INN)))),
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

private const val WATCH = "A wolf circles the watchfire."
private const val FIELD = "The field is still."
private const val GRAVE = "The grass closes over you."

/** The hero who keeps the watch, poisoned. */
internal val HOLLIS = Sheet(ActorId.PLAYER, "Hollis", "Human Fighter 1", listOf(Sheet.Row("HP", "3/12")), listOf("Poisoned"))

/** The companion who keeps the watch beside the hero, unhurt. */
internal val WREN = Sheet(ActorId("wren"), "Wren", "Elf Ranger 1", listOf(Sheet.Row("HP", "10/10")), emptyList())

/**
 * The watch, kept by [HOLLIS] and then [WREN]: fighting the wolf, whose small print says it is risky, tells of the wolf lunging and
 * falling before the field; running, with no small print, leads to the inn; from the field, walking on tells of the
 * hero bleeding out before the grave, where the story ends in defeat with the hero dead.
 */
internal fun theWatch(): Lands = Lands(
    linkedMapOf(
        "watch" to Ground.Crossing(
            WATCH, "Fight or run?",
            listOf(
                Way("fight", "Fight the wolf", "field", listOf(said("The wolf lunges."), said("The wolf falls."), scene(FIELD)), "Risky"),
                way("run", "Run", "inn", INN),
            ),
        ),
        "field" to Ground.Crossing(FIELD, "On?", listOf(Way("on", "Walk on", "grave", listOf(said("You bleed out."), scene(GRAVE))))),
        "inn" to Ground.End(INN, EndReason.Ending),
        "grave" to Ground.End(GRAVE, EndReason.Defeat, playerDied = true),
    ),
    listOf(HOLLIS, WREN),
)

/**
 * A duel whose ways are drawn under two headings: striking and shoving under Attacks, neither with small print, and
 * dodging under Actions, whose small print says how long it lasts. Each way leads to the inn.
 */
internal fun theDuel(): Lands = Lands(
    linkedMapOf(
        "duel" to Ground.Crossing(
            "Steel rings in the yard.", "Your move?",
            listOf(
                Way("strike", "Strike", "inn", listOf(scene(INN)), group = "Attacks"),
                Way("shove", "Shove", "inn", listOf(scene(INN)), group = "Attacks"),
                Way("dodge", "Dodge", "inn", listOf(scene(INN)), "Until your next turn", "Actions"),
            ),
        ),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)

/**
 * A camp by the road whose one way on is to sleep, where the hero's sheet also lets the companion Wren cast a ward, an
 * action the rule system labels by its ids and its view words by name; casting it leads back to the camp.
 */
internal fun theWardedCamp(): Lands = Lands(
    linkedMapOf(
        "camp" to Ground.Crossing(
            "The fire is low.", "Rest?", listOf(way("sleep", "Sleep", "inn", INN)),
            actions = listOf(
                Way("cast:wren:ward", "Wren: cast Mage Armor", "camp", listOf(scene("The fire is low.")), ruled = "Cast spell/mage-armor"),
            ),
        ),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)

/**
 * A skirmish under way: a treasure card above its one way on, and a fight of three in turn order, the hero Wren on her
 * turn, a goblin bloodied and Hollis down and dying, each with the rule system's words for how it stands, and Wren's
 * turn asked by her id where the view words it by her name.
 */
internal fun theSkirmish(): Lands = Lands(
    linkedMapOf(
        "skirmish" to Ground.Crossing(
            "Goblins spill from the ditch.", "Round 2: Wren's turn (9 HP).", listOf(way("on", "Press on", "inn", INN)),
            card = Card("Found", null, listOf("12 gp", "A rope"), "Purse: 12 gp"),
            fight = Combat(
                "Initiative, round 2",
                listOf(
                    fighter("wren", "Wren", Combat.Side.Ally, acting = true, listOf("HP 9 of 12")),
                    fighter("goblin", "Goblin", Combat.Side.Enemy, acting = false, listOf("Bloodied", "prone")),
                    fighter("hollis", "Hollis", Combat.Side.Ally, acting = false, listOf("HP 0 of 10", "dying"), dying = true),
                ),
                board = null,
            ),
            ruled = "Round 2: wren's turn (9 HP).",
        ),
        "inn" to Ground.End(INN, EndReason.Ending),
    ),
)

private fun fighter(id: String, name: String, side: Combat.Side, acting: Boolean, details: List<String>, dying: Boolean = false) =
    Combat.Fighter(ActorId(id), name, side, acting, details, square = null, picture = null, health = if (dying) 0f else null, dying = dying)
