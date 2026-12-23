package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.size.Size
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
        // the 9 damage-only save actions at one foe play, so the satyr and the horned devil now play all their actions
        val expected = mapOf("all" to 174, "some" to 158)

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
    fun `each tiny huge and gargantuan stat block the srd ships keeps its size and is told by it`() {
        // Given
        val counts = mapOf(Size.Tiny to 25, Size.Huge to 34, Size.Gargantuan to 15)
        val expected = counts to counts.mapKeys { it.key.name.lowercase() }

        // When
        val read = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
        val sizes = read.mapNotNull { it.monster.size }.filter { it in counts }.groupingBy { it }.eachCount()
        val told = read.flatMap { it.notPlayed }.filter { it.at == "size" }.groupingBy { it.piece }.eachCount()
        val actual = sizes to told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each action the srd ships whose hit only grapples plays at the escape DC and up to the size written beside it, the ones printed`() {
        // Given: the actions with a rider besides the grapple (a restrained one, or a blinding one) play without it
        val large = Size.Large
        val medium = Size.Medium
        val expected = mapOf(
            "aboleth: Tentacle" to (14 to large), "ankheg: Bite" to (13 to large), "barbed-devil: Claws" to (13 to large),
            "bugbear-warrior: Grab" to (12 to medium), "chuul: Pincer" to (14 to large), "giant-crab: Claw" to (11 to medium),
            "giant-frog: Bite" to (11 to medium), "giant-scorpion: Claw" to (13 to large), "giant-toad: Bite" to (12 to medium),
            "glabrezu: Pincer" to (15 to medium), "grick: Tentacles" to (12 to medium), "griffon: Rend" to (14 to medium),
            "mimic: Pseudopod" to (13 to large), "otyugh: Tentacle" to (13 to medium), "vampire: Grave Strike" to (14 to large),
            "vampire-spawn: Claw" to (13 to medium),
        ).mapValues { (_, printed) -> Monster.Action.Grapple(Dc.of(printed.first), printed.second) }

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

    @Test
    fun `each save action the srd ships that deals damage alone at one foe plays at its printed DC, reach and success`() {
        // Given
        val expected = mapOf(
            "adult-copper-dragon#2" to "Wisdom DC 17, 120 feet, half", "adult-green-dragon#2" to "Wisdom DC 17, 120 feet, half",
            "ancient-copper-dragon#2" to "Wisdom DC 21, 120 feet, half", "ancient-green-dragon#2" to "Wisdom DC 21, 120 feet, half",
            "horned-devil#2" to "Dexterity DC 17, 10 feet, none", "kraken#2" to "Dexterity DC 23, 120 feet, half",
            "lich#8" to "Constitution DC 20, 60 feet, half, 1 a day", "satyr#1" to "Wisdom DC 12, 90 feet, none",
            "solar#2" to "Dexterity DC 21, 600 feet, none",
        )

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .flatMap { entry ->
                entry.monster.saveActions.map { (place, action) ->
                    val save = action.save
                    val uses = (action.uses as? Monster.Action.Uses.PerDay)?.let { ", ${it.most} a day" }.orEmpty()
                    "${entry.id.toString().substringAfter("/")}#$place" to
                        "${save.ability} ${save.dc}, ${action.feet} feet, ${if (save.halved) "half" else "none"}$uses"
                }
            }
            .sortedBy { it.first }
            .toMap()

        // Then
        assertEquals(expected, actual)
    }
}

// The place of the printed action a piece told at [this] place is of, or null for a piece of no action.
private fun String.actionPlace(): Int? = split(".").takeIf { it.first() == "actions" }?.getOrNull(1)?.toIntOrNull()
