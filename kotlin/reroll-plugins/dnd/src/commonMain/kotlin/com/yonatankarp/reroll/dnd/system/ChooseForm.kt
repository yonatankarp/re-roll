package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** Which of the [forms] [chooser] gives [target] by what [source] does, as a creature that failed its save against Polymorph. */
class ChooseForm(val chooser: ActorId, val source: ActiveEffect.Source, val target: ActorId, forms: List<Monster.Id>) : DndResume {
    val forms: List<Monster.Id> = forms.toList()

    init {
        require(this.forms.isNotEmpty()) { "A form is picked from at least one" }
        require(this.forms.distinct() == this.forms) { "Each form is offered once" }
    }

    /** Each form by its stat block's id. */
    val offered: List<Offering<Monster.Id>> get() = forms.map { Offering(it, Option(Option.Id(it.toString()), it.toString())) }

    val options: List<Option> get() = offered.map { it.option }

    /** The target given the form answered. */
    override fun answered(answer: Option.Id): DndFrame {
        val form = requireNotNull(offered.find { it.option.id == answer }?.what) { "Not a form offered now: $answer" }
        return DndFrame.TakeForm(chooser, source, target, form)
    }

    override fun equals(other: Any?): Boolean = other is ChooseForm && other.chooser == chooser && other.source == source &&
        other.target == target && other.forms == forms

    override fun hashCode(): Int = listOf(chooser, source, target, forms).hashCode()

    override fun toString(): String = "ChooseForm(chooser=$chooser, source=$source, target=$target, forms=$forms)"
}
