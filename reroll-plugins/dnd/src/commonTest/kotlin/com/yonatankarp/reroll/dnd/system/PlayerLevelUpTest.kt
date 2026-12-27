package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.EVOKER
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.THIEF
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.roguePregen
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The player's character goes up a level as the party advances: asked each choice the level makes that offers
// something, then taking the level with the Hit Points it adds.
class PlayerLevelUpTest {
    @Test
    fun `a level that asks nothing is taken at once with its hit points and told`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_FIGHTER))
        val expected = listOf(
            Occurrence.Own(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), 20)),
            Occurrence.Told(NarrativeEvent.LevelGained(ActorId.PLAYER)),
        )

        // When
        val actual = party.playingOut(DndFrame.AdvanceParty).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pregen's second level adds its hit die's fixed value and its constitution`() {
        // Given
        val pregens = listOf(SRD_FIGHTER, SRD_ROGUE, SRD_CLERIC, SRD_WIZARD)
        val expected = listOf(20, 17, 17, 14)

        // When
        val actual = pregens.map { pregen ->
            aPartyOf(thePlayerAsPregen(pregen)).playingOut(DndFrame.AdvanceParty).advances.single().hp
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt character keeps its wound and gains only what the level adds`() {
        // Given
        val pregens = listOf(SRD_FIGHTER, SRD_ROGUE, SRD_CLERIC, SRD_WIZARD)
        val expected = listOf(11, 10, 10, 9)

        // When
        val actual = pregens.map { pregen ->
            aPartyOf(thePlayerAsPregen(pregen, hp = 3)).playingOut(DndFrame.AdvanceParty).advances.single().hp
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's third level asks for its subclass`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(fighterPregen(2).built()))
        val expected = Triple(
            "dnd5.5e:build:player:3:subclass-0",
            "Choose a subclass.",
            listOf(Option(Option.Id("srd52:subclass/champion"), "Champion")),
        )

        // When
        val asked = party.playingOut(DndFrame.AdvanceParty).asked.single()
        val actual = Triple(asked.id, asked.prompt, asked.options)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's second level asks for shield of faith, the one spell it may learn`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_CLERIC))
        val expected = Triple(
            "dnd5.5e:build:player:2:spells-0",
            "Choose a spell.",
            listOf(Option(Option.Id("srd52:spell/shield-of-faith"), "srd52:spell/shield-of-faith (level 1)")),
        )

        // When
        val asked = party.playingOut(DndFrame.AdvanceParty).asked.single()
        val actual = Triple(asked.id, asked.prompt, asked.options)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric knowing shield of faith asks at its third level for aid or lesser restoration after its subclass`() {
        // Given
        val knowing = clericPregen(2, levelled = listOf(BLESS, CURE_WOUNDS, HEALING_WORD, GUIDING_BOLT, SHIELD_OF_FAITH))
        val party = aPartyOf(thePlayerPlaying(knowing.built()))
        val expected = listOf(
            Option(Option.Id("srd52:spell/aid"), "srd52:spell/aid (level 2)"),
            Option(Option.Id("srd52:spell/lesser-restoration"), "srd52:spell/lesser-restoration (level 2)"),
        )

        // When
        val actual = party.playingOut(DndFrame.AdvanceParty).asked.last().options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class's third level is taken with the subclass picked, the cleric's first spell, and its hit points`() {
        // Given
        val builds = listOf(fighterPregen(2), roguePregen(2), clericPregen(2)).map { it.built() }
        val expected = listOf(
            DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER, subclass(CHAMPION)), 28),
            DndEvent.CharacterAdvanced(ActorId.PLAYER, level(ROGUE, subclass(THIEF)), 24),
            DndEvent.CharacterAdvanced(ActorId.PLAYER, level(CLERIC, subclass(LIFE_DOMAIN), spells(AID)), 24),
        )

        // When
        val actual = builds.map { aPartyOf(thePlayerPlaying(it)).playingOut(DndFrame.AdvanceParty).advances.single() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's third level asks for its subclass, then a spell, takes both, and asks it to prepare the spell`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(wizardPregen(2).built()))
        val expected = Triple(
            // Acid Arrow goes in its book while it prepares one more, so the level then asks it to prepare it.
            listOf("dnd5.5e:build:player:3:subclass-0", "dnd5.5e:build:player:3:spells-0", "dnd5.5e:prepare:player:fill"),
            listOf(
                listOf(Option(Option.Id("srd52:subclass/evoker"), "Evoker")),
                listOf(Option(Option.Id("srd52:spell/acid-arrow"), "srd52:spell/acid-arrow (level 2)")),
                listOf(Option(Option.Id("srd52:spell/acid-arrow"), "srd52:spell/acid-arrow")),
            ),
            listOf(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(WIZARD, subclass(EVOKER), spells(ACID_ARROW)), 20)),
        )

        // When
        val played = party.playingOut(DndFrame.AdvanceParty)
        val actual = Triple(played.asked.map { it.id }, played.asked.map { it.options }, played.advances)

        // Then
        assertEquals(expected, actual)
    }
}
