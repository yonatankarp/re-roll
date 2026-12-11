package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush as the D&D game showed it, recorded once: a wizard's run from seed u8a (the treasure, the fight,
// level 2, the camp, a short rest changing gear, Tam's stall) and a hero built step by step from seed u8b.
class RecordedViewTest {
    /** Every view [view] holds, read. */
    private fun readAll(view: RecordedView): List<Any> = view.holds.map { name ->
        when (name) {
            "card" -> view.card
            "shop" -> view.shop
            "creation" -> view.creation
            "party" -> view.party
            "rests" -> view.rests
            "choices" -> view.choices
            "rolls" -> view.rolls
            "inputs" -> view.inputs
            else -> error("A recorded view no screen reads: $name")
        }
    }

    /** Every answer [view] holds that a screen would give: offered sheet answers, a stall's trades, a step's picks. */
    private fun answersOf(view: RecordedView): List<Option.Id> = view.holds.flatMap { name ->
        when (name) {
            "creation" -> answersOf(view.creation)
            "shop" -> view.shop.let { shop -> listOf(shop.leave) + (shop.buy + shop.sell).mapNotNull { it.option } }
            "party" -> view.party.flatMap { sheet -> sheet.sections.flatMap { it.rows } }.mapNotNull { it.answer?.takeIf(Sheet.Answer::offered)?.option }
            "rests" -> view.rests.map { it.option }
            "choices" -> view.choices.flatMap { group -> group.choices.map { it.option } }
            else -> emptyList()
        }
    }

    private fun answersOf(creation: Creation): List<Option.Id> {
        val picks = creation.choices + creation.groups.flatMap { it.choices } +
            creation.doors.flatMap { door -> door.choices + door.question?.answers.orEmpty().flatMap { it.choices } }
        return picks.map { it.option } + creation.steps.mapNotNull { it.answer } + creation.doors.mapNotNull { it.answer } +
            creation.steppers?.rows.orEmpty().flatMap { listOfNotNull(it.minus, it.plus) } + creation.review.mapNotNull { it.change } +
            listOfNotNull(creation.next?.answer)
    }

    @Test
    fun `every recorded moment is read into what a session shows`() {
        // Given
        val expected = listOf(
            "camp", "camp-after-the-rest", "card-spoils", "card-treasure", "creation-abilities", "creation-background",
            "creation-class", "creation-name", "creation-review", "creation-skills", "creation-species", "creation-ways-in",
            "level-up-skill", "level-up-spell", "rolls", "sheet-changing-gear", "sheet-in-a-fight", "shop", "shop-after-buying",
            "short-rest",
        )

        // When
        val actual = RecordedView.names.filter { readAll(RecordedView.of(it)).isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the treasure found on the road reads as recorded`() {
        // Given
        val expected = Card("Found", Card.Icon.Coin, listOf("12 gp", "Spell Scroll (Magic Missile)"), "Purse: 12 gp")

        // When
        val actual = RecordedView.of("card-treasure").card

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every answer a moment holds is an option of its decision unless the decision takes answers typed in`() {
        // Given
        val expected = emptyMap<String, List<Option.Id>>()

        // When
        val actual = RecordedView.names.map(RecordedView::of).zip(RecordedView.names)
            .filterNot { (view, _) -> view.decision.takesTyped }
            .associate { (view, name) -> name to answersOf(view).filterNot(view.decision.options::contains) }
            .filterValues { it.isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing gear at a rest reads the shortbow offered and the potion not offered saying why`() {
        // Given
        val expected = listOf(
            Sheet.Answer(Option.Id("stow:srd52:item/shortbow"), "Stow", "Change gear between choices, outside a fight", offered = true),
            Sheet.Answer(Option.Id("drink:srd52:item/potion-of-healing"), "Drink", "Already at full health", offered = false),
        )

        // When
        val actual = RecordedView.of("sheet-changing-gear").party.first().sections.single { it.title == "Equipment" }.rows
            .filter { it.label in setOf("Shortbow", "Potion of Healing") }.mapNotNull { it.answer }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls read a list for each input the run had taken`() {
        // Given
        val expected = RecordedView.of("rolls").inputs

        // When
        val actual = RecordedView.of("rolls").rolls.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rolls read each roll at the input it came in with whether it succeeded`() {
        // Given
        val firstVolley = 5
        val expected = listOf(
            Roll("Bram", "Guiding Bolt → Goblin Warrior", "19 + 4 = 23 vs AC 17", Roll.Outcome.Success),
            Roll("Goblin Warrior", "Damage taken", "13 radiant", Roll.Outcome.None),
            Roll("Oren", "Heavy Crossbow → Goblin Chief", "5 + 5 = 10 vs AC 15", Roll.Outcome.Failure),
            Roll("Goblin Chief", "Scimitar → Tobin", "12 + 4 = 16 vs AC 18", Roll.Outcome.Failure),
        )

        // When
        val actual = RecordedView.of("rolls").rolls[firstVolley]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tams stall reads a ware with the option that trades it and none for the potion the purse cannot pay`() {
        // Given
        val expected = listOf(
            Shop.Ware("Potion of Healing", "Heals 2d4 + 2", "50 gp", "Not enough gold", null),
            Shop.Ware("Dagger", "1d4 piercing, Finesse, Light, Thrown", "2 gp", null, Option.Id("buy:srd52:item/dagger")),
        )

        // When
        val actual = RecordedView.of("shop").shop.buy.take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sheet in a fight reads its saving throws marked proficient`() {
        // Given
        val expected = Sheet.Section(
            "Saving throws", Sheet.Section.Layout.Marks, "proficient",
            listOf(
                Sheet.Row("Strength", "-1", null, null, marked = false),
                Sheet.Row("Dexterity", "+2", null, null, marked = false),
                Sheet.Row("Constitution", "+2", null, null, marked = false),
                Sheet.Row("Intelligence", "+5", null, null, marked = true),
                Sheet.Row("Wisdom", "+3", null, null, marked = true),
                Sheet.Row("Charisma", "+0", null, null, marked = false),
            ),
        )

        // When
        val actual = RecordedView.of("sheet-in-a-fight").party.first().sections.single { it.title == "Saving throws" }

        // Then
        assertEquals(expected, actual)
    }
}
