package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** The story's part of a save: where it stands, what happened to it, its frames and effects, the system's [effects] among them. */
internal class StoryJson<E : SystemEffect>(private val effects: OwnKinds<E>) {
    fun write(state: StoryState): JsonObject = buildJsonObject {
        state.scene?.let { put("scene", it.toString()) }
        put("visits", named(state.visits) { JsonPrimitive(it) })
        put("flags", named(state.flags) { JsonPrimitive(it) })
        put("clocks", named(state.clocks) { JsonPrimitive(it) })
        put("attitudes", named(state.attitudes) { JsonPrimitive(it) })
        put("resources", named(state.resources) { JsonPrimitive(it) })
        put("revealed", buildJsonArray { state.revealed.forEach { add(JsonPrimitive(it.toString())) } })
        put("fired", buildJsonArray { state.fired.forEach { add(JsonPrimitive(it.toString())) } })
        state.lastEncounter?.let { put("lastEncounter", it.word) }
        state.ended?.let { put("ended", it.word) }
    }

    fun readState(fields: Fields): StoryState = StoryState(
        scene = fields.valueOrNull("scene", ::scene),
        visits = fields.wholes("visits", ::scene),
        flags = fields.truths("flags", ::flag),
        clocks = fields.wholes("clocks", ::clock),
        attitudes = fields.wholes("attitudes", ::npc),
        resources = fields.wholes("resources", ::resource),
        revealed = fields.values("revealed", ::secret).toSet(),
        fired = fields.values("fired", ::beat).toSet(),
        lastEncounter = fields.valueOrNull("lastEncounter", ::outcome),
        ended = fields.valueOrNull("ended", ::reason),
    )

    fun write(event: StoryEvent): JsonObject = when (event) {
        is StoryEvent.SceneEntered -> kind("sceneEntered") { put("scene", event.scene.toString()) }
        is StoryEvent.FlagSet -> kind("flagSet") {
            put("flag", event.flag.toString())
            put("value", event.value)
        }
        is StoryEvent.ClockAdvanced -> kind("clockAdvanced") {
            put("clock", event.clock.toString())
            put("value", event.value)
        }
        is StoryEvent.AttitudeAdjusted -> kind("attitudeAdjusted") {
            put("npc", event.npc.toString())
            put("value", event.value)
        }
        is StoryEvent.ResourceAdjusted -> kind("resourceAdjusted") {
            put("resource", event.resource.toString())
            put("value", event.value)
        }
        is StoryEvent.SecretRevealed -> kind("secretRevealed") { put("secret", event.secret.toString()) }
        is StoryEvent.ClueRevealed -> kind("clueRevealed") {
            put("secret", event.secret.toString())
            put("text", event.text)
        }
        is StoryEvent.BeatFired -> kind("beatFired") { put("beat", event.beat.toString()) }
        is StoryEvent.CheckResolved -> kind("checkResolved") { put("outcome", event.outcome.toString()) }
        is StoryEvent.AdventureEnded -> kind("adventureEnded") { put("reason", event.reason.word) }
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
        else -> null
    }

    fun write(frame: StoryFrame<E>): JsonObject = when (frame) {
        is StoryFrame.ApplyEffects -> kind("applyEffects") { put("effects", write(frame.effects.all)) }
        is StoryFrame.EnterScene -> kind("enterScene") { put("scene", frame.scene.toString()) }
        StoryFrame.Director -> kind("director") {}
        is StoryFrame.AfterEncounter -> kind("afterEncounter") {
            put("encounter", frame.encounter.toString())
            put("effects", write(frame.effects))
        }
        is StoryFrame.ResolveChoice -> kind("resolveChoice") {
            put("scene", frame.scene.toString())
            put("answer", frame.answer.toString())
        }
    }

    /** The story frame of [kind], or none when the kind is not one. */
    fun readFrame(kind: String, fields: Fields): StoryFrame<E>? = when (kind) {
        "applyEffects" -> StoryFrame.ApplyEffects(Effects(fields.objects("effects", ::readEffect)))
        "enterScene" -> StoryFrame.EnterScene(fields.value("scene", ::scene))
        "director" -> StoryFrame.Director
        "afterEncounter" ->
            StoryFrame.AfterEncounter(fields.value("encounter", Encounter::Id), fields.objects("effects", ::readEffect))
        "resolveChoice" -> StoryFrame.ResolveChoice(fields.value("scene", ::scene), fields.value("answer", Option::Id))
        else -> null
    }

    private fun write(effects: List<StoryEffect<E>>) = buildJsonArray { effects.forEach { add(write(it)) } }

    private fun write(effect: StoryEffect<E>): JsonObject = when (effect) {
        is StoryEffect.SetFlag -> kind("setFlag") {
            put("flag", effect.flag.toString())
            put("value", effect.value)
        }
        is StoryEffect.Goto -> kind("goto") { put("scene", effect.scene.toString()) }
        is StoryEffect.AdvanceClock -> kind("advanceClock") {
            put("clock", effect.clock.toString())
            put("by", effect.by)
        }
        is StoryEffect.AdjustAttitude -> kind("adjustAttitude") {
            put("npc", effect.npc.toString())
            put("by", effect.by)
        }
        is StoryEffect.AdjustResource -> kind("adjustResource") {
            put("resource", effect.resource.toString())
            put("by", effect.by)
        }
        is StoryEffect.StartEncounter -> kind("startEncounter") { put("encounter", effect.encounter.toString()) }
        is StoryEffect.Reveal -> kind("reveal") { put("secret", effect.secret.toString()) }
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

    private fun <K, T> named(map: Map<K, T>, value: (T) -> JsonPrimitive) =
        JsonObject(map.entries.associate { (key, held) -> key.toString() to value(held) })
}

private fun scene(text: String) = Slug.parse(text)?.let { Scene.Id(it) }

private fun flag(text: String) = Slug.parse(text)?.let(::FlagId)

private fun clock(text: String) = Slug.parse(text)?.let { Clock.Id(it) }

private fun npc(text: String) = Slug.parse(text)?.let(Npc::Id)

private fun resource(text: String) = Slug.parse(text)?.let(::ResourceId)

private fun secret(text: String) = Slug.parse(text)?.let(Secret::Id)

private fun beat(text: String) = Slug.parse(text)?.let { Beat.Id(it) }

private fun outcome(text: String) = Encounter.Outcome.entries.find { it.word == text }

private fun reason(text: String) = EndReason.entries.find { it.word == text }

private val EndReason.word: String
    get() = when (this) {
        EndReason.Ending -> "ending"
        EndReason.DeadEnd -> "deadEnd"
        EndReason.Defeat -> "defeat"
    }
