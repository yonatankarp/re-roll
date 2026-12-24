package com.yonatankarp.reroll.dnd.view.cue

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.dnd.view.board.GOBLIN_2
import com.yonatankarp.reroll.dnd.view.board.HOLLIS
import com.yonatankarp.reroll.dnd.view.board.THE_ROOM
import com.yonatankarp.reroll.dnd.view.board.THE_ROOM_CROPPED
import com.yonatankarp.reroll.dnd.view.board.aFightOn
import com.yonatankarp.reroll.dnd.view.board.aGoblin
import com.yonatankarp.reroll.dnd.view.board.groundOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What the board plays of each thing that happens: Hollis Brand at the roadside against two goblin warriors, and in a
// room where a goblin stands behind the wall, out of the party's sight.

private fun cued(event: DndEvent, before: DndState = THE_ROADSIDE): Cue? = THE_VIEW.cue(Occurrence.Own(event), before)

private fun cued(event: NarrativeEvent, before: DndState = THE_ROADSIDE): Cue? = THE_VIEW.cue(Occurrence.Told(event), before)

/** The room: Hollis by the door's side, a goblin behind the wall out of sight and Goblin 2 in sight. */
private val THE_ROOM_FIGHT = aFightOn(
    groundOf(THE_ROOM), HOLLIS to Square(1, 0), aGoblin() to Square(9, 1), aGoblin(GOBLIN_2) to Square(3, 1),
    picture = THE_ROOM_CROPPED,
)

private val A_HIT = AttackOutcome.Hit(critical = false)

private fun hollisAttacks(action: KnownAction.Id) =
    DndEvent.RollReported(ActorId.PLAYER, D20Face.of(14), 19, Against.Attack(ROADSIDE_GOBLIN_1, 15, A_HIT, action))

class CuesTest {
    @Test
    fun `hollis's longsword is rolled at the goblin as a melee blow, with the journal's roll`() {
        // Given
        val event = hollisAttacks(KnownAction.Id.Wielded(srdItem("longsword")))
        val expected = Cue.Rolled(
            ActorId.PLAYER, ROADSIDE_GOBLIN_1, THE_VIEW.roll(event, THE_ROADSIDE)!!,
            Cue.Rolled.Attack("Longsword", Cue.Rolled.Attack.Style.Melee),
        )

        // When
        val actual = cued(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's shortbow, a thrown dagger and a spell are a shot, a throw and a spell`() {
        // Given: who attacks with what, and how the board plays it
        val table = listOf(
            Triple(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(1), Cue.Rolled.Attack("Shortbow", Cue.Rolled.Attack.Style.Ranged)),
            Triple(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), Cue.Rolled.Attack("Scimitar", Cue.Rolled.Attack.Style.Melee)),
            Triple(ActorId.PLAYER, KnownAction.Id.Thrown(srdItem("dagger")), Cue.Rolled.Attack("Throw Dagger", Cue.Rolled.Attack.Style.Ranged)),
            Triple(ActorId.PLAYER, KnownAction.Id.Cast(spellId("fire-bolt")), Cue.Rolled.Attack("Fire Bolt", Cue.Rolled.Attack.Style.Spell)),
        )
        val expected = table.map { it.third }

        // When
        val actual = table.map { (by, action, _) ->
            val target = if (by == ActorId.PLAYER) ROADSIDE_GOBLIN_1 else ActorId.PLAYER
            listOfNotNull(cued(DndEvent.RollReported(by, D20Face.of(9), 13, Against.Attack(target, 15, AttackOutcome.Miss, action))))
                .filterIsInstance<Cue.Rolled>().single().attack
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check and a death save are rolled at no one, with no attack`() {
        // Given
        val check = DndEvent.RollReported(ActorId.PLAYER, D20Face.of(12), 14, Against.Check(Dc.of(15), Against.Check.Made.WithSkill(Skill.Athletics)))
        val save = DndEvent.DeathSaveRolled(ActorId.PLAYER, D20Face.of(7), 7)
        val expected = listOf(
            Cue.Rolled(ActorId.PLAYER, null, THE_VIEW.roll(check, THE_ROADSIDE)!!),
            Cue.Rolled(ActorId.PLAYER, null, THE_VIEW.roll(save, THE_ROADSIDE)!!),
        )

        // When
        val actual = listOf(cued(check), cued(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save made is resisted by the ability saved with, a save failed plays nothing`() {
        // Given
        val made = DndEvent.RollReported(ROADSIDE_GOBLIN_1, D20Face.of(15), 14, Against.Save(Ability.Wisdom, Dc.of(13)))
        val failed = DndEvent.RollReported(ROADSIDE_GOBLIN_1, D20Face.of(5), 4, Against.Save(Ability.Wisdom, Dc.of(13)))
        val expected = listOf(
            Cue.Resisted(ROADSIDE_GOBLIN_1, "Wisdom save", "Goblin Warrior 1 succeeds on the Wisdom save."),
            null,
        )

        // When
        val actual = listOf(cued(made), cued(failed))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hurt by a critical hit is left with what remains of its hit points`() {
        // Given
        val expected = Cue.Hurt(ROADSIDE_GOBLIN_1, 4, "Goblin Warrior 1 takes 4 slashing damage from a critical hit.", true, 0.6f)

        // When
        val actual = cued(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 4, critical = true, massive = false, type = DamageType.Slashing))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis healed is left with what remains of the hit points`() {
        // Given
        val hurt = THE_ROADSIDE.apply(DndEvent.Damaged(ActorId.PLAYER, 6, critical = false, massive = false))
        val maxHp = THE_ROADSIDE.actors.getValue(ActorId.PLAYER).hp
        val expected = Cue.Healed(ActorId.PLAYER, 2, "Hollis Brand regains 2 HP.", (maxHp - 4).toFloat() / maxHp)

        // When
        val actual = cued(DndEvent.Healed(ActorId.PLAYER, 2), hurt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis revived rises to the one hit point, not as a heal`() {
        // Given
        val maxHp = THE_ROADSIDE.actors.getValue(ActorId.PLAYER).hp
        val down = THE_ROADSIDE.apply(DndEvent.Damaged(ActorId.PLAYER, maxHp, critical = false, massive = false))
        val expected = Cue.Rose(ActorId.PLAYER, "Hollis Brand is revived.", 1f / maxHp)

        // When
        val actual = cued(DndEvent.Revived(ActorId.PLAYER, 1), down)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis revived from the dead rises to a share of hit points above none`() {
        // Given
        val maxHp = THE_ROADSIDE.actors.getValue(ActorId.PLAYER).hp
        val dead = THE_ROADSIDE.apply(DndEvent.ExhaustedToDeath(ActorId.PLAYER))
        val expected = true to Cue.Rose(ActorId.PLAYER, "Hollis Brand is revived.", 1f / maxHp)

        // When
        val rose = cued(DndEvent.Revived(ActorId.PLAYER, 1), dead) as Cue.Rose
        val actual = (dead.actors.getValue(ActorId.PLAYER).isDead && checkNotNull(rose.health) > 0f) to rose

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's attack lost is cued on the goblin in the system's words`() {
        // Given
        val event = DndEvent.AttackLost(ROADSIDE_GOBLIN_1, KnownAction.Id.Printed(0), ActorId.PLAYER, DndEvent.AttackLost.Why.Moved)
        val expected = Cue.Lost(ROADSIDE_GOBLIN_1, "Goblin Warrior 1's attack with Scimitar is lost: Hollis Brand was moved out of reach.")

        // When
        val actual = cued(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin knocked prone gains the condition, a goblin dodging gains none`() {
        // Given
        val prone = anEffect("srd52:item/longsword", ActiveEffect.What.Has(Condition.Prone))
        val dodging = anEffect("dodge", ActiveEffect.What.Took(Tactic.Dodge))
        val expected = listOf(Cue.Gained(ROADSIDE_GOBLIN_1, "Prone", "Goblin Warrior 1 is prone."), null)

        // When
        val actual = listOf(cued(DndEvent.EffectAdded(ROADSIDE_GOBLIN_1, prone)), cued(DndEvent.EffectAdded(ROADSIDE_GOBLIN_1, dodging)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hiding gains no invisible, a goblin turned invisible by a spell does`() {
        // Given
        val hidden = ActiveEffect(ActiveEffect.Source.ofTactic("hide"), ROADSIDE_GOBLIN_1, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.UntilEnded)
        val spell = anEffect("srd52:spell/invisibility", ActiveEffect.What.Has(Condition.Invisible))
        val expected = listOf(null, Cue.Gained(ROADSIDE_GOBLIN_1, "Invisible", "Goblin Warrior 1 is invisible."))

        // When
        val actual = listOf(cued(DndEvent.EffectAdded(ROADSIDE_GOBLIN_1, hidden)), cued(DndEvent.EffectAdded(ROADSIDE_GOBLIN_1, spell)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis down and a goblin defeated each fall with the line told of it`() {
        // Given
        val expected = listOf(
            Cue.Down(ActorId.PLAYER, "Hollis Brand is down!"),
            Cue.Down(ROADSIDE_GOBLIN_1, "Goblin Warrior 1 is defeated."),
        )

        // When
        val actual = listOf(cued(NarrativeEvent.ActorDowned(ActorId.PLAYER)), cued(NarrativeEvent.ActorDefeated(ROADSIDE_GOBLIN_1)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight begins with the side the story caught unaware surprised, or neither`() {
        // Given: the side caught, and who is surprised on the board
        val table = listOf(Actor.Side.Party to Cue.Surprised.Party, Actor.Side.Enemy to Cue.Surprised.Foes, null to null)
        val expected = table.map { Cue.Began(it.second) }

        // When
        val actual = table.map { (caught, _) ->
            val before = caught?.let { HOLLIS_CHOSEN.apply(DndEvent.SurpriseSet(it)) } ?: HOLLIS_CHOSEN
            val started = THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, before, seeded("start-0")).events
                .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.CombatStarted>().first()
            cued(started, before)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight ends won, lost or run from`() {
        // Given: how the fight ended, and how the board plays it
        val table = listOf(
            NarrativeEvent.EncounterEnded(ROADSIDE_FIGHT.id, Encounter.Outcome.Victory) to Cue.Outcome.Victory,
            NarrativeEvent.EncounterEnded(ROADSIDE_FIGHT.id, Encounter.Outcome.Defeat) to Cue.Outcome.Defeat,
            NarrativeEvent.EncounterEnded(ROADSIDE_FIGHT.id, Encounter.Outcome.Flee) to Cue.Outcome.Over,
            NarrativeEvent.PartyDefeated to Cue.Outcome.Defeat,
        )
        val expected = table.map { Cue.Ended(it.second) }

        // When
        val actual = table.map { cued(it.first) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell slot spent is a spell cast, a hit die spent is none`() {
        // Given
        val expected = listOf(Cue.Cast(ActorId.PLAYER, "Hollis Brand spends a level 1 spell slot."), null)

        // When
        val actual = listOf(
            cued(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(1), 1)),
            cued(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 1)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passes to the next in the order`() {
        // Given
        val fight = THE_ROADSIDE.combat!!
        val expected = Cue.Turned(fight.order[fight.index + 1])

        // When
        val actual = cued(DndEvent.TurnAdvanced)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin steps to its square, straight there`() {
        // Given
        val expected = Cue.Moved(GOBLIN_2, Combat.Square(4, 2))

        // When
        val actual = cued(DndEvent.Moved(GOBLIN_2, Square(4, 2), 5), THE_ROOM_FIGHT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walking through the gap in the wall plays its walk along every square of it, in order`() {
        // Given
        val walked = listOf(Square(3, 1), Square(4, 2), Square(5, 3), Square(6, 3), Square(7, 3))
        val expected = Cue.Moved(
            GOBLIN_2, Combat.Square(7, 3),
            listOf(Combat.Square(3, 1), Combat.Square(4, 2), Combat.Square(5, 3), Combat.Square(6, 3), Combat.Square(7, 3)),
        )

        // When
        val actual = cued(DndEvent.Moved(GOBLIN_2, Square(7, 3), 20, walked), THE_ROOM_FIGHT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of sight plays nothing but its attack on hollis`() {
        // Given
        val attack = DndEvent.RollReported(GOBLIN, D20Face.of(9), 13, Against.Attack(ActorId.PLAYER, 16, AttackOutcome.Miss))
        val expected = listOf(null, null, Cue.Rolled(GOBLIN, ActorId.PLAYER, THE_VIEW.roll(attack, THE_ROOM_FIGHT)!!))

        // When
        val actual = listOf(
            cued(DndEvent.Moved(GOBLIN, Square(10, 1), 5), THE_ROOM_FIGHT),
            cued(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false), THE_ROOM_FIGHT),
            cued(attack, THE_ROOM_FIGHT),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin stepping out from behind the wall into sight plays its step`() {
        // Given
        val expected = Cue.Moved(GOBLIN, Combat.Square(5, 3))

        // When
        val actual = cued(DndEvent.Moved(GOBLIN, Square(5, 3), 20), THE_ROOM_FIGHT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of a fight a spell cast and a heal play nothing`() {
        // Given
        val expected = listOf(null, null)

        // When
        val actual = listOf(
            cued(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(1), 1), HOLLIS_CHOSEN),
            cued(DndEvent.Healed(ActorId.PLAYER, 2), HOLLIS_CHOSEN),
        )

        // Then
        assertEquals(expected, actual)
    }
}
