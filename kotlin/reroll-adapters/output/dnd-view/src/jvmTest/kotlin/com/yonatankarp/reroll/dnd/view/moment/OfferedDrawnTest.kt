package com.yonatankarp.reroll.dnd.view.moment

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_COMPANIONS
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// What a stall and the ways in are drawn as answer to: each ware, door and card under the option that takes it.

/** The player asked [resume]'s choice, its options as [resume] gives them. */
private fun asked(resume: DndResume, options: List<Option>): Pending<DndFrame, DndResume> =
    Pending.OfSystem(Decision("moment", ActorId.PLAYER, "", options, resume))

/** Tam's stall, selling a dagger, where Hollis may sell a shield and a longsword. */
private val TAMS_TRADES = ShopChoice(
    DndFrame.ShopStep(0, Shop(Merchant.of("Tam"), listOf(Shop.Stock(SrdItems.dagger)))),
    listOf(ShopChoice.Offer(SrdItems.dagger, "Dagger", Coins.of(200))),
    listOf(ShopChoice.Offer(SrdItems.shield, "Shield", Coins.of(500)), ShopChoice.Offer(SrdItems.longsword, "Longsword", Coins.of(750))),
)

class OfferedDrawnTest {
    @Test
    fun `each thing the hero can sell at the stall is sold under its own option`() {
        // Given
        val state = DndState(listOf(HOLLIS_CHOSEN.player))
        val expected = listOf("sell:${SrdItems.shield}", "sell:${SrdItems.longsword}")

        // When
        val actual = THE_VIEW.shop(asked(TAMS_TRADES, TAMS_TRADES.options), state)?.sell?.map { it.option?.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking away from the stall is its leaving option`() {
        // Given
        val state = DndState(listOf(HOLLIS_CHOSEN.player))
        val expected = "leave"

        // When
        val actual = THE_VIEW.shop(asked(TAMS_TRADES, TAMS_TRADES.options), state)?.leave?.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each ready hero is drawn under the option that makes it, and building one has its own door`() {
        // Given
        val view = DndView(THE_RULEBOOK_WITH_COMPANIONS, ShippedWords)
        val choice = ChooseCharacter(listOf(SRD_FIGHTER), listOf(CLERIC))
        val expected = listOf(
            listOf("srd52:pregen/fighter", "ready:srd52:class/cleric"),
            emptyList(),
            emptyList(),
        ) to listOf(null, null, "build")

        // When
        val actual = view.creation(asked(choice, choice.options), aNewRun())?.doors.orEmpty()
            .let { doors -> doors.map { door -> door.choices.map { it.option.value } } to doors.map { it.answer?.value } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pick of a level is drawn as a card under its own option, in the order offered`() {
        // Given
        val picks = listOf(Pick.Proficiency(Skill.History), Pick.Proficiency(Skill.Arcana))
        val choice = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(1), CharacterClass.Choice.Skills(1, listOf(Skill.Arcana, Skill.History)), picks)
        val expected = listOf("history", "arcana")

        // When
        val actual = THE_VIEW.creation(asked(choice, choice.options), HOLLIS_CHOSEN)?.choices?.map { it.option.value }

        // Then
        assertEquals(expected, actual)
    }
}
