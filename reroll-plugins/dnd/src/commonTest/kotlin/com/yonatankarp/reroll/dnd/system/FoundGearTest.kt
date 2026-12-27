package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

private val CARRY_ON = Option(Option.Id("done"), "Carry on")

private fun equip(item: ContentId, name: String) = Option(Option.Id("equip:$item"), "Equip $name")

/** The fighter's find of scale mail, a longsword, a shield and a potion. */
private val ARMOURY = with(SrdItems) { listOf(scaleMail, longsword, shield, potionOfHealing) }

class FoundGearTest {
    @Test
    fun `the fighter is offered the found gear it can use, in the order it first came by each`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected = Question(
            "dnd5.5e:found:8:0",
            PLAYER,
            "Found: Scale Mail, Longsword, Shield, Potion of Healing.",
            listOf(equip(SrdItems.longsword, "Longsword"), equip(SrdItems.scaleMail, "Scale Mail"), CARRY_ON),
        )

        // When
        val actual = run.foundStep(ARMOURY).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second suit of the armour worn is not offered`() {
        // Given
        val found = listOf(SrdItems.chainMail)
        val run = aRunAsHavingFound(SRD_FIGHTER, found)
        val expected = Question("dnd5.5e:found:5:0", PLAYER, "Found: Chain Mail.", listOf(CARRY_ON))

        // When
        val actual = run.foundStep(found).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the gold found is told first`() {
        // Given
        val found = listOf(SrdItems.leatherArmor, SrdItems.dagger)
        val run = aRunAsHavingFound(SRD_FIGHTER, found)
        val expected = Question(
            "dnd5.5e:found:6:0",
            PLAYER,
            "Found: 30 gp, Leather Armor, Dagger.",
            listOf(equip(SrdItems.leatherArmor, "Leather Armor"), equip(SrdItems.dagger, "Dagger"), CARRY_ON),
        )

        // When
        val actual = run.foundStep(found, gold(30)).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the road's scroll is told but there is nothing to put on`() {
        // Given
        val found = listOf(SrdItems.scrollOfMagicMissile)
        val run = aRunAsHavingFound(SRD_FIGHTER, found)
        val expected =
            Question("dnd5.5e:found:5:0", PLAYER, "Found: 12 gp, Spell Scroll (Magic Missile).", listOf(CARRY_ON))

        // When
        val actual = run.foundStep(found, gold(12)).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `finding nothing is told as nothing of value`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = Question("dnd5.5e:found:4:0", PLAYER, "Found: nothing of value.", listOf(CARRY_ON))

        // When
        val actual = run.foundStep(emptyList()).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ring is carried with nothing to choose, since attuning to it is not played`() {
        // Given
        val found = listOf(SrdItems.ringOfProtection)
        val run = aRunAsHavingFound(SRD_FIGHTER, found)
        val expected = listOf(CARRY_ON)

        // When
        val actual = run.foundStep(found).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard, trained with no armour, is offered only the weapon`() {
        // Given
        val found = with(SrdItems) { listOf(leatherArmor, shield, dagger) }
        val run = aRunAsHavingFound(SRD_WIZARD, found)
        val expected = listOf(equip(SrdItems.dagger, "Dagger"), CARRY_ON)

        // When
        val actual = run.foundStep(found).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue is offered neither medium armour nor a shield`() {
        // Given
        val found = with(SrdItems) { listOf(scaleMail, shield, longsword) }
        val run = aRunAsHavingFound(SRD_ROGUE, found)
        val expected = listOf(equip(SrdItems.longsword, "Longsword"), CARRY_ON)

        // When
        val actual = run.foundStep(found).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric is offered neither heavy armour nor a second shield`() {
        // Given
        val found = with(SrdItems) { listOf(chainMail, shield) }
        val run = aRunAsHavingFound(SRD_CLERIC, found)
        val expected = listOf(CARRY_ON)

        // When
        val actual = run.foundStep(found).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear found but already put on is not offered again`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withFound(listOf(SrdItems.dagger))
        val expected = listOf(CARRY_ON)

        // When
        val actual = run.foundStep(listOf(SrdItems.dagger)).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two daggers in the pack are offered once`() {
        // Given
        val found = with(SrdItems) { listOf(dagger, dagger) }
        val run = aRunAs(SRD_FIGHTER).withFound(found, stowed = found)
        val expected = listOf(equip(SrdItems.dagger, "Dagger"), CARRY_ON)

        // When
        val actual = run.foundStep(found).options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gear in the pack from an earlier find is not offered with a new one`() {
        // Given
        val earlier = listOf(SrdItems.dagger, SrdItems.scaleMail)
        val run = aRunAs(SRD_FIGHTER).withFound(earlier, stowed = earlier)
        val expected = listOf(equip(SrdItems.scaleMail, "Scale Mail"), CARRY_ON)

        // When
        val actual = run.foundStep(listOf(SrdItems.scaleMail)).options

        // Then
        assertEquals(expected, actual)
    }
}
