package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

// Druid and Warlock companions made from the shipped content, each from its own seed as a run starting on Normal makes
// them, and what their picks offer partway through their first level: the Warlock's invocations, Pact of the Tome's
// cantrips and rituals, and the Magician's cantrip.
class ShippedFollowUpPicksTest {
    private val companion = ActorId("companion-1")

    private fun companionOf(seed: String): CharacterBuild {
        val party = listOf(
            RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player),
            RunSetup.Member(companion, "Ivy", RunSetup.Member.Role.Companion),
        )
        val setup = RunSetup(mapOf(SystemSetting.Id("difficulty") to Option.Id("normal")), party, SeededDice(RngState.fromSeed(seed)))
        return requireNotNull(DndSystem(goblinAmbushRulebook).createRun(setup).actors.getValue(companion).build)
    }

    // The invocations, spells and variants the first level of [build] picked, in the order picked.
    private fun picked(build: CharacterBuild): List<String> = build.levels.first().answers.flatMap { answer ->
        when (answer) {
            is CharacterBuild.Answer.Spells -> answer.spells.map { it.id.toString() }
            is CharacterBuild.Answer.Invocation -> listOf(answer.invocation.feature.id.toString())
            is CharacterBuild.Answer.Variant -> listOf(answer.variant.name)
            is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
            is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.WeaponMastery,
            is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
            -> emptyList()
        }
    }

    // What [choice] of the first level of [build]'s class offers it with only its first [answers] of that level made.
    private fun offeredPartway(build: CharacterBuild, answers: Int, choice: (CharacterClass) -> CharacterClass.Choice): List<String> {
        val entry = build.levels.first()
        val partway = CharacterBuild.of(
            build.base, build.species, build.background, build.backgroundIncrease,
            listOf(CharacterBuild.LevelEntry(entry.characterClass, entry.answers.take(answers))),
        ).built()
        return partway.offered(choice(entry.characterClass), entry.characterClass, Level.of(1), emptyMap()).map { pick ->
            when (pick) {
                is Pick.LearnedSpell -> pick.spell.id.toString()
                is Pick.Invocation -> pick.invocation.feature.id.toString()
                is Pick.Subclass, is Pick.Proficiency, is Pick.Expertise, is Pick.Mastery, is Pick.FightingStyle,
                is Pick.Variant,
                is Pick.GeneralFeat, is Pick.Increase,
                -> pick.toString()
            }
        }
    }

    private fun invocationsOf(characterClass: CharacterClass) =
        characterClass.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.Invocations>().single()

    private fun tomeOf(characterClass: CharacterClass) =
        invocationsOf(characterClass).from.single { it.feature.id.toString() == "srd52:feature/warlock-pact-of-the-tome" }

    private fun magicianOf(characterClass: CharacterClass) =
        characterClass.choicesAt(Level.of(1)).filterIsInstance<CharacterClass.Choice.Variant>().single().asks.values.single().single()

    private fun spells(vararg names: String) = names.map { "srd52:spell/$it" }

    @Test
    fun `a warlock companion takes an invocation before its cantrips and spells`() {
        // Given
        val expected = listOf("srd52:feature/warlock-eldritch-mind") + spells("true-strike", "poison-spray", "speak-with-animals", "hex")

        // When
        val actual = picked(companionOf("companion-33"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock companion that takes pact of the tome learns the book's cantrips and rituals last`() {
        // Given
        val expected = listOf("srd52:feature/warlock-pact-of-the-tome") + spells(
            "eldritch-blast", "poison-spray", "hellish-rebuke", "hideous-laughter", "sacred-flame", "produce-flame", "dancing-lights",
            "identify", "unseen-servant",
        )

        // When
        val actual = picked(companionOf("companion-61"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a druid companion learns the magician's cantrip after its class's picks`() {
        // Given
        val expected = spells("produce-flame", "spare-the-dying", "entangle", "create-or-destroy-water", "thunderwave", "faerie-fire") +
            listOf("Magician") + spells("starry-wisp")

        // When
        val actual = picked(companionOf("companion-14"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock going up to its first level is offered the five invocations that need nothing`() {
        // Given
        val expected = listOf("armor-of-shadows", "eldritch-mind", "pact-of-the-blade", "pact-of-the-chain", "pact-of-the-tome")
            .map { "srd52:feature/warlock-$it" }

        // When
        val actual = offeredPartway(companionOf("companion-33"), 2, ::invocationsOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pact of the tome offers the cantrips of every class's list not known, those that act first`() {
        // Given
        val expected = spells(
            "acid-splash", "chill-touch", "dancing-lights", "fire-bolt", "guidance", "light", "minor-illusion", "produce-flame",
            "ray-of-frost", "resistance", "sacred-flame", "shillelagh", "shocking-grasp", "sorcerous-burst", "spare-the-dying",
            "starry-wisp", "true-strike", "vicious-mockery", "druidcraft", "elementalism", "mage-hand", "mending", "message",
            "prestidigitation", "thaumaturgy",
        )

        // When
        val actual = offeredPartway(companionOf("companion-61"), 7) { tomeOf(it).asks.first() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pact of the tome offers the level 1 rituals of every class's list, those that act first`() {
        // Given
        val expected = spells(
            "comprehend-languages", "detect-magic", "detect-poison-and-disease", "floating-disk", "identify", "speak-with-animals",
            "unseen-servant", "alarm", "find-familiar", "illusory-script", "purify-food-and-drink",
        )

        // When
        val actual = offeredPartway(companionOf("companion-61"), 10) { tomeOf(it).asks.last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the magician offers the druid cantrips not known, those that act first`() {
        // Given
        val expected = spells(
            "guidance", "poison-spray", "resistance", "shillelagh", "starry-wisp", "druidcraft", "elementalism", "mending",
            "message",
        )

        // When
        val actual = offeredPartway(companionOf("companion-14"), 9, ::magicianOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the five invocations a warlock may first take, only pact of the tome plays anything yet`() {
        // Given
        val expected = listOf(
            "armor-of-shadows" to false, "eldritch-mind" to false, "pact-of-the-blade" to false, "pact-of-the-chain" to false,
            "pact-of-the-tome" to true,
        )

        // When
        val actual = invocationsOf(companionOf("companion-33").levels.first().characterClass).from
            .filter { it.prerequisite.level == null }
            .map { it.feature.id.content.name.removePrefix("warlock-") to it.plays }

        // Then
        assertEquals(expected, actual)
    }
}
