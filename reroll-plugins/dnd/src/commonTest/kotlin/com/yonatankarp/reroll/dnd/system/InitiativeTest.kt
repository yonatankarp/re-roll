package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Initiative on the road on d20s showing 15, 4, 12 and 9 in turn: the player rolls first, then the two goblins
// (Initiative +2 each). The fighter adds +3 (Dexterity +1 and Alert's +2), the wizard +4.

private val PLAYER = ActorId.PLAYER

/** The order a fight on [encounter] begins in from [state], and the d20s it took from [faces]. */
private fun initiativeOn(
    state: DndState,
    encounter: DndEncounter,
    vararg faces: Int,
    rules: DndSystem = THE_RULES,
): Pair<List<ActorId>?, List<Dice.Roll>> {
    val dice = ScriptedDice(faces.toList())
    val begun = state.after(rules.startEncounter(encounter, NO_WAY_OUT, state, dice).events)
    return begun.combat?.order to faces.take(faces.size - dice.left.size).map(::d20)
}

private fun theFighter(change: (Actor) -> Actor = { it }) = aRunAs(SRD_FIGHTER).withPlayer(change)

/** A curse that gives Disadvantage on checks with [ability], lasting until ended. */
private fun cursedOnChecksWith(ability: Ability) = ActiveEffect(
    ActiveEffect.Source.of("test:curse"), PLAYER, ActiveEffect.What.Changes(Modifier.DisadvantageOnChecksWith(ability)),
    ActiveEffect.Lasts.UntilEnded,
)

/** A goblin the party ran from, unhurt, with [exhaustion] levels of Exhaustion. */
private fun aGoblinLeft(exhaustion: Int) = Retreat.Foe(10, 0, Actor.Spent.Nothing, emptyList(), Actor.Exhaustion.of(exhaustion))

private fun theWizardExhausted(levels: Int) =
    aRunAs(SRD_WIZARD).withPlayer { it.copy(exhaustion = Actor.Exhaustion.of(levels)) }

/** A made-up stat block: a goblin warrior at 4 Hit Points whose printed Initiative is -1 for all its Dexterity +2. */
private val SLOWPOKE = Monster(
    15, 4, abilityScores(8, 15, 10, 10, 8, 8), 2, 1, emptyList(), null, initiative = -1, speed = 30,
    damageResponse = DamageResponse.None, advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
)
private val SLOWPOKE_ID = requireNotNull(ContentId.parse("test:monster/slowpoke"))

private val SLOW_FIGHT = encounterOf(
    "test-fight", null, DndEncounter.Fielded(SLOWPOKE_ID, 2), DndEncounter.Fielded(GOBLIN_WARRIOR, 1),
)

private val WITH_SLOWPOKES = DndSystem(
    when (
        val result =
            Rulebook.of(listOf(SRD_ROGUE), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + (Monster.Id(SLOWPOKE_ID) to SLOWPOKE), items = emptyMap())
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

private val SLOWPOKE_1 = ActorId("test-fight:slowpoke-1")
private val SLOWPOKE_2 = ActorId("test-fight:slowpoke-2")
private val FAST_GOBLIN = ActorId("test-fight:goblin-warrior-1")

class InitiativeTest {
    @Test
    fun `each rolls one d20 and the highest total goes first`() {
        // Given
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = initiativeOn(theFighter(), ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible character rolls initiative with advantage`() {
        // Given: the fighter keeps 15 of 15 and 4; the goblins roll 12 and 9
        val invisible = theFighter { it.copy(effects = listOf(conditioned(Condition.Invisible))) }
        val expected =
            listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = initiativeOn(invisible, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated character rolls initiative with disadvantage`() {
        // Given: the stunned fighter keeps 4 of 15 and 4
        val stunned = theFighter { it.copy(effects = listOf(conditioned(Condition.Stunned))) }
        val expected =
            listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = initiativeOn(stunned, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `invisible and incapacitated at once roll one d20`() {
        // Given
        val both = theFighter {
            it.copy(effects = listOf(conditioned(Condition.Invisible), conditioned(Condition.Stunned)))
        }
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = initiativeOn(both, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned fighter rolls initiative with disadvantage`() {
        // Given: the poisoned fighter keeps 4 of 15 and 4
        val poisoned = theFighter { it.copy(effects = listOf(conditioned(Condition.Poisoned))) }
        val expected =
            listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = initiativeOn(poisoned, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `invisible and poisoned cancel on initiative`() {
        // Given
        val both = theFighter {
            it.copy(effects = listOf(conditioned(Condition.Invisible), conditioned(Condition.Poisoned)))
        }
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = initiativeOn(both, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `untrained armour gives initiative disadvantage`() {
        // Given: the wizard in chain mail keeps 4 of 15 and 4
        val armoured = aRunAs(SRD_WIZARD).withPlayer {
            it.copy(inventory = Actor.Inventory(listOf(srdItem("chain-mail")), emptyList()))
        }
        val expected =
            listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = initiativeOn(armoured, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a curse on dexterity checks gives initiative disadvantage`() {
        // Given: the cursed fighter keeps 4 of 15 and 4
        val cursed = theFighter { it.copy(effects = listOf(cursedOnChecksWith(Ability.Dexterity))) }
        val expected =
            listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER) to listOf(d20(15), d20(4), d20(12), d20(9))

        // When
        val actual = initiativeOn(cursed, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a curse on strength checks leaves initiative alone`() {
        // Given
        val cursed = theFighter { it.copy(effects = listOf(cursedOnChecksWith(Ability.Strength))) }
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = initiativeOn(cursed, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a halfling's initiative of 1 is rolled again`() {
        // Given: the 15 in the place of the 1
        val halfling = theFighter { it.copy(build = fighterPregen(1, HALFLING).built()) }
        val expected =
            listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(1), d20(15), d20(4), d20(12))

        // When
        val actual = initiativeOn(halfling, ROADSIDE_FIGHT, 1, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the party ran from while it was exhausted takes 2 off its initiative`() {
        // Given: the first goblin's 12 with 2, less 2, falls behind the second's 11 with 2
        val left = Retreat(mapOf(ROADSIDE_GOBLIN_1 to aGoblinLeft(exhaustion = 1), ROADSIDE_GOBLIN_2 to aGoblinLeft(exhaustion = 0)), emptySet())
        val ranFrom = aRunAs(SRD_FIGHTER).after(listOf(Occurrence.Own(DndEvent.Retreated(ROADSIDE_FIGHT.id, left))))
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(12), d20(11))

        // When
        val actual = initiativeOn(ranFrom, ROADSIDE_FIGHT, 15, 12, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying character at 0 hit points rolls initiative as usual`() {
        // Given
        val dying = theFighter { it.copy(hp = 0) }
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1) to listOf(d20(15), d20(4), d20(12))

        // When
        val actual = initiativeOn(dying, ROADSIDE_FIGHT, 15, 4, 12, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's initiative of 4 beats a goblin's 11 on a 10`() {
        // Given
        val expected =
            listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2) to listOf(d20(10), d20(11), d20(9))

        // When
        val actual = initiativeOn(theWizardExhausted(0), ROADSIDE_FIGHT, 10, 11, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blessed wizard rolls no d4 for initiative`() {
        // Given
        val blessed = aRunAs(SRD_WIZARD).withPlayer { it.copy(effects = blessedBy(ALLY)) }
        val expected =
            listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2) to listOf(d20(10), d20(11), d20(9))

        // When
        val actual = initiativeOn(blessed, ROADSIDE_FIGHT, 10, 11, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level of exhaustion takes 2 off initiative`() {
        // Given: the wizard's 10 and 4, less 2, fall behind the first goblin's 11 and 2
        val expected =
            listOf(ROADSIDE_GOBLIN_1, PLAYER, ROADSIDE_GOBLIN_2) to listOf(d20(10), d20(11), d20(9))

        // When
        val actual = initiativeOn(theWizardExhausted(1), ROADSIDE_FIGHT, 10, 11, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion take 4 off initiative`() {
        // Given: the wizard's 10 and 4, less 4, fall behind both goblins' 9 and 11 with 2
        val expected =
            listOf(ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1, PLAYER) to listOf(d20(10), d20(9), d20(11))

        // When
        val actual = initiativeOn(theWizardExhausted(2), ROADSIDE_FIGHT, 10, 9, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `monsters that tie keep the order they are listed in`() {
        // Given: the slowpokes' 12 with -1 tie the goblin's 9 with 2, and are listed before it
        val rogue = aRunAs(SRD_ROGUE, WITH_SLOWPOKES)
        val expected =
            listOf(PLAYER, SLOWPOKE_1, SLOWPOKE_2, FAST_GOBLIN) to listOf(d20(10), d20(12), d20(12), d20(9))

        // When
        val actual = initiativeOn(rogue, SLOW_FIGHT, 10, 12, 12, 9, rules = WITH_SLOWPOKES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster adds its printed initiative, not its dexterity`() {
        // Given: the goblin's 13 with 2 beats the first slowpoke's 13 with -1, which with its Dexterity +2 would tie
        val rogue = aRunAs(SRD_ROGUE, WITH_SLOWPOKES)
        val expected =
            listOf(PLAYER, FAST_GOBLIN, SLOWPOKE_1, SLOWPOKE_2) to listOf(d20(10), d20(13), d20(10), d20(13))

        // When
        val actual = initiativeOn(rogue, SLOW_FIGHT, 10, 13, 10, 13, rules = WITH_SLOWPOKES)

        // Then
        assertEquals(expected, actual)
    }
}
