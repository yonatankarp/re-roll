package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * What the player's character does next in a Short Rest begun as [start] has it: spend its next Hit Die, the [die] it
 * is, when it may; finish resting; or change its gear, when it has [gear] to put on. Only a player who began the rest
 * [start] holds is asked.
 */
data class ShortRestChoice(val die: CharacterClass.HitDie?, val gear: Boolean, val start: RestStart) : DndResume {
    init {
        require(ActorId.PLAYER in start.members) { "Only a player who began the Short Rest chooses in it" }
    }

    /** Spending a Hit Die, then finishing, then changing gear last, so a player that always takes the first ends it. */
    val offered: List<Offering<Next>>
        get() = listOfNotNull(die?.let { Offering(Next.Spend(it), Option(SPEND, "Spend a Hit Die (d${it.die.sides})")) }) +
            Offering(Next.Finish, FINISH) + listOfNotNull(Offering(Next.ChangeGear, CHANGE_GEAR).takeIf { gear })

    val options: List<Option> get() = offered.map { it.option }

    override fun answered(answer: Option.Id): DndFrame =
        when (offered.find { it.option.id == answer }?.what ?: throw Refusal("Not a choice of a short rest: $answer")) {
            is Next.Spend -> DndFrame.SpendHitDie(start)
            Next.Finish -> DndFrame.CompanionsSpend(start)
            Next.ChangeGear -> DndFrame.GearWhileResting(start)
        }

    /** Spending a Hit Die, the [Spend.die] it is, finishing the rest, or changing gear. */
    sealed interface Next {
        data class Spend(val die: CharacterClass.HitDie) : Next

        data object Finish : Next

        data object ChangeGear : Next
    }

    internal companion object {
        val SPEND = Option.Id("spend")
        val FINISH = Option(Option.Id("finish"), "Finish resting")
        val CHANGE_GEAR = Option(Option.Id("gear"), "Change gear")
    }
}
