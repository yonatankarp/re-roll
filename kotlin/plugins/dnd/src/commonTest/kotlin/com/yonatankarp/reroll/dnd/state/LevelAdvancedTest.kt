package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.system.aFighterAtLevel20
import com.yonatankarp.reroll.dnd.system.aPartyOf
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.system.thePlayerPlaying
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A level taken folds into the character: the build with the level, and the Hit Points the event carries.
class LevelAdvancedTest {
    @Test
    fun `a character advanced plays the build with the level taken`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(fighterPregen(2).built()))
        val expected = fighterPregen(3).built().features.map { it.id }

        // When
        val advanced = party.apply(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER, subclass(CHAMPION)), 28))
        val actual = advanced.player.build?.features?.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character advanced has the hit points the event carries, whatever it had`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(fighterPregen(1).built(), hp = 3))
        val expected = 11

        // When
        val actual = party.apply(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), expected)).player.hp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a twenty-first level can't be folded`() {
        // Given
        val twenty = aPartyOf(thePlayerPlaying(aFighterAtLevel20()))
        val expected = "player can't take LevelEntry(srd52:class/fighter, []): [TooManyLevels(count=21)]"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            twenty.apply(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), 1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same level folded into the same party twice gives the same state`() {
        // Given
        val party = aPartyOf(thePlayerPlaying(fighterPregen(2).built()))
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER, subclass(CHAMPION)), 28)
        val expected = party.apply(advanced)
        val expectedHash = expected.hashCode()

        // When
        val actual = party.apply(advanced)
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }
}
