package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SHOCKING_GRASP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion (the fighter, carrying only its longsword) on 5,5 with the turn, beside a crate on 5,4 and a barrel on 4,4,
// the player far off on 20,20. The goblin surrenders once the crate is destroyed; nothing gives up over the barrel.

private val THE_BARREL = MapObject.Id("barrel")
private val THE_GOBLIN = ActorId("goblin")
private val OVER_THE_CRATE =
    FightPlan(emptyList(), mapOf(THE_GOBLIN to FightPlan.Breaks(null, Break.Destroyed(listOf(THE_CRATE)))), emptyList())

/** The companion's fight with the crate and the barrel, each of [goblins] on its square, under [plan]. */
private fun aFightBeside(vararg goblins: Pair<Actor, Square>, plan: FightPlan = OVER_THE_CRATE): DndState = anArenaWith(
    listOf(Combat.Thing(aCrate(Square(5, 4)), 10), Combat.Thing(aCrate(Square(4, 4), id = THE_BARREL), 10)),
    aCompanion(carrying = items("longsword")) to Square(5, 5), *goblins, thePlayer(SRD_FIGHTER) to Square(20, 20), plan = plan,
)

/**
 * A cleric companion of [level] of [domain] with its mace on 5,5 beside the crate, knowing the [cantrips] (Sacred Flame)
 * and the [levelled] spells, having spent [spent], the goblin on [goblinAt], and each of [others] on its square.
 */
private fun aClericBesideTheCrate(
    goblinAt: Square,
    vararg others: Pair<Actor, Square>,
    levelled: List<Spell> = emptyList(),
    level: Int = 1,
    cantrips: List<Spell> = listOf(SACRED_FLAME),
    domain: Subclass? = null,
    spent: Actor.Spent = Actor.Spent.Nothing,
) = anArenaWith(
    listOf(Combat.Thing(aCrate(Square(5, 4)), 10)),
    aCompanion(
        pregen = SRD_CLERIC,
        build = clericPregen(level, levelled = levelled, cantrips = cantrips, domain = domain).built(),
        carrying = items("mace"),
        spent = spent,
    ) to Square(5, 5),
    aGoblin(THE_GOBLIN) to goblinAt, *others, thePlayer(SRD_FIGHTER) to Square(20, 20), plan = OVER_THE_CRATE,
)

/** This fight in its second round, [fallen] having died in the first. */
private fun DndState.withDiedLastRound(fallen: ActorId): DndState {
    val fight = checkNotNull(combat).at(0, 1).deathOf(fallen, true).at(0, 2)
    return DndState(actors.values.toList(), gold, difficulty, fight)
}

/** A burst of [radius] feet, a Dexterity save against 2d6 lightning. */
private fun aBolt(radius: Int) = MapObject.Burst(radius, Ability.Dexterity, Dc.of(15), DiceExpression(2, Die.D6), DamageType.Lightning, half = true)

/**
 * The companion with its longsword on 5,5 beside a long crate on 5,4 and 5,3 that bursts 5 feet, so not as far as the
 * companion, the goblin far off, and each of [others] on its square.
 */
private fun besideTheLongBurstingCrate(vararg others: Pair<Actor, Square>): DndState = anArenaWith(
    listOf(Combat.Thing(aCrate(Square(5, 4), Square(5, 3)).copyBursting(aBolt(5)), 10)),
    aCompanion(carrying = items("longsword")) to Square(5, 5), aGoblin(THE_GOBLIN) to Square(25, 25), *others,
    thePlayer(SRD_FIGHTER) to Square(20, 20), plan = OVER_THE_CRATE,
)

/** This object, bursting as [burst] does. */
private fun MapObject.copyBursting(burst: MapObject.Burst) =
    MapObject(id, at, ac, maxHp, immune, resists, vulnerable, threshold, fills, burst)

/**
 * A wizard companion on 5,5 beside the crate knowing no cantrip and only Mage Armor, its slots spent, holding the Spell
 * Scroll of Magic Missile and no weapon, the goblin on 15,5, in the scroll's range and out of reach.
 */
private fun aWizardWithTheScrollBesideTheCrate() = anArenaWith(
    listOf(Combat.Thing(aCrate(Square(5, 4)), 10)),
    aCompanion(
        pregen = SRD_WIZARD,
        build = buildOf(wizardScores, SAGE, wizardIncrease, listOf(wizardFirstLevelKnowing(listOf(MAGE_ARMOR), cantrips = emptyList()))).built(),
        carrying = listOf(A_SCROLL),
        spent = slotsSpent(1 to 2),
    ) to Square(5, 5),
    aGoblin(THE_GOBLIN) to Square(15, 5), thePlayer(SRD_FIGHTER) to Square(20, 20), plan = OVER_THE_CRATE,
)

/**
 * A ranger companion with Favored Enemy and only its rapier on 5,5 beside the crate, both free marks and its slots spent,
 * keeping up the mark it left on the goblin warrior dropped on 25,25, the goblin on 15,5, in the mark's range and out of
 * reach.
 */
private fun aRangerWhoseMarkedGoblinDroppedBesideTheCrate() = anArenaWith(
    listOf(Combat.Thing(aCrate(Square(5, 4)), 10)),
    aCompanion(
        pregen = SRD_FAVORED_RANGER,
        hp = 12,
        carrying = items("rapier"),
        spent = Actor.Spent(mapOf(Actor.Resource.of("favored-enemy") to 2, Actor.Resource.SpellSlot(1) to 2)),
    ).copy(concentratingOn = MARKING_FREELY) to Square(5, 5),
    aGoblin(GOBLIN_2, effects = listOf(MARKED_FREELY.copy(caster = ALLY)), hp = 0) to Square(25, 25),
    aGoblin(THE_GOBLIN) to Square(15, 5), thePlayer(SRD_FIGHTER) to Square(20, 20), plan = OVER_THE_CRATE,
)

/** The answer that attacks [thing] with the longsword. */
private fun smashingWithTheLongsword(thing: MapObject.Id): Option.Id = TurnChoice.Smash(WITH_THE_LONGSWORD, thing).option.id

class PartyObjectivesTest {
    @Test
    fun `a companion with the goblin beside it attacks the goblin, not the crate it surrenders over`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(6, 5))
        val expected = swinging("longsword", THE_GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with no foe in reach attacks the crate the goblin surrenders over`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25))
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion never attacks a crate nothing gives up over, and goes after the goblin`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25), plan = FightPlan.NONE)
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate a fallen goblin would have surrendered over is no longer worth attacking`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN, hp = 0) to Square(25, 25), aGoblin(ActorId("goblin-2")) to Square(25, 20))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion is offered only the crate a foe gives up over`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25))
        val expected = listOf(TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE), TurnChoice.Smash(BARE_HANDED, THE_CRATE))

        // When
        val actual = fight.actors.getValue(ALLY).smashes(fight, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion with no foe in reach attacks the crate the goblin flees over`() {
        // Given
        val fleeing = FightPlan(emptyList(), mapOf(THE_GOBLIN to FightPlan.Breaks(Break.Destroyed(listOf(THE_CRATE)), null)), emptyList())
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25), plan = fleeing)
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's suggested answer passes over a barrel listed first for the crate the goblin surrenders over`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(4, 4), id = THE_BARREL), 10), Combat.Thing(aCrate(Square(5, 4)), 10)),
            aCompanion(ActorId.PLAYER, carrying = items("longsword")) to Square(5, 5), aGoblin(THE_GOBLIN) to Square(25, 25),
            plan = OVER_THE_CRATE,
        )
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion makes a dying friend beside it stable rather than attack the crate`() {
        // Given
        val dying = ActorId("dying")
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25), aDyingCompanion(dying, failures = 1) to Square(6, 6))
        val expected = stabiliseOption(dying).id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion offered a spell at the goblin out of its reach does not attack the crate`() {
        // Given
        val fight = aClericBesideTheCrate(Square(15, 5))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion offered healing for a dying friend goes after the goblin, not the crate`() {
        // Given
        val dying = ActorId("dying")
        val fight = aClericBesideTheCrate(Square(25, 25), aDyingCompanion(dying) to Square(4, 5), levelled = listOf(CURE_WOUNDS))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion offered only healing for a hurt friend still up attacks the crate`() {
        // Given
        val fight = aClericBesideTheCrate(
            Square(25, 25), aCompanion(ActorId("hurt"), hp = 3) to Square(4, 5), levelled = listOf(CURE_WOUNDS),
        )
        val expected = TurnChoice.Smash(swinging("mace"), THE_CRATE).option.id

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion offered a blessing on creatures it chooses goes after the goblin, not the crate`() {
        // Given
        val fight = aClericBesideTheCrate(Square(25, 25), levelled = listOf(BLESS))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion offered to stabilise a dying friend that has failed no save goes after the goblin, not the crate`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(25, 25), aDyingCompanion(ActorId("dying")) to Square(6, 6))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion its burst would catch does not attack the crate`() {
        // Given
        val fight = anArenaWith(
            listOf(Combat.Thing(aCrate(Square(5, 4)).copyBursting(aBolt(5)), 10)),
            aCompanion(carrying = items("longsword")) to Square(5, 5), aGoblin(THE_GOBLIN) to Square(25, 25),
            thePlayer(SRD_FIGHTER) to Square(20, 20), plan = OVER_THE_CRATE,
        )
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion out of the crate's burst attacks it`() {
        // Given
        val fight = besideTheLongBurstingCrate()
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion does not attack a crate whose burst would catch a dying friend`() {
        // Given
        val fight = besideTheLongBurstingCrate(aDyingCompanion(ActorId("dying")) to Square(4, 3))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion attacks a crate whose burst would catch only a friend still up`() {
        // Given
        val fight = besideTheLongBurstingCrate(aCompanion(ActorId("friend")) to Square(4, 3))
        val expected = smashingWithTheLongsword(THE_CRATE)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion offered divine spark at the goblin out of its touch does not attack the crate`() {
        // Given
        val fight = aClericBesideTheCrate(Square(9, 5), level = 2, cantrips = listOf(SHOCKING_GRASP))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion revives a friend dead since last round rather than attack the crate`() {
        // Given
        val fallen = ActorId("fallen")
        val fight = aClericBesideTheCrate(Square(25, 25), anAlly(fallen, hp = 0, failures = 3) to Square(4, 5), levelled = listOf(REVIVIFY), level = 5)
            .withDiedLastRound(fallen)
        val expected = Option.Id("$REVIVIFY_KEY|fallen")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a life cleric companion with its slots spent offered preserve life for a hurt friend goes after the goblin, not the crate`() {
        // Given
        val fight = aClericBesideTheCrate(
            Square(25, 25), aCompanion(ActorId("hurt"), hp = 3) to Square(4, 5), level = 3, domain = LIFE_DOMAIN, spent = slotsSpent(1 to 4, 2 to 2),
        )
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion offered thunderwave aimed where it chooses does not attack the crate`() {
        // Given
        val fight = aClericBesideTheCrate(Square(8, 5), levelled = listOf(THUNDERWAVE), cantrips = emptyList())
        val expected = MOVE_ANSWER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion offered to help attack the goblin does not attack the crate`() {
        // Given
        val fight = aFightBeside(aGoblin(THE_GOBLIN) to Square(6, 5))
        val offered = listOf(TurnChoice.HelpAttack(THE_GOBLIN), TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE))
        val expected: TurnChoice? = null

        // When
        val actual = fight.objectiveSmash(fight.actors.getValue(ALLY), offered)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard companion with a scroll whose darts reach the goblin out of its reach reads it at the goblin rather than attack the crate`() {
        // Given
        val fight = aWizardWithTheScrollBesideTheCrate()
        val expected = Option.Id("item:$A_SCROLL|goblin")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ranger companion offered to move its mark from a dropped goblin to one out of its reach goes after the goblin, not the crate`() {
        // Given
        val fight = aRangerWhoseMarkedGoblinDroppedBesideTheCrate()
        val expected = MOVE_ANSWER

        // When
        val actual = fight.favoredRangersAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
