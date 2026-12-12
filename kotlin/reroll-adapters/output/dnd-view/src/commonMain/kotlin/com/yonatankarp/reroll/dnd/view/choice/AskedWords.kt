package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Picking
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.system.name
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The words for each option of a decision asked outside a creature's turn, by the option's id, each worded from what
 * the decision holds in the order it offers them.
 */
internal class AskedWords(private val names: Names, private val state: DndState) {
    private val build = BuildWords(names)

    fun of(resume: ChooseCharacter): Map<Option.Id, String> = worded(
        resume.options,
        resume.pregens.map { it.name } + resume.classes.map { "Ready hero: ${names.nameOf(it.id.content)}" } +
            listOfNotNull(BUILD_A_HERO.takeIf { resume.classes.isNotEmpty() }),
    )

    fun of(resume: GearChoice): Map<Option.Id, String> = worded(
        resume.options,
        resume.changes.map { it.option.label } + when (resume.step) {
            is DndFrame.GearStep -> "Carry on"
            is DndFrame.GearAtRest -> "Done"
        },
    )

    fun of(resume: LevelChoice): Map<Option.Id, String> = worded(resume.options, resume.picks.map(build::of))

    fun of(resume: MakeHero): Map<Option.Id, String> = worded(resume.options, resume.changes.map(build::of))

    fun of(resume: MissedAttack): Map<Option.Id, String> =
        worded(resume.options, listOf("Reroll with Heroic Inspiration", "Keep the miss"))

    fun of(resume: InitiativeSwap): Map<Option.Id, String> =
        worded(resume.options, listOf("Keep your place") + resume.allies.map { "Swap with ${names.of(it, state)}" })

    fun of(resume: MoveTo): Map<Option.Id, String> =
        worded(resume.options, resume.walks.map(::walk) + "Stay where you are")

    fun of(resume: PickTargets): Map<Option.Id, String> {
        val what = when (val picking = resume.picking) {
            is Picking.OfSpell -> names.nameOf(picking.spell.content)
            is Picking.OfFeature -> picking.name
        }
        return worded(
            resume.options,
            resume.offered.map { offered ->
                when (offered) {
                    PickTargets.Offered.Done -> "Cast $what (${resume.picked.size} of ${resume.count})"
                    is PickTargets.Offered.Add -> {
                        val name = names.of(offered.candidate.id, state)
                        val hp = offered.candidate.hp
                        val aimed = if (offered.aimed > 0) ", ${offered.aimed} aimed" else ""
                        if (resume.darts) "One at $name ($hp HP$aimed)" else "Add $name ($hp HP)"
                    }
                    is PickTargets.Offered.TakeBack -> {
                        val name = names.of(offered.candidate.id, state)
                        if (resume.darts) "Take one back from $name" else "Remove $name"
                    }
                    PickTargets.Offered.Back -> SOMETHING_ELSE
                }
            },
        )
    }

    fun of(resume: ShopChoice): Map<Option.Id, String> = worded(
        resume.options,
        listOf("Leave") + resume.buys.map { "Buy ${names.nameOf(it.item)}" } + resume.sells.map { "Sell ${names.nameOf(it.item)}" },
    )

    fun of(resume: ShortRestChoice): Map<Option.Id, String> = worded(
        resume.options,
        listOfNotNull(resume.die?.let { "Spend a Hit Die (d${it.die.sides})" }) + "Finish resting" +
            listOfNotNull("Change gear".takeIf { resume.gear }),
    )

    /** Each square by its name on the map, with whom the area catches there by name. */
    /** Each command by what it has the creature do on its next turn. */
    fun of(resume: ChooseCommand): Map<Option.Id, String> = worded(
        resume.options,
        resume.commands.map { command ->
            when (command) {
                Spell.Resolution.Save.OnFail.Commanded.Command.Halt -> "Halt: ${names.of(resume.target, state)} neither moves nor acts"
                Spell.Resolution.Save.OnFail.Commanded.Command.Grovel -> "Grovel: ${names.of(resume.target, state)} falls prone and does nothing more"
            }
        },
    )

    fun of(resume: AimArea): Map<Option.Id, String> =
        worded(resume.options, resume.squares.map { "${it.square.name}: ${catches(it.caught)}" } + SOMETHING_ELSE)

    /** Whom an area catches: "catches Goblin Warrior 1 and Goblin Warrior 2", or "catches nobody". */
    private fun catches(caught: List<ActorId>): String {
        val named = caught.map { names.of(it, state) }
        return when (named.size) {
            0 -> "catches nobody"
            1 -> "catches ${named.single()}"
            else -> "catches ${named.dropLast(1).joinToString(", ")} and ${named.last()}"
        }
    }

    /** A square walked to, how far it is, and whom the walk drags along. */
    private fun walk(walk: Walk): String {
        val dragging = if (walk.dragged.isEmpty()) "" else
            ", dragging ${walk.dragged.joinToString(" and ") { names.of(it.actor, state) }}"
        return "${walk.reach.square.name} (${walk.reach.feet} ft$dragging)"
    }

    /** [words] given to [options] in order, one for each. */
    private fun worded(options: List<Option>, words: List<String>): Map<Option.Id, String> {
        check(words.size == options.size) { "${options.size} options worded by ${words.size}" }
        return options.map { it.id }.zip(words).toMap()
    }

    private companion object {
        const val BUILD_A_HERO = "Build a hero yourself"
        const val SOMETHING_ELSE = "Choose something else"
    }
}
