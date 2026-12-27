package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericThenFighter
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.dnd.view.withHollis
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero of two classes with no portrait of their own is shown by the picture of their first class and species.
class MulticlassSheetPictureTest {
    @Test
    fun `a hero of two classes is shown by their first class's picture`() {
        // Given
        val build = clericThenFighter().built()
        val species: String? = build.species.id.toString()
        val pictures = build.levels.map { it.characterClass.id.content }.distinct().associate { (it.toString() to species) to "${it.name}.webp" }
        val expected = PicturePath.of("${build.levels.first().characterClass.id.content.name}.webp")

        // When
        val actual = DndView(SRD_RULEBOOK, WordsOf(SHIPPED_NAMES, classPictures = pictures)).party(HOLLIS_CHOSEN.withHollis(build = build)).single().picture

        // Then
        assertEquals(expected, actual)
    }
}
