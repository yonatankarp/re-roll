package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_COMPANIONS
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FIGHTER_PORTRAIT = "books/assets/a-book/fighter.webp"

// The ready heroes behind the ways in: a pregen's card carries the portrait the content shows it by, and none where the
// content has none for it, whether behind the ways in or, where no hero can be built, on its own; a hero of a class is
// pictured by its class alone.
class ReadyHeroPortraitTest {
    private val choice = ChooseCharacter(listOf(SRD_FIGHTER), listOf(CLERIC))
    private val asked = Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:chooseCharacter", ActorId.PLAYER, "Choose", choice.options, choice))

    private fun readyHeroesWith(portraits: Map<String, String>) =
        requireNotNull(DndView(THE_RULEBOOK_WITH_COMPANIONS, WordsOf(SHIPPED_NAMES, portraits = portraits)).creation(asked, aNewRun())).doors.first().choices

    @Test
    fun `a pregen's card carries its portrait, and the ready hero of a class none`() {
        // Given
        val expected = listOf("srd52:pregen/fighter" to PicturePath.of(FIGHTER_PORTRAIT), "ready:srd52:class/cleric" to null)

        // When
        val actual = readyHeroesWith(mapOf("srd52:pregen/fighter" to FIGHTER_PORTRAIT)).map { it.option.value to it.picture }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no portrait for the pregen, or another's only, its card has none`() {
        // Given
        val expected = listOf(listOf(null, null), listOf(null, null))

        // When
        val actual = listOf(emptyMap(), mapOf("srd52:pregen/rogue" to FIGHTER_PORTRAIT)).map { portraits -> readyHeroesWith(portraits).map { it.picture } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where no hero can be built, the pregen's card on its own carries its portrait`() {
        // Given
        val alone = ChooseCharacter(listOf(SRD_FIGHTER))
        val asked = Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:chooseCharacter", ActorId.PLAYER, "Choose", alone.options, alone))
        val view = DndView(THE_RULEBOOK_WITH_COMPANIONS, WordsOf(SHIPPED_NAMES, portraits = mapOf("srd52:pregen/fighter" to FIGHTER_PORTRAIT)))
        val expected = listOf(PicturePath.of(FIGHTER_PORTRAIT))

        // When
        val actual = view.creation(asked, aNewRun())?.choices.orEmpty().map { it.picture }

        // Then
        assertEquals(expected, actual)
    }
}
