package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.decision.TextAnswer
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
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.OwnKinds
import com.yonatankarp.reroll.save.system.SystemRecords

/**
 * The run's part of a save, under one rule [system]: where a run stands, what it waits on, and what happened in it,
 * each thing of the system's own written by the system and namespaced with its id.
 */
internal class RunRecords<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent>(
    private val system: SystemRecords<S, F, R, E, V>,
) {
    private val frames = OwnKinds(system.system, system::writeFrame, system::readFrame)
    private val resumes = OwnKinds(system.system, system::writeResume, system::readResume)
    private val events = OwnKinds(system.system, system::writeEvent, system::readEvent)
    private val story = StoryRecords(OwnKinds(system.system, system::writeEffect, system::readEffect))

    fun write(happened: Happened<S, F, R, E, V>): Stored.Record = when (happened) {
        is Happened.OfRun -> write(happened.event)
        is Happened.OfStory -> story.write(happened.event)
        is Happened.OfSystem -> when (val occurrence = happened.occurrence) {
            is Occurrence.Told -> ToldRecords.write(occurrence.event)
            is Occurrence.Own -> events.write(occurrence.event)
        }
    }

    fun readHappened(fields: Fields): Happened<S, F, R, E, V> = fields.ofKind { kind ->
        readRunEvent(kind, fields)?.let { Happened.OfRun(it) }
            ?: story.readEvent(kind, fields)?.let { Happened.OfStory(it) }
            ?: ToldRecords.read(kind, fields)?.let { Happened.OfSystem(Occurrence.Told(it)) }
            ?: events.read(kind, fields)?.let { Happened.OfSystem(Occurrence.Own(it)) }
    }

    private fun write(event: RunEvent<S, F, R, E>): Stored.Record = when (event) {
        is RunEvent.RunStarted -> kind("runStarted", "state" to write(event.state))
        is RunEvent.DiceRolled -> kind("diceRolled", "rolls" to Stored.Listed(event.rolls.map(::write)), "dice" to write(event.dice))
        is RunEvent.FramePushed -> kind("framePushed", "frame" to write(event.frame))
        RunEvent.FramePopped -> kind("framePopped")
    }

    private fun readRunEvent(kind: String, fields: Fields): RunEvent<S, F, R, E>? = when (kind) {
        "runStarted" -> RunEvent.RunStarted(fields.record("state", ::readState))
        "diceRolled" -> RunEvent.DiceRolled(fields.list("rolls", Item.record(::readRoll)), fields.record("dice", ::readDice))
        "framePushed" -> RunEvent.FramePushed(fields.record("frame", ::readStacked))
        "framePopped" -> RunEvent.FramePopped
        else -> null
    }

    private fun write(state: GameState<S, F, R, E>): Stored.Record = Stored.Record(
        mapOf(
            "dice" to write(state.dice),
            "stack" to Stored.Listed(state.stack.map(::write)),
            "story" to story.write(state.story),
            "system" to system.writeState(state.system),
        ),
    )

    private fun readState(fields: Fields): GameState<S, F, R, E> = GameState(
        fields.record("dice", ::readDice),
        fields.list("stack", Item.record(::readStacked)),
        fields.record("story", story::readState),
        fields.record("system", system::readState),
    )

    private fun write(stacked: Stacked<F, R, E>): Stored.Record = when (stacked) {
        is Stacked.Story -> story.write(stacked.frame)
        is Stacked.System -> frames.write(stacked.frame)
        is Stacked.Waiting -> kind("waiting", "decision" to write(stacked.decision))
    }

    private fun readStacked(fields: Fields): Stacked<F, R, E> = fields.ofKind { kind ->
        when (kind) {
            "waiting" -> Stacked.Waiting(fields.record("decision", ::readDecision))
            else -> story.readFrame(kind, fields)?.let { Stacked.Story(it) }
                ?: frames.read(kind, fields)?.let { Stacked.System(it) }
        }
    }

    // Only a decision that can be gone back over says so, and only one that takes typed text says how much, so a save
    // of any other is written as it always was.
    private fun write(decision: Decision<F, R>): Stored.Record = Stored.Record(
        listOfNotNull(
            "id" to Stored.Text(decision.id),
            "actor" to Stored.Text(decision.actor.value),
            "prompt" to Stored.Text(decision.prompt),
            "options" to Stored.Listed(
                decision.options.map { option ->
                    Stored.Record(mapOf("id" to Stored.Text(option.id.value), "label" to Stored.Text(option.label)))
                },
            ),
            "resume" to resumes.write(decision.resume),
            ("revisable" to Stored.Truth(true)).takeIf { decision.revisable },
            decision.text?.let { text ->
                "text" to Stored.Record(mapOf("label" to Stored.Text(text.label), "maxLength" to Stored.Whole(text.maxLength)))
            },
        ).toMap(),
    )

    private fun readDecision(fields: Fields): Decision<F, R> = Decision(
        fields.text("id"),
        fields.value("actor", ::ActorId),
        fields.text("prompt"),
        fields.list("options", Item.record { option -> Option(option.value("id", Option::Id), option.text("label")) }),
        fields.record("resume") { resume -> resume.ofKind { kind -> resumes.read(kind, resume) } },
        fields.truthOrNull("revisable") ?: false,
        fields.recordOrNull("text") { text -> TextAnswer(text.text("label"), text.whole("maxLength")) },
    )

    private fun write(roll: Dice.Roll): Stored.Record =
        Stored.Record(mapOf("below" to Stored.Whole(roll.below), "value" to Stored.Whole(roll.value)))

    private fun readRoll(fields: Fields) = Dice.Roll(fields.whole("below"), fields.whole("value"))

    private fun write(dice: RngState): Stored.Record = Stored.Record(
        mapOf("a" to Stored.Whole(dice.a), "b" to Stored.Whole(dice.b), "c" to Stored.Whole(dice.c), "d" to Stored.Whole(dice.d)),
    )

    private fun readDice(fields: Fields) =
        RngState(fields.whole("a"), fields.whole("b"), fields.whole("c"), fields.whole("d"))
}
