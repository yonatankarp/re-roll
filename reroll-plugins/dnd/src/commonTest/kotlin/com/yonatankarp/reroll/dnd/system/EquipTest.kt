package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val PLAYER = ActorId.PLAYER

/** The fighter's find of scale mail, a longsword, a shield and a potion. */
private val ARMOURY = with(SrdItems) { listOf(scaleMail, longsword, shield, potionOfHealing) }

private fun answering(run: DndState, answer: String) =
    run.foundStep(ARMOURY).answered(Option.Id(answer))

class EquipTest {
    @Test
    fun `equipping a weapon takes it from the pack`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected =
            listOf(Occurrence.Own(DndEvent.GearChanged(PLAYER, listOf(SrdItems.scaleMail, SrdItems.shield))))

        // When
        val actual = run.running(answering(run, "equip:${SrdItems.longsword}")).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `equipping armour stows the armour worn`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected = listOf(
            Occurrence.Own(
                DndEvent.GearChanged(PLAYER, with(SrdItems) { listOf(longsword, shield, chainMail) }),
            ),
        )

        // When
        val actual = run.running(answering(run, "equip:${SrdItems.scaleMail}")).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `equipping armour over two suits worn stows both`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
            .withFound(listOf(SrdItems.scaleMail, SrdItems.leatherArmor), stowed = listOf(SrdItems.leatherArmor))
        val equip = DndFrame.Equip(SrdItems.leatherArmor, DndFrame.GearStep(0, Coins.None, emptyList()))
        val expected =
            listOf(Occurrence.Own(DndEvent.GearChanged(PLAYER, listOf(SrdItems.chainMail, SrdItems.scaleMail))))

        // When
        val actual = run.running(equip).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `equipping one of two daggers in the pack takes out one`() {
        // Given
        val found = with(SrdItems) { listOf(dagger, dagger, scaleMail, shield) }
        val run = aRunAs(SRD_FIGHTER).withFound(found, stowed = found)
        val equip = DndFrame.Equip(SrdItems.dagger, DndFrame.GearStep(3, Coins.None, found))
        val expected = listOf(
            Occurrence.Own(DndEvent.GearChanged(PLAYER, with(SrdItems) { listOf(dagger, scaleMail, shield) })),
        )

        // When
        val actual = run.running(equip).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after equipping the choice is asked again`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected = listOf(DndFrame.GearStep(1, Coins.None, ARMOURY))

        // When
        val actual = run.running(answering(run, "equip:${SrdItems.longsword}")).framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked again, what is put on is no longer offered`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val equipped = run.after(run.running(answering(run, "equip:${SrdItems.longsword}")).events)
        val expected = Question(
            "dnd5.5e:found:8:1",
            PLAYER,
            "Found: Scale Mail, Longsword, Shield, Potion of Healing.",
            listOf(
                Option(Option.Id("equip:${SrdItems.scaleMail}"), "Equip Scale Mail"),
                Option(Option.Id("done"), "Carry on"),
            ),
        )

        // When
        val actual = equipped.foundStep(ARMOURY, step = 1).question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `carrying on changes nothing and asks nothing more`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val expected = Pair(emptyList<Occurrence<DndEvent>>(), emptyList<DndFrame>())

        // When
        val result = run.running(answering(run, "done"))
        val actual = Pair(result.events, result.framesRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that names no gear on offer is refused`() {
        // Given
        val run = aRunAsHavingFound(SRD_FIGHTER, ARMOURY)
        val choice = run.foundStep(ARMOURY).resume
        val expected = "Not gear on offer: equip:${SrdItems.shield}"

        // When
        val actual =
            assertFailsWith<IllegalArgumentException> { choice.answered(Option.Id("equip:${SrdItems.shield}")) }.message

        // Then
        assertEquals(expected, actual)
    }
}
