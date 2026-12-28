package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.feature.SKILLED
import kotlin.test.Test
import kotlin.test.assertEquals

// A background that asks for an origin feat as a hero is made, as an older book's does: asked as a species' feat is.
class BackgroundOriginFeatTest {
    /** A background asking for Alert or Skilled. */
    private val wanderer = Background(
        srdBackground("wanderer"), setOf(Strength, Dexterity, Constitution), setOf(Skill.Survival), null,
        choices = listOf(OriginChoice.Feat("feat", listOf(ALERT, SKILLED))),
    )

    private val rules = DndSystem(aRulebookMakingHeroes(backgrounds = listOf(wanderer)))

    /** The rules with humans, whose Versatile takes Alert, the first origin feat it offers. */
    private val humans = DndSystem(aRulebookMakingHeroes(species = listOf(HUMAN), backgrounds = listOf(wanderer)))

    @Test
    fun `its feat is asked under its own name and the skilled feat picked there asks its skills after`() {
        // Given
        val expected = mapOf("wanderer-feat" to wanderer.id, "skilled-skills" to SKILLED.id.content)

        // When
        val actual = theSheetAfter(readyHero(FIGHTER), "pick:wanderer-feat=${SKILLED.id.content}", rules = rules).originOwners

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human's own choices are asked before its background's`() {
        // Given
        val expected = listOf("human-skills", "human-feat", "wanderer-feat", "skilled-skills")

        // When
        val actual = theSheetAfter(readyHero(FIGHTER), rules = humans).hero.originPicks.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background offers no feat the human took already`() {
        // Given
        val expected = listOf(SKILLED.id.content.toString())

        // When
        val actual = theSheetAfter(readyHero(FIGHTER), rules = humans).hero.originPicks.getValue("wanderer-feat")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero made takes the feat picked at its background and not the one it passed over`() {
        // Given
        val offered = listOf(ALERT, SKILLED).mapNotNull { it.grant?.id }
        val expected = listOfNotNull(SKILLED.grant?.id)

        // When
        val build = theHeroMadeBy(readyHero(FIGHTER), "pick:wanderer-feat=${SKILLED.id.content}", rules = rules).build
        val actual = build.granted.map { it.id }.filter { it in offered }

        // Then
        assertEquals(expected, actual)
    }
}
