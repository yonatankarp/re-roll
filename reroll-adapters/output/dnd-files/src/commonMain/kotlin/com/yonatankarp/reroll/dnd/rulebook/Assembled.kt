package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

/** What D&D makes of the content a run of an adventure loaded: its rulebook, or each thing that keeps it from playing. */
sealed interface Assembled {
    /** The content plays, as [rulebook]. */
    class Built internal constructor(val rulebook: Rulebook) : Assembled

    /** The content cannot play, for each of [findings], in the order found. */
    class Refused internal constructor(findings: List<Finding>) : Assembled {
        val findings: List<Finding> = findings.toList()

        init {
            require(this.findings.isNotEmpty()) { "Content is refused for something" }
        }
    }

    /** Something in the content that keeps the rules from playing it. */
    sealed interface Finding {
        /**
         * The content [reference] that [from] names, or the adventure where [from] is null, which the rules do not play
         * as what it is named for: an entry of a kind they do not play, as a condition, an entry of another kind than
         * the one named for, or one whose rest the rules cannot play, as a stat block told whole.
         */
        data class NotPlayed(val reference: ContentId, val from: ContentId?) : Finding

        /** The pregen [pregen], whose build the rules refuse for [finding]. */
        data class BuildRefused(val pregen: ContentId, val finding: CharacterBuild.Finding) : Finding

        /**
         * The adventure's fight [encounter] is for those the story set apart and says nothing of what happens if they
         * lose it, which they may with the player's character alive elsewhere.
         */
        data class ApartWithoutDefeat(val encounter: Encounter.Id) : Finding

        /** What the rules find wrong with the whole of what was read, as no pregen and nothing to make a hero from. */
        data class OfTheRules(val finding: Rulebook.Finding) : Finding
    }
}
