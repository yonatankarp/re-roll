package com.yonatankarp.reroll.save.system

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored

/**
 * What a rule system supplies to have its runs saved and read back, in no encoding: its own state, frames, resumes,
 * effects and events, each written as a stored record and read from its fields. A frame, resume, effect or event is
 * written with its name among its own class's kinds, which the save namespaces with the [system]'s id; reading one
 * gives none for a name the system does not know, which the save refuses as of an unknown kind.
 */
interface SystemRecords<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> {
    /** The rule system whose runs are saved, and whose id each of its kinds is namespaced with. */
    val system: PluginId

    fun writeState(state: S): Stored.Record

    fun readState(fields: Fields): S

    fun writeFrame(frame: F): Kinded

    fun readFrame(name: String, fields: Fields): F?

    fun writeResume(resume: R): Kinded

    fun readResume(name: String, fields: Fields): R?

    fun writeEffect(effect: E): Kinded

    fun readEffect(name: String, fields: Fields): E?

    fun writeEvent(event: V): Kinded

    fun readEvent(name: String, fields: Fields): V?
}
