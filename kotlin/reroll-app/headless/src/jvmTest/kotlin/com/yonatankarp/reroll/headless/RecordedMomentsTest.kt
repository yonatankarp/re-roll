package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The goblin ambush played from seed u8a, as its views were recorded, at each moment the run reaches as recorded: what
// the live session shows there is what the recorded view shows, field by field.
// The cleric pregen carries the Holy Symbol its class's and background's gear lists, as Bless's component; the recorded
// run's cleric carried none.
private fun withTheClericsHolySymbol(creation: Any?): Any? = relabelled(creation, "doors") { door ->
    relabelled(door, "choices") { choice ->
        if (choice.at("option").text() != "srd52:pregen/cleric") choice else relabelled(choice, "detail") { "${it.text()}, Holy Symbol" }
    }
}

class RecordedMomentsTest {
    @Test
    fun `the ways in are shown as recorded before anything is chosen, each ready hero under its name`() {
        // Given
        val expected = withTheClericsHolySymbol(recordedView("creation-ways-in").at("creation"))

        // When
        val actual = u8a.sessions.first().creation.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the treasure found on the road is shown on its card as recorded`() {
        // Given
        val expected = recordedView("card-treasure").at("card")

        // When
        val actual = u8a.first { it.card != null }.card.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the spoils of the fight are shown on their card as recorded`() {
        // Given
        val expected = recordedView("card-spoils").at("card")

        // When
        val actual = u8a.sessions.filter { it.card != null }[1].card.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the party's sheets on the hero's first turn of the fight are shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("sheet-in-a-fight").at("party")

        // When
        val shown = u8a.waitingOn("dnd5.5e:turn:player").party.recorded()
        val (expected, actual) = comparable(recorded, withoutTheSpellbook(recorded, shown), UNPLAYED_IN_A_FIGHT + REGEARED + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the spells set aside as learned for the story only are the six the old game showed otherwise, the companions' again at the camp`() {
        // Given
        val fight = recordedView("sheet-in-a-fight").at("party")
        val camp = recordedView("camp").at("party").items().take(1)
        val companions = recordedView("camp").at("party").items().drop(1)
        val expected = listOf(
            "Tobin: Spells: Divine Smite (1)", "Bram: Spells: Bane (1)", "Oren: Spells: Jump (1)", "Oren: Spells: Longstrider (1)",
            "Oren: Spells: Hunter\u2019s Mark (1)", "Corin Vale: Spells: Burning Hands (1)",
            // The companions at the camp: the same five as in the fight.
            "Tobin: Spells: Divine Smite (1)", "Bram: Spells: Bane (1)", "Oren: Spells: Jump (1)", "Oren: Spells: Longstrider (1)",
            "Oren: Spells: Hunter\u2019s Mark (1)",
        )

        // When
        val actual = (
            storyOnly(fight, u8a.waitingOn("dnd5.5e:turn:player").party.recorded()) +
                storyOnly(camp, u8a.waitingOn("scene:camp").party.recorded().items().take(1)) +
                storyOnly(companions, u8a.waitingOn("scene:camp").party.recorded().items().drop(1))
            ).map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the skill the new level asks for is shown as recorded`() {
        // Given
        val expected = recordedView("level-up-skill").at("creation")

        // When
        val actual = u8a.offering("arcana", "history", "investigation").creation.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the spell the new level asks for is shown as recorded, its story only marks aside`() {
        // Given: the rules here cast fewer spells than the old game, so more of them are marked story only
        val expected = unmarked(recordedView("level-up-spell").at("creation"))

        // When
        val actual = unmarked(spellPick().creation.recorded())

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `every spell the old game offered for the story only is marked so at the new level`() {
        // Given
        val expected = labels(recordedView("level-up-spell").at("creation")).filter { it.endsWith(STORY_ONLY) }

        // When
        val actual = labels(spellPick().creation.recorded()).filter { it in expected }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp's choices are shown as recorded`() {
        // Given
        val expected = recordedView("camp").at("choices")

        // When
        val actual = u8a.waitingOn("scene:camp").choices.recordedGroups()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the hero's own sheet at the camp is shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("camp").at("party").items().take(1)

        // When
        val shown = u8a.waitingOn("scene:camp").party.recorded().items().take(1)
        val (expected, actual) = comparable(recorded, withoutTheSpellbook(recorded, shown), UNPLAYED_AT_THE_CAMP + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the companions' sheets at the camp are shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("camp").at("party").items().drop(1)

        // When
        val shown = u8a.waitingOn("scene:camp").party.recorded().items().drop(1)
        val (expected, actual) = comparable(recorded, shown, UNPLAYED_BY_THE_COMPANIONS_AT_THE_CAMP + REGEARED + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the short rest's choices are shown as recorded`() {
        // Given
        val expected = recordedView("short-rest").at("choices")

        // When
        val actual = u8a.waitingOn("dnd5.5e:shortRest").choices.recordedGroups()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the run lists the rolls of as many answers as were recorded`() {
        // Given
        val expected = recordedView("rolls").at("rolls").items().size

        // When
        val actual = u8aRollsAsRecorded().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's own sheet while the gear is changed is shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("sheet-changing-gear").at("party").items().take(1)

        // When
        val shown = u8a.waitingOn("dnd5.5e:gear").party.recorded().items().take(1)
        val (expected, actual) = comparable(recorded, withoutTheSpellbook(recorded, shown), UNPLAYED_AT_THE_CAMP + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the companions' sheets while the gear is changed are shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("sheet-changing-gear").at("party").items().drop(1)

        // When
        val shown = u8a.waitingOn("dnd5.5e:gear").party.recorded().items().drop(1)
        val (expected, actual) = comparable(recorded, shown, UNPLAYED_BY_THE_COMPANIONS_AT_THE_CAMP + REGEARED + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the hero's own sheet at the camp after the rest is shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("camp-after-the-rest").at("party").items().take(1)

        // When
        val shown = u8a.after("finish").party.recorded().items().take(1)
        val (expected, actual) = comparable(recorded, withoutTheSpellbook(recorded, shown), UNPLAYED_AT_THE_CAMP + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the companions' sheets at the camp after the rest are shown as recorded, but for what is not played here`() {
        // Given
        val recorded = recordedView("camp-after-the-rest").at("party").items().drop(1)

        // When
        val shown = u8a.after("finish").party.recorded().items().drop(1)
        val (expected, actual) = comparable(recorded, shown, UNPLAYED_BY_THE_COMPANIONS_AT_THE_CAMP + REGEARED + storyOnly(recorded, shown))

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `a row set aside that names no recorded row, or more rows than its own, is refused`() {
        // Given
        val recorded = recordedView("sheet-in-a-fight").at("party")
        val unplayed = listOf(Unplayed("Oren", "Equipment", "A Rope Never Carried"), Unplayed(null, "Attacks and actions", "Alert"))
        val expected = "Each set-aside row must name its own recorded rows: " +
            "{Oren: Equipment: A Rope Never Carried=0, every sheet: Attacks and actions: Alert=3}"

        // When
        val actual = assertFailsWith<IllegalStateException> { comparable(recorded, recorded, unplayed) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a row set aside whose row shown in its place is not on the sheets shown is refused`() {
        // Given
        val recorded = recordedView("sheet-in-a-fight").at("party")
        val unplayed = listOf(Unplayed("Oren", "Attacks and actions", "Hunter\u2019s Mark", shown = "A Mark Never Shown"))
        val expected = "Each row shown in a set-aside row's place must be on the sheets shown: [Oren: Attacks and actions: A Mark Never Shown]"

        // When
        val actual = assertFailsWith<IllegalStateException> { comparable(recorded, recorded, unplayed) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tam's stall is shown as recorded`() {
        // Given
        val expected = recordedView("shop").at("shop")

        // When
        val actual = u8a.first { it.shop != null }.shop.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `tam's stall once a dagger is bought is shown as recorded`() {
        // Given
        val expected = recordedView("shop-after-buying").at("shop")

        // When
        val actual = u8a.after("buy:srd52:item/dagger").shop.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `every roll of the run is listed under the answer it came in, in the order rolled, as recorded`() {
        // Given
        val expected = recordedView("rolls").at("rolls").items()

        // When
        val actual = u8aRollsAsRecorded().recordedRolls()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    private fun spellPick() = u8a.first { it.pending?.id.orEmpty().endsWith(":spells-0") }

    private fun labels(creation: Any?): List<String> = creation.at("choices").items().map { it.at("label").text() }

    /** [creation] with each pick's story only mark taken off its label. */
    private fun unmarked(creation: Any?): Any? = relabelled(creation, "choices") { choice ->
        relabelled(choice, "label") { it.text().removeSuffix(STORY_ONLY) }
    }

    private companion object {
        const val STORY_ONLY = " (story only)"

        /**
         * Tobin's ranged weapon, which the rules here pick otherwise: his Dexterity is under 13, so he passes over the
         * Heavy crossbow, which he would shoot at Disadvantage, for a light crossbow, and carries less.
         */
        val REGEARED = listOf(
            Unplayed("Tobin", "Equipment", "Carrying"),
            Unplayed("Tobin", "Equipment", "Heavy Crossbow", shown = "Light Crossbow"),
            Unplayed("Tobin", "Attacks and actions", "Heavy Crossbow", shown = "Light Crossbow"),
        )

        /** What the recorded sheets show in the fight that the rules here do not play yet. */
        val UNPLAYED_IN_A_FIGHT = listOf(
            // Alert's swap of Initiative is asked as a fight starts, not used as an action.
            Unplayed("Corin Vale", "Attacks and actions", "Alert"),
            Unplayed("Bram", "Attacks and actions", "Alert"),
            Unplayed("Oren", "Attacks and actions", "Alert"),
            // Lay On Hands's uses, among the first turn's class features still to come (D30j4); Giant Ancestry's Fire's
            // Burn, a species trait (D44); the ranger's free Hunter's Mark (D30j4 part 3b).
            // The old sheet lists Lay On Hands twice, word for word.
            Unplayed("Tobin", "Attacks and actions", "Lay On Hands", rows = 2),
            Unplayed("Oren", "Attacks and actions", "Fire\u2019s Burn"),
            Unplayed("Oren", "Attacks and actions", "Hunter\u2019s Mark"),
            Unplayed("Oren", "Spells", "Hunter\u2019s Mark (free) (1)"),
            Unplayed("Oren", null, "concentrating on Hunter\u2019s Mark"),
            // Powerful Build, which carries as one size larger, is not played yet (D45).
            Unplayed("Oren", "Equipment", "Carrying"),
            // A magic item's activations, as reading a scroll, are not played yet.
            Unplayed(null, "Spells", "Read Spell Scroll (Magic Missile) (1)"),
        )

        /** What the hero's recorded sheet at the camp shows that the rules here do not play yet. */
        val UNPLAYED_AT_THE_CAMP = listOf(
            Unplayed(null, "Attacks and actions", "Alert"),
            Unplayed(null, "Spells", "Read Spell Scroll (Magic Missile) (1)"),
            // The companions' spells cast between a scene's choices (D43).
            Unplayed(null, "Companions' help", "Bram: Guidance"),
        )

        /** What the companions' recorded sheets at the camp show that the rules here do not play yet. */
        val UNPLAYED_BY_THE_COMPANIONS_AT_THE_CAMP = listOf(
            Unplayed("Bram", "Attacks and actions", "Alert"),
            Unplayed("Oren", "Attacks and actions", "Alert"),
            Unplayed("Tobin", "Attacks and actions", "Lay On Hands", rows = 2),
            Unplayed("Oren", "Equipment", "Carrying"),
            // Paladin's Smite's free Divine Smite (D35), Turn Undead (D41), Fire's Burn (D44) and the ranger's free
            // Hunter's Mark (D30j4 part 3b) are not played yet.
            Unplayed("Tobin", "Spells", "Divine Smite (free) (1)"),
            Unplayed("Bram", "Attacks and actions", "Channel Divinity (Turn Undead)"),
            Unplayed("Oren", "Attacks and actions", "Fire\u2019s Burn"),
            Unplayed("Oren", "Spells", "Hunter\u2019s Mark (free) (1)"),
        )
    }
}
