package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.kernel.system.GameEvent
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret

/**
 * One thing that happened to the story. An event holds what came of it (the value a clock now has), never what
 * was asked for (advance by 2), so replaying a save never works a rule out again.
 */
sealed interface StoryEvent : GameEvent {
    data class SceneEntered(val scene: Scene.Id) : StoryEvent

    data class FlagSet(val flag: FlagId, val value: Boolean) : StoryEvent

    /** [value] is what the clock now shows. */
    data class ClockAdvanced(val clock: Clock.Id, val value: Int) : StoryEvent {
        init {
            // A clock starts at 0 and only runs forward.
            require(value >= 1) { "Clock $clock can't have advanced to $value" }
        }
    }

    /** [value] is the NPC's attitude now. */
    data class AttitudeAdjusted(val npc: Npc.Id, val value: Int) : StoryEvent

    /** [value] is how much of the resource the party now has. */
    data class ResourceAdjusted(val resource: ResourceId, val value: Int) : StoryEvent {
        init {
            require(value >= 0) { "The party can't owe: resource $resource can't be at $value" }
        }
    }

    data class SecretRevealed(val secret: Secret.Id) : StoryEvent

    /** [text] is the clue the party found, as it read when they found it. */
    data class ClueRevealed(val secret: Secret.Id, val text: String) : StoryEvent

    data class AdventureEnded(val reason: EndReason) : StoryEvent
}
