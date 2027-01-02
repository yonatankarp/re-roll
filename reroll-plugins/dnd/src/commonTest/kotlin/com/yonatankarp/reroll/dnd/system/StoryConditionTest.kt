package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A condition the story leaves for the party's next fight: each member it reaches that is not immune saves, if there
// is a save, and on a failure carries it to the next fight, where it takes hold as the fight starts, given by the first
// creature there of its source's stat block, and ends with that fight. The roadside fight (two goblin warriors) on d20s
// showing the faces given in turn: the player rolls Initiative first, then the two goblins.

private val PLAYER = ActorId.PLAYER
private val THE_WARRIORS = Monster.Id(GOBLIN_WARRIOR)
private val THE_CHIEF = Monster.Id(GOBLIN_CHIEF)
private val THE_FACES = intArrayOf(15, 4, 12, 9, 7, 3)

/** The fighter's run, with the rogue along when [withRogue]. */
private fun theParty(withRogue: Boolean = false): DndState =
    aRunAs(SRD_FIGHTER).let { if (withRogue) it.joinedBy(aCompanion(ALLY, SRD_ROGUE)) else it }

private fun fearOfTheWarriors(who: DndEffect.Contagion.Who = DndEffect.Contagion.Who.Player, save: Disease.Save? = null, rounds: Int? = null) =
    DndEffect.StoryCondition(Condition.Frightened, THE_WARRIORS, who, save, rounds)

/** What the story leaving [effect] on [this] run does on d20s showing [faces]. */
private fun DndState.leaving(effect: DndEffect.StoryCondition, vararg faces: Int, rules: DndSystem = THE_RULES): List<Occurrence<DndEvent>> =
    rules.applyEffect(effect, this, ScriptedDice(faces.toList())).events

/** [this] run once the story has left [effect], on d20s showing [faces]. */
private fun DndState.left(effect: DndEffect.StoryCondition, vararg faces: Int): DndState = after(leaving(effect, *faces))

/** The roadside fight (or [encounter]) begun from [this] run on [THE_FACES]: what it does. */
private fun DndState.beginning(encounter: DndEncounter = ROADSIDE_FIGHT): List<Occurrence<DndEvent>> =
    THE_RULES.startEncounter(encounter, NO_WAY_OUT, this, ScriptedDice(THE_FACES.toList())).events

private fun DndState.begun(encounter: DndEncounter = ROADSIDE_FIGHT): DndState =
    after(beginning(encounter))

/** The effects the story's conditions add as the fight begins. */
private fun List<Occurrence<DndEvent>>.storyEffects(): List<Pair<ActorId, ActiveEffect>> = mapNotNull { occurrence ->
    ((occurrence as? Occurrence.Own)?.event as? DndEvent.EffectAdded)
        ?.takeIf { it.effect.source.toString().startsWith("story:") }?.let { it.actor to it.effect }
}

private fun pendingOf(occurrences: List<Occurrence<DndEvent>>): List<PendingCondition> =
    occurrences.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.ConditionPending)?.pending }

private fun story(condition: Condition, caster: ActorId, bearer: ActorId = PLAYER, runsOut: ActiveEffect.RunsOut? = null) =
    ActiveEffect(
        ActiveEffect.Source.ofStory(condition), caster, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded,
        runsOut = runsOut,
    ).let { bearer to it }

class StoryConditionTest {
    @Test
    fun `a fear of the goblin warriors waits for the next fight and is the player's alone unless written`() {
        // Given
        val expected = listOf(PendingCondition(PLAYER, Condition.Frightened, THE_WARRIORS))

        // When
        val actual = theParty(withRogue = true).left(fearOfTheWarriors()).pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each companion saves, and one that fails carries it while one that passes carries nothing`() {
        // Given: a Wisdom save against DC 15 on a 2, then the player passes on a 19 for the party
        val effect = fearOfTheWarriors(DndEffect.Contagion.Who.Party, Disease.Save(Ability.Wisdom, Dc.of(15)))
        val expected = listOf(PendingCondition(ALLY, Condition.Frightened, THE_WARRIORS))

        // When
        val actual = pendingOf(theParty(withRogue = true).leaving(effect, 19, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save passed leaves the player without the condition, its roll told`() {
        // Given
        val effect = fearOfTheWarriors(save = Disease.Save(Ability.Wisdom, Dc.of(5)))
        val expected = listOf<PendingCondition>() to 1

        // When
        val actual = theParty().leaving(effect, 19).let { pendingOf(it) to it.size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save failed leaves the condition, its roll told`() {
        // Given
        val effect = fearOfTheWarriors(save = Disease.Save(Ability.Wisdom, Dc.of(15)))
        val expected = listOf(PendingCondition(PLAYER, Condition.Frightened, THE_WARRIORS)) to 2

        // When
        val actual = theParty().leaving(effect, 2).let { pendingOf(it) to it.size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature on the party's side, not a character, is passed over`() {
        // Given
        val summoned = Actor(
            ActorId("summoned"), Actor.Side.Party, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0),
            Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            build = null, heroicInspiration = false, monster = THE_WARRIORS,
        )
        val expected = listOf(PendingCondition(PLAYER, Condition.Poisoned))

        // When
        val actual = theParty().joinedBy(summoned).left(DndEffect.StoryCondition(Condition.Poisoned, who = DndEffect.Contagion.Who.Party)).pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear left on the whole party waits on each member`() {
        // Given
        val expected = listOf(PendingCondition(PLAYER, Condition.Frightened, THE_WARRIORS), PendingCondition(ALLY, Condition.Frightened, THE_WARRIORS))

        // When
        val actual = theParty(withRogue = true).left(fearOfTheWarriors(DndEffect.Contagion.Who.Party)).pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition left on someone not in the run is refused`() {
        // Given
        val expected = "Unknown actor nobody"

        // When
        val actual = assertFailsWith<Refusal> {
            theParty().after(DndEvent.ConditionPending(PendingCondition(ActorId("nobody"), Condition.Poisoned)))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companions are the party less the player`() {
        // Given
        val expected = listOf(ALLY)

        // When
        val actual = theParty(withRogue = true).left(fearOfTheWarriors(DndEffect.Contagion.Who.Companions)).pending.map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member immune to the condition is passed over without a save`() {
        // Given: a goblin made up immune to Poisoned, on the party's side
        val goblin = Actor(
            GOBLIN, Actor.Side.Party, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, Monster.Id(immuneTo(Condition.Poisoned)),
        )
        val effect = DndEffect.StoryCondition(Condition.Poisoned, who = DndEffect.Contagion.Who.Companions, save = Disease.Save(Ability.Constitution, Dc.of(15)))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theParty().joinedBy(goblin).leaving(effect, rules = PARTY_RULES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the rules do not play from a story leaves nothing`() {
        // Given
        val expected = listOf(emptyList<Occurrence<DndEvent>>(), emptyList(), emptyList())

        // When
        val actual = listOf(Condition.Grappled, Condition.Invisible, Condition.Deafened).map {
            theParty().leaving(DndEffect.StoryCondition(it, save = Disease.Save(Ability.Wisdom, Dc.of(15))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fear takes hold as the fight starts, given by the first goblin warrior, and is spent`() {
        // Given
        val expected = listOf(story(Condition.Frightened, ROADSIDE_GOBLIN_1)) to emptyList<PendingCondition>()

        // When
        val actual = theParty().left(fearOfTheWarriors()).let { it.beginning().storyEffects() to it.begun().pending }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fear ends with its fight, and the fight after has none`() {
        // Given
        val expected = emptyList<ActiveEffect>() to emptyList<Pair<ActorId, ActiveEffect>>()

        // When
        val ended = theParty().left(fearOfTheWarriors()).begun().after(DndEvent.CombatEnded)
        val actual = ended.actors.getValue(PLAYER).effects to ended.beginning().storyEffects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear for two rounds runs out as the player's turn in the third round starts`() {
        // Given
        val expected = 3 to PLAYER

        // When
        var state = theParty().left(fearOfTheWarriors(rounds = 2)).begun()
        var actual: Pair<Int, ActorId>? = null
        while (actual == null) {
            val next = state.after(DndEvent.TurnAdvanced)
            val combat = checkNotNull(next.combat)
            if (state.runningOutAsTheTurnPasses(combat).any { it is DndEvent.EffectRanOut && it.actor == PLAYER }) {
                actual = combat.round to combat.current
            }
            check(combat.round < 10) { "The fear never ran out" }
            state = next
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the repeated save written is the effect's own`() {
        // Given
        val repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13))
        val expected = listOf(repeats)

        // When
        val actual = theParty().left(DndEffect.StoryCondition(Condition.Frightened, THE_WARRIORS, repeats = repeats))
            .beginning().storyEffects().map { it.second.repeats }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear of a creature not in the fight is dropped as it starts, and spent all the same`() {
        // Given
        val expected = emptyList<Pair<ActorId, ActiveEffect>>() to emptyList<PendingCondition>()

        // When
        val feared = theParty().left(DndEffect.StoryCondition(Condition.Frightened, THE_CHIEF))
        val actual = feared.beginning().storyEffects() to feared.begun().pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear of a creature that arrives only later in the fight is dropped as it starts`() {
        // Given: the chief arrives in round 2
        val encounter = encounterOf(
            "roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2), DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Round(2)),
        )
        val expected = emptyList<Pair<ActorId, ActiveEffect>>()

        // When
        val actual = theParty().left(DndEffect.StoryCondition(Condition.Frightened, THE_CHIEF)).beginning(encounter).storyEffects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charm takes hold given by its source`() {
        // Given
        val expected = listOf(story(Condition.Charmed, ROADSIDE_GOBLIN_1))

        // When
        val actual = theParty().left(DndEffect.StoryCondition(Condition.Charmed, THE_WARRIORS)).beginning().storyEffects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition with no source is its bearer's own`() {
        // Given
        val expected = listOf(story(Condition.Poisoned, ALLY, bearer = ALLY))

        // When
        val actual = theParty(withRogue = true)
            .left(DndEffect.StoryCondition(Condition.Poisoned, who = DndEffect.Contagion.Who.Companions)).beginning().storyEffects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Short Rest, a Long Rest and time passing keep it waiting`() {
        // Given
        val feared = theParty().left(fearOfTheWarriors())
        val expected = feared.pending

        // When
        val actual = feared.after(DndEvent.RestFinished(Rest.Short, 1), DndEvent.RestFinished(Rest.Long, 8), DndEvent.TimePassed(3)).pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bearer dead as the fight starts takes nothing`() {
        // Given
        val expected = emptyList<Pair<ActorId, ActiveEffect>>()

        // When
        val actual = theParty(withRogue = true)
            .left(fearOfTheWarriors(DndEffect.Contagion.Who.Companions))
            .withCompanion(ALLY) { it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3)) }
            .beginning().storyEffects()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member dead when the story leaves it is passed over`() {
        // Given
        val expected = emptyList<PendingCondition>()

        // When
        val actual = theParty(withRogue = true)
            .withCompanion(ALLY) { it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, 3)) }
            .left(fearOfTheWarriors(DndEffect.Contagion.Who.Companions)).pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stun the story left makes its bearer roll Initiative with disadvantage`() {
        // Given: the fighter keeps 4 of 15 and 4; the goblins roll 12 and 9
        val expected = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER)

        // When
        val actual = theParty().left(DndEffect.StoryCondition(Condition.Stunned)).begun().combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison the story left makes its bearer roll Initiative with disadvantage`() {
        // Given: the fighter keeps 4 of 15 and 4; the goblins roll 12 and 9
        val expected = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER)

        // When
        val actual = theParty().left(DndEffect.StoryCondition(Condition.Poisoned)).begun().combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear of the warriors it now faces makes its bearer roll Initiative with disadvantage`() {
        // Given: the fighter keeps 4 of 15 and 4; the goblins roll 12 and 9
        val expected = listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, PLAYER)

        // When
        val actual = theParty().left(fearOfTheWarriors()).begun().combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fear of a creature the fight does not field leaves Initiative as usual`() {
        // Given: the fighter rolls 15 alone; the goblins 4 and 12
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1)

        // When
        val actual = theParty().left(DndEffect.StoryCondition(Condition.Frightened, THE_CHIEF)).begun().combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the story leaves names no content`() {
        // Given
        val expected = listOf("story:frightened", "story:poisoned") to ActiveEffect.Source.Origin.Unnamed

        // When
        val sources = listOf(Condition.Frightened, Condition.Poisoned).map(ActiveEffect.Source::ofStory)
        val actual = sources.map { it.toString() } to sources.map { it.origin }.distinct().single()

        // Then
        assertEquals(expected, actual)
    }
}

private fun DndState.withCompanion(id: ActorId, change: (Actor) -> Actor): DndState =
    DndState(
        actors.values.map { if (it.id == id) change(it) else it }, gold, difficulty, combat, shopBought, sinceLongRest, surprise,
        revealed, xp, ambient, pending,
    )
