package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import kotlinx.serialization.json.JsonObject

/**
 * What a rule system supplies to have its runs saved as JSON and read back: its own state, frames, resumes, effects and
 * events, each written as the fields of a JSON object and read from them. A frame, resume, effect or event is written
 * with its name among its own class's kinds, which the save namespaces with the [system]'s id; reading one gives none
 * for a name the system does not know.
 */
interface SystemJson<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> {
    /** The rule system whose runs are saved, and whose id each of its kinds is namespaced with. */
    val system: PluginId

    fun writeState(state: S): JsonObject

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
