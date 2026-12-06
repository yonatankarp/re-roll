package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * What a system is given to make its starting state: the option chosen for each of its [settings], who is in the
 * [party], and the [dice] to roll.
 */
class RunSetup(settings: Map<SystemSetting.Id, Option.Id>, party: List<Member>, val dice: Dice) {
    val settings: Map<SystemSetting.Id, Option.Id> = settings.toMap()
    val party: List<Member> = party.toList()

    /** One of the party as a run starts: the player's character or a companion who sets out with them. */
    data class Member(val id: ActorId, val name: String, val role: Role) {
        init {
            require(name.isNotEmpty()) { "A party member needs a name" }
        }

        enum class Role { Player, Companion }
    }
}
