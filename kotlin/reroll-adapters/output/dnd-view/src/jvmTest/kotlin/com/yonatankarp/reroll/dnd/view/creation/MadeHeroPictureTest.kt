package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.THE_RULES_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.SHIPPED_TEXTS
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero built by hand: on the species' part it keeps its initial, from the class's part on it is pictured as the
// content shows a hero of its class and species; each class's card is pictured by the class's own picture.
class MadeHeroPictureTest {
    private val rulebook = THE_RULEBOOK_WITH_EVERY_SPECIES
    private val classes: Map<Pair<String, String?>, String> = rulebook.classes.associate { (it.id.content.toString() to null) to "c/${it.id.content.name}.webp" }

    private fun steps(pictures: Map<Pair<String, String?>, String>, vararg answers: String): Pair<DndView, Playing> {
        val view = DndView(rulebook, WordsOf(SHIPPED_NAMES, SHIPPED_TEXTS, classPictures = pictures))
        val playing = Playing(aNewRun(THE_RULES_WITH_EVERY_SPECIES), rules = THE_RULES_WITH_EVERY_SPECIES, view = view)
        playing.answer(requireNotNull(playing.next()), "build")
        answers.forEach { playing.answer(requireNotNull(playing.next()), it) }
        return view to playing
    }

    private fun Decision<DndFrame, DndResume>.sheet() = (resume as MakeHero).sheet

    @Test
    fun `the hero keeps its initial on the species' part and is pictured by its class and species from the class's part on`() {
        // Given
        val (_, first) = steps(emptyMap())
        val sheet = requireNotNull(first.next()).sheet()
        val pictures = mapOf<Pair<String, String?>, String>((sheet.characterClass.id.content.toString() to sheet.species.id.toString()) to "hero.webp")
        val expected = listOf(null, PicturePath.of("hero.webp"))

        // When
        val actual = listOf(steps(pictures), steps(pictures, "at:class")).map { (view, playing) ->
            view.creation(Pending.OfSystem(requireNotNull(playing.next())), playing.state)?.hero?.picture
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class's card is pictured by its class's own picture, with no species asked`() {
        // Given
        val expected = rulebook.classes.map { PicturePath.of("c/${it.id.content.name}.webp") }

        // When
        val (view, playing) = steps(classes, "at:class")
        val cards = view.creation(Pending.OfSystem(requireNotNull(playing.next())), playing.state)?.groups.orEmpty().flatMap { it.choices }
        val actual = cards.filter { it.option.value.startsWith("class:") }.map { it.picture }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no class pictures in the content the hero and the class cards show none`() {
        // Given
        val expected = emptySet<PicturePath>()

        // When
        val (view, playing) = steps(emptyMap(), "at:class")
        val creation = view.creation(Pending.OfSystem(requireNotNull(playing.next())), playing.state)
        val actual = (creation?.groups.orEmpty().flatMap { it.choices }.map { it.picture } + creation?.hero?.picture).filterNotNull().toSet()

        // Then
        assertEquals(expected, actual)
    }
}
