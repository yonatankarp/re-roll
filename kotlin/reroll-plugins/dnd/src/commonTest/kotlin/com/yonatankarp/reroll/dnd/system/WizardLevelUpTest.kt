package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.EVOKER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The wizard pregen going up from level 1: Scholar's expertise among the studies it is proficient in, then a spell
// from its list when one is left that it doesn't know.
class WizardLevelUpTest {
    @Test
    fun `the wizard's second level asks scholar's expertise among the studies it knows`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_WIZARD))
        val expected = Triple(
            "dnd5.5e:build:player:2:scholar-0",
            "Choose a skill.",
            listOf(
                Option(Option.Id("arcana"), "Arcana"),
                Option(Option.Id("history"), "History"),
                Option(Option.Id("investigation"), "Investigation"),
            ),
        )

        // When
        val asked = party.playingOut(DndFrame.AdvanceParty).asked.single()
        val actual = Triple(asked.id, asked.prompt, asked.options)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the study picked is the expertise the level takes`() {
        // Given
        val paths = listOf(0, 1, 2)
        val expected = listOf(Skill.Arcana, Skill.History, Skill.Investigation).map {
            DndEvent.CharacterAdvanced(ActorId.PLAYER, level(WIZARD, expertise(it)), 14)
        }

        // When
        val actual = paths.map { path ->
            aPartyOf(thePlayerAsPregen(SRD_WIZARD)).playingOut(DndFrame.AdvanceParty, answer = theOptionAt(path)).advances.single()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard who knows no levelled spell is offered its list's first level spells after its expertise`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(aWizardKnowingNoLevelledSpell()))
        val expected = "dnd5.5e:build:player:2:spells-0" to listOf(
            Option(Option.Id("srd52:spell/mage-armor"), "srd52:spell/mage-armor (level 1)"),
            Option(Option.Id("srd52:spell/magic-missile"), "srd52:spell/magic-missile (level 1)"),
            Option(Option.Id("srd52:spell/shield"), "srd52:spell/shield (level 1)"),
            Option(Option.Id("srd52:spell/sleep"), "srd52:spell/sleep (level 1)"),
        )

        // When
        val asked = party.playingOut(DndFrame.AdvanceParty).asked.first { it.id.endsWith("spells-0") }
        val actual = asked.id to asked.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells picked are learned at the level, after the expertise`() {
        // Given
        val paths = listOf(0, 1, 2, 3)
        val expected = listOf(MAGE_ARMOR to MAGIC_MISSILE, MAGIC_MISSILE to MAGE_ARMOR, SHIELD to MAGE_ARMOR, SLEEP to MAGE_ARMOR)
            .map { (picked, next) ->
                DndEvent.CharacterAdvanced(ActorId.PLAYER, level(WIZARD, expertise(Skill.Arcana), spells(picked), spells(next)), 14)
            }

        // When
        val actual = paths.map { path ->
            val answer: Answering = { decision, state ->
                if (decision.id.endsWith("spells-0")) theOptionAt(path)(decision, state) else THE_FIRST_OPTION(decision, state)
            }
            aPartyOf(thePlayerPlaying(aWizardKnowingNoLevelledSpell())).playingOut(DndFrame.AdvanceParty, answer = answer)
                .advances.single()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `points that cross two levels ask the second level's choices once the first is taken`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_WIZARD))
        val expected = listOf(
            "dnd5.5e:build:player:2:scholar-0",
            "dnd5.5e:build:player:3:subclass-0",
            "dnd5.5e:build:player:3:spells-0",
            // The third level's Acid Arrow goes in the book while the wizard prepares one more.
            "dnd5.5e:prepare:player:fill",
        ) to listOf(
            DndEvent.CharacterAdvanced(ActorId.PLAYER, level(WIZARD, expertise(Skill.Arcana)), 14),
            DndEvent.CharacterAdvanced(ActorId.PLAYER, level(WIZARD, subclass(EVOKER), spells(ACID_ARROW)), 20),
        )

        // When
        val played = party.playing(DndEffect.AwardXp(900))
        val actual = played.asked.map { it.id } to played.advances

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level choice refuses what it does not offer`() {
        // Given
        val asked = aPartyOf(thePlayerAsPregen(SRD_WIZARD)).playingOut(DndFrame.AdvanceParty).asked.single()
        val expected = "Not a pick on offer: religion"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { asked.resume.answered(Option.Id("religion")) }.message

        // Then
        assertEquals(expected, actual)
    }
}
