package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.Outcomes

/**
 * An adventure that holds together: each id is one thing's alone, every reference to its own things resolves, each
 * check has one result for every way it can come out, and every scene can be come to, an ending among them. Only
 * [of] makes one.
 */
class Adventure private constructor(
    private val startScene: SceneId,
    resources: Map<ResourceId, Int>,
    scenes: List<Scene>,
    npcs: List<Npc>,
    factions: List<Faction>,
    secrets: List<Secret>,
    variants: List<Variant>,
    beats: List<Beat>,
    encounters: List<EncounterOutcomes>,
) {
    private val resources: Map<ResourceId, Int> = resources.toMap()
    private val scenes: List<Scene> = scenes.toList()
    private val npcs: List<Npc> = npcs.toList()
    private val factions: List<Faction> = factions.toList()
    private val clocks: List<Clock> = this.factions.flatMap { it.clocks }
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

    // One function for each check, put together in the order TypeScript's validateAdventure reports them.
    private fun findings(outcomes: Outcomes): List<Finding> {
        val reached = reachable(entries(), exits())
        return duplicateIds() +
            unknownOutsideScenes() +
            scenes.flatMap { scene -> scene.choices.flatMap { inChoice(scene.id, it, outcomes) } } +
            unknown(ReferenceOrigin.StartScene, listOf(Reference.Scene(startScene))) +
            scenes.filterNot { it.id in reached }.map { UnreachableScene(it.id) } +
            listOfNotNull(NoReachableEnding.takeIf { scenes.none { it.isEnding && it.id in reached } })
    }

    private fun duplicateIds(): List<Duplicate> =
        repeated(scenes.map { it.id }).map(Duplicate::Scene) +
            repeated(npcs.map { it.id }).map(Duplicate::Npc) +
            repeated(clocks.map { it.id }).map(Duplicate::Clock) +
            repeated(factions.map { it.id }).map(Duplicate::Faction) +
            repeated(secrets.map { it.id }).map(Duplicate::Secret) +
            repeated(encounters.map { it.encounter }).map(Duplicate::Encounter) +
            repeated(variants.map { it.id }).map(Duplicate::Variant) +
            repeated(beats.map { it.id }).map(Duplicate::Beat)

    /** What happens outside any scene, with where it stands: clock thresholds, variant options, encounter ends. */
    private fun offstage(): List<Pair<ReferenceOrigin, Effects>> =
        clocks.flatMap { clock -> clock.thresholds.map { ReferenceOrigin.InClock(clock.id) to it.effects } } +
            variants.flatMap { variant ->
                variant.options.map { ReferenceOrigin.InVariant(variant.id) to it.effects }
            } +
            encounters.flatMap { encounter ->
                listOfNotNull(encounter.onVictory, encounter.onDefeat, encounter.onFlee)
                    .map { ReferenceOrigin.AfterEncounter(encounter.encounter) to it }
            }

    private fun unknownOutsideScenes(): List<UnknownReference> =
        offstage().flatMap { (from, effects) -> unknown(from, namedBy(effects)) } +
            npcs.flatMap { unknown(ReferenceOrigin.KnownBy(it.id), it.knows.map(Reference::Secret)) } +
            secrets.flatMap { unknown(ReferenceOrigin.ClueOf(it.id), it.clueScenes.map(Reference::Scene)) } +
            beats.flatMap {
                unknown(ReferenceOrigin.InBeat(it.id), listOf(Reference.Scene(it.scene)) + namedBy(it.condition))
            }

    /** What is wrong with one choice: the names its condition uses, a check's cover, then each branch's names. */
    private fun inChoice(scene: SceneId, choice: Choice, outcomes: Outcomes): List<Finding> {
        val from = ReferenceOrigin.InScene(scene)
        val coverage = when (choice) {
            is Choice.Direct -> emptyList()
            is Choice.Check -> choice.coverage(outcomes, scene)
        }
        return unknown(from, namedBy(choice.condition)) + coverage +
            choice.branches.flatMap { unknown(from, namedBy(it)) }
    }

    private fun unknown(from: ReferenceOrigin, references: List<Reference>): List<UnknownReference> =
        references.filterNot(::declares).map { UnknownReference(it, from) }

    private fun declares(reference: Reference): Boolean = when (reference) {
        is Reference.Scene -> scenes.any { it.id == reference.id }
        is Reference.Clock -> clocks.any { it.id == reference.id }
        is Reference.Npc -> npcs.any { it.id == reference.id }
        is Reference.Resource -> reference.id in resources
        is Reference.Encounter -> encounters.any { it.encounter == reference.id }
        is Reference.Secret -> secrets.any { it.id == reference.id }
    }

    /** Where the story can turn up without a choice taking it there. A condition never closes a way in or out. */
    private fun entries(): List<SceneId> =
        listOf(startScene) + beats.map { it.scene } + offstage().flatMap { (_, effects) -> destinations(effects) }

    // A scene listed twice leads where its last listing does, as in TypeScript.
    private fun exits(): Map<SceneId, List<SceneId>> =
        scenes.associate { scene -> scene.id to scene.choices.flatMap { it.branches }.flatMap(::destinations) }

    companion object {
        /**
         * The adventure these parts make for a system whose checks come out as one of [outcomes], or every finding
         * against them at once, so whoever wrote them can fix them in one go. A resource that starts below 0 is not
         * a finding: like a part that can't be built, it throws.
         */
        fun of(
            outcomes: Outcomes,
            startScene: SceneId,
            resources: Map<ResourceId, Int>,
            scenes: List<Scene>,
            npcs: List<Npc>,
            factions: List<Faction>,
            secrets: List<Secret>,
            variants: List<Variant>,
            beats: List<Beat>,
            encounters: List<EncounterOutcomes>,
        ): AdventureResult {
            // Checked on the adventure's own copies, so what was checked is what is kept.
            val adventure =
                Adventure(startScene, resources, scenes, npcs, factions, secrets, variants, beats, encounters)
            val findings = adventure.findings(outcomes)
            return if (findings.isEmpty()) AdventureResult.Built(adventure) else AdventureResult.Refused(findings)
        }

        /** Each id an earlier one already was, as often as it comes again. */
        private fun <Id> repeated(ids: List<Id>): List<Id> {
            val seen = mutableSetOf<Id>()
            return ids.filterNot(seen::add)
        }

        private fun destinations(effects: Effects): List<SceneId> =
            effects.all.filterIsInstance<StoryEffect.Goto>().map { it.scene }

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
