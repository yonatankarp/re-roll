package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Commanded.Command
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** Which of the [commands] [caster]'s [spell] gives [target], which failed its save against it. */
class ChooseCommand(val caster: ActorId, val spell: Spell.Id, val target: ActorId, commands: List<Command>) : DndResume {
    val commands: List<Command> = commands.toList()

    /** Each command by its name. */
    val offered: List<Offering<Command>> get() = commands.map { Offering(it, Option(Option.Id(it.name), it.name)) }

    val options: List<Option> get() = offered.map { it.option }

    /** The target given the command answered. */
    override fun answered(answer: Option.Id): DndFrame {
        val command = requireNotNull(offered.find { it.option.id == answer }?.what) { "Not a command offered now: $answer" }
        return DndFrame.GiveCommand(caster, spell, target, command)
    }

    override fun equals(other: Any?): Boolean = other is ChooseCommand && other.caster == caster && other.spell == spell &&
        other.target == target && other.commands == commands

    override fun hashCode(): Int = listOf(caster, spell, target, commands).hashCode()

    override fun toString(): String = "ChooseCommand(caster=$caster, spell=$spell, target=$target, commands=$commands)"
}
