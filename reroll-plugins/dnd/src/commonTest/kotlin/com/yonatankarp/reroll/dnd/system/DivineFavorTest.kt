package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DIVINE_FAVOR
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Divine Favor cast by the paladin companion on 5,5 beside a goblin warrior on 5,4: the Bonus Action and a slot, no
// Concentration, and for a minute its hits with weapons deal 1d4 Radiant more, rolled after the weapon's own and twice
// over on a Critical Hit, once however often it is cast. Its Unarmed Strike carries none, nor a spell attack, nor anyone
// else's hit; on the warlock favored and hexing, the favor's die comes before the curse's.

private val BATTLEAXE = KnownAction.Id.Wielded(srdItem("battleaxe"))

private fun own(event: DndEvent): Occurrence<DndEvent> = Occurrence.Own(event)

private fun hurt(amount: Int, type: DamageType, critical: Boolean = false) = own(DndEvent.Damaged(GOBLIN, amount, critical, false, type))

private fun theFavoredPaladinBesideAGoblin() = theCompanionAmong(aFavoredPaladin(listOf(FAVORED)), aGoblin(hp = 30) to Square(5, 4))

private fun DndState.damageOf(attacker: ActorId, action: KnownAction.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(DndFrame.AttackRoll(attacker, action, GOBLIN), *faces, rules = HEX_RULES).events
        .filter { it is Occurrence.Own && it.event is DndEvent.Damaged }

class DivineFavorTest {
    @Test
    fun `cast with the bonus action and a slot it favors the paladin with no concentration`() {
        // Given
        val fight = theCompanionAmong(aFavoredPaladin(), aGoblin() to Square(5, 4))
        val cast = DndFrame.TakeAction(ALLY, TurnChoice.Cast(DIVINE_FAVOR.id, TurnChoice.Cast.Aim.At(ALLY, TurnChoice.Use.Looks.HitPoints(12))))
        val expected = listOf(
            own(DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.BonusAction)),
            own(DndEvent.ResourceSpent(ALLY, Actor.Resource.SpellSlot(1), 1)),
            own(DndEvent.OncePerTurnUsed(ALLY, Actor.TurnMark.of("slotSpent"))),
            own(DndEvent.EffectAdded(ALLY, FAVORED)),
        )

        // When
        val actual = fight.played(cast, rules = HEX_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered on the paladin alone, not on an ally beside it`() {
        // Given
        val fight = theCompanionAmong(aFavoredPaladin(), aGoblin() to Square(5, 4), anAlly(ALLY_2) to Square(4, 5))
        val expected = listOf("spell:srd52:spell/divine-favor|ally")

        // When
        val actual = fight.offeredUnderHex("spell:srd52:spell/divine-favor")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the favored paladin's battleaxe hit deals 1d4 radiant after its slashing`() {
        // Given
        val expected = listOf(hurt(7, DamageType.Slashing), hurt(3, DamageType.Radiant))

        // When
        val actual = theFavoredPaladinBesideAGoblin().damageOf(ALLY, BATTLEAXE, 15, 5, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit doubles the favor's dice as it does the battleaxe's`() {
        // Given
        val expected = listOf(hurt(13, DamageType.Slashing, critical = true), hurt(5, DamageType.Radiant, critical = true))

        // When
        val actual = theFavoredPaladinBesideAGoblin().damageOf(ALLY, BATTLEAXE, 20, 5, 6, 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the favored paladin's unarmed strike deals no radiant, being no weapon`() {
        // Given
        val expected = listOf(hurt(3, DamageType.Bludgeoning))

        // When
        val actual = theFavoredPaladinBesideAGoblin().damageOf(ALLY, KnownAction.Id.UnarmedStrike, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's hit beside the favored paladin deals no radiant`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 3), aFavoredPaladin(listOf(FAVORED)) to Square(5, 5), aGoblin(hp = 30) to Square(5, 4),
        )
        val expected = listOf(hurt(4, DamageType.Bludgeoning))

        // When
        val actual = fight.damageOf(ActorId.PLAYER, KnownAction.Id.UnarmedStrike, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the favored warlock hexing the goblin the favor's die comes before the curse's`() {
        // Given
        val fight = theCompanionAmong(aWarlockHexing().copy(effects = listOf(FAVORED)), aGoblin(effects = listOf(hexedInRound()), hp = 30) to Square(5, 1))
        val expected = listOf(hurt(6, DamageType.Piercing), hurt(3, DamageType.Radiant), hurt(4, DamageType.Necrotic))

        // When
        val actual = fight.damageOf(ALLY, KnownAction.Id.Wielded(srdItem("light-crossbow")), 15, 5, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the favored warlock's eldritch blast carries the curse but not the favor`() {
        // Given
        val fight = theCompanionAmong(aWarlockHexing().copy(effects = listOf(FAVORED)), aGoblin(effects = listOf(hexedInRound()), hp = 30) to Square(5, 1))
        val expected = listOf(hurt(5, DamageType.Force), hurt(4, DamageType.Necrotic))

        // When
        val actual = fight.damageOf(ALLY, KnownAction.Id.Cast(ELDRITCH_BLAST.id), 15, 5, 4, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine favor cast twice while it holds adds its die once`() {
        // Given
        val twice = theCompanionAmong(aFavoredPaladin(listOf(FAVORED, FAVORED.copy(runsOut = ActiveEffect.RunsOut(ALLY, 12)))), aGoblin(hp = 30) to Square(5, 4))
        val expected = listOf(hurt(7, DamageType.Slashing), hurt(3, DamageType.Radiant))

        // When
        val actual = twice.damageOf(ALLY, BATTLEAXE, 15, 5, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the favored paladin's thrown dagger deals the favor too`() {
        // Given
        val thrower = aFavoredPaladin(listOf(FAVORED)).copy(inventory = Actor.Inventory(items("battleaxe", "dagger", "chain-mail", "shield"), emptyList()))
        val fight = theCompanionAmong(thrower, aGoblin(hp = 30) to Square(5, 1))
        val expected = listOf(hurt(5, DamageType.Piercing), hurt(2, DamageType.Radiant))

        // When
        val actual = fight.damageOf(ALLY, KnownAction.Id.Thrown(srdItem("dagger")), 15, 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favored goblin's scimitar, a stat block's attack, deals no radiant`() {
        // Given
        val fight = anArena(
            aGoblin(effects = listOf(FAVORED.copy(caster = GOBLIN))) to Square(5, 4), aFavoredPaladin() to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(20, 20),
        )
        val expected = listOf(DamageType.Slashing)

        // When
        val actual = fight.played(DndFrame.AttackRoll(GOBLIN, KnownAction.Id.Printed(0), ALLY), 19, 3, 2, rules = HEX_RULES).events
            .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.type }

        // Then
        assertEquals(expected, actual)
    }
}
