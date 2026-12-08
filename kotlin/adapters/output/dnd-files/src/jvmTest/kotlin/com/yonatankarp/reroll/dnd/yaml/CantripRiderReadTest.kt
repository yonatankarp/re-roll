package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A cantrip rider plays its damage bonus and its range for each level of a class, as Agonizing Blast and Eldritch Spear
// add them; a rider on a hit, as Repelling Blast's push, a class's list and a flat range are told, and the rider then
// plays nothing. Numbers are worked out for ACreature, with 7 levels in every class and Charisma 10.

/** What a feature whose one passive is the cantrip rider [rider] reads to, and what is told of it. */
private fun aRider(rider: String) =
    aFeatureWithPassives("{ kind: cantripRider, $rider }").let { it.notPlayed to it.passives.map(::seen) }

class CantripRiderReadTest {
    @Test
    fun `agonizing blast adds the charisma modifier to the cantrip's damage`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("cantrip rider" to (0 to null))

        // When
        val actual = aRider("damage: { base: 0, add: [{ kind: abilityMod, ability: cha }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch spear adds 30 feet of range for each warlock level`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("cantrip rider" to (null to 210))

        // When
        val actual = aRider("rangePerLevel: { class: srd52:class/warlock, feet: 30 }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider only on cantrips that attack plays as any other, as only those are ridden`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf("cantrip rider" to (0 to null))

        // When
        val actual = aRider("attackOnly: true, damage: { base: 0, add: [{ kind: abilityMod, ability: cha }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push on a hit is told, and the rider, adding nothing else, is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.onHit", "onHit"), NotPlayedYet("passives.0", "cantripRider")) to emptyList<Any>()

        // When
        val actual = aRider("attackOnly: true, onHit: [{ kind: forcedMove, feet: 10, direction: away, maxSize: large }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider kept to one class's cantrips is told and plays nothing`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0.list", "list")) to emptyList<Any>()

        // When
        val actual = aRider("list: srd52:class/warlock, damage: { base: 0, add: [{ kind: abilityMod, ability: cha }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider adding nothing is told whole`() {
        // Given
        val expected = listOf(NotPlayedYet("passives.0", "cantripRider")) to emptyList<Any>()

        // When
        val actual = aRider("attackOnly: false")

        // Then
        assertEquals(expected, actual)
    }
}
