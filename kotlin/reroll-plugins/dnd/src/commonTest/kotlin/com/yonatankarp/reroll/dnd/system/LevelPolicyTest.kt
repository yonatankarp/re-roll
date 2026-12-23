package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import kotlin.test.Test
import kotlin.test.assertEquals

// What the policy picks going up a level, for a companion and for the player when a bot plays it: one of what each
// choice offers, drawn with a die among them all, even when there is only one.
class LevelPolicyTest {
    @Test
    fun `a companion wizard's expertise is drawn among the studies it knows`() {
        // Given
        val seeds = listOf("a", "b", "c")
        val expected = listOf(Skill.Investigation, Skill.Investigation, Skill.History).map { level(WIZARD, expertise(it)) }

        // When
        val actual = seeds.map { seed ->
            aPartyOf(thePlayerAsPregen(SRD_FIGHTER), aCompanionPlaying(SRD_WIZARD.build))
                .playingOut(DndFrame.AdvanceParty, seeded(seed)).advances.first().entry
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's two spells are drawn after its expertise among the spells offered`() {
        // Given
        val seeds = listOf("a", "b", "c", "d")
        val expected = listOf(
            level(WIZARD, expertise(Skill.Investigation), spells(MAGE_ARMOR), spells(MAGIC_MISSILE)),
            level(WIZARD, expertise(Skill.Investigation), spells(MAGIC_MISSILE), spells(SHIELD)),
            level(WIZARD, expertise(Skill.History), spells(SHIELD), spells(MAGIC_MISSILE)),
            level(WIZARD, expertise(Skill.History), spells(SLEEP), spells(MAGIC_MISSILE)),
        )

        // When
        val actual = seeds.map { seed ->
            aPartyOf(thePlayerAsPregen(SRD_FIGHTER), aCompanionPlaying(aWizardKnowingNoLevelledSpell()))
                .playingOut(DndFrame.AdvanceParty, seeded(seed)).advances.first().entry
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion draws a die for each pick, a lone subclass and a lone spell too`() {
        // Given
        val dice = seeded("a")
        val party = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), aCompanionPlaying(SRD_WIZARD.build))
        val expected = listOf(Dice.Roll(3, 2), Dice.Roll(1, 0), Dice.Roll(1, 0))

        // When
        party.playingOut(DndFrame.AdvanceParty, dice).state.playingOut(DndFrame.AdvanceParty, dice)
        val actual = dice.rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion cleric draws shield of faith, then its subclass, then aid or lesser restoration`() {
        // Given
        val seeds = listOf("a", "b")
        val expected = listOf(
            listOf(level(CLERIC, spells(SHIELD_OF_FAITH)), level(CLERIC, subclass(LIFE_DOMAIN), spells(AID))),
            listOf(level(CLERIC, spells(SHIELD_OF_FAITH)), level(CLERIC, subclass(LIFE_DOMAIN), spells(LESSER_RESTORATION))),
        )

        // When
        val actual = seeds.map { seed ->
            val dice = seeded(seed)
            val second = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), aCompanionPlaying(SRD_CLERIC.build)).playingOut(DndFrame.AdvanceParty, dice)
            val third = second.state.playingOut(DndFrame.AdvanceParty, dice)
            listOf(second.advances.first().entry, third.advances.first().entry)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion whose level offers nothing draws no die`() {
        // Given
        val dice = seeded("a")
        val party = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), aCompanionPlaying(SRD_FIGHTER.build))
        val expected = emptyList<Dice.Roll>()

        // When
        party.playingOut(DndFrame.AdvanceParty, dice)
        val actual = dice.rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bot answers the player's level as a companion's is answered`() {
        // Given
        val seeds = listOf("a", "b", "c", "d")
        val expected = listOf("investigation", "investigation", "history", "history").map(Option::Id)

        // When
        val actual = seeds.map { seed ->
            val dice = seeded(seed)
            val party = aPartyOf(thePlayerAsPregen(SRD_WIZARD))
            val asked = party.playingOut(DndFrame.AdvanceParty).asked.single()
            THE_RULES.policy(asked, party, dice)
        }

        // Then
        assertEquals(expected, actual)
    }
}
