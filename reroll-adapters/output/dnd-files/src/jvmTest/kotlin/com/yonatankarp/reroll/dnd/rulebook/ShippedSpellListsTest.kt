package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.StorySpell
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

class ShippedSpellListsTest {
    private val warlock = requireNotNull(goblinAmbushRulebook.characterClass(WARLOCK.id))

    private fun story(id: String, level: Int, acts: Boolean) = StorySpell(Spell.Id(requireNotNull(ContentId.parse(id))), Spell.Level.of(level), acts)

    @Test
    fun `a spell list holds every spell the content lists for the class`() {
        // Given
        val expected = 72

        // When
        val actual = warlock.spellList.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell the rules don't cast stays on the list for the story, acting or only telling`() {
        // Given
        val expected = listOf(
            story("srd52:spell/astral-projection", 9, acts = false),
            story("srd52:spell/banishment", 4, acts = true),
            story("srd52:spell/comprehend-languages", 1, acts = true),
        )

        // When
        val actual = warlock.spellList.filterIsInstance<StorySpell>().take(3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells of a list the rules cast are those they play`() {
        // Given
        val expected = listOf(
            "srd52:spell/bane", "srd52:spell/befuddlement", "srd52:spell/blight", "srd52:spell/charm-monster", "srd52:spell/charm-person", "srd52:spell/chill-touch", "srd52:spell/circle-of-death", "srd52:spell/darkness",
            "srd52:spell/eldritch-blast", "srd52:spell/hellish-rebuke", "srd52:spell/hex", "srd52:spell/hideous-laughter", "srd52:spell/hold-monster",
            "srd52:spell/hold-person", "srd52:spell/poison-spray",
        )

        // When
        val actual = warlock.spellList.mapNotNull { listed ->
            when (listed) {
                is Spell -> listed.id.toString()
                is StorySpell -> null
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Feather Fall slows a fall, yet with its falling trigger told it is never cast, so its spell entry doesn't act`() {
        // Given
        val expected = story("srd52:spell/feather-fall", 1, acts = false)
        val wizard = requireNotNull(goblinAmbushRulebook.characterClass(WIZARD.id))

        // When
        val actual = wizard.spellList.single { it.id == expected.id }

        // Then
        assertEquals(expected, actual)
    }
}
