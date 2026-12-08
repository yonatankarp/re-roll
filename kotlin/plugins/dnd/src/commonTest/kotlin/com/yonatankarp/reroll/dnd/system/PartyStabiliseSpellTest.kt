package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A cleric companion with the player dying beside it: a spell it would cast with its Bonus Action, or one aimed at the
// player, is kept; one cast with the action on others gives way to making the player stable. The cleric on 5,5 with
// Channel Divinity's uses spent, a goblin warrior on 5,4, and the fighter pregen as the player at 0 on 6,5.

private val HEALING_WORD_ON_THE_PLAYER = Option.Id("spell:srd52:spell/healing-word|player")
private val CURE_WOUNDS_ON_THE_PLAYER = Option.Id("spell:srd52:spell/cure-wounds|player")
private val HELPING_THE_PLAYER = Option.Id("tactic:help|player")

/** The cleric pregen of [level], with [domain] at level 3, knowing [levelled], having spent [spent] and both uses. */
private fun aClericCompanionOf(
    level: Int,
    levelled: List<Spell>? = null,
    spent: Actor.Spent = Actor.Spent.Nothing,
): Actor {
    val pregen = if (levelled == null) {
        clericPregen(level, domain = LIFE_DOMAIN.takeIf { level >= 3 })
    } else {
        clericPregen(level, levelled = levelled, domain = LIFE_DOMAIN.takeIf { level >= 3 })
    }
    val build = pregen.built()
    return aCompanion(pregen = SRD_CLERIC, build = build, hp = build.maxHp, spent = spent.plus(CHANNEL_DIVINITY_POOL, 2))
}

private val WITHOUT_HEALING_WORD = listOf(BLESS, CURE_WOUNDS, GUIDING_BOLT)

private fun withThePlayerDying(cleric: Actor) =
    theCompanionAmong(cleric, aGoblin() to Square(5, 4), playerAt = Square(6, 5), playerHp = 0)

class PartyStabiliseSpellTest {
    @Test
    fun `a level 2 cleric keeps its healing word on the dying player, cast with its bonus action`() {
        // Given
        val fight = withThePlayerDying(aClericCompanionOf(2))
        val expected = HEALING_WORD_ON_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a life cleric with its level 1 slots spent keeps its healing word on the dying player`() {
        // Given
        val fight = withThePlayerDying(aClericCompanionOf(3, spent = slotsSpent(1 to 4)))
        val expected = HEALING_WORD_ON_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 cleric knowing no healing word keeps its cure wounds aimed at the dying player`() {
        // Given
        val fight = withThePlayerDying(aClericCompanionOf(2, WITHOUT_HEALING_WORD))
        val expected = CURE_WOUNDS_ON_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a life cleric knowing no healing word makes the player stable rather than aid three`() {
        // Given
        val fight = withThePlayerDying(aClericCompanionOf(3, WITHOUT_HEALING_WORD, slotsSpent(1 to 4)))
        val expected = HELPING_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric knowing only healing word keeps it on the hurt player though a friend beside it is dying`() {
        // Given
        val fight = anArena(
            aClericCompanionOf(2, listOf(HEALING_WORD)) to Square(5, 5),
            aGoblin() to Square(5, 4),
            thePlayer(SRD_FIGHTER, hp = 3) to Square(6, 5),
            aCompanion(ActorId("down"), hp = 0, failures = 1) to Square(4, 5),
        )
        val expected = HEALING_WORD_ON_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
