package com.yonatankarp.reroll.dnd.view.creation

import com.yonatankarp.reroll.application.port.input.shown.Creation
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.SKILLED
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.system.aRulebookWithCompanions
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// An older book's background on the sheet: its increase on any ability, chosen by its shape and then by the abilities,
// and the origin feat it asks, under the background's own name.
class OlderBackgroundGroupsTest {
    /**
     * A background whose increase goes to any ability and which asks for Savage Attacker or Skilled, its six listed
     * with Dexterity before Strength, so its threes are not in the order the fighter needs its abilities.
     */
    private val wanderer = Background(
        srdBackground("wanderer"), setOf(Ability.Dexterity) + Ability.entries, setOf(Skill.Survival), null,
        choices = listOf(OriginChoice.Feat("feat", listOf(SAVAGE_ATTACKER, SKILLED))),
    )

    /** A background of three abilities that gives no feat and asks for none. */
    private val drifter = Background(
        srdBackground("drifter"), setOf(Ability.Strength, Ability.Dexterity, Ability.Constitution), setOf(Skill.Stealth), null,
    )

    private val rulebook = aRulebookWithCompanions(backgrounds = listOf(wanderer, drifter))

    private val rules = DndSystem(rulebook)

    /** What a ready fighter's sheet shows once the player has given [answers], and the ids of the options it offers. */
    private fun shownAfter(vararg answers: String): Pair<Creation?, Set<String>> {
        val view = DndView(rulebook, ShippedWords)
        val playing = Playing(aNewRun(rules), rules = rules, view = view)
        playing.answer(requireNotNull(playing.next()), "ready:${FIGHTER.id}")
        answers.forEach { playing.answer(requireNotNull(playing.next()), it) }
        val asked = requireNotNull(playing.next())
        return view.creation(Pending.OfSystem(asked), playing.state) to asked.options.map { it.id.value }.toSet()
    }

    private fun Creation?.group(title: String): Creation.Group = this?.groups.orEmpty().single { it.title == title }

    private fun Creation.Group.selected(): List<String> = choices.filter { it.selected }.map { it.label }

    @Test
    fun `a fighter's raise is +2 and +1 by its shape, the +2 on strength and the +1 on dexterity`() {
        // Given
        val expected = listOf(listOf("+2 and +1"), listOf("STR"), listOf("DEX"))

        // When
        val (shown, _) = shownAfter("at:abilities")
        val actual = listOf("$RAISES", "+2 to", "+1 to").map { shown.group(it).selected() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with +2 and +1 taken, its shape chip keeps it and is recommended, and +1 to three answers the class's three`() {
        // Given
        val expected = listOf("increase:str:2,dex:1" to true, "increase:dex:1,str:1,con:1" to false)

        // When
        val (shown, _) = shownAfter("at:abilities")
        val actual = shown.group(RAISES).choices.map { it.option.value to it.recommended }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each +2 chip moves the +2 to its ability and keeps the +1, swapping the two on the +1's ability`() {
        // Given
        val expected = listOf(
            "increase:str:2,dex:1", "increase:dex:2,str:1", "increase:con:2,dex:1",
            "increase:int:2,dex:1", "increase:wis:2,dex:1", "increase:cha:2,dex:1",
        )

        // When
        val (shown, _) = shownAfter("at:abilities")
        val actual = shown.group("+2 to").choices.map { it.option.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each +1 chip moves the +1 to its ability and keeps the +2, swapping the two on the +2's ability`() {
        // Given
        val expected = listOf(
            "increase:dex:2,str:1", "increase:str:2,dex:1", "increase:str:2,con:1",
            "increase:str:2,int:1", "increase:str:2,wis:1", "increase:str:2,cha:1",
        )

        // When
        val (shown, _) = shownAfter("at:abilities")
        val actual = shown.group("+1 to").choices.map { it.option.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's +2 is recommended on strength and its +1 on dexterity`() {
        // Given
        val expected = listOf("STR") to listOf("DEX")

        // When
        val (shown, _) = shownAfter("at:abilities")
        val actual = listOf("+2 to", "+1 to").map { row -> shown.group(row).choices.filter { it.recommended }.map { it.label } }
            .let { (two, one) -> two to one }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a three the class does not need taken, +2 and +1 answers the class's raise and stays recommended, +1 to three keeps the three`() {
        // Given
        val expected = listOf("increase:str:2,dex:1" to true, "increase:int:1,wis:1,cha:1" to false)

        // When
        val (shown, _) = shownAfter("at:abilities", "increase:int:1,wis:1,cha:1")
        val actual = shown.group(RAISES).choices.map { it.option.value to it.recommended }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with +1 to three taken, no three is recommended, as the class's raise is +2 and +1`() {
        // Given
        val expected = emptyList<String>()

        // When
        val (shown, _) = shownAfter("at:abilities", "increase:int:1,wis:1,cha:1")
        val actual = shown.group("+1 to three").choices.filter { it.recommended }.map { it.label }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the twenty threes are drawn in the background's order, dexterity first`() {
        // Given
        val expected = listOf(
            "DEX, STR, CON", "DEX, STR, INT", "DEX, STR, WIS", "DEX, STR, CHA", "DEX, CON, INT", "DEX, CON, WIS",
            "DEX, CON, CHA", "DEX, INT, WIS", "DEX, INT, CHA", "DEX, WIS, CHA", "STR, CON, INT", "STR, CON, WIS",
            "STR, CON, CHA", "STR, INT, WIS", "STR, INT, CHA", "STR, WIS, CHA", "CON, INT, WIS", "CON, INT, CHA",
            "CON, WIS, CHA", "INT, WIS, CHA",
        )

        // When
        val (shown, _) = shownAfter("at:abilities", "increase:int:1,wis:1,cha:1")
        val actual = shown.group("+1 to three").choices.map { it.label }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every raise not taken answers with a change the sheet offers`() {
        // Given
        val expected = emptyList<String>()

        // When
        val (shown, offered) = shownAfter("at:abilities")
        val raises = shown?.groups.orEmpty().drop(1).flatMap { it.choices }.filter { !it.selected }
        val actual = raises.map { it.option.value }.filter { it !in offered }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with +1 to three, each three is one chip and the one taken is marked`() {
        // Given
        val expected = 20 to listOf("DEX, STR, CON")

        // When
        val (shown, _) = shownAfter("at:abilities", "increase:dex:1,str:1,con:1")
        val threes = shown.group("+1 to three")
        val actual = threes.choices.size to threes.selected()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its card says it gives an origin feat of the player's choice`() {
        // Given
        val expected = true

        // When
        val (shown, _) = shownAfter("at:background")
        val card = shown?.groups.orEmpty().flatMap { it.choices }.single { it.label == WANDERER }
        val actual = card.detail.orEmpty().lines().contains("Feat: an Origin feat of your choice")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its card's details say its abilities are any`() {
        // Given
        val expected = listOf("Abilities: any")

        // When
        val (shown, _) = shownAfter("at:background")
        val card = shown?.groups.orEmpty().flatMap { it.choices }.single { it.label == WANDERER }
        val actual = card.detail.orEmpty().lines().filter { it.startsWith("Abilities:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its card is summed up as any abilities and an origin feat`() {
        // Given
        val expected = "Any abilities · an Origin feat"

        // When
        val (shown, _) = shownAfter("at:background")
        val actual = shown?.groups.orEmpty().flatMap { it.choices }.single { it.label == WANDERER }.summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background that gives no feat claims none on its card`() {
        // Given
        val expected = "STR, DEX, CON" to emptyList<String>()

        // When
        val (shown, _) = shownAfter("at:background")
        val card = shown?.groups.orEmpty().flatMap { it.choices }.single { it.label == DRIFTER }
        val actual = card.summary to card.detail.orEmpty().lines().filter { it.startsWith("Feat") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its feat is picked under its own name, skilled recommended`() {
        // Given
        val expected = 2 to listOf("Skilled")

        // When
        val (shown, _) = shownAfter("at:skills")
        val feats = shown.group("$WANDERER: a feat")
        val actual = feats.choices.size to feats.choices.filter { it.recommended }.map { it.label }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** What the sheet calls the wanderer, which no shipped words name. */
        const val WANDERER = "srd52:background/wanderer"

        const val RAISES = "$WANDERER raises"

        /** What the sheet calls the drifter, which no shipped words name. */
        const val DRIFTER = "srd52:background/drifter"
    }
}
