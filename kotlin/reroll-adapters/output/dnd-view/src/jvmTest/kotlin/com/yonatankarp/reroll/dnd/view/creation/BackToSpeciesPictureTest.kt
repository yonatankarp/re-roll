package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.THE_RULES_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.SHIPPED_TEXTS
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Going back from the class's part to the species' part shows the initial again; going on shows the picture again.
class BackToSpeciesPictureTest {
    @Test
    fun `back on the species' part the hero shows its initial, and its picture again on the class's part`() {
        // Given
        val rules = THE_RULES_WITH_EVERY_SPECIES
        val first = Playing(aNewRun(rules), rules = rules, view = DndView(THE_RULEBOOK_WITH_EVERY_SPECIES, WordsOf(SHIPPED_NAMES, SHIPPED_TEXTS)))
        first.answer(requireNotNull(first.next()), "build")
        val sheet = (requireNotNull(first.next()).resume as MakeHero).sheet
        val pictures = mapOf<Pair<String, String?>, String>((sheet.characterClass.id.content.toString() to sheet.species.id.toString()) to "hero.webp")
        val expected = listOf(PicturePath.of("hero.webp"), null, PicturePath.of("hero.webp"))

        // When
        val actual = listOf(listOf("at:class"), listOf("at:class", "at:species"), listOf("at:class", "at:species", "at:class")).map { answers ->
            val view = DndView(THE_RULEBOOK_WITH_EVERY_SPECIES, WordsOf(SHIPPED_NAMES, SHIPPED_TEXTS, classPictures = pictures))
            val playing = Playing(aNewRun(rules), rules = rules, view = view)
            playing.answer(requireNotNull(playing.next()), "build")
            answers.forEach { playing.answer(requireNotNull(playing.next()), it) }
            view.creation(Pending.OfSystem(requireNotNull(playing.next())), playing.state)?.hero?.picture
        }

        // Then
        assertEquals(expected, actual)
    }
}
