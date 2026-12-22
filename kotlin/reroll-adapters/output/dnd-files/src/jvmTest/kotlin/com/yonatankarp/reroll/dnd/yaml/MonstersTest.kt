package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A shipped stat block is read as the rules are tested with it, and every one the SRD ships plays what it can, told whole
// where that is none of its printed actions.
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
        val actual = expected.keys.associateWith { name -> shipped<MonsterEntry>("srd52:monster/$name").monster.let(::seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block sees as far as its printed text says`() {
        // Given
        val expected = mapOf("xorn" to Senses(60, 0, 0), "young-black-dragon" to Senses(120, 30, 0), "erinyes" to Senses(0, 0, 120))

        // When
        val actual = expected.keys.associateWith { name -> shipped<MonsterEntry>("srd52:monster/$name").monster.senses() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every stat block the srd ships plays, all its actions, some of them or none`() {
        // Given: an action left out keeps its place, so the actions after it play at theirs; an attack plays without its
        // riders on a hit or a miss; the adult and ancient silver dragons' Ice Knife is a spell attack, which the rules
        // do not play yet, so each plays its Rend alone; a shape-changer plays the actions of the shape it starts in
        val expected = mapOf("all" to 172, "some" to 160)

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .groupingBy { entry ->
                val played = entry.monster.stats().actions.map { (it.id as KnownAction.Id.Printed).index }.toSet()
                val leftOut = entry.notPlayed.mapNotNull { told -> told.at.actionPlace() }.toSet() - played
                when {
                    leftOut.isEmpty() -> "all"
                    played.isEmpty() -> "none"
                    else -> "some"
                }
            }
            .eachCount()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each stat block the srd ships that plays none of its printed actions is told whole and no other is`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .filter { NotPlayedYet("", "monster") in it.notPlayed }
            .map { it.id.toString() }
            .sorted()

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

    @Test
    fun `each action the srd ships whose hit only grapples plays at the escape DC written beside it, the one printed`() {
        // Given: the actions with a rider besides the grapple (a restrained one, or a blinding one) play without it; those
        // written to keep it on one creature at a time hold one
        val expected = mapOf(
            "aboleth: Tentacle" to 14, "ankheg: Bite" to 13, "barbed-devil: Claws" to 13, "bugbear-warrior: Grab" to 12,
            "chuul: Pincer" to 14, "giant-crab: Claw" to 11, "giant-frog: Bite" to 11, "giant-scorpion: Claw" to 13,
            "giant-toad: Bite" to 12, "glabrezu: Pincer" to 15, "grick: Tentacles" to 12, "griffon: Rend" to 14,
            "mimic: Pseudopod" to 13, "otyugh: Tentacle" to 13, "vampire: Grave Strike" to 14, "vampire-spawn: Claw" to 13,
        ).mapValues { (name, dc) -> Monster.Action.Grapple(Dc.of(dc), oneAtATime = name.substringBefore(":") in ONE_AT_A_TIME) }

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .flatMap { entry ->
                entry.monster.actions.mapNotNull { action ->
                    action.grapple?.let { "${entry.id.toString().substringAfter("/")}: ${action.name}" to it }
                }
            }
            .sortedBy { it.first }
            .toMap()

        // Then
        assertEquals(expected, actual)
    }
}

// The stat blocks whose grappling action holds one creature at a time.
private val ONE_AT_A_TIME = setOf(
    "barbed-devil", "chuul", "giant-crab", "giant-scorpion", "glabrezu", "grick", "griffon", "otyugh", "vampire", "vampire-spawn",
)

// The place of the printed action a piece told at [this] place is of, or null for a piece of no action.
private fun String.actionPlace(): Int? = split(".").takeIf { it.first() == "actions" }?.getOrNull(1)?.toIntOrNull()
