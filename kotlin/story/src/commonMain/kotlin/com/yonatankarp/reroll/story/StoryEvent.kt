package com.yonatankarp.reroll.story

/**
 * One thing that happened to the story. An event holds what came of it (the value a clock now has), never what
 * was asked for (advance by 2), so replaying a save never works a rule out again.
 */
sealed interface StoryEvent {
    class SceneEntered(val scene: SceneId) : StoryEvent

    class FlagSet(val flag: FlagId, val value: Boolean) : StoryEvent

    /** [value] is what the clock now shows. */
    class ClockAdvanced(val clock: ClockId, val value: Int) : StoryEvent {
        init {
            // A clock starts at 0 and only runs forward.
            require(value >= 1) { "Clock $clock can't have advanced to $value" }
        }
    }

    /** [value] is the NPC's attitude now. */
    class AttitudeAdjusted(val npc: NpcId, val value: Int) : StoryEvent

    /** [value] is how much of the resource the party now has. */
    class ResourceAdjusted(val resource: ResourceId, val value: Int) : StoryEvent {
        init {
            require(value >= 0) { "The party can't owe: resource $resource can't be at $value" }
        }
    }

    class SecretRevealed(val secret: SecretId) : StoryEvent

    class AdventureEnded(val reason: EndReason) : StoryEvent
}
