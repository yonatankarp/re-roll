package com.yonatankarp.reroll.dnd.yaml

/** What picking one of a feature's variants asks, as its file holds the choice: spells, or a Fighting Style feat. */
sealed interface VariantChoice {
    /** Tells the choice apart from the variant's other choices. */
    val id: String

    /** A Fighting Style feat, as the Paladin's Fighting Style feat variant asks for. */
    class FightingStyle(override val id: String) : VariantChoice
}
