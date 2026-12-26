package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.library.BookSections

/**
 * Everything one rule system brings to be installed, as one value so its parts cannot fall out of step: what it
 * declares ([definition]), how its content is read ([files]) and its parts of an adventure ([story]), and what each run
 * is played by, made from the content that run read and the sections of its books ([bound]). Implemented once for each rule system, where all of
 * its classes are known.
 */
interface InstalledSystem<S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume<F>, T : ContentEntry> {
    /** What the rule system declares, that an adventure's plugins are chosen against. */
    val definition: SystemDefinition

    /** How the rule system's content entries are read. */
    val files: SystemFiles<T>

    /** How the rule system's parts of an adventure are read. */
    val story: StoryFiles<E, P, C, N>

    /**
     * What a run of [adventure], the plugin [id], is played by, made from the [content] the run read and the books'
     * [sections] its entries name, or why it cannot be.
     */
    fun bound(id: PluginId, adventure: Adventure<E, P, C, N>, content: Content.Read<T, E, P, C, N>, sections: BookSections): Bound<S, C, N, F, E, P, V, R>
}
