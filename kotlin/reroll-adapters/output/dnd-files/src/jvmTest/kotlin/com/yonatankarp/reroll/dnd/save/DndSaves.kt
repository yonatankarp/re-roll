package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.save.run.StoredSaves
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState

/** A saved run of D&D. */
typealias DndSave = Save<DndState, DndFrame, DndResume, DndEffect, DndEvent>

/**
 * The content the saves here are read against: the SRD's pregens, classes, every species and backgrounds, and a class
 * asking for invocations.
 */
val THE_CONTENT: Rulebook = THE_RULEBOOK_WITH_INVOCATIONS

/** Saves of D&D runs over [THE_CONTENT], stored in no encoding. */
val dndSaves = StoredSaves(DndRecords(THE_CONTENT))

/**
 * A save of D&D whose run starts in [state], and whose log then holds each of [frames] pushed, each of [resumes] waited
 * on, each of [effects] applied by the story and each of [events], then the run started again in each of [restarts].
 * It says nothing a run could play, only what a save can hold.
 */
fun aSaveHolding(
    state: DndState = DndState(emptyList()),
    frames: List<DndFrame> = emptyList(),
    resumes: List<DndResume> = emptyList(),
    effects: List<DndEffect> = emptyList(),
    events: List<DndEvent> = emptyList(),
    restarts: List<DndState> = emptyList(),
): DndSave {
    val started = startedIn(state)
    val pushed: List<Stacked<DndFrame, DndResume, DndEffect>> = frames.map { Stacked.System(it) } +
        resumes.mapIndexed { index, resume ->
            Stacked.Waiting(Decision("asked-$index", ActorId.PLAYER, "What now?", listOf(Option(Option.Id("on"), "On")), resume))
        } +
        effects.map { Stacked.Story(StoryFrame.ApplyEffects(Effects(listOf(StoryEffect.System(it))))) }
    val happened: List<Happened<DndState, DndFrame, DndResume, DndEffect, DndEvent>> = listOf(started) +
        pushed.map { Happened.OfRun(RunEvent.FramePushed(it)) } +
        events.map { Happened.OfSystem(Occurrence.Own(it)) } + restarts.map(::startedIn)
    return Save(
        Save.Header(PluginId.of("dnd5.5e"), PluginId.of("goblin-ambush"), Seed("every-kind")),
        listOf(LogEntry(Input.Start(emptyMap()), happened)),
    )
}

private fun startedIn(state: DndState): Happened<DndState, DndFrame, DndResume, DndEffect, DndEvent> = Happened.OfRun(
    RunEvent.RunStarted(
        GameState(
            RngState(1, 2, 3, 4),
            emptyList(),
            StoryState(null, emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptySet(), emptySet(), null, null),
            state,
        ),
    ),
)

/** [save] stored and read back. */
fun storedAndRead(save: DndSave): SaveFormat.Read<DndState, DndFrame, DndResume, DndEffect, DndEvent> =
    dndSaves.read(dndSaves.write(save))
