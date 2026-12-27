package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test

// A cantrip rider plays its damage bonus and its range for each level of a class on a cantrip of the class its list
// names, as Agonizing Blast and Eldritch Spear add them to a Warlock cantrip; a rider on a hit, as Repelling Blast's
// push, and a flat range are told, and so is a rider kept to no class's cantrips; the rider then plays nothing. Numbers
// are worked out for ACreature, with 7 levels in every class, Wisdom 18 and Charisma 10.

/** What a feature whose one passive is the cantrip rider [rider] reads to, and what is told of it. */
private fun aRider(rider: String) =
    aFeatureWithPassives("{ kind: cantripRider, $rider }").let { it.notPlayed to it.passives.map(::seen) }

class CantripRiderReadTest {
    @Test
    fun `each cantrip rider the rules play is read as what it adds`() {
        // Given
        val rows = mapOf(
            "agonizing blast adds the charisma modifier to a warlock cantrip's damage" to ("list: srd52:class/warlock, damage: { base: 0, add: [{ kind: abilityMod, ability: cha }] }" to (emptyList<NotPlayedYet>() to listOf("cantrip rider of srd52:class/warlock" to (0 to null)))),
            "eldritch spear adds 30 feet of range for each warlock level to a warlock cantrip" to ("list: srd52:class/warlock, rangePerLevel: { class: srd52:class/warlock, feet: 30 }" to (emptyList<NotPlayedYet>() to listOf("cantrip rider of srd52:class/warlock" to (null to 210)))),
            "a rider only on cantrips that attack plays as any other, as only those are ridden" to ("list: srd52:class/warlock, attackOnly: true, damage: { base: 0, add: [{ kind: abilityMod, ability: cha }] }" to (emptyList<NotPlayedYet>() to listOf("cantrip rider of srd52:class/warlock" to (0 to null)))),
            "a rider kept to one class's cantrips is read with its class" to ("list: srd52:class/druid, damage: { base: 0, add: [{ kind: abilityMod, ability: wis }] }" to (emptyList<NotPlayedYet>() to listOf("cantrip rider of srd52:class/druid" to (4 to null)))),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aRider(row.first) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `each cantrip rider the rules do not play is told`() {
        // Given
        val rows = mapOf(
            "a push on a hit is told, and the rider, adding nothing else, is told whole" to ("attackOnly: true, onHit: [{ kind: forcedMove, feet: 10, direction: away, maxSize: large }]" to (listOf(NotPlayedYet("passives.0.onHit", "onHit"), NotPlayedYet("passives.0", "cantripRider")) to emptyList<Any>())),
            "a rider kept to no class's cantrips is told whole, as it would ride a cantrip of any source" to ("damage: { base: 0, add: [{ kind: abilityMod, ability: cha }] }" to (listOf(NotPlayedYet("passives.0", "cantripRider")) to emptyList<Any>())),
            "a push on a hit kept to warlock cantrips is still told, the list unlocking nothing" to ("list: srd52:class/warlock, attackOnly: true, onHit: [{ kind: forcedMove, feet: 10, direction: away, maxSize: large }]" to (listOf(NotPlayedYet("passives.0.onHit", "onHit"), NotPlayedYet("passives.0", "cantripRider")) to emptyList<Any>())),
            "a rider adding nothing is told whole" to ("attackOnly: false" to (listOf(NotPlayedYet("passives.0", "cantripRider")) to emptyList<Any>())),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> aRider(row.first) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `srd52's agonizing blast and eldritch spear ride a warlock cantrip, and repelling blast stays told`() {
        // Given
        val rows = mapOf(
            "agonizing blast adds charisma to a warlock cantrip" to ("srd52:feature/warlock-agonizing-blast" to listOf("cantrip rider of srd52:class/warlock" to (0 to null))),
            "eldritch spear lengthens a warlock cantrip" to ("srd52:feature/warlock-eldritch-spear" to listOf("cantrip rider of srd52:class/warlock" to (null to 210))),
            "repelling blast's push stays told" to ("srd52:feature/warlock-repelling-blast" to emptyList<Any>()),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.eachRead { row -> shipped<FeatureEntry>(row.first).passives.map(::seen) }

        // Then
        assertRows(expected, actual)
    }
}
