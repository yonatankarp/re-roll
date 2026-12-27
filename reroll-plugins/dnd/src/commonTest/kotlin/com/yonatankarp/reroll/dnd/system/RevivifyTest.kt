package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Revivify (SRD 5.2.1): a creature that died within the last minute, ten rounds, revives with 1 Hit Point, for a
// diamond worth 300 GP the spell consumes. Played only in the fight the creature died in. The cleric stands on 5,5 at
// level 5, its dead ally on 6,5, a goblin warrior on 5,1.

internal const val REVIVIFY_KEY = "spell:srd52:spell/revivify"

internal val REVIVIFY = Spell(
    spellId("revivify"), Spell.Level.of(3), 5,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(1), Automatic.Revival(1, 10)),
    material = Spell.Material(Coins.of(30_000), Coins.of(30_000)),
)

private val A_RING = requireNotNull(ContentId.parse("test:item/ring"))

/** An ally dead of three failed Death Saving Throws. */
private fun aDeadAlly(): Actor = anAlly(hp = 0, failures = 3)

/**
 * The cleric's turn in round [now] beside [ally] (or with it on [at]), which died in round [diedIn] (null: it did not
 * die in this fight), the party holding [gold].
 */
private fun theClericBeside(
    ally: Actor,
    diedIn: Int?,
    now: Int,
    gold: Coins = Coins.of(30_000),
    at: Square = Square(6, 5),
    terrain: Terrain = openGround(30, 30),
    spell: Spell = REVIVIFY,
): DndState {
    val arena = anArena(aClericOnlyKnowing(spell, 5, 30) to Square(5, 5), ally to at, aGoblin() to Square(5, 1), terrain = terrain)
    val fight = checkNotNull(arena.combat).let { combat -> diedIn?.let { combat.at(0, it).deathOf(ally.id, true) } ?: combat }
    return DndState(arena.actors.values.toList(), gold, arena.difficulty, fight.at(0, now))
}

private fun Played.revivalEvents(): List<DndEvent> = events.mapNotNull { (it as? Occurrence.Own)?.event }
    .filter { it is DndEvent.Revived || it is DndEvent.ExhaustionChanged || it is DndEvent.GoldSpent }

class RevivifyTest {
    @Test
    fun `an ally that died nine rounds ago is offered`() {
        // Given
        val fight = theClericBeside(aDeadAlly(), diedIn = 1, now = 10)
        val expected = listOf("$REVIVIFY_KEY|ally")

        // When
        val actual = fight.castingOffered(REVIVIFY_KEY).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ten rounds after the death it is not offered`() {
        // Given
        val fight = theClericBeside(aDeadAlly(), diedIn = 1, now = 11)

        // When
        val actual = fight.castingOffered(REVIVIFY_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an ally dead before the fight, and a dying one, are not offered`() {
        // Given
        val fights = listOf(theClericBeside(aDeadAlly(), diedIn = null, now = 2), theClericBeside(anAlly(hp = 0), diedIn = null, now = 2))

        // When
        val actual = fights.map { it.castingOffered(REVIVIFY_KEY) }

        // Then
        assertEquals(listOf(emptyList(), emptyList()), actual)
    }

    @Test
    fun `an ally fallen out of the touch's reach is not offered`() {
        // Given
        val fight = theClericBeside(aDeadAlly(), diedIn = 1, now = 2, at = Square(8, 5))

        // When
        val actual = fight.castingOffered(REVIVIFY_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `an ally kept from regaining Hit Points is not offered`() {
        // Given
        val unhealable = ActiveEffect(ActiveEffect.Source.of("test:x"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoHealing), ActiveEffect.Lasts.UntilEnded)
        val fight = theClericBeside(aDeadAlly().copy(effects = listOf(unhealable)), diedIn = 1, now = 2)

        // When
        val actual = fight.castingOffered(REVIVIFY_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a party a copper short of the diamond is not offered it`() {
        // Given
        val fight = theClericBeside(aDeadAlly(), diedIn = 1, now = 2, gold = Coins.of(29_999))

        // When
        val actual = fight.castingOffered(REVIVIFY_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `cast, the diamond is paid once and the ally revives with 1 Hit Point and its death saves reset`() {
        // Given
        val fight = theClericBeside(aDeadAlly(), diedIn = 1, now = 2, gold = Coins.of(45_000))
        val expected = listOf(DndEvent.GoldSpent(Coins.of(30_000)), DndEvent.Revived(ALLY, 1)) to
            listOf(1, 0, 0, 0) to Coins.of(15_000) to emptyMap<ActorId, Int>()

        // When
        val played = fight.played(castingAt(REVIVIFY.id, ALLY))
        val ally = played.state.actors.getValue(ALLY)
        val actual = played.revivalEvents() to
            listOf(ally.hp, ally.deathSaves.successes, ally.deathSaves.failures, if (ally.isDead) 1 else 0) to
            played.state.gold to checkNotNull(played.state.combat).died

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally that died with Exhaustion comes back with a level fewer`() {
        // Given
        val fight = theClericBeside(aDeadAlly().copy(exhaustion = Actor.Exhaustion.of(2)), diedIn = 1, now = 2)
        val expected = listOf(DndEvent.GoldSpent(Coins.of(30_000)), DndEvent.Revived(ALLY, 1), DndEvent.ExhaustionChanged(ALLY, -1)) to 1

        // When
        val played = fight.played(castingAt(REVIVIFY.id, ALLY))
        val actual = played.revivalEvents() to played.state.actors.getValue(ALLY).exhaustion.levels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally Exhausted to death comes back alive at five levels`() {
        // Given
        val fight = theClericBeside(aDeadAlly().copy(exhaustion = Actor.Exhaustion.of(6)), diedIn = 1, now = 2)
        val expected = false to 5

        // When
        val ally = fight.played(castingAt(REVIVIFY.id, ALLY)).state.actors.getValue(ALLY)
        val actual = ally.isDead to ally.exhaustion.levels

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a revived ally is attuned to nothing`() {
        // Given
        val fight = theClericBeside(aDeadAlly().copy(attuned = listOf(A_RING)), diedIn = 1, now = 2)

        // When
        val actual = fight.played(castingAt(REVIVIFY.id, ALLY)).state.actors.getValue(ALLY).attuned

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a member of the party dying in a fight is kept with the round, a foe dying is not`() {
        // Given
        val fight = theClericBeside(anAlly(hp = 0, failures = 2), diedIn = null, now = 3)
            .apply(DndEvent.Damaged(GOBLIN, 10, critical = false, massive = false))
        val expected = mapOf(ALLY to 3)

        // When
        val actual = checkNotNull(fight.apply(DndEvent.ExhaustedToDeath(ALLY)).combat).died

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally behind a wall is not offered, even within the spell's range, one in the open is`() {
        // Given
        // No square within 5 feet can be behind Total Cover on this grid, so the spell reaches 30 feet here.
        val farReaching = Spell(REVIVIFY.id, REVIVIFY.level, 30, REVIVIFY.resolves, material = REVIVIFY.material)
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(7, 4), Square(7, 5), Square(7, 6)))
        val fights = listOf(wall, openGround(30, 30)).map {
            theClericBeside(aDeadAlly(), diedIn = 1, now = 2, at = Square(8, 5), terrain = it, spell = farReaching)
        }
        val expected = listOf(emptyList(), listOf("$REVIVIFY_KEY|ally"))

        // When
        val actual = fights.map { fight -> fight.castingOffered(REVIVIFY_KEY).map { it.id.value } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bot revives the ally dead last round rather than call down sacred flame on the goblin`() {
        // Given
        val fight = theClericBeside(aDeadAlly(), diedIn = 1, now = 2)
        val expected = Option.Id("$REVIVIFY_KEY|ally")

        // When
        val actual = ARENA_RULES.policy(checkNotNull(ARENA_RULES.nextDecision(fight)), fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead member of the party keeps the round it died in through what happens to it later`() {
        // Given
        val dead = theClericBeside(anAlly(hp = 0, failures = 2), diedIn = null, now = 3).apply(DndEvent.ExhaustedToDeath(ALLY))
        val expected = mapOf(ALLY to 3)

        // When
        val actual = checkNotNull(dead.inRound(5).apply(DndEvent.ReactionRegained(ALLY)).combat).died

        // Then
        assertEquals(expected, actual)
    }
}
