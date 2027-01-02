package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's actions of limited use as a rest ends: one that recharges ("Recharge 5–6") comes back on a Short or
// a Long Rest, one used so many times a day ("1/Day") on a Long Rest alone, the creature's own stat block's and its
// form's alike, and Legendary Resistance, used so many times a day, on a Long Rest. An ape (Rock, Recharge 6) beside
// the party, in an ape's form or not; a goblin warrior in an ape's form; the goblin made up with its Scimitar twice a
// day; the goblin made up with Legendary Resistance three times a day; the gnoll warrior made up with its Rampage
// once a day; a shape-changer back in its true shape with its bear shape's Maul spent; and the druid in an ape's form.

private val APE = ActorId("ape")
private val THE_APE = requireNotNull(ContentId.parse("srd52:monster/ape"))
private val ITS_OWN_ROCK = Actor.Resource.of("recharge:rock")
private val THE_FORMS_ROCK = Actor.Resource.of("form:srd52:monster/ape:recharge:rock")
private val ITS_RAMPAGE = Actor.Resource.of(RAMPAGES.name)
private val ITS_SCIMITAR = Actor.Resource.of("day:scimitar")
private val THE_SPENT_MAUL = Actor.Resource.of(THE_MAULS.name)

/** The ape on the party's side, in an ape's form where [inForm], with [spent] spent, a use of each. */
private fun theApe(inForm: Boolean, vararg spent: Actor.Resource): Actor =
    aMonsterBesideTheParty(THE_APE, inAnApesForm = inForm, spent = spent.associateWith { 1 })

/**
 * A creature of [statBlock] on the party's side, in an ape's form where [inAnApesForm], in its own [shape] where
 * named, with [spent] spent.
 */
private fun aMonsterBesideTheParty(
    statBlock: ContentId,
    inAnApesForm: Boolean = false,
    shape: String? = null,
    spent: Map<Actor.Resource, Int>,
): Actor {
    val form = ActiveEffect(
        ActiveEffect.Source.of("test:effect"), APE, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(THE_APE), emptySet())),
        ActiveEffect.Lasts.UntilEnded,
    )
    val shaped = shape?.let {
        ActiveEffect(ActiveEffect.Source.ofPrinted(2), APE, ActiveEffect.What.Changes(Modifier.Shape(it)), ActiveEffect.Lasts.UntilEnded)
    }
    return Actor(
        APE, Actor.Side.Party, 10, 0, Actor.DeathSaves(0, 0), listOfNotNull(form.takeIf { inAnApesForm }, shaped), Actor.Exhaustion.of(0),
        Actor.Budget.Whole, emptyList(), Actor.Spent(spent), Actor.Inventory(emptyList(), emptyList()),
        build = null, heroicInspiration = false, monster = Monster.Id(statBlock),
    )
}

/** What [this] creature still has spent once a [rest] it began alone, or with the fighter, under [rulebook] is over. */
private fun Actor.spentAfter(rest: Rest, rulebook: Rulebook = ARENA_RULEBOOK): Actor.Spent {
    val camp = if (id == ActorId.PLAYER) anArena(this to Square(5, 5)) else anArena(this to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(6, 5))
    return restFinished(rest, camp.restStart(), camp, rulebook)
        .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Rested }.single { it.actor == id }.spent
}

class StatBlockRestTest {
    @Test
    fun `a short rest gives the ape back its own spent rock`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = theApe(inForm = false, ITS_OWN_ROCK).spentAfter(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives the ape in an ape's form back both its own spent rock and the form's`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = theApe(inForm = true, ITS_OWN_ROCK, THE_FORMS_ROCK).spentAfter(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives the ape back its own spent rock`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = theApe(inForm = false, ITS_OWN_ROCK).spentAfter(Rest.Long)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives a goblin warrior in an ape's form back the form's spent rock`() {
        // Given
        val goblin = aMonsterBesideTheParty(GOBLIN_WARRIOR, inAnApesForm = true, spent = mapOf(THE_FORMS_ROCK to 1))
        val expected = Actor.Spent.Nothing

        // When
        val actual = goblin.spentAfter(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest keeps the goblin's scimitar used once of its twice a day spent`() {
        // Given
        val spent = mapOf(ITS_SCIMITAR to 1)
        val expected = Actor.Spent(spent)

        // When
        val actual = aMonsterBesideTheParty(TWICE_A_DAY, spent = spent).spentAfter(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives the goblin back both uses of its scimitar used twice`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = aMonsterBesideTheParty(TWICE_A_DAY, spent = mapOf(ITS_SCIMITAR to 2)).spentAfter(Rest.Long)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's legendary resistance used twice comes back on a long rest and not on a short one`() {
        // Given
        val spent = mapOf(LEGENDARY_RESISTANCE to 2)
        val goblin = aMonsterBesideTheParty(THRICE_LEGENDARY_GOBLIN, spent = spent)
        val expected = listOf(Actor.Spent(spent), Actor.Spent.Nothing)

        // When
        val actual = listOf(Rest.Short, Rest.Long).map { goblin.spentAfter(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a changer back in its true shape names the maul it spent as a bear`() {
        // Given: its Maul, Recharge 5, is printed for its bear shape alone
        val changer = aMonsterBesideTheParty(A_RECHARGING_CHANGER, shape = "true", spent = mapOf(THE_SPENT_MAUL to 1))
        val expected = "Maul"

        // When
        val actual = changer.actionSpending(THE_SPENT_MAUL, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives a changer back in its true shape the maul it spent as a bear`() {
        // Given: its Maul, Recharge 5, is printed for its bear shape alone
        val changer = aMonsterBesideTheParty(A_RECHARGING_CHANGER, shape = "true", spent = mapOf(THE_SPENT_MAUL to 1))
        val expected = Actor.Spent.Nothing

        // When
        val actual = changer.spentAfter(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives the druid in an ape's form back the form's spent rock`() {
        // Given
        val druid = theDruidIn(Monster.Id(THE_APE)).copy(spent = Actor.Spent(mapOf(THE_FORMS_ROCK to 1)))
        val expected = Actor.Spent.Nothing

        // When
        val actual = druid.spentAfter(Rest.Short, FORMS_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the gnoll's rampage used once a day comes back on a long rest and not on a short one`() {
        // Given
        val gnoll = fighter(ActorId("gnoll"), Actor.Side.Enemy, hp = 27, statBlock = RAMPAGING_GNOLL)
        val expected = listOf(emptyList(), listOf(ITS_RAMPAGE))

        // When
        val actual = listOf(Rest.Short, Rest.Long).map { gnoll.statBlockPoolsBack(it, RAMPAGE_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }
}
