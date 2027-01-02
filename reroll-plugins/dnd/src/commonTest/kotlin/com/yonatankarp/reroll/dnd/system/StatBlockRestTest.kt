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
// form's alike. An ape (Rock, Recharge 6) beside the party, in an ape's form or not, and the gnoll warrior made up
// with its Rampage once a day.

private val APE = ActorId("ape")
private val THE_APE = requireNotNull(ContentId.parse("srd52:monster/ape"))
private val ITS_OWN_ROCK = Actor.Resource.of("recharge:rock")
private val THE_FORMS_ROCK = Actor.Resource.of("form:srd52:monster/ape:recharge:rock")
private val ITS_RAMPAGE = Actor.Resource.of(RAMPAGES.name)

/** The ape on the party's side, in an ape's form where [inForm], with [spent] spent, a use of each. */
private fun theApe(inForm: Boolean, vararg spent: Actor.Resource): Actor {
    val form = ActiveEffect(
        ActiveEffect.Source.of("test:effect"), APE, ActiveEffect.What.Changes(Modifier.Form(Monster.Id(THE_APE), emptySet())),
        ActiveEffect.Lasts.UntilEnded,
    )
    return Actor(
        APE, Actor.Side.Party, 19, 0, Actor.DeathSaves(0, 0), listOfNotNull(form.takeIf { inForm }), Actor.Exhaustion.of(0),
        Actor.Budget.Whole, emptyList(), Actor.Spent(spent.associateWith { 1 }), Actor.Inventory(emptyList(), emptyList()),
        build = null, heroicInspiration = false, monster = Monster.Id(THE_APE),
    )
}

/** What the ape still has spent once a [rest] it began with the fighter is over. */
private fun Actor.spentAfter(rest: Rest): Actor.Spent {
    val camp = anArena(this to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(6, 5))
    return restFinished(rest, camp.restStart(), camp, ARENA_RULEBOOK)
        .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Rested }.single { it.actor == APE }.spent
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
