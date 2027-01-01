package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import kotlin.test.Test
import kotlin.test.assertEquals

// What the last answer brought about, as the card above the choices: Hollis Brand, the fighter pregen, resting hurt
// with a Hit Die and a Second Wind spent, Corin Vale, the wizard pregen, with a spell slot spent, and Hollis going up
// to levels 2 and 3.

private val SECOND_WIND = Actor.Resource.of("second-wind")
private val FIGHTER = SRD_FIGHTER.build.levels.first().characterClass

/** Hollis at [hp], having spent a Hit Die and a use of Second Wind. */
private fun hollisSpent(hp: Int): DndState = HOLLIS_CHOSEN.withHollis(hp = hp)
    .apply(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 1))
    .apply(DndEvent.ResourceSpent(ActorId.PLAYER, SECOND_WIND, 1))

/** What the last answer said: each of [events] told in turn, each against the state the ones before it left. */
private fun said(before: DndState, vararg events: DndEvent): List<Telling.Said<DndState, DndEvent>> {
    var state = before
    return events.map { event -> Telling.Said(Occurrence.Own(event), state).also { state = state.apply(event) } }
}

/**
 * Hollis at level 2 with a companion fighter, the party going up to level 3: what the awarding answer said, the
 * companion's level taken at once, and what the player's last pick, the Champion, said.
 */
private fun hollisAndAnAllyToLevel3(): Pair<List<Telling.Said<DndState, DndEvent>>, List<Telling.Said<DndState, DndEvent>>> {
    val party = DndState(listOf(HOLLIS_CHOSEN.withHollis(hp = 20, build = fighterPregen(2).built()).player, fighter(ALLY)))
    val awarded = said(party, DndEvent.XpAwarded(900), DndEvent.CharacterAdvanced(ALLY, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20))
    val afterwards = awarded.last().let { it.before.apply((it.occurrence as Occurrence.Own).event) }
    val champion = CharacterBuild.LevelEntry(FIGHTER, listOf(CharacterBuild.Answer.Subclass(CHAMPION)))
    return awarded to said(afterwards, DndEvent.CharacterAdvanced(ActorId.PLAYER, champion, 28))
}

private val DEAD = ActorId("dead")
private val COMPANION = ActorId("companion")

/** Corin Vale, the wizard pregen, up, with a companion fighter, Hollis Brand's build, at 0 Hit Points and alive. */
private val CORIN_AND_A_DOWNED_ALLY = DndState(listOf(aRunAs(SRD_WIZARD).player, fighter(ALLY, hp = 0)))

/** The row of a fighter at 0 Hit Points that the rest found down. */
private val DOWNED = Card.Member("Hollis Brand", "Hollis Brand", "0 of 12 HP", null, "Gained nothing from the rest at 0 HP", null)

/** Corin's rest of the kind [rest], Corin's only, as the rules end it with a member down. */
private fun corinRested(rest: Rest, before: DndState = CORIN_AND_A_DOWNED_ALLY) =
    said(before, DndEvent.Rested(ActorId.PLAYER, rest, 6, Actor.Spent.Nothing, 0, 0), DndEvent.RestFinished(rest, rest.hours))

/** The card the view shows for what [said] told. */
private fun shown(said: List<Telling.Said<DndState, DndEvent>>): Card? = THE_VIEW.moment(said, said.last().before)

class MomentsTest {
    @Test
    fun `a long rest shows its eight hours, the hit points each comes back to and what it healed, and what came back`() {
        // Given
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, healed = 7, hitDiceSpent = 0)
        val hollis = Card.Member("Hollis Brand", "Hollis Brand", "12 of 12 HP", 7, "1 Hit Die back, 1 of 1 · Second Wind back, 2 of 2 uses", null)
        val expected = Card.of("Long rest", Card.Icon.LongRest, "8 hours", listOf(hollis))

        // When
        val actual = shown(said(hollisSpent(hp = 5), rested, DndEvent.RestFinished(Rest.Long, 8)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest that spent no hit dice shows its hour, the hit points and hit dice left and what came back`() {
        // Given
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Short, 12, Actor.Spent(mapOf(Actor.Resource.HitDice to 1)), 0, 0)
        val hollis = Card.Member("Hollis Brand", "Hollis Brand", "9 of 12 HP", null, "0 of 1 Hit Dice left (d10) · Second Wind back, 2 of 2 uses", null)
        val expected = Card.of("Short rest", Card.Icon.ShortRest, "1 hour", listOf(hollis))

        // When
        val actual = shown(said(hollisSpent(hp = 9), rested, DndEvent.RestFinished(Rest.Short, 1)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest that spent one hit die shows what it healed and the die spent, with the dice left`() {
        // Given
        val hollis = HOLLIS_CHOSEN.withHollis(hp = 20, build = fighterPregen(2).built())
            .apply(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 1))
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Short, 20, Actor.Spent(mapOf(Actor.Resource.HitDice to 1)), healed = 6, hitDiceSpent = 1)
        val expected = listOf(Card.Member("Hollis Brand", "Hollis Brand", "20 of 20 HP", 6, "1 Hit Die spent (d10), 1 of 2 left", null))

        // When
        val actual = shown(said(hollis, rested))?.members

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest that spent every hit die says how many and that none are left`() {
        // Given
        val hollis = HOLLIS_CHOSEN.withHollis(hp = 15, build = fighterPregen(2).built())
            .apply(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 2))
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Short, 20, Actor.Spent(mapOf(Actor.Resource.HitDice to 2)), healed = 4, hitDiceSpent = 2)
        val expected = listOf(Card.Member("Hollis Brand", "Hollis Brand", "15 of 20 HP", 4, "2 Hit Dice spent (d10), none left", null))

        // When
        val actual = shown(said(hollis, rested))?.members

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back a spell slot spent`() {
        // Given
        val corin = aRunAs(SRD_WIZARD).apply(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(1), 1))
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 8, Actor.Spent.Nothing, 0, 0)
        val expected = listOf("1 spell slot back, 2 of 2")

        // When
        val actual = shown(said(corin, rested))?.members?.map { it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest that lasted longer says how long it took`() {
        // Given
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 0, 0)
        val expected = "24 hours"

        // When
        val actual = shown(said(HOLLIS_CHOSEN, rested, DndEvent.RestFinished(Rest.Long, 24)))?.aside

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member who rested whole with nothing spent has nothing under their name`() {
        // Given
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 0, 0)
        val expected = listOf(Card.Member("Hollis Brand", "Hollis Brand", "12 of 12 HP", null, null, null))

        // When
        val actual = shown(said(HOLLIS_CHOSEN, rested))?.members

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's row comes first though a companion rested before them`() {
        // Given
        val party = DndState(listOf(fighter(ALLY), aRunAs(SRD_WIZARD).player))
        val rests = listOf(ALLY, ActorId.PLAYER).map { DndEvent.Rested(it, Rest.Short, 12, Actor.Spent.Nothing, 0, 0) }
        val expected = listOf("Corin Vale", "Hollis Brand")

        // When
        val actual = shown(said(party, *rests.toTypedArray()))?.members?.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest tells of a member at 0 hit points, after those who rested, that it gained them nothing`() {
        // Given: the downed fighter comes before the companion who rested among the party
        val party = DndState(listOf(aRunAs(SRD_WIZARD).player, fighter(ALLY, hp = 0), fighter(COMPANION)))
        val rests = listOf(ActorId.PLAYER, COMPANION).map { DndEvent.Rested(it, Rest.Short, 12, Actor.Spent.Nothing, 0, 0) }
        val expected = Triple("Short rest", listOf("Corin Vale" to false, "Hollis Brand" to false, "Hollis Brand" to true), DOWNED)

        // When
        val actual = shown(said(party, *rests.toTypedArray(), DndEvent.RestFinished(Rest.Short, 1)))?.let { card ->
            Triple(card.title, card.members.map { it.name to (it.note == DOWNED.note) }, card.members.last())
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member with no character yet at 0 hit points has no row on the rest's card`() {
        // Given: a member of the party as the run starts, before any character is chosen for it, at 0 Hit Points
        val unchosen = Actor(
            ALLY, Actor.Side.Party, 0, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole, emptyList(),
            Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build = null, heroicInspiration = false, monster = null,
        )
        val party = DndState(listOf(aRunAs(SRD_WIZARD).player, unchosen))
        val expected = listOf("Corin Vale")

        // When
        val actual = shown(corinRested(Rest.Short, party))?.members?.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest tells of a member at 0 hit points that it gained them nothing`() {
        // Given
        val expected = Triple("Long rest", "8 hours", DOWNED)

        // When
        val actual = shown(corinRested(Rest.Long))?.let { card -> Triple(card.title, card.aside, card.members.last()) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead member of the party has no row on the rest's card`() {
        // Given
        val party = DndState(listOf(aRunAs(SRD_WIZARD).player, fighter(DEAD, hp = 0, failures = 3)))
        val expected = listOf("Corin Vale")

        // When
        val actual = Rest.entries.map { rest -> shown(corinRested(rest, party))?.members?.map { it.name } }.distinct().single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest that found every member up tells of nobody gaining nothing`() {
        // Given
        val party = DndState(listOf(aRunAs(SRD_WIZARD).player, fighter(ALLY)))
        val rests = listOf(ActorId.PLAYER, ALLY).map { DndEvent.Rested(it, Rest.Long, 12, Actor.Spent.Nothing, 0, 0) }
        val expected = listOf("Corin Vale" to null, "Hollis Brand" to null)

        // When
        val actual = shown(said(party, *rests.toTypedArray(), DndEvent.RestFinished(Rest.Long, 8)))?.members?.map { it.name to it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest that found the whole party down still has its card, the player's row first`() {
        // Given
        val party = DndState(listOf(fighter(ALLY, hp = 0), aRunAs(SRD_WIZARD).withHollis(hp = 0).player))
        val note = "Gained nothing from the rest at 0 HP"
        val expected = Triple("Long rest", "8 hours", listOf("Corin Vale" to note, "Hollis Brand" to note))

        // When
        val actual = shown(said(party, DndEvent.RestFinished(Rest.Long, 8)))?.let { card ->
            Triple(card.title, card.aside, card.members.map { it.name to it.note })
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going up a level is a fanfare naming the level, the class, the hit points and what the level gave`() {
        // Given
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20)
        val note = "Fighter · 20 Hit Points · Action Surge, Tactical Mind"
        val expected = Card.of(
            "Level up!", null, null, listOf(Card.Member("Hollis Brand", "Hollis Brand reaches level 2", null, null, note, Icon.CrossedSwords)), fanfare = true,
        )

        // When
        val actual = shown(said(HOLLIS_CHOSEN, DndEvent.XpAwarded(300), advanced))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the answer that awarded the level is a fanfare, not the player's last pick after it`() {
        // Given
        val (awarded, picked) = hollisAndAnAllyToLevel3()
        val expected = listOf(true, false)

        // When
        val actual = listOf(awarded, picked).map { shown(it)?.fanfare }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level up names the spell slots it gave by level`() {
        // Given
        val cleric = aRunAs(SRD_CLERIC)
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(SRD_CLERIC.build.levels.first().characterClass, emptyList()), 1)
        val expected = "3 level 1 spell slots"

        // When
        val actual = shown(said(cleric, DndEvent.XpAwarded(300), advanced))?.members?.single()?.note?.split(" · ", ", ")?.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest told without how long it took takes its own hours`() {
        // Given
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 0, 0)
        val expected = "8 hours"

        // When
        val actual = shown(said(HOLLIS_CHOSEN, rested))?.aside

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's uses only partly back say how many are left`() {
        // Given
        val both = HOLLIS_CHOSEN.withHollis(hp = 12).apply(DndEvent.ResourceSpent(ActorId.PLAYER, SECOND_WIND, 2))
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Short, 12, Actor.Spent(mapOf(SECOND_WIND to 1)), 0, 0)
        val expected = listOf("1 of 1 Hit Dice left (d10) · Second Wind back, 1 of 2 uses")

        // When
        val actual = shown(said(both, rested))?.members?.map { it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level's pick is named beside the features it gave`() {
        // Given
        val two = HOLLIS_CHOSEN.withHollis(hp = 20, build = fighterPregen(2).built())
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(FIGHTER, listOf(CharacterBuild.Answer.Subclass(CHAMPION))), 28)
        val expected = listOf("Fighter · 28 Hit Points · Improved Critical, Remarkable Athlete, Champion")

        // When
        val actual = shown(said(two, advanced))?.members?.map { it.note }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level gained is shown before a rest taken in the same answer`() {
        // Given
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 0, 0)
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(FIGHTER, emptyList()), 20)
        val expected = "Level up!"

        // When
        val actual = shown(said(HOLLIS_CHOSEN, rested, advanced))?.title

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that brought neither a rest nor a level shows no moment`() {
        // Given
        val told = listOf(Telling.Said<DndState, DndEvent>(Occurrence.Told(NarrativeEvent.LevelGained(ActorId.PLAYER)), HOLLIS_CHOSEN))
        val expected: Card? = null

        // When
        val actual = THE_VIEW.moment(told, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two increases of one ability at a level are told as one, summed`() {
        // Given
        val three = HOLLIS_CHOSEN.withHollis(hp = 28, build = fighterPregen(3).built())
        val strength = CharacterBuild.Answer.Abilities(mapOf(Ability.Strength to 1), CharacterBuild.Answer.Abilities.Cap.Twenty)
        val improved = listOf(CharacterBuild.Answer.Feats(listOf(ABILITY_SCORE_IMPROVEMENT)), strength, strength)
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(FIGHTER, improved), 36)
        val expected = listOf("+2 Strength")

        // When
        val actual = shown(said(three, advanced))?.members?.single()?.note?.split(" · ", ", ")?.filter { it.startsWith("+") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `increases of two abilities at a level are each told`() {
        // Given
        val three = HOLLIS_CHOSEN.withHollis(hp = 28, build = fighterPregen(3).built())
        val cap = CharacterBuild.Answer.Abilities.Cap.Twenty
        val improved = listOf(
            CharacterBuild.Answer.Feats(listOf(ABILITY_SCORE_IMPROVEMENT)),
            CharacterBuild.Answer.Abilities(mapOf(Ability.Strength to 1), cap),
            CharacterBuild.Answer.Abilities(mapOf(Ability.Constitution to 1), cap),
        )
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(FIGHTER, improved), 36)
        val expected = listOf("+1 Strength", "+1 Constitution")

        // When
        val actual = shown(said(three, advanced))?.members?.single()?.note?.split(" · ", ", ")?.filter { it.startsWith("+") }

        // Then
        assertEquals(expected, actual)
    }
}
