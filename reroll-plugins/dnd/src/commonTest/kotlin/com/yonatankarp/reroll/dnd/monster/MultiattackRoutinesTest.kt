package com.yonatankarp.reroll.dnd.monster

import kotlin.test.Test
import kotlin.test.assertEquals

class MultiattackRoutinesTest {
    @Test
    fun `one bite and three claws are the same four attacks whichever is chosen`() {
        // Given
        val routine = listOf(place(0), place(1), place(1), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = SrdMonsters.xorn.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranged copy of an attack repeats as the attack does`() {
        // Given: the guard uses Javelin or Longsword in any combination, and the Javelin is printed twice, the second
        // time for throwing
        val expected = mapOf(
            place(0) to listOf(place(0), place(0)),
            place(1) to listOf(place(1), place(1)),
            place(2) to listOf(place(2), place(2)),
        )

        // When
        val actual = SrdMonsters.guardCaptain.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an or between counts offers another routine to choose instead`() {
        // Given
        val dragon = aBeast(
            2, "Claws", "Tail", "Hurl Flame",
            text = "Multiattack (Dragon Form Only). It makes one Claws attack and one Tail attack, or it makes two " +
                "Hurl Flame attacks. Claws.",
        )
        val expected = mapOf(
            place(0) to listOf(place(0), place(1)),
            place(1) to listOf(place(0), place(1)),
            place(2) to listOf(place(2), place(2)),
        )

        // When
        val actual = dragon.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with more counted than the multiattack makes an attack named beside them is made once after them`() {
        // Given
        val beast = aBeast(
            3, "Bite", "Claw", "Sting",
            text = "Multiattack. The beast makes two Bite attacks and two Claw attacks, using Sting too.",
        )
        val routine = listOf(place(0), place(0), place(1), place(1), place(2))
        val expected = mapOf(place(0) to routine, place(1) to routine, place(2) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no room left an attack used beside the counted ones is made once after them`() {
        // Given: the vampire's shape, its Bite an attack here
        val beast = aBeast(
            2, "Grave Strike", "Bite",
            text = "Multiattack. The vampire makes two Grave Strike attacks and uses Bite.",
        )
        val routine = listOf(place(0), place(0), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `six of an attack are counted`() {
        // Given
        val beast = aBeast(
            3, "Bite", "Claw",
            text = "Multiattack. The beast makes one Bite attack and six Claw attacks.",
        )
        val routine = listOf(place(0)) + List(6) { place(1) }
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `counts and names are read in any case`() {
        // Given
        val beast = aBeast(
            4, "Bite", "Claw",
            text = "Multiattack. The beast makes one BITE attack and Two Claw attacks.",
        )
        val routine = listOf(place(0), place(1), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name is read only as a whole word`() {
        // Given
        val beast = aBeast(
            2, "Rend", "Bite",
            text = "Multiattack. The beast makes two Rending attacks and one Backbite attack.",
        )
        val expected = mapOf(place(0) to listOf(place(0)), place(1) to listOf(place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name ending in a sign is never read as a word`() {
        // Given
        val beast = aBeast(
            2, "Claw (+1)", "Bite",
            text = "Multiattack. The beast makes one Claw (+1) attack and one Bite attack.",
        )
        val expected = mapOf(place(0) to listOf(place(0)), place(1) to listOf(place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an or between counts offers another routine even when capitalised`() {
        // Given
        val beast = aBeast(2, "Bite", "Claw", text = "Multiattack. It makes two Bite attacks, Or Two Claw attacks. x")
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1), place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an or between counts offers another routine without a comma before it`() {
        // Given
        val beast = aBeast(2, "Bite", "Claw", text = "Multiattack. It makes one Bite attack or two Claw attacks. x")
        val expected = mapOf(place(0) to listOf(place(0)), place(1) to listOf(place(1), place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the other attacks named fill the room in turn from the chosen one`() {
        // Given
        val beast = aBeast(
            4, "Bite", "Claw", "Sting", "Tail",
            text = "Multiattack. It makes one Bite attack and uses Claw, Sting or Tail for the others. x",
        )
        val expected = mapOf(
            place(0) to listOf(place(0), place(1), place(2), place(3)),
            place(1) to listOf(place(0), place(1), place(2), place(3)),
            place(2) to listOf(place(0), place(2), place(3), place(1)),
            place(3) to listOf(place(0), place(3), place(1), place(2)),
        )

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack named in two routines takes the first`() {
        // Given
        val beast = aBeast(
            2, "Bite", "Claw",
            text = "Multiattack. It makes one Bite attack and one Claw attack, or two Bite attacks. x",
        )
        val routine = listOf(place(0), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an alternative to one counted attack is made in its place`() {
        // Given
        val beast = aBeast(
            2, "Fang", "Claw", "Barb",
            text = "Multiattack. The beast makes one Fang or Barb attack and one Claw attack.",
        )
        val counted = listOf(place(0), place(1))
        val expected = mapOf(place(0) to counted, place(1) to counted, place(2) to listOf(place(2), place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the counted attack is the one the count names even when its alternative is printed first`() {
        // Given
        val beast = aBeast(
            2, "Barb", "Claw", "Fang",
            text = "Multiattack. The beast makes one Fang or Barb attack and one Claw attack.",
        )
        val counted = listOf(place(1), place(2))
        val expected = mapOf(place(0) to listOf(place(1), place(0)), place(1) to counted, place(2) to counted)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an alternative to the last counted attack is made in its place after the others`() {
        // Given
        val captain = aBeast(
            3, "Sabre", "Lash", "Sling",
            text = "Multiattack. The captain makes two Sabre attacks and one Lash or Sling attack.",
        )
        val counted = listOf(place(0), place(0), place(1))
        val expected = mapOf(
            place(0) to counted,
            place(1) to counted,
            place(2) to listOf(place(0), place(0), place(2)),
        )

        // When
        val actual = captain.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an alternative sharing the count is made as often as the count`() {
        // Given
        val bugbear = aBeast(
            2, "Javelin", "Morningstar",
            text = "Multiattack. The bugbear makes two Javelin or Morningstar attacks.",
        )
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1), place(1)))

        // When
        val actual = bugbear.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each of a list of alternatives sharing the count is made as often as the count`() {
        // Given
        val hunter = aBeast(
            2, "Fang", "Spear", "Sling",
            text = "Multiattack. The hunter makes two Fang, Spear, or Sling attacks.",
        )
        val expected = mapOf(
            place(0) to listOf(place(0), place(0)),
            place(1) to listOf(place(1), place(1)),
            place(2) to listOf(place(2), place(2)),
        )

        // When
        val actual = hunter.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
