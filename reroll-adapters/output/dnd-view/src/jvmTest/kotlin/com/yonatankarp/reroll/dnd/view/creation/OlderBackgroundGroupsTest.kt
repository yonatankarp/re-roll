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

    private val rulebook = aRulebookWithCompanions(backgrounds = listOf(wanderer))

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
    fun `the +2 pressed on the ability holding the +1 trades the two`() {
        // Given
        val expected = "increase:dex:2,str:1"

        // When
        val (shown, _) = shownAfter("at:abilities")
        val actual = shown.group("+2 to").choices.single { it.label == "DEX" }.option.value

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
    }
}
