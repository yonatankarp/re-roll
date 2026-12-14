package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party's judge weighs a companion cleric's Aid, Lesser Restoration and Shield of Faith worth, less the slot's
// price. Aid: for each of the three it would aid most, a twentieth of an average foe's round for the raised maximum
// (nothing where anyone's Aid already raises it, as a maximum counts each spell once) and what healing 5 is worth.
// Lesser Restoration: as much of the greater
// of the creature's round and half an average foe's as the worst condition it ends hampers it. Shield of Faith: a twelfth
// or so of the greater of the creature's round and half an average foe's, nothing where anyone's already wards it, as
// a spell's ward counts once. Bless, likewise, adds nothing on a creature anyone's Bless already holds. The cleric
// companion on 5,5 (the level 3 Life cleric, or the level 1 cleric knowing Shield of Faith), a goblin warrior beside it
// on 5,4, and the fighter pregen (or the wizard's) as the player on 6,5.

private val PLAYER = ActorId.PLAYER

private val AIDING = TurnChoice.Cast(AID.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))

private fun restoring(target: ActorId) = TurnChoice.Cast(LESSER_RESTORATION.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(0)))

private fun shielding(target: ActorId) = TurnChoice.Cast(SHIELD_OF_FAITH.id, TurnChoice.Cast.Aim.At(target, TurnChoice.Use.Looks.HitPoints(0)))

private val BLESSING_THREE_OF_ITS_SIDE = Option.Id("spell:srd52:spell/bless|pick")

private val BLESSING_THREE = TurnChoice.Cast(BLESS.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)))

/** Another cleric's, standing apart from this fight. */
private val ANOTHER_CLERIC = ActorId("cleric-2")

/** Channel Divinity's uses spent, and [levels] of slots. */
private fun usesAnd(vararg levels: Pair<Int, Int>) = slotsSpent(*levels).plus(CHANNEL_DIVINITY_POOL, 2)

/** The fight: [cleric] on 5,5, a goblin on 5,4, the [player] (the fighter) on 6,5 at [playerHp] with [onThePlayer]. */
private fun theFight(
    cleric: Actor,
    playerHp: Int? = null,
    onThePlayer: List<ActiveEffect> = emptyList(),
    player: Pregen = SRD_FIGHTER,
) = anArena(cleric to Square(5, 5), aGoblin() to Square(5, 4), thePlayer(player, effects = onThePlayer, hp = playerHp) to Square(6, 5))

/** The level 1 cleric pregen knowing Shield of Faith, as the companion. */
private fun aFaithfulCompanion(): Actor {
    val build = clericPregen(1, levelled = listOf(BLESS, CURE_WOUNDS, HEALING_WORD, GUIDING_BOLT, SHIELD_OF_FAITH)).built()
    return aCompanion(pregen = SRD_CLERIC, build = build, hp = build.maxHp)
}

/** The goblin's [condition] on a creature. */
private fun ailing(condition: Condition) = listOf(given(condition, GOBLIN))

/** [caster]'s Aid on a creature. */
private fun aidedBy(caster: ActorId) = listOf(
    ActiveEffect(ActiveEffect.Source.of("spell:srd52:spell/aid"), caster, ActiveEffect.What.Changes(Modifier.MaxHpBonus(5)), ActiveEffect.Lasts.UntilEnded),
)

/** The companion's own Aid on the player. */
private val AIDED_BY_THE_COMPANION = aidedBy(ALLY)

/** The wizard pregen's Hit Point maximum raised by an Aid. */
private const val THE_WIZARD_AIDED = 13

/** [caster]'s Shield of Faith on a creature. */
private fun wardedBy(caster: ActorId) = listOf(
    ActiveEffect(ActiveEffect.Source.of("spell:srd52:spell/shield-of-faith"), caster, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(2)), ActiveEffect.Lasts.WhileConcentrating),
)

/** The companion's own Shield of Faith on the player. */
private val WARDED_BY_THE_COMPANION = wardedBy(ALLY)

class PartyClericSpellsTest {
    @Test
    fun `aid with everyone unhurt is worth less than its level 2 slot`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)))
        val expected = -0.27070312500000004

        // When
        val actual = fight.worthOfTheTurns(AIDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid with the player at 8 is worth a little more, still less than the slot`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)), playerHp = 8)
        val expected = -0.1858828125

        // When
        val actual = fight.worthOfTheTurns(AIDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player at 8 the cleric blesses rather than aid`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)), playerHp = 8)
        val expected = BLESSING_THREE_OF_ITS_SIDE

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid with the player down is worth getting it back up`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)), playerHp = 0)
        val expected = 9.907509375000002

        // When
        val actual = fight.worthOfTheTurns(AIDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its last slot and three of its side hurt it aids them, aid being healing it keeps the slot for`() {
        // Given
        val fight = anArena(
            aClericCompanion(hp = 12, spent = usesAnd(1 to 4, 2 to 1)) to Square(5, 5),
            aGoblin() to Square(5, 4),
            thePlayer(SRD_FIGHTER, hp = 6) to Square(6, 5),
            aCompanion(ActorId("fighter"), hp = 6) to Square(4, 5),
        )
        val expected = Option.Id("spell:srd52:spell/aid|pick")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid on a player its own aid already raises adds only the healing`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)), playerHp = 8, onThePlayer = AIDED_BY_THE_COMPANION)
        val expected = -0.3041429227941177

        // When
        val actual = fight.worthOfTheTurns(AIDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lesser restoration on the poisoned player is worth a quarter of its round, less the slot`() {
        // Given
        val fight = theFight(aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)), onThePlayer = ailing(Condition.Poisoned))
        val expected = 0.21250195312500003

        // When
        val actual = fight.worthOfTheTurns(restoring(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the blinded player it is worth more`() {
        // Given
        val fight = theFight(aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)), onThePlayer = ailing(Condition.Blinded))
        val expected = 0.34531875

        // When
        val actual = fight.worthOfTheTurns(restoring(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the paralyzed player it is worth most`() {
        // Given
        val fight = theFight(aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)), onThePlayer = ailing(Condition.Paralyzed))
        val expected = 5.011453125

        // When
        val actual = fight.worthOfTheTurns(restoring(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the deafened player it is worth only a little more than the slot, the fighter's round weighed with savage attacker`() {
        // Given
        val fight = theFight(aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)), onThePlayer = ailing(Condition.Deafened))
        val expected = 0.021656249999999988

        // When
        val actual = fight.worthOfTheTurns(restoring(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the prone player, which it can't help, it is worth nothing`() {
        // Given
        val fight = theFight(aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)), onThePlayer = ailing(Condition.Prone))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(restoring(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the dying poisoned player, whose round is nothing, it is worth a quarter of half an average foe's`() {
        // Given
        val fight = theFight(aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)), playerHp = 0, onThePlayer = ailing(Condition.Poisoned))
        val expected = 0.16896445312500008

        // When
        val actual = fight.worthOfTheTurns(restoring(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a poisoned ally with nothing to hand facing the chief it is worth a quarter of half the chief's round, less the slot`() {
        // Given
        val bare = ActorId("bare")
        val fight = anArena(
            aClericCompanion(spent = Actor.Spent.Nothing.plus(CHANNEL_DIVINITY_POOL, 2)) to Square(5, 5),
            aGoblin(ActorId("chief"), statBlock = GOBLIN_CHIEF) to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(6, 6),
            anAlly(bare).copy(effects = ailing(Condition.Poisoned)) to Square(6, 5),
        )
        val expected = -0.279125

        // When
        val actual = fight.worthOfTheTurns(restoring(bare))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the poisoned cleric itself it is worth more, its round mattering more`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)).copy(effects = ailing(Condition.Poisoned)))
        val expected = 0.6244218750000001

        // When
        val actual = fight.worthOfTheTurns(restoring(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shield of faith on the player is worth a twelfth or so of half an average foe's round, less the slot`() {
        // Given
        val fight = theFight(aFaithfulCompanion())
        val expected = 0.3670734375

        // When
        val actual = fight.worthOfTheTurns(shielding(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the cleric itself it is worth a little more`() {
        // Given
        val fight = theFight(aFaithfulCompanion())
        val expected = 0.2899771875

        // When
        val actual = fight.worthOfTheTurns(shielding(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a player it already wards it is worth nothing`() {
        // Given
        val fight = theFight(aFaithfulCompanion(), onThePlayer = WARDED_BY_THE_COMPANION)
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(shielding(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric knowing shield of faith blesses rather than shield`() {
        // Given
        val fight = theFight(aFaithfulCompanion())
        val expected = BLESSING_THREE_OF_ITS_SIDE

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a player another cleric already wards it is worth nothing`() {
        // Given
        val fight = theFight(aFaithfulCompanion(), onThePlayer = wardedBy(ANOTHER_CLERIC))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(shielding(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a wizard player another cleric blesses it is weighed in full, less the slot`() {
        // Given
        val fight = theFight(aFaithfulCompanion(), onThePlayer = blessedBy(ANOTHER_CLERIC), player = SRD_WIZARD)
        val expected = 0.902671875

        // When
        val actual = fight.worthOfTheTurns(shielding(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a cleric player its own bless holds it is weighed in full, less the slot`() {
        // Given
        val fight = theFight(aFaithfulCompanion(), onThePlayer = blessedBy(PLAYER), player = SRD_CLERIC)
        val expected = 0.241250625

        // When
        val actual = fight.worthOfTheTurns(shielding(PLAYER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless beside a wizard player another cleric already blesses is worth only the cleric's own blessing, less the slot`() {
        // Given
        val fight = theFight(aFaithfulCompanion(), onThePlayer = blessedBy(ANOTHER_CLERIC), player = SRD_WIZARD)
        val expected = 0.7098918750000001

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bless beside a wizard player no one blesses is worth both blessings, less the slot`() {
        // Given
        val fight = theFight(aFaithfulCompanion(), player = SRD_WIZARD)
        val expected = 3.2298918750000003

        // When
        val actual = fight.worthOfTheTurns(BLESSING_THREE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid with a wizard player another cleric's aid raises, at its raised maximum, is worth only the cleric's own`() {
        // Given
        val fight = theFight(
            aClericCompanion(spent = usesAnd(1 to 4)), playerHp = THE_WIZARD_AIDED, onThePlayer = aidedBy(ANOTHER_CLERIC), player = SRD_WIZARD,
        )
        val expected = -0.5558437500000001

        // When
        val actual = fight.worthOfTheTurns(AIDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aid with an unhurt wizard player no one aids is worth both raises, less the slot`() {
        // Given
        val fight = theFight(aClericCompanion(spent = usesAnd(1 to 4)), player = SRD_WIZARD)
        val expected = -0.39703125000000006

        // When
        val actual = fight.worthOfTheTurns(AIDING)

        // Then
        assertEquals(expected, actual)
    }
}
