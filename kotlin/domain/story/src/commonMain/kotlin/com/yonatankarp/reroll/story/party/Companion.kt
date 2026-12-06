package com.yonatankarp.reroll.story.party

/** Someone who may travel with the player's character. */
data class Companion(val name: String, val pronouns: String) {
    init {
        require(name.isNotEmpty()) { "A companion needs a name" }
        require(pronouns.isNotEmpty()) { "Companion $name needs pronouns" }
    }
}
