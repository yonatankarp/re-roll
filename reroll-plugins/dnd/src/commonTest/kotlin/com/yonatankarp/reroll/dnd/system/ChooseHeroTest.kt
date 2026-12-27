package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.srdBackground
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Choosing to make a hero: offered beside the pregens when the content has what heroes are made from.
class ChooseHeroTest {
    /** The soldier's abilities and skills with no feat. */
    private val featless = Background(
        srdBackground("featless"), setOf(Strength, Dexterity, Constitution), setOf(Skill.Athletics), null,
    )

    private fun DndSystem.characterChoice() = requireNotNull(nextDecision(aNewRun(this))) { "No choice of character" }

    @Test
    fun `a ready hero of each class and building one yourself are offered after the pregens`() {
        // Given
        val expected = listOf(
            Option(Option.Id("srd52:pregen/cleric"), "Human Cleric"),
            Option(Option.Id("srd52:pregen/fighter"), "Human Fighter"),
            Option(Option.Id("srd52:pregen/rogue"), "Human Rogue"),
            Option(Option.Id("srd52:pregen/wizard"), "Human Wizard"),
            Option(Option.Id("ready:srd52:class/cleric"), "Ready hero: srd52:class/cleric"),
            Option(Option.Id("ready:srd52:class/fighter"), "Ready hero: srd52:class/fighter"),
            Option(Option.Id("ready:srd52:class/rogue"), "Ready hero: srd52:class/rogue"),
            Option(Option.Id("ready:srd52:class/wizard"), "Ready hero: srd52:class/wizard"),
            Option(Option.Id("build"), "Build a hero yourself"),
        )

        // When
        val actual = THE_RULES_WITH_COMPANIONS.characterChoice().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no background that gives a feat offers only its pregens`() {
        // Given
        val rules = DndSystem(aRulebookMakingHeroes(backgrounds = listOf(featless), pregens = listOf(SRD_FIGHTER)))
        val expected = listOf(Option.Id("srd52:pregen/fighter"))

        // When
        val actual = rules.characterChoice().options.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no species offers only its pregens`() {
        // Given
        val rules = DndSystem(aRulebookMakingHeroes(species = emptyList(), pregens = listOf(SRD_FIGHTER)))
        val expected = listOf(Option.Id("srd52:pregen/fighter"))

        // When
        val actual = rules.characterChoice().options.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no class offers only its pregens`() {
        // Given
        val rules = DndSystem(aRulebookMakingHeroes(classes = emptyList(), pregens = listOf(SRD_FIGHTER)))
        val expected = listOf(Option.Id("srd52:pregen/fighter"))

        // When
        val actual = rules.characterChoice().options.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero starts the sheet on its class`() {
        // Given
        val expected = DndFrame.StartSheet(WIZARD)

        // When
        val actual = THE_RULES_WITH_COMPANIONS.characterChoice().answered(Option.Id(readyHero(WIZARD)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `building a hero yourself starts the sheet on no class`() {
        // Given
        val expected = DndFrame.StartSheet(null)

        // When
        val actual = THE_RULES_WITH_COMPANIONS.characterChoice().answered(Option.Id(BUILD_YOURSELF))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `building a hero is refused where the content makes none`() {
        // Given
        val choice = THE_RULES.characterChoice()
        val expected = "Not a character on offer: build"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { choice.resume.answered(Option.Id(BUILD_YOURSELF)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with heroes to make and no pregen is played`() {
        // Given
        val content = heroContent()
        val expected = emptyList<Rulebook.Finding>()

        // When
        val actual = when (content) {
            is Rulebook.Result.Built -> emptyList()
            is Rulebook.Result.Refused -> content.findings
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no pregen and no background that gives a feat is refused, as the player could have no character`() {
        // Given
        val expected = listOf(Rulebook.Finding.NoPregen)

        // When
        val actual = when (val content = heroContent(backgrounds = listOf(featless))) {
            is Rulebook.Result.Built -> emptyList()
            is Rulebook.Result.Refused -> content.findings
        }

        // Then
        assertEquals(expected, actual)
    }
}
