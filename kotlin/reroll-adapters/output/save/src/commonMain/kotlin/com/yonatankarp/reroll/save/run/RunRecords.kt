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
        runEvents.read(kind, fields)?.let { Happened.OfRun(it) }
            ?: story.readEvent(kind, fields)?.let { Happened.OfStory(it) }
            ?: ToldRecords.read(kind, fields)?.let { Happened.OfSystem(Occurrence.Told(it)) }
            ?: events.read(kind, fields)?.let { Happened.OfSystem(Occurrence.Own(it)) }
    }

    private val runEvents = KindTable<RunEvent<S, F, R, E>>()
    private val runStarted = runEvents.kind(
        "runStarted",
        { event: RunEvent.RunStarted<S, F, R, E> -> listOf("state" to write(event.state)) },
    ) { fields -> RunEvent.RunStarted(fields.record("state", ::readState)) }
    private val diceRolled = runEvents.kind(
        "diceRolled",
        { event: RunEvent.DiceRolled -> listOf("rolls" to Stored.Listed(event.rolls.map(::write)), "dice" to write(event.dice)) },
    ) { fields -> RunEvent.DiceRolled(fields.list("rolls", Item.record(::readRoll)), fields.record("dice", ::readDice)) }
    private val framePushed = runEvents.kind(
        "framePushed",
        { event: RunEvent.FramePushed<F, R, E> -> listOf("frame" to write(event.frame)) },
    ) { fields -> RunEvent.FramePushed(fields.record("frame", ::readStacked)) }
    private val framePopped = runEvents.kind("framePopped") { RunEvent.FramePopped }

    private fun write(event: RunEvent<S, F, R, E>): Stored.Record = when (event) {
        is RunEvent.RunStarted -> runStarted.write(event)
        is RunEvent.DiceRolled -> diceRolled.write(event)
        is RunEvent.FramePushed -> framePushed.write(event)
        RunEvent.FramePopped -> framePopped.write(RunEvent.FramePopped)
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

    private val stackedKinds = KindTable<Stacked<F, R, E>>()
    private val waiting = stackedKinds.kind(
        "waiting",
        { stacked: Stacked.Waiting<F, R> -> listOf("decision" to write(stacked.decision)) },
    ) { fields -> Stacked.Waiting(fields.record("decision", ::readDecision)) }

    private fun write(stacked: Stacked<F, R, E>): Stored.Record = when (stacked) {
        is Stacked.Story -> story.write(stacked.frame)
        is Stacked.System -> frames.write(stacked.frame)
        is Stacked.Waiting -> waiting.write(stacked)
    }

    private fun readStacked(fields: Fields): Stacked<F, R, E> = fields.ofKind { kind ->
        stackedKinds.read(kind, fields)
            ?: story.readFrame(kind, fields)?.let { Stacked.Story(it) }
            ?: frames.read(kind, fields)?.let { Stacked.System(it) }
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
