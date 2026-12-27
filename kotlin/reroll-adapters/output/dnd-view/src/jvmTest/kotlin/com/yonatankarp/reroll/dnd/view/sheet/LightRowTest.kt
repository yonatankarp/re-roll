package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A lamp on the hero's sheet's Equipment: held burning outside a fight, it offers to be put out between a scene's
// choices, named as the rules name it; out, it offers nothing. The shipped words name no lamp, so its row reads its id.

private val A_LAMP = srdItem("lamp")
private val LAMPLIGHT = Glow.Shining(15, 30)

/** What the SRD's rules show with a lamp among their gear. */
private val A_VIEW_WITH_A_LAMP: DndView = DndView(
    (
        Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
            SrdItems.catalogue + mapOf(A_LAMP to Item("Lamp", Coins.of(50), null, sheds = LAMPLIGHT, fuel = Item.Fuel(srdItem("oil"), 6))),
        ) as? Rulebook.Result.Built
        )?.rulebook ?: error("The rules with a lamp are refused"),
    ShippedWords,
)

/** The lamp's light held burning, with [left] hours of oil. */
private fun aLampBurning(left: Int) = ActiveEffect(
    ActiveEffect.Source.of("light"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Lit(LAMPLIGHT, null, null, fuelLeft = left)),
    ActiveEffect.Lasts.UntilEnded,
)

class LightRowTest {
    @Test
    fun `the hero's lamp burning outside a fight offers to be put out, and out, or burning in a fight, it offers nothing`() {
        // Given
        val lamp = Actor.Inventory(listOf(A_LAMP), emptyList())
        val states = listOf(
            HOLLIS_CHOSEN.withHollis(effects = listOf(aLampBurning(4)), inventory = lamp),
            HOLLIS_CHOSEN.withHollis(inventory = lamp),
            THE_ROADSIDE.withHollis(effects = listOf(aLampBurning(4)), inventory = lamp),
        )
        val expected = listOf(Sheet.Answer(Option.Id("douse:player"), "Put out your Lamp", null), null, null)

        // When
        val actual = states.map { state ->
            A_VIEW_WITH_A_LAMP.party(state).first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Equipment" }
                .rows.first { it.label == A_LAMP.toString() }.answer
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead hero's lamp burning outside a fight offers nothing`() {
        // Given
        val lamp = Actor.Inventory(listOf(A_LAMP), emptyList())
        val dead = HOLLIS_CHOSEN.withHollis(effects = listOf(aLampBurning(4)), inventory = lamp)
            .apply(DndEvent.ExhaustedToDeath(ActorId.PLAYER))
        check(dead.actors.getValue(ActorId.PLAYER).effects.isNotEmpty()) { "The dead hero still holds its lamp burning" }

        // When
        val actual = A_VIEW_WITH_A_LAMP.party(dead).first { it.actor == ActorId.PLAYER }.sections.first { it.title == "Equipment" }
            .rows.first { it.label == A_LAMP.toString() }.answer

        // Then
        assertEquals(null, actual)
    }
}
