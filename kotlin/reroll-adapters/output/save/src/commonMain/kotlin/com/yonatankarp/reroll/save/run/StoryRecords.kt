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

    fun write(event: StoryEvent): Stored.Record = when (event) {
        is StoryEvent.SceneEntered -> kind("sceneEntered", "scene" to text(event.scene))
        is StoryEvent.FlagSet -> kind("flagSet", "flag" to text(event.flag), "value" to Stored.Truth(event.value))
        is StoryEvent.ClockAdvanced -> kind("clockAdvanced", "clock" to text(event.clock), "value" to Stored.Whole(event.value))
        is StoryEvent.AttitudeAdjusted -> kind("attitudeAdjusted", "npc" to text(event.npc), "value" to Stored.Whole(event.value))
        is StoryEvent.ResourceAdjusted ->
            kind("resourceAdjusted", "resource" to text(event.resource), "value" to Stored.Whole(event.value))
        is StoryEvent.SecretRevealed -> kind("secretRevealed", "secret" to text(event.secret))
        is StoryEvent.ClueRevealed -> kind("clueRevealed", "secret" to text(event.secret), "text" to Stored.Text(event.text))
        is StoryEvent.BeatFired -> kind("beatFired", "beat" to text(event.beat))
        is StoryEvent.CheckResolved -> kind("checkResolved", "outcome" to text(event.outcome))
        is StoryEvent.AdventureEnded -> kind("adventureEnded", "reason" to Stored.Text(event.reason.word))
        StoryEvent.RestTaken -> kind("restTaken")
    }

    /** The story event of [kind], or none when the kind is not one. */
    fun readEvent(kind: String, fields: Fields): StoryEvent? = when (kind) {
        "sceneEntered" -> StoryEvent.SceneEntered(fields.value("scene", ::scene))
        "flagSet" -> StoryEvent.FlagSet(fields.value("flag", ::flag), fields.truth("value"))
        "clockAdvanced" -> StoryEvent.ClockAdvanced(fields.value("clock", ::clock), fields.whole("value"))
        "attitudeAdjusted" -> StoryEvent.AttitudeAdjusted(fields.value("npc", ::npc), fields.whole("value"))
        "resourceAdjusted" -> StoryEvent.ResourceAdjusted(fields.value("resource", ::resource), fields.whole("value"))
        "secretRevealed" -> StoryEvent.SecretRevealed(fields.value("secret", ::secret))
        "clueRevealed" -> StoryEvent.ClueRevealed(fields.value("secret", ::secret), fields.text("text"))
        "beatFired" -> StoryEvent.BeatFired(fields.value("beat", ::beat))
        "checkResolved" -> StoryEvent.CheckResolved(fields.value("outcome", Outcomes::Key))
        "adventureEnded" -> StoryEvent.AdventureEnded(fields.value("reason", ::reason))
        "restTaken" -> StoryEvent.RestTaken
        else -> null
    }

    fun write(frame: StoryFrame<E>): Stored.Record = when (frame) {
        is StoryFrame.ApplyEffects -> kind("applyEffects", "effects" to write(frame.effects.all))
        is StoryFrame.EnterScene -> kind("enterScene", "scene" to text(frame.scene))
        StoryFrame.Director -> kind("director")
        is StoryFrame.AfterEncounter -> kind("afterEncounter", "encounter" to text(frame.encounter), "effects" to write(frame.effects))
        is StoryFrame.ResolveChoice -> kind("resolveChoice", "scene" to text(frame.scene), "answer" to text(frame.answer))
    }

    /** The story frame of [kind], or none when the kind is not one. */
    fun readFrame(kind: String, fields: Fields): StoryFrame<E>? = when (kind) {
        "applyEffects" -> StoryFrame.ApplyEffects(Effects(fields.list("effects", Item.record(::readEffect))))
        "enterScene" -> StoryFrame.EnterScene(fields.value("scene", ::scene))
        "director" -> StoryFrame.Director
        "afterEncounter" ->
            StoryFrame.AfterEncounter(fields.value("encounter", Encounter::Id), fields.list("effects", Item.record(::readEffect)))
        "resolveChoice" -> StoryFrame.ResolveChoice(fields.value("scene", ::scene), fields.value("answer", Option::Id))
        else -> null
    }

    private fun write(effects: List<StoryEffect<E>>) = Stored.Listed(effects.map(::write))

    private fun write(effect: StoryEffect<E>): Stored.Record = when (effect) {
        is StoryEffect.SetFlag -> kind("setFlag", "flag" to text(effect.flag), "value" to Stored.Truth(effect.value))
        is StoryEffect.Goto -> kind("goto", "scene" to text(effect.scene))
        is StoryEffect.AdvanceClock -> kind("advanceClock", "clock" to text(effect.clock), "by" to Stored.Whole(effect.by))
        is StoryEffect.AdjustAttitude -> kind("adjustAttitude", "npc" to text(effect.npc), "by" to Stored.Whole(effect.by))
        is StoryEffect.AdjustResource ->
            kind("adjustResource", "resource" to text(effect.resource), "by" to Stored.Whole(effect.by))
        is StoryEffect.StartEncounter -> kind("startEncounter", "encounter" to text(effect.encounter))
        is StoryEffect.Reveal -> kind("reveal", "secret" to text(effect.secret))
        is StoryEffect.System -> effects.write(effect.effect)
    }

    private fun readEffect(fields: Fields): StoryEffect<E> = fields.ofKind { kind ->
        when (kind) {
            "setFlag" -> StoryEffect.SetFlag(fields.value("flag", ::flag), fields.truth("value"))
            "goto" -> StoryEffect.Goto(fields.value("scene", ::scene))
            "advanceClock" -> StoryEffect.AdvanceClock(fields.value("clock", ::clock), fields.whole("by"))
            "adjustAttitude" -> StoryEffect.AdjustAttitude(fields.value("npc", ::npc), fields.whole("by"))
            "adjustResource" -> StoryEffect.AdjustResource(fields.value("resource", ::resource), fields.whole("by"))
            "startEncounter" -> StoryEffect.StartEncounter(fields.value("encounter", Encounter::Id))
            "reveal" -> StoryEffect.Reveal(fields.value("secret", ::secret))
            else -> effects.read(kind, fields)?.let { StoryEffect.System(it) }
        }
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
