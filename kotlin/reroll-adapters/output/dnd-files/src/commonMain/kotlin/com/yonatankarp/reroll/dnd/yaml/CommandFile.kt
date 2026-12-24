package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Commanded
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A failed save's effects given as commands, each effect under the `option` its caster picks it by, as Command's: the
 * commands the rules play, to halt (a limit of no actions and no speed until the end of the creature's next turn) and
 * to grovel (Prone, then the same limit). A command with any other effect, or one shaped otherwise, is told under its
 * name and left off, and the spell plays with the rest; with none left it does not play. An effect under no option is
 * told, and the spell does not play.
 */
internal val COMMANDS: Reads<Commanded> = { value, at, found ->
    val items = when (value) {
        is Yaml.Sequence -> value.items
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
    }
    val pieces = items.mapIndexed { place, item -> labelOf(item) to COMMAND_PIECE(item, "$at.$place", found) }
    val unlabelled = pieces.any { (label, _) -> label == null }
    if (unlabelled) found.notPlayed += NotPlayedYet(at, "option")
    val commands = pieces.mapNotNull { (label, _) -> label }.distinct().mapNotNull { label ->
        val parts = pieces.filter { (other, _) -> other == label }.map { (_, part) -> part }
        if (parts.any { it == null }) null else commandOf(label, parts.filterNotNull()) ?: null.also { found.notPlayed += NotPlayedYet(at, label) }
    }
    commands.takeIf { it.isNotEmpty() && !unlabelled }?.let(::Commanded)
}

/** Whether a failed save's effects, [onFail] as written, are commands to pick from: any of them is given under an option. */
internal fun givesCommands(onFail: Yaml?): Boolean = when (onFail) {
    is Yaml.Sequence -> onFail.items.any { labelOf(it) != null }
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// The command a label names, when its effects are the ones that command gives, in order.
private fun commandOf(label: String, parts: List<CommandPart>): Commanded.Command? {
    val command = Commanded.Command.entries.find { it.name == label } ?: return null
    val shape = when (command) {
        Commanded.Command.Halt -> listOf(CommandPart.NoTurn)
        Commanded.Command.Grovel -> listOf(CommandPart.Prone, CommandPart.NoTurn)
    }
    return command.takeIf { parts == shape }
}

private fun labelOf(item: Yaml): String? {
    val option = when (item) {
        is Yaml.Mapping -> item["option"]
        is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
    return when (option) {
        is Yaml.Text -> option.text
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
}

// What one effect of a command does, as the rules play it.
private enum class CommandPart { NoTurn, Prone }

private val ITS_NEXT_TURN_END = Lasts.Until("itsNextTurnEnd")

private val COMMAND_PIECE: Reads<CommandPart> = kinded(
    mapOf("modifier" to { noTurn() }, "applyCondition" to { prone() }),
    KnownKinds.effects,
)

// A limit of no actions and no speed until the end of the creature's next turn.
private fun Keys.noTurn(): CommandPart? {
    val limit = required("modifier", NO_TURN)
    val lasts = optional("duration", LASTS)
    optional("option", Values.text)
    val other = tells { notPlayed(*KnownKeys.modifierEffect.without("option")) }
    if (lasts != null && lasts != ITS_NEXT_TURN_END) tellAt("duration", "duration")
    if (!has("duration")) tellWhole("modifier")
    return CommandPart.NoTurn.takeIf { limit != null && lasts == ITS_NEXT_TURN_END && !other }
}

private val NO_TURN: Reads<Unit> = kinded(mapOf("actionLimit" to { noActionsNoSpeed() }), KnownKinds.modifiers)

private fun Keys.noActionsNoSpeed(): Unit? {
    val none = optional("noActions", Values.trueOrFalse) == true
    val still = optional("speed", Values.oneOf(mapOf("none" to Unit), setOf("half")))
    val other = tells {
        notPlayed("spellFailure", "speedMax")
        notPlayedWhenTrue(
            "oneAction", "noReactions", "noOpportunityAttacks", "noDisengage", "noDash", "oneAttack", "noSpells", "noAttacks",
            "dodgeOnly", "cantripsOnly", "oneThing",
        )
    }
    if (!none || !has("speed")) tellWhole("actionLimit")
    return Unit.takeIf { none && still != null && !other }
}

// Prone, given at once, and kept until the creature stands.
private fun Keys.prone(): CommandPart? {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val lasts = optional("duration", LASTS)
    optional("option", Values.text)
    val other = tells {
        notPlayed(
            "repeatSave", "shake", "endsOnDamage", "saveOnDamage", "cantStand", "secondFailure", "endSave", "hpAtMost", "hpAbove",
            "flee", "actionSave", "escape", "failExhaustion", "clings", "web", "maxSize", "endsOnSpell", "endsOn", "endsInLight",
            "untilIncapacitated", "casterIncapacitated", "banish", "immuneWith", "endsWith",
        )
    }
    if (condition != null && condition != Condition.Prone) tellAt("condition", "condition")
    if (lasts != null && lasts != Lasts.Instant) tellAt("duration", "duration")
    return CommandPart.Prone.takeIf {
        condition == Condition.Prone && lasts == Lasts.Instant && !other
    }
}
