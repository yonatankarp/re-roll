package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped stat block is read as the rules are tested with it, and every one the SRD ships either plays or is told whole.
class MonstersTest {
    @Test
    fun `every stat block the rules are tested with plays as read from the srd`() {
        // Given
        val expected = mapOf(
            "goblin-warrior" to SrdMonsters.goblinWarrior, "commoner" to SrdMonsters.commoner,
            "giant-fly" to SrdMonsters.giantFly, "apparatus-of-the-crab" to SrdMonsters.apparatusOfTheCrab,
            "avatar-of-death" to SrdMonsters.avatarOfDeath, "xorn" to SrdMonsters.xorn,
            "guard-captain" to SrdMonsters.guardCaptain, "ape" to SrdMonsters.ape,
        ).mapValues { (_, monster) -> seen(monster) }

        // When
        val actual = expected.keys.associateWith { name -> shipped<MonsterEntry>("srd52:monster/$name").monster?.let(::seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block sees as far as its printed text says`() {
        // Given
        val expected = mapOf("xorn" to Senses(60, 0, 0), "young-black-dragon" to Senses(120, 30, 0), "erinyes" to Senses(0, 0, 120))

        // When
        val actual = expected.keys.associateWith { name -> shipped<MonsterEntry>("srd52:monster/$name").monster?.senses() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the stat blocks the srd ships all but those with actions out of place or none played play`() {
        // Given: an attack plays without its riders on a hit or a miss, so the ice devil, whose Ice Spear slows and
        // stops reactions on a hit, plays; the adult and ancient silver dragons' Ice Knife is a spell attack, which the
        // rules do not play yet, so those two are told whole (242 and 90 before riders were left off); the rug of
        // smothering, barbed and chain devils and chuul keep one grapple at a time, which goes with the riders
        val expected = 312 to 20

        // When
        val monsters = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
        val actual = monsters.count { it.monster != null } to monsters.count { it.monster == null }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each stat block that does not play is told whole and each that plays is not`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .filter { (it.monster == null) != (NotPlayedYet("", "monster") in it.notPlayed) }
            .map { it.id.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each tiny huge and gargantuan stat block the srd ships is told by its size`() {
        // Given
        val expected = mapOf("tiny" to 25, "huge" to 34, "gargantuan" to 15)

        // When
        val told = shippedIds("monsters").flatMap { shipped<MonsterEntry>(it.toString()).notPlayed }.filter { it.at == "size" }
        val actual = told.groupingBy { it.piece }.eachCount()

        // Then
        assertEquals(expected, actual)
    }
}
