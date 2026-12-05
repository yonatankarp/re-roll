package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.EncounterId
import com.yonatankarp.reroll.kernel.system.SystemEffect

/**
 * One thing a choice, a clock, a variant or the end of an encounter does to the story. [E] is the rule system's own
 * class of effect, so a story only ever holds what its system can apply. A story with no such effect has `Nothing`.
 */
sealed interface StoryEffect<out E : SystemEffect> {
    data class SetFlag(val flag: FlagId, val value: Boolean) : StoryEffect<Nothing>

    data class Goto(val scene: SceneId) : StoryEffect<Nothing>

    data class AdvanceClock(val clock: ClockId, val by: Int) : StoryEffect<Nothing> {
        init {
            // A clock only runs forward, so it never drops below 0 and no threshold fires twice.
            require(by >= 1) { "Clock $clock can't advance by $by" }
        }
    }

    data class AdjustAttitude(val npc: NpcId, val by: Int) : StoryEffect<Nothing>

    data class AdjustResource(val resource: ResourceId, val by: Int) : StoryEffect<Nothing>

    data class StartEncounter(val encounter: EncounterId) : StoryEffect<Nothing>

    data class Reveal(val secret: SecretId) : StoryEffect<Nothing>

    /** Something only the rule system can do. */
    data class System<E : SystemEffect>(val effect: E) : StoryEffect<E>
}
