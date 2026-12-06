package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Story

/** Where an adventure's story stands. It changes only by [apply]ing what happened, which gives a new state. */
class StoryState private constructor(
    val scene: Scene.Id?,
    private val visits: Map<Scene.Id, Int>,
    private val flags: Map<FlagId, Boolean>,
    private val clocks: Map<Clock.Id, Int>,
    private val attitudes: Map<Npc.Id, Int>,
    private val resources: Map<ResourceId, Int>,
    private val revealed: Set<Secret.Id>,
    val ended: EndReason?,
) : Story {
    /** The story before anything has happened in it. */
    internal constructor(attitudes: Map<Npc.Id, Int>, resources: Map<ResourceId, Int>) :
        this(null, emptyMap(), emptyMap(), emptyMap(), attitudes, resources, emptySet(), null)

    override fun visits(scene: Scene.Id): Int = visits[scene] ?: 0

    override fun flag(flag: FlagId): Boolean = flags[flag] ?: false

    override fun clock(clock: Clock.Id): Int = clocks[clock] ?: 0

    override fun attitude(npc: Npc.Id): Int = attitudes[npc] ?: 0

    override fun resource(resource: ResourceId): Int = resources[resource] ?: 0

    fun revealed(secret: Secret.Id): Boolean = secret in revealed

    /**
     * The story after [event]. It never refuses one: an event is what happened, and the state knows no adventure
     * to doubt it by. So a clock nobody declared gets its value, and a second ending replaces the first.
     */
    fun apply(event: StoryEvent): StoryState = when (event) {
        is StoryEvent.SceneEntered ->
            copy(scene = event.scene, visits = visits + (event.scene to visits(event.scene) + 1))
        is StoryEvent.FlagSet -> copy(flags = flags + (event.flag to event.value))
        is StoryEvent.ClockAdvanced -> copy(clocks = clocks + (event.clock to event.value))
        is StoryEvent.AttitudeAdjusted -> copy(attitudes = attitudes + (event.npc to event.value))
        is StoryEvent.ResourceAdjusted -> copy(resources = resources + (event.resource to event.value))
        is StoryEvent.SecretRevealed -> copy(revealed = revealed + event.secret)
        // A clue is for the player to read: the story keeps nothing of it.
        is StoryEvent.ClueRevealed -> this
        is StoryEvent.AdventureEnded -> copy(ended = event.reason)
    }

    private fun copy(
        scene: Scene.Id? = this.scene,
        visits: Map<Scene.Id, Int> = this.visits,
        flags: Map<FlagId, Boolean> = this.flags,
        clocks: Map<Clock.Id, Int> = this.clocks,
        attitudes: Map<Npc.Id, Int> = this.attitudes,
        resources: Map<ResourceId, Int> = this.resources,
        revealed: Set<Secret.Id> = this.revealed,
        ended: EndReason? = this.ended,
    ) = StoryState(scene, visits, flags, clocks, attitudes, resources, revealed, ended)
}
