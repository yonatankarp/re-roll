package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// As a fight starts, Alert's question: keeping the hero's place, then a swap with each ally, named as the party is.

/** An ally [id] of the party playing [build], none for one that plays no pregen's character. */
private fun anAlly(id: ActorId, build: CharacterBuild?): Actor {
    val hero = HOLLIS_CHOSEN.player
    return Actor(
        id, Actor.Side.Party, hero.hp, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), hero.budget,
        emptyList(), Actor.Spent.Nothing, hero.inventory, build, false, null,
    )
}

class AskedAtFightStartTest {
    @Test
    fun `alert offers keeping the hero's place, then a swap with each ally by the name it goes by`() {
        // Given: the first ally plays the rogue pregen, Nell Tanner; the second no pregen's hero, so goes by its id
        val rogue = ActorId("companion-1")
        val stranger = ActorId("companion-2")
        val party = DndState(
            listOf(HOLLIS_CHOSEN.player, anAlly(rogue, aRunAs(SRD_ROGUE).player.build), anAlly(stranger, build = null)),
        )
        val swap = InitiativeSwap(ActorId.PLAYER, listOf(rogue, stranger))
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:reaction:player:initiative", ActorId.PLAYER, "Alert", swap.options, swap)
        val expected = listOf(
            "decline" to "Keep your place",
            "companion-1" to "Swap with Nell Tanner",
            "companion-2" to "Swap with companion-2",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), party).labels()

        // Then
        assertEquals(expected, actual)
    }
}
