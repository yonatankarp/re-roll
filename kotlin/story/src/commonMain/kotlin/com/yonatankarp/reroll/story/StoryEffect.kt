package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

/** One thing a choice, a clock, a variant or the end of an encounter does to the story. */
sealed interface StoryEffect {
    class Goto(val scene: SceneId) : StoryEffect

    class AdvanceClock(val clock: ClockId, val by: Int) : StoryEffect {
        init {
            // A clock only runs forward, so it never drops below 0 and no threshold fires twice.
            require(by >= 1) { "Clock $clock can't advance by $by" }
        }
    }

    class AdjustAttitude(val npc: NpcId) : StoryEffect

    class AdjustResource(val resource: ResourceId) : StoryEffect

    class StartEncounter(val encounter: EncounterId) : StoryEffect

    class Reveal(val secret: SecretId) : StoryEffect
}
