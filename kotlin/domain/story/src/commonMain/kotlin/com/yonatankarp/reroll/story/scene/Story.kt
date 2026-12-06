package com.yonatankarp.reroll.story.scene

/** Where a run's story stands, as far as a [Condition] may ask. */
interface Story {
    fun visits(scene: Scene.Id): Int

    fun flag(flag: FlagId): Boolean

    fun clock(clock: Clock.Id): Int

    fun attitude(npc: Npc.Id): Int

    fun resource(resource: ResourceId): Int
}
