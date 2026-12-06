package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId

/** One of the party as a run starts: the player's character or a companion who sets out with them. */
data class PartyMember(val id: ActorId, val name: String, val role: Role) {
    init {
        require(name.isNotBlank()) { "A party member needs a name" }
    }

    enum class Role { Player, Companion }
}
