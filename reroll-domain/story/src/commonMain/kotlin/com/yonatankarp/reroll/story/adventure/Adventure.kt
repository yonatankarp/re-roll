package com.yonatankarp.reroll.story.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.Finding
import com.yonatankarp.reroll.story.finding.NoReachableEnding
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.finding.UnreachableScene
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Variant
import com.yonatankarp.reroll.story.state.StoryState

/**
 * An adventure that holds together: each id is one thing's alone, every reference to its own things resolves, each
 * check has one result for every way it can come out, and every scene can be come to, an ending among them. Only
 * [of] makes one.
 */
class Adventure<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> private constructor(
    /** The ways a check can come out in the system this adventure was put together for. */
    internal val outcomes: Outcomes,
    internal val startScene: Scene.Id,
    resources: Map<ResourceId, Int>,
    scenes: List<Scene<E, P, C>>,
    npcs: List<Npc>,
    factions: List<Faction<E>>,
    secrets: List<Secret>,
    variants: List<Variant<E>>,
    beats: List<Beat<P>>,
    encounters: List<EncounterOutcomes<E, N>>,
    /** Who sets out on it. */
    val party: Party,
    pins: List<Pin>,
) {
    /** The pins of the adventure's map, each at the place of a scene, in the order the adventure lists them. */
    val pins: List<Pin> = pins.toList()

    private val resources: Map<ResourceId, Int> = resources.toMap()
    private val scenes: List<Scene<E, P, C>> = scenes.toList()
    private val npcs: List<Npc> = npcs.toList()

    // All the adventure keeps of its factions: nothing reads a faction once its id and its clocks are taken.
    private val factionIds: List<Faction.Id> = factions.map { it.id }
    private val clocks: List<Clock<E>> = factions.flatMap { it.clocks }
    private val secrets: List<Secret> = secrets.toList()
    internal val variants: List<Variant<E>> = variants.toList()
    internal val beats: List<Beat<P>> = beats.toList()
    private val encounters: List<EncounterOutcomes<E, N>> = encounters.toList()

    init {
        for ((resource, amount) in this.resources) {
            require(amount >= 0) { "Resource $resource can't start at $amount" }
        }
    }

    /**
     * The rule system's content this adventure names, as often and in the order it names it: what each encounter
     * names; what the system's own effects name where a clock's threshold, a variant's option or the end of an
     * encounter sets them off; what says what each NPC can do; then what the system's own effects name in each
     * choice of each scene. Whoever reads the run's content holds each to what the adventure's plugin may name.
     */
    val references: List<ContentId>
        get() = encounters.flatMap { it.encounter.references } +
            offstage().flatMap { (_, effects) -> contentNamedBy(effects) } +
            npcs.mapNotNull { it.statsId } +
            scenes.flatMap { scene -> scene.choices.flatMap { it.branches }.flatMap(::contentNamedBy) }

    /** The id of each of its scenes, in the order the adventure lists them. */
    val sceneIds: List<Scene.Id> get() = scenes.map { it.id }

    /** The story of a run of this adventure, before anything has happened in it. */
    fun begin(): StoryState = StoryState(npcs.associate { it.id to it.attitude }, resources)

    /** The scene [id] names, which must be one of the adventure's: a [Refusal] of one it does not have. */
    fun scene(id: Scene.Id): Scene<E, P, C> = scenes.find { it.id == id } ?: throw Refusal("Unknown scene $id")

    internal fun clock(id: Clock.Id): Clock<E> = clocks.find { it.id == id } ?: throw Refusal("Unknown clock $id")

    internal fun secret(id: Secret.Id): Secret = secrets.find { it.id == id } ?: throw Refusal("Unknown secret $id")

    /** The encounter of that id with what the story has planned for its end, or null when the adventure has none. */
    internal fun encounter(id: Encounter.Id): EncounterOutcomes<E, N>? = encounters.find { it.encounter.id == id }

    // One function for each check, put together in the order their findings are reported.
    private fun findings(): List<Finding> {
        val reached = reachable(entries(), exits())
        return duplicateIds() +
            unknownOutsideScenes() +
            scenes.flatMap { scene -> inTexts(scene) + scene.choices.flatMap { inChoice(scene.id, it) } } +
            unknown(ReferenceOrigin.StartScene, listOf(Reference.Scene(startScene))) +
            unknown(ReferenceOrigin.OnMap, pins.map { Reference.Scene(it.scene) }) +
            scenes.filterNot { it.id in reached }.map { UnreachableScene(it.id) } +
            listOfNotNull(NoReachableEnding.takeIf { scenes.none { it.isEnding && it.id in reached } })
    }

    private fun duplicateIds(): List<Duplicate> =
        repeated(scenes.map { it.id }).map(Duplicate::Scene) +
            repeated(npcs.map { it.id }).map(Duplicate::Npc) +
            repeated(clocks.map { it.id }).map(Duplicate::Clock) +
            repeated(factionIds).map(Duplicate::Faction) +
            repeated(secrets.map { it.id }).map(Duplicate::Secret) +
            repeated(encounters.map { it.encounter.id }).map(Duplicate::Encounter) +
            repeated(variants.map { it.id }).map(Duplicate::Variant) +
            repeated(beats.map { it.id }).map(Duplicate::Beat)

    /** What happens outside any scene, with where it stands: clock thresholds, variant options, encounter ends. */
    private fun offstage(): List<Pair<ReferenceOrigin, Effects<E>>> =
        clocks.flatMap { clock -> clock.thresholds.map { ReferenceOrigin.InClock(clock.id) to it.effects } } +
            variants.flatMap { variant ->
                variant.options.map { ReferenceOrigin.InVariant(variant.id) to it.effects }
            } +
            encounters.flatMap { encounter ->
                listOfNotNull(encounter.onVictory, encounter.onDefeat, encounter.onFlee)
                    .map { ReferenceOrigin.AfterEncounter(encounter.encounter.id) to it }
            }

    private fun unknownOutsideScenes(): List<UnknownReference> =
        offstage().flatMap { (from, effects) -> unknown(from, namedBy(effects)) } +
            npcs.flatMap { unknown(ReferenceOrigin.KnownBy(it.id), it.knows.map(Reference::Secret)) } +
            secrets.flatMap { secret ->
                unknown(ReferenceOrigin.ClueOf(secret.id), secret.clues.map { Reference.Scene(it.scene) })
            } +
            beats.flatMap {
                unknown(ReferenceOrigin.InBeat(it.id), listOf(Reference.Scene(it.scene)) + namedBy(it.condition))
            }

    private fun inTexts(scene: Scene<E, P, C>): List<UnknownReference> =
        unknown(ReferenceOrigin.InScene(scene.id), scene.textVariants.flatMap { namedBy(it.condition) })

    /** What is wrong with one choice: the names its condition uses, a check's cover, then each branch's names. */
    private fun inChoice(scene: Scene.Id, choice: Choice<E, P, C>): List<Finding> {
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
        is Reference.Encounter -> encounters.any { it.encounter.id == reference.id }
        is Reference.Secret -> secrets.any { it.id == reference.id }
    }

    /** Where the story can turn up without a choice taking it there. A condition never closes a way in or out. */
    private fun entries(): List<Scene.Id> =
        listOf(startScene) + beats.map { it.scene } + offstage().flatMap { (_, effects) -> destinations(effects) }

    // A scene listed twice leads where its last listing does.
    private fun exits(): Map<Scene.Id, List<Scene.Id>> =
        scenes.associate { scene -> scene.id to scene.choices.flatMap { it.branches }.flatMap(::destinations) }

    /**
     * Where [scene] lies on the adventure's map: [x] across and [y] down, each a percentage of the map's width and
     * height, from 0 at its top left to 100.
     */
    data class Pin(val scene: Scene.Id, val x: Int, val y: Int) {
        init {
            require(x in 0..PERCENT && y in 0..PERCENT) { "Pin of $scene at ($x, $y) is off the map" }
        }

        private companion object {
            const val PERCENT = 100
        }
    }

    companion object {
        /**
         * The adventure these parts make for a system whose checks come out as one of [outcomes], or every finding
         * against them at once, so whoever wrote them can fix them in one go. A resource that starts below 0 is not
         * a finding: like a part that can't be built, it throws.
         */
        fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> of(
            outcomes: Outcomes,
            startScene: Scene.Id,
            resources: Map<ResourceId, Int>,
            scenes: List<Scene<E, P, C>>,
            npcs: List<Npc>,
            factions: List<Faction<E>>,
            secrets: List<Secret>,
            variants: List<Variant<E>>,
            beats: List<Beat<P>>,
            encounters: List<EncounterOutcomes<E, N>>,
            party: Party,
            pins: List<Pin> = emptyList(),
        ): AdventureResult<E, P, C, N> {
            // Checked on the adventure's own copies, so what was checked is what is kept.
            val adventure = Adventure(
                outcomes, startScene, resources, scenes, npcs, factions, secrets, variants, beats, encounters,
                party, pins,
            )
            val findings = adventure.findings()
            return if (findings.isEmpty()) AdventureResult.Built(adventure)
            else AdventureResult.Refused(findings, adventure.references)
        }

        /** Each id an earlier one already was, as often as it comes again. */
        private fun <Id> repeated(ids: List<Id>): List<Id> {
            val seen = mutableSetOf<Id>()
            return ids.filterNot(seen::add)
        }
    }
}
