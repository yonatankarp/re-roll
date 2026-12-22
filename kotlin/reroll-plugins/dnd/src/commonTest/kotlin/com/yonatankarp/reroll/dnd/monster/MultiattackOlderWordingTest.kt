package com.yonatankarp.reroll.dnd.monster

import kotlin.test.Test
import kotlin.test.assertEquals

// The older stat blocks' Multiattack sentences, which count the weapons each attack is made with.
class MultiattackOlderWordingTest {
    @Test
    fun `a count of attacks with a weapon named in the plural counts that attack`() {
        // Given: its count written as two, which the sentence's own count overrides
        val beast = aBeast(2, "Horn", "Stone", text = "Multiattack. The beast makes three attacks with its horns. Horn. x")
        val expected = mapOf(place(0) to List(3) { place(0) }, place(1) to listOf(place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `counts after a colon each count the attack they are made with`() {
        // Given
        val beast = aBeast(3, "Fang", "Talon", text = "Multiattack. The beast makes three attacks: one with its fang and two with its talons. x")
        val routine = listOf(place(0), place(1), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `attacks counted in times with each weapon are routines to choose between`() {
        // Given: its count written as two, which the sentence's own counts override
        val duelist = aBeast(
            2, "Sabre", "Throwing Axe",
            text = "Multiattack. The duelist attacks three times with her sabre, or twice with her throwing axes. x",
        )
        val expected = mapOf(place(0) to List(3) { place(0) }, place(1) to List(2) { place(1) })

        // When
        val actual = duelist.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon after or is the alternative to the one counted before it`() {
        // Given
        val beast = aBeast(
            2, "Gore", "Hoof", "Club",
            text = "Multiattack. The beast makes two attacks: one with its gore and one with its hoof or club. x",
        )
        val routine = listOf(place(0), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine, place(2) to listOf(place(0), place(2)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon after or her is the alternative and a name may begin with a sign`() {
        // Given
        val knight = aBeast(
            3, "+1 Lance", "+1 Flail", "Dirk",
            text = "Multiattack. The knight makes three attacks: two with her +1 lance and one with her +1 flail or her dirk. x",
        )
        val routine = listOf(place(0), place(0), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine, place(2) to listOf(place(0), place(0), place(2)))

        // When
        val actual = knight.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack only one of the attacks can be is made once`() {
        // Given
        val beast = aBeast(2, "Sting", text = "Multiattack. The beast makes two attacks, only one of which can be a sting attack. x")
        val expected = mapOf(place(0) to listOf(place(0)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack one of the attacks can be made with is made once`() {
        // Given
        val scout = aBeast(
            2, "Sling",
            text = "Multiattack. The scout makes two weapon attacks, one of which can be with its sling. x",
        )
        val expected = mapOf(place(0) to listOf(place(0)))

        // When
        val actual = scout.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a soft hyphen inside a name is read as nothing`() {
        // Given
        val beast = aBeast(2, "Slam", "Hailstone", text = "Multiattack. It makes two Slam or Hail\u00ADstone attacks. x")
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1), place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `multiattack in a sentence of its own is no heading`() {
        // Given: a trait naming its Multiattack before the heading
        val beast = aBeast(
            2, "Slam",
            text = "Frenzy. It uses Multiattack or Rush on its turn. Multiattack. It makes two Slam attacks. x",
        )
        val expected = mapOf(place(0) to listOf(place(0), place(0)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
