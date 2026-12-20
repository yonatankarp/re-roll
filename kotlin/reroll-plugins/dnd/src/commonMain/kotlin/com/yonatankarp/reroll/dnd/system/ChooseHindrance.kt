package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/** Which of the [abilities] [caster]'s mark from [source] hinders on [target], whose checks with it have Disadvantage. */
class ChooseHindrance(val caster: ActorId, val source: ActiveEffect.Source, val target: ActorId, abilities: List<Ability>) : DndResume {
    val abilities: List<Ability> = abilities.toList()

    init {
        require(this.abilities.isNotEmpty()) { "A hindrance is picked from at least one ability" }
    }

    /** Each ability by its name. */
    val offered: List<Offering<Ability>> get() = abilities.map { Offering(it, Option(Option.Id(it.name), it.name)) }

    val options: List<Option> get() = offered.map { it.option }

    /** The target hindered in the ability answered. */
    override fun answered(answer: Option.Id): DndFrame {
        val ability = requireNotNull(offered.find { it.option.id == answer }?.what) { "Not an ability offered now: $answer" }
        return DndFrame.Hinder(caster, source, target, ability)
    }

    override fun equals(other: Any?): Boolean = other is ChooseHindrance && other.caster == caster && other.source == source &&
        other.target == target && other.abilities == abilities

    override fun hashCode(): Int = listOf(caster, source, target, abilities).hashCode()

    override fun toString(): String = "ChooseHindrance(caster=$caster, source=$source, target=$target, abilities=$abilities)"
}
