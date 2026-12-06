package com.yonatankarp.reroll.story.scene

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * One thing a choice, a clock, a variant or the end of an encounter does to the story. [E] is the rule system's own
 * class of effect, so a story only ever holds what its system can apply. A story with no such effect has `Nothing`.
 */
sealed interface StoryEffect<out E : SystemEffect> {
    data class SetFlag(val flag: FlagId, val value: Boolean) : StoryEffect<Nothing>

    data class Goto(val scene: Scene.Id) : StoryEffect<Nothing>

    data class AdvanceClock(val clock: Clock.Id, val by: Int) : StoryEffect<Nothing> {
        init {
            // A clock only runs forward, so it never drops below 0 and no threshold fires twice.
            require(by >= 1) { "Clock $clock can't advance by $by" }
        }
    }

    data class AdjustAttitude(val npc: Npc.Id, val by: Int) : StoryEffect<Nothing>

    data class AdjustResource(val resource: ResourceId, val by: Int) : StoryEffect<Nothing>

    data class StartEncounter(val encounter: Encounter.Id) : StoryEffect<Nothing>

    data class Reveal(val secret: Secret.Id) : StoryEffect<Nothing>

    /** Something only the rule system can do. */
    data class System<E : SystemEffect>(val effect: E) : StoryEffect<E>
}

/** The scene it sends the story to, or null when it sends it nowhere. */
internal val StoryEffect<*>.destination: Scene.Id?
    get() = when (this) {
        is StoryEffect.Goto -> scene
        is StoryEffect.SetFlag,
        is StoryEffect.AdvanceClock,
        is StoryEffect.AdjustAttitude,
        is StoryEffect.AdjustResource,
        is StoryEffect.StartEncounter,
        is StoryEffect.Reveal,
        is StoryEffect.System,
        -> null
    }
