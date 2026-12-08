package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.aRulebookWithCompanions
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.save.run.StoredSaves
import kotlin.test.Test
import kotlin.test.assertEquals

// What a level asks from the whole of a class's lists, stored in a save and read back as it was: a spell learned for
// the story only, and a choice of melee masteries.
class StoryPicksSavedTest {
    private val storyteller = characterClass("test:class/storyteller", spellList = listOf(MAGE_HAND))

    private val saves =
        StoredSaves(DndRecords(aRulebookWithCompanions(classes = listOf(CLERIC, FIGHTER, ROGUE, WIZARD, storyteller))))

    @Test
    fun `a cantrip learned for the story and offered again reads back as it was`() {
        // Given
        val asked = LevelChoice(
            ActorId.PLAYER, listOf(spells(MAGE_HAND)), Level.of(1), CharacterClass.Choice.Cantrips(1),
            listOf(Pick.LearnedSpell(MAGE_HAND)),
        )
        val save = aSaveHolding(resumes = listOf(asked))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = saves.read(saves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of melee masteries reads back as melee`() {
        // Given
        val asked = LevelChoice(
            ActorId.PLAYER, emptyList(), Level.of(1), CharacterClass.Choice.WeaponMastery(2, melee = true),
            listOf(Pick.Mastery(srdItem("dagger"))),
        )
        val save = aSaveHolding(resumes = listOf(asked))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = saves.read(saves.write(save))

        // Then
        assertEquals(expected, actual)
    }
}
