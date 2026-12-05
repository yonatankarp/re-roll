package com.yonatankarp.reroll.story.plot

/** [attitude] is where the NPC's attitude to the party starts. */
class Npc(val id: NpcId, val attitude: Int, knows: List<SecretId>) {
    val knows: List<SecretId> = knows.toList()
}
