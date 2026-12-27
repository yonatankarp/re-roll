package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.adventure.AdventureResult
import com.yonatankarp.reroll.story.finding.Duplicate
import com.yonatankarp.reroll.story.finding.NoReachableEnding
import com.yonatankarp.reroll.story.finding.OutcomeCoveredTwice
import com.yonatankarp.reroll.story.finding.Reference
import com.yonatankarp.reroll.story.finding.ReferenceOrigin
import com.yonatankarp.reroll.story.finding.UncoveredOutcome
import com.yonatankarp.reroll.story.finding.UndeclaredOutcome
import com.yonatankarp.reroll.story.finding.UnknownReference
import com.yonatankarp.reroll.story.finding.UnreachableScene
import com.yonatankarp.reroll.story.party.Party
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Choice
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Condition
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.EncounterOutcomes
import com.yonatankarp.reroll.story.scene.Faction
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.scene.Variant
import com.yonatankarp.reroll.yaml.adventure.StoryRead.Finding
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.story.finding.Finding as StoryFinding

/**
 * The adventure the story [documents] tell, one for each story file there is (null for one that could not be read),
 * for [system], whose own parts are read through [story], its pictures among the plugin's [files], with what each of
 * its scenes links of the books, the plugin [adventure]'s own stat blocks naming its NPCs; or everything
 * wrong with them, as its author is told it: what reading the files found, file by file, then what the story finds
 * wrong with the parts that read well.
 */
internal fun <E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> readAdventure(
    documents: Map<StoryFile, Yaml?>,
    files: Set<String>,
    system: SystemDefinition,
    story: StoryFiles<E, P, C, N>,
    adventure: String = "",
): StoryRead<E, P, C, N> {
    val drafts = StoryDrafts.of(documents, story::encounter)
    val unnamed = "x".repeat(1 + (documents.values.maxOfOrNull { it?.longest() ?: 0 } ?: 0))
    return Assembly(drafts, files, system, story, unnamed, adventure).read()
}

// The length of the longest text the value holds, a key or a value.
private fun Yaml.longest(): Int = when (this) {
    is Yaml.Mapping -> entries.maxOfOrNull { (key, value) -> maxOf(key.length, value.longest()) } ?: 0
    is Yaml.Sequence -> items.maxOfOrNull { it.longest() } ?: 0
    is Yaml.Text -> text.length
    is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> 0
}

/**
 * Puts an adventure together from its [drafts]: the rule system's parts read through [story], then `Adventure.of`.
 *
 * What is written but cannot be built as written stands in for itself, so that everything else is still checked:
 * a rule system's effect, predicate or check it refuses, a picture the plugin does not hold, an NPC a scene says is
 * there that the adventure does not have, two choices of a scene with one id, a threshold above its clock's max, a
 * result whose name is blank. A refused effect is a goto, and a refused predicate, check or second id, a missing
 * picture, or an unknown NPC said to be there, a visit, of a scene named [unnamed] and a number, longer than any text
 * of the story files, so no adventure can name it: the story finds that scene unknown just where the refusal belongs,
 * and the refusal is told in its place.
 */
private class Assembly<E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter>(
    private val drafts: StoryDrafts<N>,
    private val files: Set<String>,
    private val system: SystemDefinition,
    private val story: StoryFiles<E, P, C, N>,
    private val unnamed: String,
    private val adventure: String,
) {
    private val npcs = drafts.npcs.map { it.npc.id }.toSet()
    private val standIns = mutableMapOf<Scene.Id, List<Finding>>()
    private val blankResults = mutableMapOf<Outcomes.Name, String>()
    private val aboveMax = mutableListOf<Finding>()
    private val notPlayed = mutableListOf<StoryRead.NotPlayed>()
    private var named = 0

    // A map whose picture the plugin does not hold is told after what reading the files found.
    private val missingMap = listOfNotNull(drafts.info?.map?.picture?.takeUnless { it in files }?.let(Finding::MissingMap))

    fun read(): StoryRead<E, P, C, N> {
        // Without the adventure's own file there is no start to come to the scenes from, so nothing is asked of that.
        val info = drafts.info
        val start = info?.startScene ?: Scene.Id(fresh())
        // The system is asked for its parts in the order the story is checked: what happens away from the scenes,
        // then the beats, then scene by scene.
        val factions = drafts.factions.map(::faction)
        val variants = drafts.variants.map(::variant)
        val encounters = drafts.encounters.map(::encounter)
        val beats = drafts.beats.map(::beat)
        val scenes = drafts.scenes.map(::scene)

        fun <K : Check> of(scenes: List<Scene<E, P, K>>): AdventureResult<E, P, K, N> = Adventure.of(
            system.outcomes, start, info?.resources.orEmpty(), scenes, drafts.npcs.map { it.npc }, factions, drafts.secrets,
            variants, beats, encounters, info?.party ?: Party(), info?.map?.pins.orEmpty(),
        )

        val typed = scenes.mapNotNull { it.scene<C> { check -> check } }
        return if (typed.size == scenes.size) outcome(of(typed)) { StoryRead.Built(it, notPlayed, drafts.scenes, linksOf(adventure, drafts, scenes), drafts.encounters.map { it.encounter }, info?.map?.picture) }
        else outcome(of(scenes.mapNotNull { it.scene<Check> { check -> check ?: Unchecked } })) {
            StoryRead.Refused(findingsOf(emptyList()), it.references)
        }
    }

    private fun <K : Check> outcome(
        result: AdventureResult<E, P, K, N>,
        built: (Adventure<E, P, K, N>) -> StoryRead<E, P, C, N>,
    ): StoryRead<E, P, C, N> = when (result) {
        is AdventureResult.Built ->
            if (drafts.findings.isEmpty() && missingMap.isEmpty() && aboveMax.isEmpty()) built(result.adventure)
            else StoryRead.Refused(findingsOf(emptyList()), result.adventure.references)
        is AdventureResult.Refused -> StoryRead.Refused(findingsOf(result.findings), result.references)
    }

    /**
     * What reading the files found, then [found], each stand-in told as what it stands in for, and a threshold
     * above its max told once what happens away from the scenes is checked.
     */
    private fun findingsOf(found: List<StoryFinding>): List<Finding> {
        val shown = if (drafts.info == null) found.filterNot(::isOfTheStart) else found
        val offstage = shown.takeWhile(::isOffstage)
        return drafts.findings + missingMap + offstage.flatMap(::told) + aboveMax + shown.drop(offstage.size).flatMap(::told)
    }

    private fun told(finding: StoryFinding): List<Finding> {
        val standing = when (finding) {
            is UnknownReference -> when (val reference = finding.reference) {
                is Reference.Scene -> standIns[reference.id]
                is Reference.Clock, is Reference.Npc, is Reference.Resource, is Reference.Encounter,
                is Reference.Secret,
                -> null
            }
            is UndeclaredOutcome -> blankResults[finding.name]?.let { listOf(Finding.BlankResult(finding.scene, it)) }
            is Duplicate, is UncoveredOutcome, is OutcomeCoveredTwice, is UnreachableScene, NoReachableEnding -> null
        }
        return standing ?: listOf(Finding.Story(finding))
    }

    // What is found of the start of the story: whether it is known, and what can be come to from it.
    private fun isOfTheStart(finding: StoryFinding): Boolean = when (finding) {
        is UnknownReference -> finding.from == ReferenceOrigin.StartScene
        is UnreachableScene, NoReachableEnding -> true
        is Duplicate, is UndeclaredOutcome, is UncoveredOutcome, is OutcomeCoveredTwice -> false
    }

    // The ids taken twice, and what is named where clocks, variants and the ends of encounters set things off.
    private fun isOffstage(finding: StoryFinding): Boolean = when (finding) {
        is Duplicate -> true
        is UnknownReference -> when (finding.from) {
            is ReferenceOrigin.InClock, is ReferenceOrigin.InVariant, is ReferenceOrigin.AfterEncounter -> true
            is ReferenceOrigin.KnownBy, is ReferenceOrigin.ClueOf, is ReferenceOrigin.InBeat,
            is ReferenceOrigin.InScene, ReferenceOrigin.StartScene, ReferenceOrigin.OnMap,
            -> false
        }
        is UndeclaredOutcome, is UncoveredOutcome, is OutcomeCoveredTwice, is UnreachableScene, NoReachableEnding ->
            false
    }

    /** What [read] plays, each piece of it not played yet told in [file], the part being at [place] there. */
    private fun <T> played(read: Decoded.Read<T>, file: StoryFile, place: String): T {
        notPlayed += read.notPlayed.map { StoryRead.NotPlayed(file, it.within(place)) }
        return read.value
    }

    private fun fresh(): Slug = requireNotNull(Slug.parse("$unnamed-${named++}"))

    private fun standIn(findings: List<Finding>): Scene.Id = Scene.Id(fresh()).also { standIns[it] = findings }

    private fun visit(findings: List<Finding>): Condition.Leaf<Nothing> = Condition.Visited(standIn(findings), 1)

    private fun effects(written: List<EffectDraft>, file: StoryFile): Effects<E> = Effects(
        written.map { draft ->
            when (draft) {
                is EffectDraft.Story -> draft.effect
                is EffectDraft.System -> when (val read = story.effect(draft.name, draft.args)) {
                    null -> StoryEffect.Goto(standIn(listOf(Finding.NoSuchEffect(file, system.id, draft.name))))
                    is Decoded.Refused ->
                        StoryEffect.Goto(standIn(read.flaws.map { Finding.PartRefused(file, draft.name, it) }))
                    is Decoded.Read -> StoryEffect.System(played(read, file, draft.name))
                }
            }
        },
    )

    private fun leaf(draft: ConditionDraft.Leaf, file: StoryFile): Condition.Leaf<P> = when (draft) {
        is ConditionDraft.Leaf.Story -> draft.leaf
        is ConditionDraft.Leaf.System -> when (val read = story.predicate(draft.name, draft.args)) {
            null -> visit(listOf(Finding.NoSuchPredicate(file, system.id, draft.name)))
            is Decoded.Refused -> visit(read.flaws.map { Finding.PartRefused(file, draft.name, it) })
            is Decoded.Read -> Condition.System(played(read, file, draft.name))
        }
    }

    private fun condition(draft: ConditionDraft, file: StoryFile): Condition<P> = when (draft) {
        is ConditionDraft.One -> leaf(draft.leaf, file)
        is ConditionDraft.AllOf -> Condition.AllOf(draft.leaves.map { leaf(it, file) })
        is ConditionDraft.AnyOf -> Condition.AnyOf(draft.leaves.map { leaf(it, file) })
    }

    /** [condition], with [before] asked ahead of what it asks and [after] behind it. */
    private fun around(
        condition: Condition<P>?,
        before: List<Condition.Leaf<P>>,
        after: List<Condition.Leaf<P>>,
    ): Condition<P>? = when (condition) {
        null -> if (before.isEmpty() && after.isEmpty()) null else Condition.AllOf(before + after)
        is Condition.Leaf ->
            if (before.isEmpty() && after.isEmpty()) condition else Condition.AllOf(before + condition + after)
        is Condition.AllOf -> Condition.AllOf(before + condition.leaves + after)
        is Condition.AnyOf -> Condition.AnyOf(before + condition.leaves + after)
    }

    private fun scene(draft: SceneDraft): ScenePart<E, P, C> {
        // A missing picture is found first of all that is wrong in its scene, ahead of the names its texts ask about.
        // A picture's path leads inside assets/, so it is one of the plugin's files only if it is one of its assets.
        val missing = draft.art?.takeUnless { it in files }?.let {
            Scene.TextVariant(visit(listOf(Finding.MissingArt(draft.id, it))), draft.text)
        }
        // An NPC it says is there and the adventure has none of is told: the scene itself keeps no such list.
        val absent = draft.present.filter { it !in npcs }.map {
            val unknown = UnknownReference(Reference.Npc(it), ReferenceOrigin.InScene(draft.id))
            Scene.TextVariant(visit(listOf(Finding.Story(unknown))), draft.text)
        }
        val textVariants = listOfNotNull(missing) + absent + draft.textVariants.map { (condition, text) ->
            Scene.TextVariant(condition(condition, StoryFile.Scenes), text)
        }
        val taken = mutableSetOf<Choice.Id>()
        return ScenePart(draft.id, draft.text, textVariants, draft.choices.map { choice(draft.id, it, taken) }, draft.rest)
    }

    private fun choice(scene: Scene.Id, draft: ChoiceDraft, taken: MutableSet<Choice.Id>): ChoicePart<E, P, C> {
        val twice = draft.id?.takeUnless(taken::add)
        val before = listOfNotNull(twice?.let { visit(listOf(Finding.ChoiceTwice(scene, it.toString()))) })
        val id = draft.id.takeUnless { twice != null }
        val asked = draft.condition?.let { condition(it, StoryFile.Scenes) }
        return when (val act = draft.act) {
            is ChoiceDraft.Act.Effects -> {
                val condition = around(asked, before, emptyList())
                ChoicePart.Direct(Choice.Direct(id, draft.label, condition, effects(act.effects, StoryFile.Scenes)))
            }
            is ChoiceDraft.Act.Check -> {
                val (check, after) = when (val read = story.check(act.check)) {
                    is Decoded.Read -> played(read, StoryFile.Scenes, "$scene.check") to emptyList()
                    is Decoded.Refused -> null to listOf(visit(read.flaws.map { Finding.CheckRefused(scene, it) }))
                }
                val results = act.results.associate { (name, effects) ->
                    resultName(name) to effects(effects, StoryFile.Scenes)
                }
                ChoicePart.Checked(id, draft.label, around(asked, before, after), check, results)
            }
        }
    }

    // A blank name is no outcome's, so it stands in as a name no outcome of the system has.
    private fun resultName(name: String): Outcomes.Name {
        if (name.isNotBlank()) return Outcomes.Name(name)
        var standIn = Outcomes.Name(fresh().toString())
        while (system.outcomes.named(standIn) != null) standIn = Outcomes.Name(fresh().toString())
        return standIn.also { blankResults[it] = name }
    }

    private fun faction(draft: FactionDraft): Faction<E> = Faction(
        draft.id,
        draft.clocks.map { clock ->
            aboveMax += clock.thresholds.filter { (value) -> value > clock.max }
                .map { (value) -> Finding.AboveMax(clock.id, value) }
            val thresholds = clock.thresholds.map { (value, effects) ->
                Clock.Threshold(value, effects(effects, StoryFile.Factions))
            }
            Clock(clock.id, maxOf(clock.max, thresholds.maxOfOrNull { it.value } ?: 0), thresholds, clock.label)
        },
        draft.name,
        draft.goal,
    )

    private fun variant(draft: VariantDraft): Variant<E> = Variant(
        draft.id,
        draft.options.map { (weight, effects) -> Variant.Option(weight, effects(effects, StoryFile.Variants)) },
    )

    private fun beat(draft: BeatDraft): Beat<P> =
        Beat(draft.id, draft.scene, draft.condition?.let { condition(it, StoryFile.Beats) }, draft.weight)

    private fun encounter(draft: EncounterDraft<N>): EncounterOutcomes<E, N> = EncounterOutcomes(
        draft.encounter.also { notPlayed += draft.notPlayed.map { StoryRead.NotPlayed(StoryFile.Encounters, it) } },
        draft.onVictory?.let { effects(it, StoryFile.Encounters) },
        draft.onDefeat?.let { effects(it, StoryFile.Encounters) },
        draft.onFlee?.let { effects(it, StoryFile.Encounters) },
    )
}
