package com.yonatankarp.reroll.dnd.monster

import kotlin.test.Test
import kotlin.test.assertEquals

// The sentences after a Multiattack's own that go on with it: an attack it also makes, or one it can make in place of
// some of its attacks.
class MultiattackGoingOnTest {
    @Test
    fun `an attack that can replace one attack is made in place of the routine's last`() {
        // Given: the roc's shape
        val roc = aBeast(2, "Beak", "Talons", text = "Multiattack. The roc makes two Beak attacks. It can replace one attack with a Talons attack. Beak. x")
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(0), place(1)))

        // When
        val actual = roc.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that can replace two attacks is made in place of the routine's last two`() {
        // Given
        val beast = aBeast(3, "Claw", "Tail", text = "Multiattack. The beast makes three Claw attacks. It can replace two attacks with a Tail attack. x")
        val expected = mapOf(
            place(0) to listOf(place(0), place(0), place(0)),
            place(1) to listOf(place(0), place(1), place(1)),
        )

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that can replace any attack is made in place of each`() {
        // Given
        val beast = aBeast(
            3, "Claw", "Tail", "Spit",
            text = "Multiattack. It makes two Claw attacks and one Tail attack. It can replace any attack with a Spit attack. x",
        )
        val routine = listOf(place(0), place(0), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine, place(2) to List(3) { place(2) })

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that can replace the one named is made in place of one`() {
        // Given
        val beast = aBeast(2, "Bite", "Claw", "Sting", text = "Multiattack. It makes one Bite attack and one Claw attack. It can replace the Claw attack with a Sting attack. x")
        val routine = listOf(place(0), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine, place(2) to listOf(place(0), place(2)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack one of the attacks can be replaced by is made in place of the last`() {
        // Given
        val guard = aBeast(
            3, "Spear", "Sling",
            text = "Multiattack. The guard makes three Spear attacks. One of the attacks can be replaced by a Sling attack. x",
        )
        val expected = mapOf(
            place(0) to List(3) { place(0) },
            place(1) to listOf(place(0), place(0), place(1)),
        )

        // When
        val actual = guard.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that can replace one of a routine using either attack replaces the first's last`() {
        // Given: the werewolf's shape
        val werewolf = aBeast(
            2, "Bite", "Scratch", "Longbow",
            text = "Multiattack. It makes two attacks, using Scratch or Longbow in any combination. It can replace one attack with a Bite attack. x",
        )
        val expected = mapOf(
            place(0) to listOf(place(1), place(0)),
            place(1) to listOf(place(1), place(1)),
            place(2) to listOf(place(2), place(2)),
        )

        // When
        val actual = werewolf.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack that can replace one attack replaces one of the first routine`() {
        // Given
        val beast = aBeast(
            2, "Claw", "Spit", "Bite",
            text = "Multiattack. It makes two Claw attacks, or it makes two Spit attacks. It can replace one attack with a Bite attack. x",
        )
        val expected = mapOf(
            place(0) to listOf(place(0), place(0)),
            place(1) to listOf(place(1), place(1)),
            place(2) to listOf(place(0), place(2)),
        )

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack a routine names already is not made in place of another`() {
        // Given: Bite is counted, and replacing a Claw by it makes no routine of Bites
        val beast = aBeast(3, "Bite", "Claw", text = "Multiattack. It makes one Bite attack and two Claw attacks. It can replace one attack with a Bite attack. x")
        val routine = listOf(place(0), place(1), place(1))
        val expected = mapOf(place(0) to routine, place(1) to routine)

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack the multiattack also makes joins the routine`() {
        // Given: its first sentence naming no attack
        val beast = aBeast(2, "Lash", text = "Multiattack. The beast uses Howl, if it can. It also makes two Lash attacks. Lash. x")
        val expected = mapOf(place(0) to listOf(place(0), place(0)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sentence after the multiattack's that does not go on with it is not read`() {
        // Given
        val beast = aBeast(2, "Bite", "Claw", text = "Multiattack. It makes two Bite attacks. Claws can replace one attack with a Claw attack. x")
        val expected = mapOf(place(0) to listOf(place(0), place(0)), place(1) to listOf(place(1)))

        // When
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
