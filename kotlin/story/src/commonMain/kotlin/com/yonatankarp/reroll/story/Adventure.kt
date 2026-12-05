package com.yonatankarp.reroll.story

/** An adventure whose every reference to its own things resolves. Only [of] makes one. */
class Adventure private constructor(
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

    /** The story of a run of this adventure, before anything has happened in it. */
    fun begin(): StoryState = StoryState(npcs.associate { it.id to it.attitude }, resources)

    private fun unknownReferences(): List<UnknownReference> = buildList {
        fun check(from: ReferenceOrigin, references: List<Reference>) {
            for (reference in references) if (!declares(reference)) add(UnknownReference(reference, from))
        }
        for (clock in clocks) {
            for (threshold in clock.thresholds) check(ReferenceOrigin.InClock(clock.id), namedBy(threshold.effects))
        }
        for (variant in variants) {
            for (option in variant.options) check(ReferenceOrigin.InVariant, namedBy(option.effects))
        }
        for (encounter in encounters) {
            for (effects in listOfNotNull(encounter.onVictory, encounter.onDefeat, encounter.onFlee)) {
                check(ReferenceOrigin.AfterEncounter(encounter.encounter), namedBy(effects))
            }
        }
        for (npc in npcs) check(ReferenceOrigin.KnownBy(npc.id), npc.knows.map(Reference::Secret))
        for (secret in secrets) check(ReferenceOrigin.ClueOf(secret.id), secret.clueScenes.map(Reference::Scene))
        for (beat in beats) {
            check(ReferenceOrigin.InBeat, listOf(Reference.Scene(beat.scene)) + namedBy(beat.condition))
        }
        for (scene in scenes) {
            for (choice in scene.choices) {
                check(ReferenceOrigin.InScene(scene.id), namedBy(choice.condition) + namedBy(choice.effects))
            }
        }
        check(ReferenceOrigin.StartScene, listOf(Reference.Scene(startScene)))
    }

    private fun declares(reference: Reference): Boolean = when (reference) {
        is Reference.Scene -> scenes.any { it.id == reference.id }
        is Reference.Clock -> clocks.any { it.id == reference.id }
        is Reference.Npc -> npcs.any { it.id == reference.id }
        is Reference.Resource -> reference.id in resources
        is Reference.Encounter -> encounters.any { it.encounter == reference.id }
        is Reference.Secret -> secrets.any { it.id == reference.id }
    }

    companion object {
        /**
         * The adventure these parts make, or every finding against them at once, so whoever wrote them can fix them
         * in one go. A resource that starts below 0 is not a finding: like a part that can't be built, it throws.
         */
        fun of(
            startScene: SceneId,
            resources: Map<ResourceId, Int>,
            scenes: List<Scene>,
            npcs: List<Npc>,
            clocks: List<Clock>,
            secrets: List<Secret>,
            variants: List<Variant>,
            beats: List<Beat>,
            encounters: List<EncounterOutcomes>,
        ): AdventureResult {
            // Checked on the adventure's own copies, so what was checked is what is kept.
            val adventure =
                Adventure(startScene, resources, scenes, npcs, clocks, secrets, variants, beats, encounters)
            val findings = adventure.unknownReferences()
            return if (findings.isEmpty()) AdventureResult.Built(adventure) else AdventureResult.Refused(findings)
        }

        private fun namedBy(effects: Effects): List<Reference> = effects.all.map { effect ->
            when (effect) {
                is StoryEffect.Goto -> Reference.Scene(effect.scene)
                is StoryEffect.AdvanceClock -> Reference.Clock(effect.clock)
                is StoryEffect.AdjustAttitude -> Reference.Npc(effect.npc)
                is StoryEffect.AdjustResource -> Reference.Resource(effect.resource)
                is StoryEffect.StartEncounter -> Reference.Encounter(effect.encounter)
                is StoryEffect.Reveal -> Reference.Secret(effect.secret)
            }
        }

        private fun namedBy(condition: Condition?): List<Reference> = when (condition) {
            null -> emptyList()
            is Condition.AllOf -> condition.leaves.mapNotNull(::namedByLeaf)
            is Condition.AnyOf -> condition.leaves.mapNotNull(::namedByLeaf)
            is Condition.Leaf -> listOfNotNull(namedByLeaf(condition))
        }

        private fun namedByLeaf(leaf: Condition.Leaf): Reference? = when (leaf) {
            // An adventure never declares its flags: one exists by being set or asked about.
            is Condition.Flag -> null
            is Condition.Clock -> Reference.Clock(leaf.clock)
            is Condition.Resource -> Reference.Resource(leaf.resource)
            is Condition.Attitude -> Reference.Npc(leaf.npc)
            is Condition.Visited -> Reference.Scene(leaf.scene)
        }
    }
}
