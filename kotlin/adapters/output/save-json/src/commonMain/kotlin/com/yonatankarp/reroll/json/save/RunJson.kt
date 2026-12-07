package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * The run's part of a save, under one rule [system]: where a run stands, what it waits on, and what happened in it,
 * each thing of the system's own written by the system and namespaced with its id.
 */
internal class RunJson<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent>(
    private val system: SystemJson<S, F, R, E, V>,
) {
    private val frames = OwnKinds(system.system, system::writeFrame, system::readFrame)
    private val resumes = OwnKinds(system.system, system::writeResume, system::readResume)
    private val events = OwnKinds(system.system, system::writeEvent, system::readEvent)
    private val story = StoryJson(OwnKinds(system.system, system::writeEffect, system::readEffect))

    fun write(happened: Happened<S, F, R, E, V>): JsonObject = when (happened) {
        is Happened.OfRun -> write(happened.event)
        is Happened.OfStory -> story.write(happened.event)
        is Happened.OfSystem -> when (val occurrence = happened.occurrence) {
            is Occurrence.Told -> ToldJson.write(occurrence.event)
            is Occurrence.Own -> events.write(occurrence.event)
        }
    }

    fun readHappened(fields: Fields): Happened<S, F, R, E, V> = fields.ofKind { kind ->
        readRunEvent(kind, fields)?.let { Happened.OfRun(it) }
            ?: story.readEvent(kind, fields)?.let { Happened.OfStory(it) }
            ?: ToldJson.read(kind, fields)?.let { Happened.OfSystem(Occurrence.Told(it)) }
            ?: events.read(kind, fields)?.let { Happened.OfSystem(Occurrence.Own(it)) }
    }

    private fun write(event: RunEvent<S, F, R, E>): JsonObject = when (event) {
        is RunEvent.RunStarted -> kind("runStarted") { put("state", write(event.state)) }
        is RunEvent.DiceRolled -> kind("diceRolled") {
            put("rolls", buildJsonArray { event.rolls.forEach { add(write(it)) } })
            put("dice", write(event.dice))
        }
        is RunEvent.FramePushed -> kind("framePushed") { put("frame", write(event.frame)) }
        RunEvent.FramePopped -> kind("framePopped") {}
    }

    private fun readRunEvent(kind: String, fields: Fields): RunEvent<S, F, R, E>? = when (kind) {
        "runStarted" -> RunEvent.RunStarted(fields.fields("state", ::readState))
        "diceRolled" -> RunEvent.DiceRolled(fields.objects("rolls", ::readRoll), fields.fields("dice", ::readDice))
        "framePushed" -> RunEvent.FramePushed(fields.fields("frame", ::readStacked))
        "framePopped" -> RunEvent.FramePopped
        else -> null
    }

    private fun write(state: GameState<S, F, R, E>): JsonObject = buildJsonObject {
        put("dice", write(state.dice))
        put("stack", buildJsonArray { state.stack.forEach { add(write(it)) } })
        put("story", story.write(state.story))
        put("system", system.writeState(state.system))
    }

    private fun readState(fields: Fields): GameState<S, F, R, E> = GameState(
        fields.fields("dice", ::readDice),
        fields.objects("stack", ::readStacked),
        fields.fields("story", story::readState),
        fields.fields("system", system::readState),
    )

    private fun write(stacked: Stacked<F, R, E>): JsonObject = when (stacked) {
        is Stacked.Story -> story.write(stacked.frame)
        is Stacked.System -> frames.write(stacked.frame)
        is Stacked.Waiting -> kind("waiting") { put("decision", write(stacked.decision)) }
    }

    private fun readStacked(fields: Fields): Stacked<F, R, E> = fields.ofKind { kind ->
        when (kind) {
            "waiting" -> Stacked.Waiting(fields.fields("decision", ::readDecision))
            else -> story.readFrame(kind, fields)?.let { Stacked.Story(it) }
                ?: frames.read(kind, fields)?.let { Stacked.System(it) }
        }
    }

    private fun write(decision: Decision<F, R>): JsonObject = buildJsonObject {
        put("id", decision.id)
        put("actor", decision.actor.value)
        put("prompt", decision.prompt)
        put(
            "options",
            buildJsonArray {
                decision.options.forEach { option ->
                    add(
                        buildJsonObject {
                            put("id", option.id.value)
                            put("label", option.label)
                        },
                    )
                }
            },
        )
        put("resume", resumes.write(decision.resume))
    }

    private fun readDecision(fields: Fields): Decision<F, R> = Decision(
        fields.text("id"),
        fields.value("actor", ::ActorId),
        fields.text("prompt"),
        fields.objects("options") { option -> Option(option.value("id", Option::Id), option.text("label")) },
        fields.fields("resume") { resume -> resume.ofKind { kind -> resumes.read(kind, resume) } },
    )

    private fun write(roll: Dice.Roll): JsonObject = buildJsonObject {
        put("below", roll.below)
        put("value", roll.value)
    }

    private fun readRoll(fields: Fields) = Dice.Roll(fields.whole("below"), fields.whole("value"))

    private fun write(dice: RngState): JsonObject = buildJsonObject {
        put("a", dice.a)
        put("b", dice.b)
        put("c", dice.c)
        put("d", dice.d)
    }

    private fun readDice(fields: Fields) =
        RngState(fields.whole("a"), fields.whole("b"), fields.whole("c"), fields.whole("d"))
}
