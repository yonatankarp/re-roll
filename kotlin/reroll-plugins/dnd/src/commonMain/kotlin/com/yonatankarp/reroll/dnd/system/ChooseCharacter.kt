package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * The choice of the player's character among [pregens], each offered under its own id, then, when the content makes
 * heroes, a ready hero of each of the [classes] and a hero built on the sheet from nothing.
 */
class ChooseCharacter(pregens: List<Pregen>, classes: List<CharacterClass> = emptyList()) : DndResume {
    /** The pregens on offer, in the order offered. */
    val pregens: List<Pregen> = pregens.toList()

    /** The classes a ready hero is offered of, in the order offered. */
    val classes: List<CharacterClass> = classes.toList()

    /** One for each pregen, in the order given, then a ready hero of each class and building one. */
    val offered: List<Offering<Way>>
        get() = pregens.map { Offering(Way.OfPregen(it), Option(it.option, it.name)) } +
            classes.map { Offering(Way.Ready(it), Option(it.ready, "Ready hero: ${it.id}")) } +
            listOfNotNull(Offering(Way.Build, Option(BUILD, "Build a hero yourself")).takeIf { classes.isNotEmpty() })

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame {
        val way = offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a character on offer: $answer")
        return when (way) {
            is Way.OfPregen -> DndFrame.CharacterChosen(way.pregen)
            is Way.Ready -> DndFrame.StartSheet(way.characterClass)
            Way.Build -> DndFrame.StartSheet(null)
        }
    }

    /** A way into the run: playing a [OfPregen.pregen], a ready hero of a [Ready.characterClass], or building one. */
    sealed interface Way {
        data class OfPregen(val pregen: Pregen) : Way

        data class Ready(val characterClass: CharacterClass) : Way

        data object Build : Way
    }

    override fun equals(other: Any?): Boolean =
        other is ChooseCharacter && other.pregens == pregens && other.classes == classes

    override fun hashCode(): Int = listOf(pregens, classes).hashCode()

    override fun toString(): String = "ChooseCharacter($pregens, ${classes.map { it.id }})"
}

private val BUILD = Option.Id("build")

private val Pregen.option: Option.Id get() = Option.Id(id.toString())

private val CharacterClass.ready: Option.Id get() = Option.Id("ready:$id")
