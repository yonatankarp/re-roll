package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.THAUMATURGY
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.system.aRulebookWithCompanions
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.SHIPPED_NAMES
import com.yonatankarp.reroll.dnd.view.WordsOf
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// A class whose first cantrip may be one the rules cast or one learned for the story only, on the hero's sheet.

/** A caster whose one cantrip at its first level is Fire Bolt, or Thaumaturgy or Mage Hand for the story only. */
private val STORYTELLER = characterClass(
    "test:class/storyteller",
    spellcasting = Ability.Intelligence,
    choices = mapOf(Level.of(1) to listOf(CharacterClass.Choice.Cantrips(1))),
    spellList = listOf(FIRE_BOLT, MAGE_HAND, THAUMATURGY),
)

class StoryPicksFoldedTest {
    @Test
    fun `cantrips learned for the story only fold below the one the rules cast`() {
        // Given
        val rulebook = aRulebookWithCompanions(classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD, STORYTELLER))
        val rules = DndSystem(rulebook)
        val playing = Playing(aNewRun(rules), rules = rules, view = DndView(rulebook, WordsOf(SHIPPED_NAMES)))
        playing.answer(requireNotNull(playing.next()), "build")
        playing.answer(requireNotNull(playing.next()), "class:${STORYTELLER.id}")
        playing.answer(requireNotNull(playing.next()), "at:skills")
        val skills = requireNotNull(playing.next())
        val expected = listOf(
            Triple("test:class/storyteller: a cantrip", false, listOf("pick:cantrips=srd52:spell/fire-bolt")),
            Triple(
                "More, for the story only", true,
                listOf("pick:cantrips=srd52:spell/thaumaturgy", "pick:cantrips=srd52:spell/mage-hand"),
            ),
        )

        // When
        val actual = DndView(rulebook, WordsOf(SHIPPED_NAMES)).creation(Pending.OfSystem(skills), playing.state)?.groups
            ?.map { group -> Triple(group.title, group.folded, group.choices.map { it.option.value }) }

        // Then
        assertEquals(expected, actual)
    }
}
