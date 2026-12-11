package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal

/**
 * What the player's character does next in a Short Rest: spend its next Hit Die, the [die] it is, when it may; finish
 * resting; or change its gear, when it has [gear] to put on.
 */
data class ShortRestChoice(val die: CharacterClass.HitDie?, val gear: Boolean) : DndResume {
    /** Spending a Hit Die, then finishing, then changing gear last, so a player that always takes the first ends it. */
    val options: List<Option>
        get() = listOfNotNull(die?.let { Option(SPEND, "Spend a Hit Die (d${it.die.sides})") }) + FINISH +
            listOfNotNull(CHANGE_GEAR.takeIf { gear })

    override fun answered(answer: Option.Id): DndFrame = when {
        answer == SPEND && die != null -> DndFrame.SpendHitDie
        answer == FINISH.id -> DndFrame.CompanionsSpend
        answer == CHANGE_GEAR.id && gear -> DndFrame.GearWhileResting
        else -> throw Refusal("Not a choice of a short rest: $answer")
    }

    internal companion object {
        val SPEND = Option.Id("spend")
        val FINISH = Option(Option.Id("finish"), "Finish resting")
        val CHANGE_GEAR = Option(Option.Id("gear"), "Change gear")
    }
}
