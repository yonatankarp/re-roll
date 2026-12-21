package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER

private val DONE = Option(Option.Id("done"), "Done")

private fun equip(item: ContentId, name: String) = Option(Option.Id("equip:$item"), "Equip $name")

private fun stow(item: ContentId, name: String) = Option(Option.Id("stow:$item"), "Stow $name")

private val THE_FIGHTERS_STOWING = with(SrdItems) {
    listOf(
        stow(longsword, "Longsword"), stow(shortbow, "Shortbow"), stow(chainMail, "Chain Mail"), stow(shield, "Shield"),
    )
}

/** The fighter with scale mail and a dagger in the pack and a second shield at hand. */
private fun aFighterWithSpares(): DndState = aRunAs(SRD_FIGHTER)
    .withFound(with(SrdItems) { listOf(scaleMail, dagger, shield) }, stowed = listOf(SrdItems.scaleMail, SrdItems.dagger))

private fun DndState.changing(answer: String) = running(gearAtRestAsked().answered(Option.Id(answer)))

private fun gearChanged(vararg stowed: ContentId) = listOf(Occurrence.Own(DndEvent.GearChanged(PLAYER, stowed.toList())))

class GearAtRestTest {
    @Test
    fun `at rest everything worn can be stowed and what is in the pack put on, item by item`() {
        // Given
        val expected = Question(
            "dnd5.5e:gear:7:0",
            PLAYER,
            "Change your gear. You are attuned to 0 of 3 items.",
            THE_FIGHTERS_STOWING + equip(SrdItems.scaleMail, "Scale Mail") + equip(SrdItems.dagger, "Dagger") + DONE,
        )

        // When
        val actual = aFighterWithSpares().gearAtRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter as chosen can only stow`() {
        // Given
        val expected = Question("dnd5.5e:gear:4:0", PLAYER, "Change your gear. You are attuned to 0 of 3 items.", THE_FIGHTERS_STOWING + DONE)

        // When
        val actual = aRunAs(SRD_FIGHTER).gearAtRestAsked().question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `armour the wizard is not trained with is not offered`() {
        // Given
        val leather = listOf(SrdItems.leatherArmor)
        val run = aRunAs(SRD_WIZARD).withFound(leather, stowed = leather)
        val expected = listOf(stow(SrdItems.dagger, "Dagger"), stow(SrdItems.shortbow, "Shortbow"), DONE)

        // When
        val actual = run.gearAtRestAsked().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon with a copy in the pack and one at hand can be put on and stowed`() {
        // Given
        val run = aRunAs(SRD_ROGUE).withFound(listOf(SrdItems.dagger, SrdItems.dagger), stowed = listOf(SrdItems.dagger))
        val expected = with(SrdItems) {
            listOf(
                stow(shortsword, "Shortsword"), stow(shortbow, "Shortbow"), stow(leatherArmor, "Leather Armor"),
                equip(dagger, "Dagger"), stow(dagger, "Dagger"), DONE,
            )
        }

        // When
        val actual = run.gearAtRestAsked().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stowing puts what is at hand in the pack, after what is there`() {
        // Given
        val expected = with(SrdItems) { gearChanged(scaleMail, dagger, longsword) }

        // When
        val actual = aFighterWithSpares().changing("stow:${SrdItems.longsword}").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stowing a second copy puts it in the pack beside the first`() {
        // Given
        val run = aRunAs(SRD_ROGUE).withFound(listOf(SrdItems.dagger, SrdItems.dagger), stowed = listOf(SrdItems.dagger))
        val expected = gearChanged(SrdItems.dagger, SrdItems.dagger)

        // When
        val actual = run.changing("stow:${SrdItems.dagger}").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `putting on armour at rest stows the armour worn`() {
        // Given
        val expected = gearChanged(SrdItems.dagger, SrdItems.chainMail)

        // When
        val actual = aFighterWithSpares().changing("equip:${SrdItems.scaleMail}").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a change at rest the choice is asked again`() {
        // Given
        val expected = listOf(DndFrame.GearAtRest(1))

        // When
        val actual = aFighterWithSpares().changing("equip:${SrdItems.dagger}").framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `done changes nothing and asks nothing more`() {
        // Given
        val expected = Pair(emptyList<Occurrence<DndEvent>>(), emptyList<DndFrame>())

        // When
        val result = aFighterWithSpares().changing("done")
        val actual = Pair(result.events, result.framesRun())

        // Then
        assertEquals(expected, actual)
    }
}
