package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageTaken
import com.yonatankarp.reroll.dnd.damage.DamageType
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
            "guard-captain" to SrdMonsters.guardCaptain, "ape" to SrdMonsters.ape, "roc" to SrdMonsters.roc,
        ).mapValues { (_, monster) -> seen(monster) to monster.actions.map { it.grapple } }

        // When
        val actual = expected.keys.associateWith { name ->
            shipped<MonsterEntry>("srd52:monster/$name").monster.let { seen(it) to it.actions.map { action -> action.grapple } }
        }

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
        // riders on a hit or a miss; a spell attack plays, its burst left off, so each stat block with one gains it; the
        // damage-only save actions at one foe play, so the satyr and the horned devil play all their actions; a cone,
        // line or sphere a save fills plays, so 23 stat blocks whose breath was all they lacked play all theirs; a
        // shape-changer plays the actions of the shape it starts in, and its Shape-Shifts, so three whose shifts were all
        // they lacked play all; a Parry plays, so the four whose only action left
        // out was their Parry play all, a sprite's Invisibility plays, so it plays them all, and a Redirect Attack plays, so
        // the goblin boss plays all of its own; an emanation a save fills plays, and it was all the rakshasa lacked,
        // and with its Shape-Shifts all the doppelganger lacked
        val expected = mapOf("all" to 212, "some" to 120)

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
    fun `a stat block resisting bludgeoning piercing and slashing from nonmagical attacks halves only a nonmagical attack of each`() {
        // Given
        val physical = listOf(DamageType.Bludgeoning, DamageType.Piercing, DamageType.Slashing)
        val expected = Triple(emptyList<NotPlayedYet>(), physical.map { DamageTaken.Hurt(5) }, physical.map { DamageTaken.Hurt(10) })

        // When
        val read = aMonsterWith(
            "passives: [" + physical.joinToString { "{ kind: modifier, modifier: { kind: resistance, damage: ${it.name.lowercase()}, nonmagical: true } }" } + "]",
        )
        val response = read.monster.damageResponse
        val actual = Triple(
            read.notPlayed,
            physical.map { response.taken(10, it, nonmagicalAttack = true) },
            physical.map { response.taken(10, it, nonmagicalAttack = false) },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no stat block the srd ships has a defence only against nonmagical attacks`() {
        // Given: the 2024 stat blocks print none, so each type is taken alike from a nonmagical attack and from any other
        val expected = emptyList<String>()

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .filter { entry ->
                val response = entry.monster.damageResponse
                DamageType.entries.any { response.taken(10, it, nonmagicalAttack = true) != response.taken(10, it) }
            }
            .map { it.id.toString() }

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
        // Given: the actions with any other rider besides the grapple play without it; those with conditions that end
        // with the grapple play holding them too, the rug's Smother grappling in place of damage
        val large = Size.Large
        val medium = Size.Medium
        val restrained = setOf(Condition.Restrained)
        val holding = mapOf(
            "animated-rug-of-smothering: Smother" to Monster.Action.Grapple(Dc.of(13), medium, setOf(Condition.Blinded, Condition.Restrained)),
            "chain-devil: Chain" to Monster.Action.Grapple(Dc.of(14), large, restrained),
            "crocodile: Bite" to Monster.Action.Grapple(Dc.of(12), medium, restrained),
            "giant-crocodile: Bite" to Monster.Action.Grapple(Dc.of(15), large, restrained),
            "giant-octopus: Tentacles" to Monster.Action.Grapple(Dc.of(13), medium, restrained),
            "kraken: Tentacle" to Monster.Action.Grapple(Dc.of(20), null, restrained),
            "purple-worm: Bite" to Monster.Action.Grapple(Dc.of(19), large, restrained),
            "remorhaz: Bite" to Monster.Action.Grapple(Dc.of(17), large, restrained),
            "roc: Talons" to Monster.Action.Grapple(Dc.of(19), Size.Huge, restrained),
            "tarrasque: Bite" to Monster.Action.Grapple(Dc.of(20), null, restrained),
            "tyrannosaurus-rex: Bite" to Monster.Action.Grapple(Dc.of(17), large, restrained),
        )
        val expected = holding + mapOf(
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
            .toMap()

        // Then
        assertEquals(expected.toSortedMap(), actual.toSortedMap())
    }

    @Test
    fun `each save action the srd ships plays at its printed DC, reach, success, foes, conditions and immunity`() {
        // Given
        val expected = mapOf(
            "adult-copper-dragon#2" to "Wisdom DC 17, 120 feet, half", "adult-green-dragon#2" to "Wisdom DC 17, 120 feet, half",
            "adult-silver-dragon#3" to "Wisdom DC 19, 90 feet, none, Paralyzed Minutes(minutes=1, concentration=true) repeats",
            "ancient-copper-dragon#2" to "Wisdom DC 21, 120 feet, half", "ancient-green-dragon#2" to "Wisdom DC 21, 120 feet, half",
            "ancient-silver-dragon#3" to "Wisdom DC 23, 90 feet, none, Paralyzed Minutes(minutes=1, concentration=true) repeats",
            "guardian-naga#1" to "Constitution DC 16, 60 feet, half, Blinded UntilItsNextTurnStarts",
            "horned-devil#2" to "Dexterity DC 17, 10 feet, none", "kraken#2" to "Dexterity DC 23, 120 feet, half",
            "lich#7" to "Dexterity DC 20, 150 feet, half, 1 a day, up to 4, within 30 feet of the first",
            "lich#8" to "Constitution DC 20, 60 feet, half, 1 a day",
            "lion#1" to "Wisdom DC 11, 15 feet, none, Frightened UntilItsNextTurnStarts",
            "mummy#1" to "Wisdom DC 11, 60 feet, none, Frightened UntilItsNextTurnEnds, immune 1440 minutes",
            "mummy-lord#2" to "Wisdom DC 17, 60 feet, none, Paralyzed UntilItsNextTurnEnds",
            "pirate#2" to "Wisdom DC 12, 30 feet, none, Charmed UntilItsNextTurnStarts",
            "pseudodragon#1" to "Constitution DC 12, 5 feet, none, Poisoned Minutes(minutes=60, concentration=false), " +
                "Unconscious Minutes(minutes=60, concentration=false) ends on damage shaken while Poisoned on a failure by 5",
            "quasit#2" to "Wisdom DC 10, 20 feet, none, 1 a day, Frightened Minutes(minutes=1, concentration=false) repeats",
            "satyr#1" to "Wisdom DC 12, 90 feet, none", "solar#2" to "Dexterity DC 21, 600 feet, none",
        )

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .flatMap { entry ->
                entry.monster.saveActions.filterValues { it.area == null }.map { (place, action) ->
                    val save = action.save
                    val uses = (action.uses as? Monster.Action.Uses.PerDay)?.let { ", ${it.most} a day" }.orEmpty()
                    val afflicts = save.afflicts.joinToString("") {
                        val ends = "${if (it.endsOnDamage) " ends on damage" else ""}${if (it.shaken) " shaken" else ""}"
                        val tie = "${it.endsWith?.let { root -> " while $root" }.orEmpty()}${it.failedBy?.let { by -> " on a failure by $by" }.orEmpty()}"
                        ", ${it.condition} ${it.lasts}${if (it.repeats) " repeats" else ""}$ends$tie"
                    }
                    val immunity = save.immunity?.let { ", immune ${it.minutes} minutes${if (it.kin) " of its kin" else ""}" }.orEmpty()
                    val upTo = if (action.count > 1) ", up to ${action.count}" else ""
                    val within = action.within?.let { ", within $it feet of the first" }.orEmpty()
                    "${entry.id.toString().substringAfter("/")}#$place" to
                        "${save.ability} ${save.dc}, ${action.feet} feet, ${if (save.halved) "half" else "none"}$uses$upTo$within$afflicts$immunity"
                }
            }
            .sortedBy { it.first }
            .toMap()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the area save actions the srd ships play by their shapes, 33 cones, 25 lines, 13 spheres and 5 emanations`() {
        // Given
        val expected = mapOf("Cone" to 33, "Line" to 25, "Sphere" to 13, "Emanation" to 5)

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .flatMap { entry -> entry.monster.saveActions.values.mapNotNull { it.area?.let { area -> area::class.simpleName } } }
            .groupingBy { it }.eachCount()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's emanations play as far out as printed, the doppelganger's on those who see it alone`() {
        // Given
        val expected = mapOf(
            "doppelganger" to Monster.SaveAction.Area.Emanation(15, seeing = true),
            "rakshasa" to Monster.SaveAction.Area.Emanation(30),
            "sphinx-of-lore" to Monster.SaveAction.Area.Emanation(300),
            "sphinx-of-valor" to Monster.SaveAction.Area.Emanation(500),
            "vrock" to Monster.SaveAction.Area.Emanation(20),
        )

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }
            .flatMap { entry -> entry.monster.saveActions.values.mapNotNull { it.area as? Monster.SaveAction.Area.Emanation }.map { entry.id.toString().substringAfter("/") to it } }
            .toMap()

        // Then
        assertEquals(expected, actual)
    }
}

// The place of the printed action a piece told at [this] place is of, or null for a piece of no action.
private fun String.actionPlace(): Int? = split(".").takeIf { it.first() == "actions" }?.getOrNull(1)?.toIntOrNull()
