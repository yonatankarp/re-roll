package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.kernel.decision.Option

/** The choice of the player's character among [pregens], each offered under its own id. */
class ChooseCharacter(pregens: List<Pregen>) : DndResume {
    private val pregens: List<Pregen> = pregens.toList()

    /** The options, one for each pregen, in the order given. */
    val options: List<Option> get() = pregens.map { Option(it.option, it.name) }

    override fun answered(answer: Option.Id): DndFrame {
        val pregen = requireNotNull(pregens.find { it.option == answer }) { "Not a pregen on offer: $answer" }
        return DndFrame.CharacterChosen(pregen)
    }

    override fun equals(other: Any?): Boolean = other is ChooseCharacter && other.pregens == pregens

    override fun hashCode(): Int = pregens.hashCode()

    override fun toString(): String = "ChooseCharacter($pregens)"
}

private val Pregen.option: Option.Id get() = Option.Id(id.toString())
