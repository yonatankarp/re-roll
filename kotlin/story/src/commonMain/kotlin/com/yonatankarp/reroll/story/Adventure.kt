package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.EncounterId

class Adventure(
    private val startScene: SceneId,
    resources: Map<ResourceId, Int>,
    scenes: List<Scene>,
    npcs: List<Npc>,
    clocks: List<Clock>,
    secrets: List<Secret>,
    variants: List<Variant>,
    beats: List<Beat>,
    encounters: List<EncounterOutcomes>,
) {
    private val resources: Map<ResourceId, Int> = resources.toMap()
    private val scenes: List<Scene> = scenes.toList()
    private val npcs: List<Npc> = npcs.toList()
    private val clocks: List<Clock> = clocks.toList()
    private val secrets: List<Secret> = secrets.toList()
    private val variants: List<Variant> = variants.toList()
    private val beats: List<Beat> = beats.toList()
    private val encounters: List<EncounterOutcomes> = encounters.toList()

    init {
        for ((resource, amount) in this.resources) {
            require(amount >= 0) { "Resource $resource can't start at $amount" }
        }
    }

    /** One line for each time the adventure names a thing it never declares. */
    fun unknownReferences(): List<String> = buildList {
        for (clock in clocks) for (threshold in clock.thresholds) addAll(unknownIn(threshold.effects))
        for (variant in variants) for (option in variant.options) addAll(unknownIn(option.effects))
        for (encounter in encounters) {
            for (effects in listOfNotNull(encounter.onVictory, encounter.onDefeat, encounter.onFlee)) {
                addAll(unknownIn(effects))
            }
        }
        for (npc in npcs) addAll(npc.knows.mapNotNull(::unknownSecret))
        for (secret in secrets) addAll(secret.clueScenes.mapNotNull(::unknownScene))
        for (beat in beats) {
            addAll(listOfNotNull(unknownScene(beat.scene)))
            addAll(unknownIn(beat.condition))
        }
        for (scene in scenes) {
            for (choice in scene.choices) {
                addAll(unknownIn(choice.condition))
                addAll(unknownIn(choice.effects))
            }
        }
        addAll(listOfNotNull(unknownScene(startScene)))
    }

    private fun unknownIn(effects: Effects): List<String> = effects.all.mapNotNull { effect ->
        when (effect) {
            is StoryEffect.Goto -> unknownScene(effect.scene)
            is StoryEffect.AdvanceClock -> unknownClock(effect.clock)
            is StoryEffect.AdjustAttitude -> unknownNpc(effect.npc)
            is StoryEffect.AdjustResource -> unknownResource(effect.resource)
            is StoryEffect.StartEncounter -> unknownEncounter(effect.encounter)
            is StoryEffect.Reveal -> unknownSecret(effect.secret)
        }
    }

    private fun unknownIn(condition: Condition?): List<String> = when (condition) {
        null -> emptyList()
        is Condition.AllOf -> condition.leaves.mapNotNull(::unknownInLeaf)
        is Condition.AnyOf -> condition.leaves.mapNotNull(::unknownInLeaf)
        is Condition.Leaf -> listOfNotNull(unknownInLeaf(condition))
    }

    private fun unknownInLeaf(leaf: Condition.Leaf): String? = when (leaf) {
        is Condition.Clock -> unknownClock(leaf.clock)
        is Condition.Resource -> unknownResource(leaf.resource)
        is Condition.Attitude -> unknownNpc(leaf.npc)
        is Condition.Visited -> unknownScene(leaf.scene)
    }

    private fun unknownScene(scene: SceneId): String? =
        "unknown scene \"$scene\"".takeIf { scenes.none { it.id == scene } }

    private fun unknownClock(clock: ClockId): String? =
        "unknown clock \"$clock\"".takeIf { clocks.none { it.id == clock } }

    private fun unknownNpc(npc: NpcId): String? = "unknown NPC \"$npc\"".takeIf { npcs.none { it.id == npc } }

    private fun unknownResource(resource: ResourceId): String? =
        "unknown resource \"$resource\"".takeIf { resource !in resources }

    private fun unknownEncounter(encounter: EncounterId): String? =
        "unknown encounter \"$encounter\"".takeIf { encounters.none { it.encounter == encounter } }

    private fun unknownSecret(secret: SecretId): String? =
        "unknown secret \"$secret\"".takeIf { secrets.none { it.id == secret } }
}
