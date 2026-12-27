package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.Kinded
import com.yonatankarp.reroll.save.system.SystemRecords

/**
 * The D&D rules stored in a save and read back, in no encoding, for a run whose content is the [rulebook]: the state,
 * the steps the rules run, what their decisions ask about, what a story makes them do, and what happened. Content is written by its
 * id and found again in the rulebook as the save is read; an id it does not hold leaves the save unreadable there.
 */
class DndRecords(rulebook: Rulebook) : SystemRecords<DndState, DndFrame, DndResume, DndEffect, DndEvent> {
    override val system: PluginId = DndSystem(rulebook).definition.id

    private val builds = BuildRecords(rulebook)
    private val actors = ActorRecords(builds, rulebook)
    private val state = StateRecords(actors)
    private val events = EventRecords(actors, builds)
    private val sheets = SheetRecords(rulebook, builds)
    private val choices = TurnChoiceRecords(actors::item, rulebook)
    private val effects = EffectRecords(actors::item)
    private val frames = FrameRecords(rulebook, builds, sheets, choices, actors::item)
    private val resumes = ResumeRecords(rulebook, builds, sheets, frames, choices, actors::item)

    override fun writeState(state: DndState): Stored.Record = this.state.write(state)

    override fun readState(fields: Fields): DndState = state.read(fields)

    override fun writeFrame(frame: DndFrame): Kinded = frames.write(frame)

    override fun readFrame(name: String, fields: Fields): DndFrame? = frames.read(name, fields)

    override fun writeResume(resume: DndResume): Kinded = resumes.write(resume)

    override fun readResume(name: String, fields: Fields): DndResume? = resumes.read(name, fields)

    override fun writeEffect(effect: DndEffect): Kinded = effects.write(effect)

    override fun readEffect(name: String, fields: Fields): DndEffect? = effects.read(name, fields)

    override fun writeEvent(event: DndEvent): Kinded = events.write(event)

    override fun readEvent(name: String, fields: Fields): DndEvent? = events.read(name, fields)
}
