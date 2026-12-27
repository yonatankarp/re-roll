package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.NoReachableEnding
import com.yonatankarp.reroll.story.finding.OutcomeCoveredTwice
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.UncoveredOutcome
import com.yonatankarp.reroll.story.finding.UndeclaredOutcome
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.finding.UnreachableScene
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Variant
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.story.finding.Finding as StoryFinding

/**
 * What comes of reading an adventure's story files: the adventure, or everything wrong with them. Either way, the
 * rule system's content the parts that read well name, in the order they name it, for the run to hold to what the
 * adventure's plugin may name.
 */
internal sealed interface StoryRead<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> {
    val references: List<ContentId>

    /**
     * [notPlayed] holds each piece of the rule system's parts it does not play yet, in the order it was asked;
     * [scenes] each scene as its file writes it, for its title and picture; [links] what each scene links of the books;
     * [encounters] its encounters as the system read them, in the order their file writes them; [map] the picture of
     * its map, if it draws one.
     */
    class Built<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter>(
        val adventure: Adventure<E, P, C, N>,
        notPlayed: List<NotPlayed>,
        scenes: List<SceneDraft>,
        links: Map<Scene.Id, SceneLinks<C>> = emptyMap(),
        encounters: List<N> = emptyList(),
        val map: String? = null,
    ) : StoryRead<E, P, C, N> {
        val notPlayed: List<NotPlayed> = notPlayed.toList()
        val scenes: List<SceneDraft> = scenes.toList()
        val links: Map<Scene.Id, SceneLinks<C>> = links.toMap()
        val encounters: List<N> = encounters.toList()
        override val references: List<ContentId> get() = adventure.references
    }

    /** A [piece] of the rule system's part of a story that it does not play yet, at its place in the [file]. */
    data class NotPlayed(val file: StoryFile, val piece: NotPlayedYet)

    /** [findings] is never empty. */
    class Refused(findings: List<Finding>, references: List<ContentId>) :
        StoryRead<Nothing, Nothing, Nothing, Nothing> {
        val findings: List<Finding> = findings.toList()
        override val references: List<ContentId> = references.toList()

        init {
            require(this.findings.isNotEmpty()) { "An adventure is refused for something" }
        }
    }

    /** One thing wrong with an adventure's story, in the [file] it is in, as its author is told it. */
    sealed interface Finding {
        val file: StoryFile
        val message: String

        /**
         * [flaw] of an item of the file, or of the whole file, at its place. [item] is the id of the NPC, faction,
         * clock or secret it is in, a clock's after its faction's, and null when there is none to tell.
         */
        data class Malformed(override val file: StoryFile, val flaw: Flaw, val item: String? = null) : Finding {
            override val message: String get() = if (item == null) flaw.message else "$item: ${flaw.message}"
        }

        data class NotAList(override val file: StoryFile) : Finding {
            override val message: String get() = "must be a list"
        }

        /** An adventure has no `scenes.yaml`. */
        data object NoScenes : Finding {
            override val file: StoryFile get() = StoryFile.Scenes
            override val message: String get() = "file is required"
        }

        /** The options of [variant] weigh more in all than a run can roll for. */
        data class VariantTooHeavy(val variant: Variant.Id) : Finding {
            override val file: StoryFile get() = StoryFile.Variants
            override val message: String
                get() = "variant \"$variant\": its options weigh more than ${Int.MAX_VALUE} in all"
        }

        /** The beats weigh more in all than a run can roll for. */
        data object BeatsTooHeavy : Finding {
            override val file: StoryFile get() = StoryFile.Beats
            override val message: String get() = "beats weigh more than ${Int.MAX_VALUE} in all"
        }

        data class AboveMax(val clock: Clock.Id, val value: Int) : Finding {
            override val file: StoryFile get() = StoryFile.Factions
            override val message: String get() = "clock \"$clock\": $value is above its max"
        }

        /** [scene] shows the picture [art], which its plugin does not hold. */
        data class MissingArt(val scene: Scene.Id, val art: String) : Finding {
            override val file: StoryFile get() = StoryFile.Scenes
            override val message: String get() = "scene \"$scene\": missing asset \"$art\""
        }

        /** The adventure's map is the picture [art], which its plugin does not hold. */
        data class MissingMap(val art: String) : Finding {
            override val file: StoryFile get() = StoryFile.Adventure
            override val message: String get() = "map: missing asset \"$art\""
        }

        /** Two choices of [scene] have the id [choice]: found at the later one. */
        data class ChoiceTwice(val scene: Scene.Id, val choice: String) : Finding {
            override val file: StoryFile get() = StoryFile.Scenes
            override val message: String get() = "scene \"$scene\": duplicate choice id \"$choice\""
        }

        /** A check of [scene] has a result whose name is blank, which no outcome has. */
        data class BlankResult(val scene: Scene.Id, val name: String) : Finding {
            override val file: StoryFile get() = StoryFile.Scenes
            override val message: String get() = "scene \"$scene\": undeclared outcome \"$name\""
        }

        data class NoSuchEffect(override val file: StoryFile, val system: PluginId, val name: String) : Finding {
            override val message: String get() = "system $system has no story effect \"$name\""
        }

        data class NoSuchPredicate(override val file: StoryFile, val system: PluginId, val name: String) : Finding {
            override val message: String get() = "system $system has no predicate \"$name\""
        }

        /** [flaw] of what the rule system's part called [name] is given, as the system tells it. */
        data class PartRefused(override val file: StoryFile, val name: String, val flaw: Flaw) : Finding {
            override val message: String get() = Flaw(placeOf(name, flaw.at), flaw.problem).message
        }

        /** [flaw] of what a check of [scene] asks the rule system, as the system tells it. */
        data class CheckRefused(val scene: Scene.Id, val flaw: Flaw) : Finding {
            override val file: StoryFile get() = StoryFile.Scenes
            override val message: String get() = Flaw(placeOf("$scene.check", flaw.at), flaw.problem).message
        }

        /** What the story itself finds wrong with the parts that read well. */
        data class Story(val finding: StoryFinding) : Finding {
            override val file: StoryFile get() = when (finding) {
                is Duplicate.Scene -> StoryFile.Scenes
                is Duplicate.Npc -> StoryFile.Npcs
                is Duplicate.Clock, is Duplicate.Faction -> StoryFile.Factions
                is Duplicate.Secret -> StoryFile.Secrets
                is Duplicate.Encounter -> StoryFile.Encounters
                is Duplicate.Variant -> StoryFile.Variants
                is Duplicate.Beat -> StoryFile.Beats
                is UnknownReference -> fileOf(finding.from)
                is UndeclaredOutcome, is UncoveredOutcome, is OutcomeCoveredTwice, is UnreachableScene,
                NoReachableEnding,
                -> StoryFile.Scenes
            }

            override val message: String get() = when (finding) {
                is Duplicate.Scene -> duplicate(finding.id)
                is Duplicate.Npc -> duplicate(finding.id)
                is Duplicate.Clock -> duplicate(finding.id)
                is Duplicate.Faction -> duplicate(finding.id)
                is Duplicate.Secret -> duplicate(finding.id)
                is Duplicate.Encounter -> duplicate(finding.id)
                is Duplicate.Variant -> duplicate(finding.id)
                is Duplicate.Beat -> duplicate(finding.id)
                is UnknownReference -> (if (finding.from == ReferenceOrigin.OnMap) "map: " else "") + unknown(finding.reference)
                is UndeclaredOutcome -> "scene \"${finding.scene}\": undeclared outcome \"${finding.name}\""
                is UncoveredOutcome -> "scene \"${finding.scene}\": outcome \"${finding.outcome}\" is not covered"
                is OutcomeCoveredTwice -> "scene \"${finding.scene}\": outcome \"${finding.outcome}\" is covered twice"
                is UnreachableScene -> "scene \"${finding.scene}\" is unreachable"
                NoReachableEnding -> "no reachable ending: at least one scene must have no choices"
            }

            private fun duplicate(id: Any) = "duplicate id \"$id\""

            private fun unknown(reference: Reference) = when (reference) {
                is Reference.Scene -> "unknown scene \"${reference.id}\""
                is Reference.Clock -> "unknown clock \"${reference.id}\""
                is Reference.Npc -> "unknown NPC \"${reference.id}\""
                is Reference.Resource -> "unknown resource \"${reference.id}\""
                is Reference.Encounter -> "unknown encounter \"${reference.id}\""
                is Reference.Secret -> "unknown secret \"${reference.id}\""
            }

            private fun fileOf(from: ReferenceOrigin) = when (from) {
                is ReferenceOrigin.InClock -> StoryFile.Factions
                is ReferenceOrigin.InVariant -> StoryFile.Variants
                is ReferenceOrigin.AfterEncounter -> StoryFile.Encounters
                is ReferenceOrigin.KnownBy -> StoryFile.Npcs
                is ReferenceOrigin.ClueOf -> StoryFile.Secrets
                is ReferenceOrigin.InBeat -> StoryFile.Beats
                is ReferenceOrigin.InScene -> StoryFile.Scenes
                ReferenceOrigin.StartScene, ReferenceOrigin.OnMap -> StoryFile.Adventure
            }
        }
    }
}
