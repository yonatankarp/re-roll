package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_HAND
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Going up levels: what Dara Wynn and Corin Vale pick on the way to the third level, and cantrips learned.

/** The run as [pregen]'s hero, given enough experience for the third level and levelling, at its first choice. */
private fun levelling(pregen: Pregen): Playing =
    Playing(aRunAs(pregen)).apply(DndEffect.AwardXp(THIRD_LEVEL)).apply(DndEffect.LevelUp)

private const val THIRD_LEVEL = 900

class LevelChoicesTest {
    @Test
    fun `a levelled spell is offered by its name and level`() {
        // Given
        val playing = levelling(SRD_CLERIC)
        val expected = listOf("srd52:spell/shield-of-faith" to "Shield of Faith (level 1)")

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass is offered by its name`() {
        // Given
        val playing = levelling(SRD_CLERIC)
        val spell = requireNotNull(playing.next())
        val expected = listOf("srd52:subclass/life-domain" to "Life Domain")

        // When
        val actual = playing.after(spell, "srd52:spell/shield-of-faith").second.labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill to be expert in is offered by its name`() {
        // Given
        val playing = levelling(SRD_WIZARD)
        val expected = listOf("arcana" to "Arcana", "history" to "History", "investigation" to "Investigation")

        // When
        val actual = playing.shown(requireNotNull(playing.next())).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill to be expert in says in small print the ability its checks use`() {
        // Given
        val playing = levelling(SRD_WIZARD)
        val expected = listOf("arcana" to "Intelligence", "history" to "Intelligence", "investigation" to "Intelligence")

        // When
        val actual = playing.shown(requireNotNull(playing.next())).details()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill to be proficient in says in small print the ability its checks use`() {
        // Given
        val picks = listOf(Skill.Stealth, Skill.Athletics, Skill.Persuasion, Skill.Survival, Skill.Religion).map(Pick::Proficiency)
        val skills = CharacterClass.Choice.Skills(1, picks.map { it.skill })
        val choice = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(4), skills, picks)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:build:player:4:skills-0", ActorId.PLAYER, "Choose", choice.options, choice)
        val expected = listOf(
            "stealth" to "Dexterity",
            "athletics" to "Strength",
            "persuasion" to "Charisma",
            "survival" to "Wisdom",
            "religion" to "Intelligence",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), HOLLIS_CHOSEN).details()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell to learn has no small print`() {
        // Given
        val playing = levelling(SRD_CLERIC)
        val expected = listOf<Pair<String, String?>>("srd52:spell/shield-of-faith" to null)

        // When
        val actual = playing.shown(requireNotNull(playing.next())).details()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip is offered by its name without a level`() {
        // Given
        val picks = listOf(Pick.LearnedSpell(FIRE_BOLT), Pick.LearnedSpell(RAY_OF_FROST))
        val choice = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(4), CharacterClass.Choice.Cantrips(1), picks)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:build:player:4:cantrips-0", ActorId.PLAYER, "Choose", choice.options, choice)
        val expected = listOf("srd52:spell/fire-bolt" to "Fire Bolt", "srd52:spell/ray-of-frost" to "Ray of Frost")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), HOLLIS_CHOSEN).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip the rules don't cast is offered by its name, marked for the story only`() {
        // Given
        val picks = listOf(Pick.LearnedSpell(FIRE_BOLT), Pick.LearnedSpell(MAGE_HAND))
        val choice = LevelChoice(ActorId.PLAYER, emptyList(), Level.of(4), CharacterClass.Choice.Cantrips(1), picks)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:build:player:4:cantrips-0", ActorId.PLAYER, "Choose", choice.options, choice)
        val expected = listOf("srd52:spell/fire-bolt" to "Fire Bolt", "srd52:spell/mage-hand" to "Mage Hand (story only)")

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), HOLLIS_CHOSEN).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation is offered by its feature's name, marked when taking it plays nothing`() {
        // Given
        val expected = listOf(
            "srd52:feature/warlock-eldritch-mind" to "Eldritch Mind (story only)",
            "srd52:feature/warlock-pact-of-the-tome" to "Pact of the Tome",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(ANY_OF_TWO_INVOCATIONS), HOLLIS_CHOSEN).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation has no small print`() {
        // Given
        val expected = listOf("srd52:feature/warlock-eldritch-mind" to null, "srd52:feature/warlock-pact-of-the-tome" to null)

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(ANY_OF_TWO_INVOCATIONS), HOLLIS_CHOSEN).details()

        // Then
        assertEquals(expected, actual)
    }
}

/** A warlock's first invocation: Eldritch Mind or Pact of the Tome. */
private val ANY_OF_TWO_INVOCATIONS = LevelChoice(
    ActorId.PLAYER, emptyList(), Level.of(1), CharacterClass.Choice.Invocations(1, emptyList()),
    listOf(Pick.Invocation(TAKING_ELDRITCH_MIND), Pick.Invocation(TAKING_PACT_OF_THE_TOME)),
).let { choice -> Decision<DndFrame, DndResume>("dnd5.5e:build:player:1:eldritch-invocations-0", ActorId.PLAYER, "Choose", choice.options, choice) }
