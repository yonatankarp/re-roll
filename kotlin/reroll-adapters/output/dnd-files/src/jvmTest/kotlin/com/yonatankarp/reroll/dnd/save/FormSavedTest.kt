package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.srdMonster
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature in another's form, as a save holds it (approved shape, #309 D38 §2-3): the form's stat block, what it
// keeps of its own, what ends it, and the question and the pick that give it. Each read back as written is
// EveryKindSavedTest's; here, a form keeping every word reads back, and what is refused, each where it stands.

private const val THE_EVENT = "save.log.0.events.1"

private const val THE_MODIFIER = "$THE_EVENT.effect.what.modifier"

/** A form on the player of [monster], its modifier's fields after its monster written as [rest], lasting [lasts]. */
private fun aFormOf(rest: String, lasts: String = "WhileConcentrating", monster: String = "srd52:monster/frog") =
    """{"kind":"dnd5.5e:effectAdded","actor":"player","effect":{"source":"spell:srd52:spell/polymorph","caster":"player",""" +
        """"what":{"is":"changes","modifier":{"is":"form","monster":"$monster"$rest}},"lasts":"$lasts","endsOnDamage":false,"shaken":false}}"""

/** The wizard asked the goblin's form, its fields after the chooser written as [rest]. */
private fun aFormAsked(rest: String) = waitingOn("""{"kind":"dnd5.5e:chooseForm","chooser":"player",$rest}""")

private fun malformed(read: SaveFormat.Read<*, *, *, *, *>): Boolean = (read as? SaveFormat.Read.Unreadable)?.flaw is SaveFlaw.Malformed

/** The goblin warrior under [effects]. */
private fun theGoblinUnder(effects: List<ActiveEffect>) = DndState(
    listOf(
        Actor(
            THE_GOBLIN, Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, effects, Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, Monster.Id(GOBLIN_WARRIOR),
        ),
    ),
)

/** A form of [monster] from [spell], keeping [keeps], ended as [untilIncapacitated] says. */
private fun aForm(monster: Monster.Id, keeps: Set<Kept> = setOf(Kept.Type), untilIncapacitated: Boolean = false, spell: String = "polymorph") =
    ActiveEffect(
        ActiveEffect.Source.of("spell:srd52:spell/$spell"), THE_GOBLIN,
        ActiveEffect.What.Changes(Modifier.Form(monster, keeps, untilIncapacitated, untilNoTempHp = true, tempHpVanish = true)),
        ActiveEffect.Lasts.WhileConcentrating,
    )

class FormSavedTest {
    @Test
    fun `a form keeping every word and ending as its creature is incapacitated reads back as written`() {
        // Given
        val expected = SaveFormat.Read.Saved(aSaveHolding(state = theGoblinUnder(listOf(aForm(srdMonster("frog"), Kept.entries.toSet(), true)))))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(expected.save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each form with a monster that is no id, keeps that are no list, unknown, repeated or empty, or temporary hit points that don't vanish is malformed where it stands`() {
        // Given
        val expected = listOf("$THE_MODIFIER.monster", "$THE_MODIFIER.keeps", "$THE_MODIFIER.keeps.0", THE_MODIFIER, THE_MODIFIER, THE_MODIFIER)
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(it)) }

        // When
        val actual = listOf(
            aFormOf("", monster = "no id"),
            aFormOf(""","keeps":"type""""),
            aFormOf(""","keeps":["wings"]"""),
            aFormOf(""","keeps":["type","type"]"""),
            aFormOf(""","keeps":[]"""),
            aFormOf(""","untilNoTempHp":true"""),
        ).map { dndJsonSaves.read(aSaveTextWith(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form lasting to its caster's next turn is malformed and one lasting until ended reads`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf("UntilCastersNextTurn", "UntilEnded").map { malformed(dndJsonSaves.read(aSaveTextWith(aFormOf("", it)))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature in two forms at once is malformed`() {
        // Given
        val twice = theGoblinUnder(listOf(aForm(srdMonster("frog")), aForm(srdMonster("rat"), spell = "shapechange")))

        // When
        val actual = malformed(dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = twice))))

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `each form question with no forms, a form twice, a form that is no id or a source that gives none is malformed where it stands`() {
        // Given
        val at = "$THE_EVENT.frame.decision.resume"
        val expected = listOf(at, at, "$at.forms.0", "$at.source").map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(it)) }
        val polymorph = """"source":"spell:srd52:spell/polymorph","target":"goblin""""

        // When
        val actual = listOf(
            aFormAsked("""$polymorph,"forms":[]"""),
            aFormAsked("""$polymorph,"forms":["srd52:monster/frog","srd52:monster/frog"]"""),
            aFormAsked("""$polymorph,"forms":["no id"]"""),
            aFormAsked(""""source":"test:venom","target":"goblin","forms":["srd52:monster/frog"]"""),
        ).map { dndJsonSaves.read(aSaveTextWith(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form picked that is no id is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.form"))
        val picked = pushed(
            """{"kind":"dnd5.5e:takeForm","chooser":"player","source":"spell:srd52:spell/polymorph","target":"goblin","form":"no id"}""",
        )

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(picked))

        // Then
        assertEquals(expected, actual)
    }
}
