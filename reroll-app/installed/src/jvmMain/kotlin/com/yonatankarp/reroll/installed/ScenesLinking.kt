package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.library.BookSections
import java.util.concurrent.ConcurrentHashMap

/**
 * The sections of the books each scene links, for the DM: the headings [linked] gives it, each where [sections] holds
 * it now, in that order, each once, where it first comes; none that no book holds, or whose heading its file does not
 * print, nor a part's notes alone where another of them reads those too. Worked out the first time each scene is asked
 * for, then kept.
 */
internal fun scenesLinking(sections: BookSections, linked: (Scene.Id) -> List<String>): (Scene.Id) -> List<BookSection> {
    val kept = ConcurrentHashMap<Scene.Id, List<BookSection>>()
    return { scene ->
        kept.getOrPut(scene) {
            sections.resolveAll(linked(scene)).mapNotNull { at ->
                sections.heading(at)?.let { BookSection(at.substringBefore('/'), at.substringAfter('/'), it) }
            }
        }
    }
}
