package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

// Companions made from the shipped content, each from its own seed, as a run starting on Normal makes them.
class ShippedCompanionsTest {
    private val companion = ActorId("companion-1")

    // The answers of the first level of the companion the run made from [seed].
    private fun firstLevelOf(seed: String): List<CharacterBuild.Answer> {
        val party = listOf(
            RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player),
            RunSetup.Member(companion, "Ivy", RunSetup.Member.Role.Companion),
        )
        val setup = RunSetup(mapOf(SystemSetting.Id("difficulty") to Option.Id("normal")), party, SeededDice(RngState.fromSeed(seed)))
        val state = DndSystem(goblinAmbushRulebook).createRun(setup)
        return requireNotNull(state.actors.getValue(companion).build).levels.first().answers
    }

    @Test
    fun `a sorcerer companion learns cantrips and spells among all that act, those the rules don't cast among them`() {
        // Given
        val expected = listOf(
            "srd52:spell/minor-illusion", "srd52:spell/dancing-lights", "srd52:spell/fire-bolt", "srd52:spell/poison-spray",
            "srd52:spell/detect-magic", "srd52:spell/thunderwave",
        )

        // When
        val actual = firstLevelOf("companion-5").flatMap { answer ->
            when (answer) {
                is CharacterBuild.Answer.Spells -> answer.spells.map { it.id.toString() }
                is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
                is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.WeaponMastery,
                is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
                is CharacterBuild.Answer.Invocation,
                -> emptyList()
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian companion masters melee weapons only`() {
        // Given
        val expected = listOf("srd52:item/battleaxe", "srd52:item/glaive")

        // When
        val actual = firstLevelOf("companion-2").flatMap { answer ->
            when (answer) {
                is CharacterBuild.Answer.WeaponMastery -> answer.weapons.map { it.toString() }
                is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
                is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.Spells,
                is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
                is CharacterBuild.Answer.Invocation,
                -> emptyList()
            }
        }

        // Then
        assertEquals(expected, actual)
    }
}
