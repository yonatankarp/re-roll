package com.yonatankarp.reroll.story.plot

/** Where an adventure's story stands. It changes only by [apply]ing what happened, which gives a new state. */
class StoryState private constructor(
    val scene: SceneId?,
    private val visits: Map<SceneId, Int>,
    private val flags: Map<FlagId, Boolean>,
    private val clocks: Map<ClockId, Int>,
    private val attitudes: Map<NpcId, Int>,
    private val resources: Map<ResourceId, Int>,
    private val revealed: Set<SecretId>,
    val ended: EndReason?,
) {
    /** The story before anything has happened in it. */
    internal constructor(attitudes: Map<NpcId, Int>, resources: Map<ResourceId, Int>) :
        this(null, emptyMap(), emptyMap(), emptyMap(), attitudes, resources, emptySet(), null)

    fun visits(scene: SceneId): Int = visits[scene] ?: 0

    fun flag(flag: FlagId): Boolean = flags[flag] ?: false

    fun clock(clock: ClockId): Int = clocks[clock] ?: 0

    fun attitude(npc: NpcId): Int = attitudes[npc] ?: 0

    fun resource(resource: ResourceId): Int = resources[resource] ?: 0

    fun revealed(secret: SecretId): Boolean = secret in revealed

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
        scene: SceneId? = this.scene,
        visits: Map<SceneId, Int> = this.visits,
        flags: Map<FlagId, Boolean> = this.flags,
        clocks: Map<ClockId, Int> = this.clocks,
        attitudes: Map<NpcId, Int> = this.attitudes,
        resources: Map<ResourceId, Int> = this.resources,
        revealed: Set<SecretId> = this.revealed,
        ended: EndReason? = this.ended,
    ) = StoryState(scene, visits, flags, clocks, attitudes, resources, revealed, ended)
}
