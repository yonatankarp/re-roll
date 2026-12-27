package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

private val RING = SrdItems.ringOfProtection

/** Each rest the rules offer in [run] between a scene's choices: its id, its words, its effect and its small print. */
private fun restsIn(run: DndState) =
    THE_RULES.rests(run).map { listOf(it.option.id.value, it.option.label, it.effect, it.detail) }

/** Each action the rules offer in [run] between a scene's choices: its id, its words, its effect and whether it needs a rest. */
private fun actionsIn(run: DndState) =
    THE_RULES.sceneActions(run).map { listOf(it.option.id.value, it.option.label, it.effect, it.needsRest) }

/** The run [hours] after its last Long Rest ended. */
private fun DndState.restedLong(hours: Int): DndState = after(listOf(Occurrence.Own(DndEvent.RestFinished(Rest.Long, hours))))

// Between a scene's choices, outside a fight, the party may take a Short Rest or a Long Rest, which waits out the day
// since its last one, and the player may change its gear from the sheet, one change an item, attuning only where the
// scene leaves time to rest, and drink a potion while hurt.
class BetweenChoicesTest {
    @Test
    fun `outside a fight the party may take a short rest or a long rest each with what it does in small print`() {
        // Given
        val expected = listOf(
            listOf("short", "Short rest (1 hour)", DndEffect.ShortRest, "Spend Hit Dice to heal"),
            listOf("long", "Long rest (8 hours)", DndEffect.LongRest, "Restore HP, Hit Dice and spell slots"),
        )

        // When
        val actual = restsIn(aRunAs(SRD_FIGHTER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest less than a day after the last one first waits out the day`() {
        // Given
        val expected = listOf("Long rest (wait 16 hours, then 8)", "Long rest (wait 1 hour, then 8)", "Long rest (8 hours)")

        // When
        val actual = listOf(8, 23, 24).map { hours -> THE_RULES.rests(aRunAs(SRD_FIGHTER).restedLong(hours)).last().option.label }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight there is no rest and nothing to do between choices`() {
        // Given
        val skirmish = aSkirmish(aHero(SRD_FIGHTER, listOf(SrdItems.potionOfHealing)) { it.copy(hp = 4) })
        val expected = emptyList<Any>() to emptyList<Any>()

        // When
        val actual = restsIn(skirmish) to actionsIn(skirmish)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each item offers one change of gear, putting on before stowing, and attuning only where the party can rest`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withFound(listOf(SrdItems.scaleMail, SrdItems.longsword, RING), stowed = listOf(SrdItems.scaleMail, SrdItems.longsword))
        val expected = with(SrdItems) {
            listOf(
                listOf("equip:$longsword", "Equip Longsword", DndEffect.ChangeGear(GearChoice.Change.Equip(longsword, "Longsword")), false),
                listOf("stow:$shortbow", "Stow Shortbow", DndEffect.ChangeGear(GearChoice.Change.Stow(shortbow, "Shortbow")), false),
                listOf("stow:$chainMail", "Stow Chain Mail", DndEffect.ChangeGear(GearChoice.Change.Stow(chainMail, "Chain Mail")), false),
                listOf("stow:$shield", "Stow Shield", DndEffect.ChangeGear(GearChoice.Change.Stow(shield, "Shield")), false),
                listOf("equip:$scaleMail", "Equip Scale Mail", DndEffect.ChangeGear(GearChoice.Change.Equip(scaleMail, "Scale Mail")), false),
                listOf("attune:$RING", "Attune to Ring of Protection", DndEffect.ChangeGear(GearChoice.Change.Attune(RING, "Ring of Protection")), true),
            )
        }

        // When
        val actual = actionsIn(run)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a potion is offered to drink while hurt and not at full health`() {
        // Given
        val potion = SrdItems.potionOfHealing
        val run = aRunAs(SRD_WIZARD).withFound(listOf(potion, potion))
        val drink = listOf("drink:$potion", "Drink Potion of Healing", DndEffect.Drink(potion), false)
        val expected = listOf(drink) to emptyList<List<Any>>()

        // When
        val actual = actionsIn(run.withPlayerAt(hp = 3)).filter { it in listOf(drink) } to actionsIn(run).filter { it in listOf(drink) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before a character is chosen there is nothing to do between choices`() {
        // Given
        val expected = emptyList<List<Any>>()

        // When
        val actual = actionsIn(aNewRun())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a change of gear from the sheet changes it and asks nothing more`() {
        // Given
        val run = aRunAs(SRD_WIZARD).withFound(listOf(RING))
        val expected = listOf(Occurrence.Own(DndEvent.GearChanged(ActorId.PLAYER, emptyList(), listOf(RING)))) to emptyList<DndFrame>()

        // When
        val result = run.applying(DndEffect.ChangeGear(GearChoice.Change.Attune(RING, "Ring of Protection")))
        val actual = result.events to result.framesRun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest taken from a scene asks how the party rests and a long rest is taken at once`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = listOf(DndFrame.ShortRestStep(run.restStart())) to listOf(DndFrame.FinishRest(Rest.Long, run.restStart()))

        // When
        val actual = run.applying(DndEffect.ShortRest).framesRun() to run.applying(DndEffect.LongRest).framesRun()

        // Then
        assertEquals(expected, actual)
    }
}
