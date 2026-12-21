package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Story

/**
 * Where an adventure's story stands. It changes only by [apply]ing what happened, which gives a new state. Two
 * stories that stand in the same place with the same things behind them are equal. Each part can be read whole, so a
 * story can be written down and built again as it stood: a scene is visited once or more, a clock shows 1 or more
 * once it has moved, and the party never owes a resource.
 */
@ConsistentCopyVisibility
data class StoryState private constructor(
    val scene: Scene.Id?,
    val visits: Map<Scene.Id, Int>,
    val flags: Map<FlagId, Boolean>,
    val clocks: Map<Clock.Id, Int>,
    val attitudes: Map<Npc.Id, Int>,
    val resources: Map<ResourceId, Int>,
    val revealed: Set<Secret.Id>,
    val fired: Set<Beat.Id>,
    /** How the last encounter to end ended. Null while none has. */
    val lastEncounter: Encounter.Outcome?,
    val ended: EndReason?,
    /** The visit to a scene the party last rested in. Null while it has rested nowhere. */
    val restedIn: Visit?,
) : Story {
    init {
        for ((scene, times) in visits) require(times >= 1) { "Scene $scene can't have been visited $times times" }
        for ((clock, value) in clocks) require(value >= 1) { "Clock $clock can't stand at $value" }
        for ((resource, value) in resources) {
            require(value >= 0) { "The party can't owe: resource $resource can't be at $value" }
        }
    }

    /** The story before anything has happened in it. */
    internal constructor(attitudes: Map<Npc.Id, Int>, resources: Map<ResourceId, Int>) :
        this(null, emptyMap(), emptyMap(), emptyMap(), attitudes, resources, emptySet(), emptySet(), null, null, null)

    override fun visits(scene: Scene.Id): Int = visits[scene] ?: 0

    override fun flag(flag: FlagId): Boolean = flags[flag] ?: false

    override fun clock(clock: Clock.Id): Int = clocks[clock] ?: 0

    override fun attitude(npc: Npc.Id): Int = attitudes[npc] ?: 0

    override fun resource(resource: ResourceId): Int = resources[resource] ?: 0

    fun revealed(secret: Secret.Id): Boolean = secret in revealed

    fun fired(beat: Beat.Id): Boolean = beat in fired

    /** The visit to the scene the story stands in, or none before it has come to one. */
    val visit: Visit? get() = scene?.let { Visit(it, visits(it)) }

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
        is StoryEvent.BeatFired -> copy(fired = fired + event.beat)
        // How a check came out is for the player to read too: what it led to comes in events of its own.
        is StoryEvent.CheckResolved -> this
        is StoryEvent.AdventureEnded -> copy(ended = event.reason)
        is StoryEvent.RestTaken -> copy(restedIn = visit)
    }

    /** The story after an encounter ended. It is the one thing of the rule system's that the story keeps. */
    fun apply(event: NarrativeEvent.EncounterEnded): StoryState = copy(lastEncounter = event.outcome)

    companion object {
        /** The story standing as these parts say, each kept as it is now whatever becomes of what was given. */
        operator fun invoke(
            scene: Scene.Id?,
            visits: Map<Scene.Id, Int>,
            flags: Map<FlagId, Boolean>,
            clocks: Map<Clock.Id, Int>,
            attitudes: Map<Npc.Id, Int>,
            resources: Map<ResourceId, Int>,
            revealed: Set<Secret.Id>,
            fired: Set<Beat.Id>,
            lastEncounter: Encounter.Outcome?,
            ended: EndReason?,
            restedIn: Visit? = null,
        ): StoryState = StoryState(
            scene, visits.toMap(), flags.toMap(), clocks.toMap(), attitudes.toMap(), resources.toMap(), revealed.toSet(),
            fired.toSet(), lastEncounter, ended, restedIn,
        )
    }

    /** The [number]th visit to [scene], counted from 1. */
    data class Visit(val scene: Scene.Id, val number: Int) {
        init {
            require(number >= 1) { "A visit to scene $scene is counted from 1, not $number" }
        }
    }
}
