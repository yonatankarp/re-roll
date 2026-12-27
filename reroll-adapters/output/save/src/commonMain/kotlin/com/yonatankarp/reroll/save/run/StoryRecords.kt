package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.OwnKinds
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/** The story's part of a save: where it stands, what happened to it, its frames and effects, the system's [effects] among them. */
internal class StoryRecords<E : SystemEffect>(private val effects: OwnKinds<E>) {
    // A scene, an encounter's end, an ending not yet come or a rest not yet taken is left out.
    fun write(state: StoryState): Stored.Record = Stored.Record(
        buildMap {
            state.scene?.let { put("scene", Stored.Text(it.toString())) }
            put("visits", named(state.visits) { Stored.Whole(it) })
            put("flags", named(state.flags) { Stored.Truth(it) })
            put("clocks", named(state.clocks) { Stored.Whole(it) })
            put("attitudes", named(state.attitudes) { Stored.Whole(it) })
            put("resources", named(state.resources) { Stored.Whole(it) })
            put("revealed", Stored.Listed(state.revealed.map { Stored.Text(it.toString()) }))
            put("fired", Stored.Listed(state.fired.map { Stored.Text(it.toString()) }))
            state.lastEncounter?.let { put("lastEncounter", Stored.Text(it.word)) }
            state.ended?.let { put("ended", Stored.Text(it.word)) }
            state.restedIn?.let {
                put("restedIn", Stored.Record(mapOf("scene" to text(it.scene), "visit" to Stored.Whole(it.number))))
            }
        },
    )

    fun readState(fields: Fields): StoryState = StoryState(
        scene = fields.valueOrNull("scene", ::scene),
        visits = fields.map("visits", ::scene, Item.whole),
        flags = fields.map("flags", ::flag, Item.truth),
        clocks = fields.map("clocks", ::clock, Item.whole),
        attitudes = fields.map("attitudes", ::npc, Item.whole),
        resources = fields.map("resources", ::resource, Item.whole),
        revealed = fields.list("revealed", Item.value(::secret)).toSet(),
        fired = fields.list("fired", Item.value(::beat)).toSet(),
        lastEncounter = fields.valueOrNull("lastEncounter", ::outcome),
        ended = fields.valueOrNull("ended", ::reason),
        restedIn = fields.recordOrNull("restedIn") { StoryState.Visit(it.value("scene", ::scene), it.whole("visit")) },
    )

    private val storyEvents = KindTable<StoryEvent>()
    private val sceneEntered = storyEvents.kind(
        "sceneEntered",
        { event: StoryEvent.SceneEntered -> listOf("scene" to text(event.scene)) },
    ) { fields -> StoryEvent.SceneEntered(fields.value("scene", ::scene)) }
    private val flagSet = storyEvents.kind(
        "flagSet",
        { event: StoryEvent.FlagSet -> listOf("flag" to text(event.flag), "value" to Stored.Truth(event.value)) },
    ) { fields -> StoryEvent.FlagSet(fields.value("flag", ::flag), fields.truth("value")) }
    private val clockAdvanced = storyEvents.kind(
        "clockAdvanced",
        { event: StoryEvent.ClockAdvanced -> listOf("clock" to text(event.clock), "value" to Stored.Whole(event.value)) },
    ) { fields -> StoryEvent.ClockAdvanced(fields.value("clock", ::clock), fields.whole("value")) }
    private val attitudeAdjusted = storyEvents.kind(
        "attitudeAdjusted",
        { event: StoryEvent.AttitudeAdjusted -> listOf("npc" to text(event.npc), "value" to Stored.Whole(event.value)) },
    ) { fields -> StoryEvent.AttitudeAdjusted(fields.value("npc", ::npc), fields.whole("value")) }
    private val resourceAdjusted = storyEvents.kind(
        "resourceAdjusted",
        { event: StoryEvent.ResourceAdjusted -> listOf("resource" to text(event.resource), "value" to Stored.Whole(event.value)) },
    ) { fields -> StoryEvent.ResourceAdjusted(fields.value("resource", ::resource), fields.whole("value")) }
    private val secretRevealed = storyEvents.kind(
        "secretRevealed",
        { event: StoryEvent.SecretRevealed -> listOf("secret" to text(event.secret)) },
    ) { fields -> StoryEvent.SecretRevealed(fields.value("secret", ::secret)) }
    private val clueRevealed = storyEvents.kind(
        "clueRevealed",
        { event: StoryEvent.ClueRevealed -> listOf("secret" to text(event.secret), "text" to Stored.Text(event.text)) },
    ) { fields -> StoryEvent.ClueRevealed(fields.value("secret", ::secret), fields.text("text")) }
    private val beatFired = storyEvents.kind(
        "beatFired",
        { event: StoryEvent.BeatFired -> listOf("beat" to text(event.beat)) },
    ) { fields -> StoryEvent.BeatFired(fields.value("beat", ::beat)) }
    private val checkResolved = storyEvents.kind(
        "checkResolved",
        { event: StoryEvent.CheckResolved -> listOf("outcome" to text(event.outcome)) },
    ) { fields -> StoryEvent.CheckResolved(fields.value("outcome", Outcomes::Key)) }
    private val adventureEnded = storyEvents.kind(
        "adventureEnded",
        { event: StoryEvent.AdventureEnded -> listOf("reason" to Stored.Text(event.reason.word)) },
    ) { fields -> StoryEvent.AdventureEnded(fields.value("reason", ::reason)) }
    private val restTaken = storyEvents.kind("restTaken") { StoryEvent.RestTaken }

    fun write(event: StoryEvent): Stored.Record = when (event) {
        is StoryEvent.SceneEntered -> sceneEntered.write(event)
        is StoryEvent.FlagSet -> flagSet.write(event)
        is StoryEvent.ClockAdvanced -> clockAdvanced.write(event)
        is StoryEvent.AttitudeAdjusted -> attitudeAdjusted.write(event)
        is StoryEvent.ResourceAdjusted -> resourceAdjusted.write(event)
        is StoryEvent.SecretRevealed -> secretRevealed.write(event)
        is StoryEvent.ClueRevealed -> clueRevealed.write(event)
        is StoryEvent.BeatFired -> beatFired.write(event)
        is StoryEvent.CheckResolved -> checkResolved.write(event)
        is StoryEvent.AdventureEnded -> adventureEnded.write(event)
        StoryEvent.RestTaken -> restTaken.write(StoryEvent.RestTaken)
    }

    /** The story event of [kind], or none when the kind is not one. */
    fun readEvent(kind: String, fields: Fields): StoryEvent? = storyEvents.read(kind, fields)

    private val storyFrames = KindTable<StoryFrame<E>>()
    private val applyEffects = storyFrames.kind(
        "applyEffects",
        { frame: StoryFrame.ApplyEffects<E> -> listOf("effects" to write(frame.effects.all)) },
    ) { fields -> StoryFrame.ApplyEffects(Effects(fields.list("effects", Item.record(::readEffect)))) }
    private val enterScene = storyFrames.kind(
        "enterScene",
        { frame: StoryFrame.EnterScene -> listOf("scene" to text(frame.scene)) },
    ) { fields -> StoryFrame.EnterScene(fields.value("scene", ::scene)) }
    private val director = storyFrames.kind("director") { StoryFrame.Director }
    private val afterEncounter = storyFrames.kind(
        "afterEncounter",
        { frame: StoryFrame.AfterEncounter<E> -> listOf("encounter" to text(frame.encounter), "effects" to write(frame.effects)) },
    ) { fields ->
        StoryFrame.AfterEncounter(fields.value("encounter", Encounter::Id), fields.list("effects", Item.record(::readEffect)))
    }
    private val resolveChoice = storyFrames.kind(
        "resolveChoice",
        { frame: StoryFrame.ResolveChoice -> listOf("scene" to text(frame.scene), "answer" to text(frame.answer)) },
    ) { fields -> StoryFrame.ResolveChoice(fields.value("scene", ::scene), fields.value("answer", Option::Id)) }

    fun write(frame: StoryFrame<E>): Stored.Record = when (frame) {
        is StoryFrame.ApplyEffects -> applyEffects.write(frame)
        is StoryFrame.EnterScene -> enterScene.write(frame)
        StoryFrame.Director -> director.write(StoryFrame.Director)
        is StoryFrame.AfterEncounter -> afterEncounter.write(frame)
        is StoryFrame.ResolveChoice -> resolveChoice.write(frame)
    }

    /** The story frame of [kind], or none when the kind is not one. */
    fun readFrame(kind: String, fields: Fields): StoryFrame<E>? = storyFrames.read(kind, fields)

    private fun write(effects: List<StoryEffect<E>>) = Stored.Listed(effects.map(::write))

    private val storyEffects = KindTable<StoryEffect<E>>()
    private val setFlag = storyEffects.kind(
        "setFlag",
        { effect: StoryEffect.SetFlag -> listOf("flag" to text(effect.flag), "value" to Stored.Truth(effect.value)) },
    ) { fields -> StoryEffect.SetFlag(fields.value("flag", ::flag), fields.truth("value")) }
    private val goto = storyEffects.kind(
        "goto",
        { effect: StoryEffect.Goto -> listOf("scene" to text(effect.scene)) },
    ) { fields -> StoryEffect.Goto(fields.value("scene", ::scene)) }
    private val advanceClock = storyEffects.kind(
        "advanceClock",
        { effect: StoryEffect.AdvanceClock -> listOf("clock" to text(effect.clock), "by" to Stored.Whole(effect.by)) },
    ) { fields -> StoryEffect.AdvanceClock(fields.value("clock", ::clock), fields.whole("by")) }
    private val adjustAttitude = storyEffects.kind(
        "adjustAttitude",
        { effect: StoryEffect.AdjustAttitude -> listOf("npc" to text(effect.npc), "by" to Stored.Whole(effect.by)) },
    ) { fields -> StoryEffect.AdjustAttitude(fields.value("npc", ::npc), fields.whole("by")) }
    private val adjustResource = storyEffects.kind(
        "adjustResource",
        { effect: StoryEffect.AdjustResource -> listOf("resource" to text(effect.resource), "by" to Stored.Whole(effect.by)) },
    ) { fields -> StoryEffect.AdjustResource(fields.value("resource", ::resource), fields.whole("by")) }
    private val startEncounter = storyEffects.kind(
        "startEncounter",
        { effect: StoryEffect.StartEncounter -> listOf("encounter" to text(effect.encounter)) },
    ) { fields -> StoryEffect.StartEncounter(fields.value("encounter", Encounter::Id)) }
    private val reveal = storyEffects.kind(
        "reveal",
        { effect: StoryEffect.Reveal -> listOf("secret" to text(effect.secret)) },
    ) { fields -> StoryEffect.Reveal(fields.value("secret", ::secret)) }

    private fun write(effect: StoryEffect<E>): Stored.Record = when (effect) {
        is StoryEffect.SetFlag -> setFlag.write(effect)
        is StoryEffect.Goto -> goto.write(effect)
        is StoryEffect.AdvanceClock -> advanceClock.write(effect)
        is StoryEffect.AdjustAttitude -> adjustAttitude.write(effect)
        is StoryEffect.AdjustResource -> adjustResource.write(effect)
        is StoryEffect.StartEncounter -> startEncounter.write(effect)
        is StoryEffect.Reveal -> reveal.write(effect)
        is StoryEffect.System -> effects.write(effect.effect)
    }

    private fun readEffect(fields: Fields): StoryEffect<E> = fields.ofKind { kind ->
        storyEffects.read(kind, fields) ?: effects.read(kind, fields)?.let { StoryEffect.System(it) }
    }

    // An id as the save writes it: the text it is told by.
    private fun text(id: Any) = Stored.Text(id.toString())

    private fun <K, T> named(map: Map<K, T>, value: (T) -> Stored) =
        Stored.Record(map.entries.associate { (key, held) -> key.toString() to value(held) })
}

private fun scene(text: String) = Slug.parse(text)?.let { Scene.Id(it) }

private fun flag(text: String) = Slug.parse(text)?.let(::FlagId)

private fun clock(text: String) = Slug.parse(text)?.let { Clock.Id(it) }

private fun npc(text: String) = Slug.parse(text)?.let(Npc::Id)

private fun resource(text: String) = Slug.parse(text)?.let(::ResourceId)

private fun secret(text: String) = Slug.parse(text)?.let(Secret::Id)

private fun beat(text: String) = Slug.parse(text)?.let { Beat.Id(it) }

private fun reason(text: String) = EndReason.entries.find { it.word == text }

private val EndReason.word: String
    get() = when (this) {
        EndReason.Ending -> "ending"
        EndReason.DeadEnd -> "deadEnd"
        EndReason.Defeat -> "defeat"
    }
