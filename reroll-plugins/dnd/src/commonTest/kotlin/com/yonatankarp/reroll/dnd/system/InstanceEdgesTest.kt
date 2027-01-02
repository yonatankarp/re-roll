package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The edges of one instance of damage dealt in parts: Temporary Hit Points it found, a Critical Hit on a hero at 0, a
// part that kills outright before the rest, a part a mark adds with Resistance to it, and healing a part gives. The
// Avatar of Death's Reaping Scythe deals its d8 face + 3 Slashing, then the face of its next d8 Necrotic (both dice
// twice on a Critical Hit); the goblin warrior's scimitar 1d6 + 2 Slashing. The wizard's maximum is 8 and the
// fighter's 12.

private val PLAYER = ActorId.PLAYER

private fun theAvatarAt(player: Actor) =
    anArena(aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 4), player to Square(5, 5))

private val RESISTING_FORCE = ActiveEffect(
    ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.Resists(DamageType.Force)), ActiveEffect.Lasts.UntilEnded,
)

// The wizard marked by the goblin with Resistance to its mark's Force, at [hp], the goblin's turn.
private fun theMarkedWizardAt(hp: Int) =
    theGoblinStriking(thePlayer(SRD_WIZARD, effects = listOf(THE_GOBLINS_MARK, RESISTING_FORCE), hp = hp)).atTurnOf(GOBLIN)

// The parts of the damage told of the player, and the player told downed or defeated, in the order they are.
private fun List<Occurrence<DndEvent>>.toldOfThePlayer() = filter { occurrence ->
    when (occurrence) {
        is Occurrence.Own -> (occurrence.event as? DndEvent.Damaged)?.actor == PLAYER
        is Occurrence.Told -> occurrence.event.let { (it as? NarrativeEvent.ActorDowned)?.actor == PLAYER || (it as? NarrativeEvent.ActorDefeated)?.actor == PLAYER }
    }
}

private fun Dealt.toldOfThePlayer() = Dealt(events.toldOfThePlayer(), rolls)

class InstanceEdgesTest {
    @Test
    fun `temporary hit points that take all of a hit's first part leave only what its second leaves over to kill`() {
        // Given: 6 Slashing all on the wizard's 6 Temporary Hit Points, then 8 Necrotic drops it from 1 with 7 over
        val wizard = thePlayer(SRD_WIZARD, hp = 1).copy(tempHp = 6)
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing), damagedBy(PLAYER, 8, DamageType.Necrotic), downed(PLAYER)), listOf(3, 8))

        // When
        val actual = dealtIn(theAvatarAt(wizard), AVATAR, REAPING_SCYTHE, PLAYER, 3, 8).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit's first part past the temporary hit points of a hero at 0 fails its death save and the second none`() {
        // Given: 7 Slashing, 2 past the fighter's 5 Temporary Hit Points, then 1 Necrotic
        val fighter = thePlayer(SRD_FIGHTER, hp = 0).copy(tempHp = 5)
        val expected = Dealt(listOf(damagedBy(PLAYER, 7, DamageType.Slashing, failures = 1), damagedBy(PLAYER, 1, DamageType.Necrotic)), listOf(4, 1))

        // When
        val actual = dealtIn(theAvatarAt(fighter), AVATAR, REAPING_SCYTHE, PLAYER, 4, 1).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit's second part fails the death save of a hero at 0 whose temporary hit points its first part used up exactly`() {
        // Given: 7 Slashing on the fighter's 7 Temporary Hit Points, then 3 Necrotic
        val fighter = thePlayer(SRD_FIGHTER, hp = 0).copy(tempHp = 7)
        val expected = Dealt(listOf(damagedBy(PLAYER, 7, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Necrotic, failures = 1)), listOf(4, 3))

        // When
        val actual = dealtIn(theAvatarAt(fighter), AVATAR, REAPING_SCYTHE, PLAYER, 4, 3).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit whose first part drops the wizard exactly to 0 fails no death save with its second`() {
        // Given: 5 Slashing takes the wizard from 5 to 0 with nothing over, then 1 Necrotic
        val expected = Dealt(listOf(damagedBy(PLAYER, 5, DamageType.Slashing), damagedBy(PLAYER, 1, DamageType.Necrotic), downed(PLAYER)), listOf(2, 1))

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_WIZARD, hp = 5)), AVATAR, REAPING_SCYTHE, PLAYER, 2, 1).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit's second part past the temporary hit points its first part only dented fails the death save of a hero at 0`() {
        // Given: 4 Slashing on the fighter's 6 Temporary Hit Points, then 4 Necrotic, 2 past the 2 left
        val fighter = thePlayer(SRD_FIGHTER, hp = 0).copy(tempHp = 6)
        val expected = Dealt(listOf(damagedBy(PLAYER, 4, DamageType.Slashing), damagedBy(PLAYER, 4, DamageType.Necrotic, failures = 1)), listOf(1, 4))

        // When
        val actual = dealtIn(theAvatarAt(fighter), AVATAR, REAPING_SCYTHE, PLAYER, 1, 4).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part that leaves the wizard standing takes nothing off what a later part leaves over to kill it`() {
        // Given: 4 Fire takes the wizard from 8 to 4, then 12 Radiant leaves 8 over, its maximum
        val fight = theAvatarAt(thePlayer(SRD_WIZARD, hp = 8))
        val expected = listOf(damagedBy(PLAYER, 4, DamageType.Fire), damagedBy(PLAYER, 12, DamageType.Radiant, massive = true, failures = 3), defeated(PLAYER))

        // When
        val actual = fight.dealt(PLAYER, mapOf(DamageType.Fire to 4, DamageType.Radiant to 12), critical = false, ARENA_RULEBOOK, ScriptedDice(emptyList())).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit in two parts on a hero at 0 fails exactly two death saves`() {
        // Given: 5 Slashing and 2 Necrotic, 7 in all, under the fighter's 12
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 5, DamageType.Slashing, critical = true, failures = 2), damagedBy(PLAYER, 2, DamageType.Necrotic, critical = true)),
            listOf(1, 1, 1, 1),
        )

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_FIGHTER, hp = 0)), AVATAR, REAPING_SCYTHE, PLAYER, 1, 1, 1, 1, critical = true).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part after one that killed the wizard outright is judged no more and the wizard is told defeated once`() {
        // Given: 11 Slashing leaves 10 over the wizard's 1, past its 8, then 2 Necrotic
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 11, DamageType.Slashing, massive = true, failures = 3), damagedBy(PLAYER, 2, DamageType.Necrotic), defeated(PLAYER)),
            listOf(8, 2),
        )

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_WIZARD, hp = 1)), AVATAR, REAPING_SCYTHE, PLAYER, 8, 2).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark's part the wizard resists counts its halved share toward killing it outright`() {
        // Given: 8 Slashing leaves 7 over the wizard's 1, and the mark's 6 Force, halved to 3, 10 in all, past its 8
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 8, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Force, massive = true, failures = 3), defeated(PLAYER)),
            listOf(6, 6),
        )

        // When
        val actual = dealtIn(theMarkedWizardAt(1), GOBLIN, SCIMITAR, PLAYER, 6, 6).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark's part the wizard resists counts no more than its halved share toward killing it outright`() {
        // Given: 5 Slashing leaves 4 over the wizard's 1, and the mark's 6 Force, halved to 3, 7 in all, short of its 8
        val expected = Dealt(listOf(damagedBy(PLAYER, 5, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Force), downed(PLAYER)), listOf(3, 6))

        // When
        val actual = dealtIn(theMarkedWizardAt(1), GOBLIN, SCIMITAR, PLAYER, 3, 6).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit in three parts counts what each leaves over past the hit points the part before left`() {
        // Given: 6 Slashing leaves 5 over the wizard's 1, 1 Necrotic 1 more, and the Avatar's mark's 2 Force 2 more,
        // 8 in all, the wizard's maximum
        val marked = ActiveEffect(
            ActiveEffect.Source.of("test:mark"), AVATAR,
            ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)), ActiveEffect.Lasts.UntilEnded,
        )
        val fight = theAvatarAt(thePlayer(SRD_WIZARD, effects = listOf(marked), hp = 1)).atTurnOf(AVATAR)
        val expected = Dealt(
            listOf(
                damagedBy(PLAYER, 6, DamageType.Slashing), damagedBy(PLAYER, 1, DamageType.Necrotic),
                damagedBy(PLAYER, 2, DamageType.Force, massive = true, failures = 3), defeated(PLAYER),
            ),
            listOf(3, 1, 2),
        )

        // When
        val actual = dealtIn(fight, AVATAR, REAPING_SCYTHE, PLAYER, 3, 1, 2).toldOfThePlayer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part a party member absorbs heals it first so a later part is judged on the hit points it then has`() {
        // Given: 6 Slashing heals the warrior from 1 to 7, then 35 Necrotic leaves 28 over, short of its 30
        val absorber = aStatBlockCreature(GOBLIN, testMonster("slash-absorbing"), Actor.Side.Party, hp = 1)
        val fight = anArena(absorber to Square(5, 5))
        val expected = listOf(healedBy(GOBLIN, 6), damagedBy(GOBLIN, 35, DamageType.Necrotic), downed(GOBLIN))

        // When
        val actual = fight.dealt(GOBLIN, mapOf(DamageType.Slashing to 6, DamageType.Necrotic to 35), critical = false, ARENA_RULEBOOK, ScriptedDice(emptyList()))

        // Then
        assertEquals(expected, actual)
    }
}
