package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The party takes the difficulty's share of the damage that hurts it: a third on Story and half again on Hard,
// rounded with a half going up and never under 1; anyone else takes it all. The goblin's Scimitar (1d6 + 2) on the
// fighter beside it, and the fighter's longsword (Savage Attacker, 1d8 + 3) on a goblin of 30 Hit Points.

private val PLAYER = ActorId.PLAYER

private fun theGoblinOnTheFighter(difficulty: Difficulty, player: Actor = thePlayer(SRD_FIGHTER)) =
    anArena(aGoblin() to Square(5, 4), player to Square(5, 5)).at(difficulty)

private fun theAvatarOn(player: Actor, difficulty: Difficulty) =
    anArena(aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 4), player to Square(5, 5)).at(difficulty)

class HitShareTest {
    @Test
    fun `on story the fighter takes a third of each scimitar hit, rounded, at least 1`() {
        // Given: the d6 at 1 to 6, 3 to 8 damage
        val faces = (1..6).toList()
        val expected = listOf(1, 1, 2, 2, 2, 3).map { listOf(damagedBy(PLAYER, it, DamageType.Slashing)) }

        // When
        val actual = faces.map { dealtIn(theGoblinOnTheFighter(Difficulty.Story), GOBLIN, SCIMITAR, PLAYER, it).events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on normal the fighter takes each scimitar hit whole`() {
        // Given
        val faces = (1..6).toList()
        val expected = listOf(3, 4, 5, 6, 7, 8).map { listOf(damagedBy(PLAYER, it, DamageType.Slashing)) }

        // When
        val actual = faces.map { dealtIn(theGoblinOnTheFighter(Difficulty.Normal), GOBLIN, SCIMITAR, PLAYER, it).events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on hard the fighter takes half again, rounded, and 12 drops it`() {
        // Given
        val faces = (1..6).toList()
        val expected = listOf(5, 6, 8, 9, 11).map { listOf(damagedBy(PLAYER, it, DamageType.Slashing)) } +
            listOf(listOf(damagedBy(PLAYER, 12, DamageType.Slashing), downed(PLAYER)))

        // When
        val actual = faces.map { dealtIn(theGoblinOnTheFighter(Difficulty.Hard), GOBLIN, SCIMITAR, PLAYER, it).events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin takes the fighter's hit whole whatever the difficulty`() {
        // Given
        val table = listOf(Difficulty.Story, Difficulty.Normal, Difficulty.Hard)
        val expected = table.map { listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Slashing)) }

        // When
        val actual = table.map {
            val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 30) to Square(5, 4)).at(it)
            dealtIn(fight, PLAYER, LONGSWORD, GOBLIN, 3, 5).events
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each type is the party's share on its own`() {
        // Given: the Avatar of Death's 4 Slashing and 1 Necrotic on each difficulty
        val table = listOf(Difficulty.Story, Difficulty.Normal, Difficulty.Hard)
        val expected = listOf(1 to 1, 4 to 1, 6 to 2).map { (slashing, necrotic) ->
            listOf(damagedBy(PLAYER, slashing, DamageType.Slashing), damagedBy(PLAYER, necrotic, DamageType.Necrotic))
        }

        // When
        val actual = table.map { dealtIn(theAvatarOn(thePlayer(SRD_FIGHTER), it), AVATAR, REAPING_SCYTHE, PLAYER, 1, 1).events }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on story the share is what drops the fighter`() {
        // Given: the fighter at 1 takes 2 of 6
        val expected = listOf(damagedBy(PLAYER, 2, DamageType.Slashing), downed(PLAYER))

        // When
        val actual =
            dealtIn(theGoblinOnTheFighter(Difficulty.Story, thePlayer(SRD_FIGHTER, hp = 1)), GOBLIN, SCIMITAR, PLAYER, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on story what is left over is reckoned from the share`() {
        // Given: the wizard at 1 takes 3 of 9 Slashing, then 2 of 6 Necrotic, 4 left over in all, under its 8, and the
        // part after the one that drops it fails no death save
        val expected = listOf(damagedBy(PLAYER, 3, DamageType.Slashing), damagedBy(PLAYER, 2, DamageType.Necrotic), downed(PLAYER))

        // When
        val actual = dealtIn(theAvatarOn(thePlayer(SRD_WIZARD, hp = 1), Difficulty.Story), AVATAR, REAPING_SCYTHE, PLAYER, 6, 6).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's own share is taken in place of the difficulty's`() {
        // Given: Hard, but a fight weighed at 0.15 at its start: 8 damage is 1
        val fight = theGoblinOnTheFighter(Difficulty.Hard).sharing(PartyShare.of(0.15))
        val expected = listOf(damagedBy(PLAYER, 1, DamageType.Slashing))

        // When
        val actual = dealtIn(fight, GOBLIN, SCIMITAR, PLAYER, 6).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's share landing on a half goes up`() {
        // Given: the fighter at 30 takes 6 damage in a fight weighed at three quarters, 4.5
        val fight = theGoblinOnTheFighter(Difficulty.Normal, thePlayer(SRD_FIGHTER, hp = 30)).sharing(PartyShare.of(0.75))
        val expected = listOf(damagedBy(PLAYER, 5, DamageType.Slashing))

        // When
        val actual = dealtIn(fight, GOBLIN, SCIMITAR, PLAYER, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's share of three twentieths turns a critical hit's 10 into 2`() {
        // Given
        val fight = theGoblinOnTheFighter(Difficulty.Normal, thePlayer(SRD_FIGHTER, hp = 30)).sharing(PartyShare.of(0.15))
        val expected = listOf(damagedBy(PLAYER, 2, DamageType.Slashing, critical = true))

        // When
        val actual = dealtIn(fight, GOBLIN, SCIMITAR, PLAYER, 4, 4, critical = true).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's share is the party's only, so a goblin still takes the fighter's hit whole`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER).copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK)) to Square(5, 5),
            aGoblin(hp = 30) to Square(5, 4),
        ).sharing(PartyShare.of(0.15))
        val expected = listOf(damagedBy(GOBLIN, 7, DamageType.Slashing))

        // When
        val actual = dealtIn(fight, PLAYER, LONGSWORD, GOBLIN, 4).events

        // Then
        assertEquals(expected, actual)
    }
}

/** The same fight with [share] as the party's share of damage, as weighed at its start. */
private fun DndState.sharing(share: PartyShare): DndState {
    val combat = checkNotNull(combat)
    return DndState(
        actors.values.toList(), gold, difficulty,
        Combat(
            combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
            combat.options, combat.loot, combat.calmRounds, emptyMap(), share,
            combat.dropped,
        ),
    )
}
