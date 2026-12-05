package com.yonatankarp.reroll.story

class Npc(val id: NpcId, knows: List<SecretId>) {
    val knows: List<SecretId> = knows.toList()
}
