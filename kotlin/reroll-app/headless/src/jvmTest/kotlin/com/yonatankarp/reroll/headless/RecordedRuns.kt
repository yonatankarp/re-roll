// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import it.krzeminski.snakeyaml.engine.kmp.api.Load
import kotlin.io.path.readText

// The goblin ambush played under D&D from the seeds and with the inputs the views in testing/dnd-views were recorded
// from, and those views as recorded.

/** The view recorded at the moment [name] of the goblin ambush, its JSON read as the YAML it also is. */
internal fun recordedView(name: String): Any? =
    Load().loadOne(repository.resolve("kotlin/testing/dnd-views/goblin-ambush/$name.json").readText())

/** A run of the goblin ambush: the session after its start and after each answer given, in turn. */
internal class RecordedRun(val sessions: List<Session>) {
    /** The first session that [chosen] picks. */
    fun first(chosen: (Session) -> Boolean): Session = sessions.first(chosen)

    /** The session waiting on a decision offering exactly [options]. */
    fun offering(vararg options: String): Session =
        first { it.pending?.options.orEmpty().map { option -> option.id.value }.toSet() == options.toSet() }

    /** The session waiting on the first decision whose id starts with [prefix]. */
    fun waitingOn(prefix: String): Session = first { it.pending?.id.orEmpty().startsWith(prefix) }

    /** The session reached just after [option] was given. */
    fun after(option: String): Session = sessions.zipWithNext().first { (before, after) ->
        after.inputs.size > before.inputs.size && after.inputs.last().toString().contains(option)
    }.second

    val last: Session get() = sessions.last()
}

/**
 * The run from seed `u8a`: the wizard pregen, the road, the find, the fight, answered with the first of its attacks,
 * else passing, else the first option that neither moves nor flees, the spoils, the level's skill and two spells, the
 * spell it prepares of them, Burning Hands, the one its book prepared by default before it chose, then the camp's short
 * rest, in which the hero attunes to the Ring of Protection, and its trade with Tam, a dagger bought and
 * the stall left.
 */
internal val u8a: RecordedRun by lazy {
    played(
        "u8a",
        listOf(
            "srd52:pregen/wizard", "0", "done", "0", FIGHT, "done", "arcana", "srd52:spell/burning-hands",
            SECOND_SPELL, PREPARED_SPELL, "rest:short", "gear", "attune:srd52:item/ring-of-protection", "done", "finish", "2",
            "buy:srd52:item/dagger", "leave",
        ),
    )
}

/**
 * The rolls of each answer of [u8a] but the level's second spell and the spell then prepared, which this game asked
 * of none before #312's spellbook, as the wizard's book learns two spells at level 2 and the wizard chooses which it
 * prepares, and which roll nothing (#312 W1, W2).
 */
internal fun u8aRollsAsRecorded(): List<List<Roll>> {
    val second = u8a.last.inputs.indexOfFirst { it.toString().contains(SECOND_SPELL) }
    return u8a.last.rolls.filterIndexed { index, _ -> index != second && index != second + 1 }
}

/** The run from seed `u8b`: a hero built on the sheet, an elf wizard, walked through each part of it to the review. */
internal val u8b: RecordedRun by lazy {
    played(
        "u8b",
        listOf("build", "species:srd52:species/elf", "next", "class:srd52:class/wizard", "next", "next", "next", "next", "next"),
    )
}

/** The run from seed `u8d`: the wizard pregen, the road, the find and the fight, answered as [u8a]'s. */
internal val u8d: RecordedRun by lazy { played("u8d", TO_THE_FIGHT) }

/** The run from seed `bot-6`: the wizard pregen, the road, the find and the fight, answered as [u8a]'s. */
internal val bot6: RecordedRun by lazy { played("bot-6", TO_THE_FIGHT) }

private const val FIGHT = "the fight"

/** The second spell [u8a]'s wizard learns at level 2. */
private const val SECOND_SPELL = "srd52:spell/charm-person"

/** The spell [u8a]'s wizard prepares at level 2, the first of the two it learned. */
private const val PREPARED_SPELL = "srd52:spell/burning-hands"

private val TO_THE_FIGHT = listOf("srd52:pregen/wizard", "0", "done", "0", FIGHT)

/** The goblin ambush started from [seed] and given each of [inputs] in turn, the fight answered as [u8a]'s is. */
internal fun played(seed: String, inputs: List<String>): RecordedRun {
    val start = when (val run = StartRunService(theDndAdventures(), OneSeed(seed), autosave = null)(PluginId.of("goblin-ambush"), emptyMap())) {
        is Started.Playing -> run.session
        is Started.Refused -> error("Refused: ${run.issues}")
    }
    val sessions = mutableListOf(start)
    for (input in inputs) {
        if (input == FIGHT) {
            while (sessions.last().inAFight()) sessions += sessions.last().given(sessions.last().fightAnswer())
        } else {
            sessions += sessions.last().given(input)
        }
    }
    return RecordedRun(sessions)
}

/** Whether the decision waited on is one of the fight's: any of the rule system's but a find's. */
private fun Session.inAFight(): Boolean =
    pending?.id.orEmpty().let { it.startsWith("dnd5.5e:") && !it.startsWith("dnd5.5e:found:") }

private fun Session.fightAnswer(): String {
    val attack = choices.firstOrNull { it.title == "Attacks" }?.choices?.firstOrNull()?.option?.value
    val offered = pending?.options.orEmpty().map { it.id.value }
    return attack ?: if ("pass" in offered) "pass" else offered.first { it != "move" && it != "flee" }
}

/** The session reached once [option] is given, which fails the test where it is refused. */
internal fun Session.given(option: String): Session = when (val answered = answer(Option.Id(option))) {
    is Answered.Next -> answered.session
    is Answered.Refused -> error("$option refused at ${pending?.id}: ${answered.reason}")
}
