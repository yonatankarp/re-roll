package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import kotlin.test.Test
import kotlin.test.assertEquals

// Each shipped spell the rules are tested with is read to the spell they test, compared through what it does.
class SpellsTest {
    @Test
    fun `fire bolt is a cantrip attack of a d10 of fire that grows a d10 a tier`() {
        // Given
        val expected = seen(FIRE_BOLT)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/fire-bolt"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ray of frost is a cantrip attack of a d8 of cold, its slow left off`() {
        // Given
        val expected = seen(RAY_OF_FROST)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/ray-of-frost"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guiding bolt opens its target to the next attack and adds a d6 a slot`() {
        // Given
        val expected = seen(GUIDING_BOLT)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/guiding-bolt"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `acid arrow leaves acid for the end of its target's turn and halves on a miss`() {
        // Given
        val expected = seen(ACID_ARROW)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/acid-arrow"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sacred flame is a dexterity save against a d8 of radiant that grows a d8 a tier`() {
        // Given
        val expected = seen(SACRED_FLAME)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/sacred-flame"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cure wounds heals a creature touched by two d8 and two more a slot`() {
        // Given
        val expected = seen(CURE_WOUNDS)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/cure-wounds"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing word heals with a bonus action from sixty feet`() {
        // Given
        val expected = seen(HEALING_WORD)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/healing-word"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile makes three darts of force and one more a slot`() {
        // Given
        val expected = seen(MAGIC_MISSILE)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/magic-missile"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless adds a d4 to attacks and saves of three allies held with concentration`() {
        // Given
        val expected = seen(BLESS)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/bless"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep makes the foes chosen in a sphere save or fall asleep`() {
        // Given
        val expected = seen(SLEEP)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/sleep"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield raises its caster's armor class by five as a reaction to a hit`() {
        // Given
        val expected = seen(SHIELD)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/shield"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `mage armor gives an unarmoured creature touched a base armor class of thirteen`() {
        // Given
        val expected = seen(MAGE_ARMOR)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/mage-armor"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid raises three allies' hit points by five, its higher slots left off`() {
        // Given
        val expected = seen(AID)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/aid"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lesser restoration ends a condition with a bonus action, its disease left off`() {
        // Given
        val expected = seen(LESSER_RESTORATION)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/lesser-restoration"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield of faith raises an ally's armor class by two while held`() {
        // Given
        val expected = seen(SHIELD_OF_FAITH)

        // When
        val actual = seen(shipped<SpellEntry>("srd52:spell/shield-of-faith"))

        // Then
        assertEquals(expected, actual)
    }
}
