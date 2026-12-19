package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.sound.Ambience

/** The music under a scene, each piece looped by its [track], the name of the game's own sound it plays, if any. */
enum class Mood(val track: String?) {
    /** A calm piece, while exploring. */
    Explore("music-explore"),

    /** A darker one, in a dark place. */
    Tension("music-tension"),

    /** A driving one, while a fight goes on. */
    Combat("music-combat"),

    /** None, once the story is over. */
    None(null),
    ;

    companion object {
        private val DARK = setOf(Ambience.Cave, Ambience.Temple, Ambience.Storm, Ambience.Swamp)

        /**
         * The music under a scene heard as [ambience]: none once the story has [ended], the fight's while [fighting], else
         * darker in a dark place.
         */
        fun of(ambience: Ambience, fighting: Boolean, ended: Boolean): Mood = when {
            ended -> None
            fighting -> Combat
            ambience in DARK -> Tension
            else -> Explore
        }
    }
}
