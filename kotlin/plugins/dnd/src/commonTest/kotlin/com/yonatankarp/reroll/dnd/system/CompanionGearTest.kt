package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.state.Actor
import kotlin.test.Test
import kotlin.test.assertEquals

// What a companion sets out with: its starting gear, carried, then its class's and its background's tools, each once,
// at its maximum Hit Points.
class CompanionGearTest {
    @Test
    fun `a rogue acolyte carries its gear, then thieves' tools and calligrapher's supplies`() {
        // Given
        val carried = listOf("rapier", "light-crossbow", "studded-leather-armor", "thieves-tools", "calligrapher-s-supplies")
        val expected = Actor.Inventory(carried.map(::srdItem), emptyList())

        // When
        val actual = theAllyMadeOn("comp-0").inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue criminal carries thieves' tools once, though its class and its background both give them`() {
        // Given
        val carried = listOf("rapier", "light-crossbow", "studded-leather-armor", "thieves-tools")
        val expected = Actor.Inventory(carried.map(::srdItem), emptyList())

        // When
        val actual = theAllyMadeOn("comp-32").inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard criminal carries no armour nor shield, and its background's thieves' tools`() {
        // Given
        val expected = Actor.Inventory(listOf("dagger", "light-crossbow", "thieves-tools").map(::srdItem), emptyList())

        // When
        val actual = theAllyMadeOn("comp-13").inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric soldier carries a shield beside scale mail, and a gaming set`() {
        // Given
        val carried = listOf("dagger", "light-crossbow", "scale-mail", "shield", "gaming-set")
        val expected = Actor.Inventory(carried.map(::srdItem), emptyList())

        // When
        val actual = theAllyMadeOn("comp-1").inventory

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard companion sets out at its maximum of 8 Hit Points`() {
        // Given
        val expected = 8

        // When
        val actual = theAllyMadeOn("comp-3").hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter companion sets out at its maximum of 12 Hit Points`() {
        // Given
        val expected = 12

        // When
        val actual = theAllyMadeOn("comp-21").hp

        // Then
        assertEquals(expected, actual)
    }
}
