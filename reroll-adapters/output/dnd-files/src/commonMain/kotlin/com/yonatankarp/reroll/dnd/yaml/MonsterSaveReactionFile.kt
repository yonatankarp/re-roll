package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A save Reaction's activation as read: how far its save reaches, the [reaction] that sets it off, the [save] it forces,
 * the [pool] a use of it spends, if any, and whether it reaches only a creature its monster sees ([seen]).
 */
internal class ReadSaveReaction(val feet: Int, val reaction: Monster.SaveAction.Reaction, val save: Monster.Save, val pool: Pool?, val seen: Boolean)

/**
 * The activation of a stat block's Reaction that forces a saving throw on the creature that set it off, as a chain
 * devil's Unnerving Gaze: it costs the Reaction and at most one use of a pool, it is set off by a creature starting its
 * turn within some feet of the monster (`trigger: { turnStart: true, within: 30 }`, read as the importer writes it: a
 * creature the monster sees, and that sees it) or by one within some feet dealing it damage (`trigger: { damaged: true,
 * within: 5 }`), it targets one foe within a number of feet (only one it sees where it writes `seen`), and it forces the
 * save a save action's resolution does ([MONSTER_SAVE]). Any other piece of its trigger, a targeting of more than one creature
 * or of an area, and every other key an activation may write is told, and nothing plays.
 */
internal val SAVE_REACTION_ACTIVATION: Reads<ReadSaveReaction> = Keys.map {
    val pools = required("cost", Values.list(REACTION_OR_A_USE))?.mapNotNull { it.pool }
    if (pools != null && pools.size > 1) tellAt("cost", "cost")
    val reaction = required("trigger", SAVE_TRIGGER)
    val reach = required("targeting", SAVE_REACH)
    val save = required("resolution", MONSTER_SAVE)
    notPlayed(*KnownKeys.activation.without("trigger"))
    val foe = reach?.reach as? Feature.Activation.Reach.Foe
    if (reach != null && (foe == null || reach.count != 1 || reach.within != null)) tellAt("targeting", "targeting")
    if (foe != null && reaction != null && save != null) ReadSaveReaction(foe.feet, reaction, save, pools?.singleOrNull(), foe.seen) else null
}

/**
 * Whether an action as written is a Reaction that forces a saving throw: it resolves by one, and it costs the Reaction,
 * with nothing else but uses of pools.
 */
internal fun reactsBySave(activation: Yaml?): Boolean {
    val written = activation as? Yaml.Mapping ?: return false
    val cost = (written["cost"] as? Yaml.Sequence)?.items.orEmpty()
    val reaction = cost.filterIsInstance<Yaml.Text>().map { it.text } == listOf("reaction")
    val rest = cost.filter { it !is Yaml.Text }.all { (it as? Yaml.Mapping)?.get("resource") != null }
    return resolvesBySave(activation) && reaction && rest
}

// A creature starting its turn, or dealing the monster damage, within some feet of it; any other piece of a trigger,
// and both or neither of the two, is told.
private val SAVE_TRIGGER: Reads<Monster.SaveAction.Reaction> = Keys.map {
    val turnStart = optional("turnStart", Values.trueOrFalse) == true
    val damaged = optional("damaged", Values.trueOrFalse) == true
    val within = optional("within", Values.whole(least = 1))
    notPlayed(*KnownKeys.trigger.without("turnStart", "damaged", "within"))
    when {
        within == null || turnStart == damaged -> tellWhole("trigger")
        turnStart -> Monster.SaveAction.Reaction.TurnStart(within)
        else -> Monster.SaveAction.Reaction.Damaged(within)
    }
}
