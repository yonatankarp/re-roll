package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The other rolls the light that harms a creature hampers: its ability checks (Initiative among them, as a Dexterity
// check) and, where its sensitivity says so, its saving throws, on d20s showing 15 then 4. The made-up goblins have
// Dexterity +2, Wisdom -1 and Initiative +2; the fighter adds +3 to Initiative.

private val PLAYER = ActorId.PLAYER
private val SUNLIT_GROUND = openGround(30, 30).withSunlight(true)

private fun inSunlight(goblin: Actor) = anArena(goblin to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), terrain = SUNLIT_GROUND)

/** The goblin's Perception check against DC 10 in [state]: its d20 and its total. */
private fun DndState.perceptionOf(goblin: ActorId): Pair<Int, Int> {
    val report = actors.getValue(goblin)
        .rollCheck(DndCheck.OfSkill(Skill.Perception, Dc.of(10)), this, LIGHT_RULEBOOK, ScriptedDice(listOf(15, 4))).report
    return report.natural.value to report.total
}

/** The goblin's Dexterity save against DC 13 in [state]: its d20 and its total. */
private fun DndState.dexteritySaveOf(goblin: ActorId): Pair<Int, Int>? {
    val rolled = actors.getValue(goblin)
        .rollSave(Ability.Dexterity, Dc.of(13), this, LIGHT_RULEBOOK, ScriptedDice(listOf(15, 4))).rolled
    return rolled?.let { it.natural.value to it.total }
}

/** One goblin made up as [goblin] fought in the glade, on [battlemap] or with no map, under the sky in daylight or not. */
private fun aFightWithNoMap(sunlight: Boolean, goblin: String = "sun-shy", battlemap: Battlemap? = null): DndEncounter =
    when (val result = DndEncounter.of(Encounter.Id("glade"), listOf(DndEncounter.Fielded(testMonster(goblin), 1)), battlemap, null, sunlight)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${result.findings}")
    }

private val SUN_SHY_IN_THE_GLADE = ActorId("glade:sun-shy-1")
private val BRIGHT_SHY_IN_THE_GLADE = ActorId("glade:bright-shy-1")

/** The fight begun on [encounter], on d20s showing [faces], and the d20s it took. */
private fun begun(encounter: DndEncounter, vararg faces: Int): Pair<DndState, List<Dice.Roll>> {
    val dice = ScriptedDice(faces.toList())
    val state = aRunAs(SRD_FIGHTER, LIGHT_RULES)
    val begun = state.after(LIGHT_RULES.startEncounter(encounter, NO_WAY_OUT, state, dice).events)
    return begun to faces.take(faces.size - dice.left.size).map(::d20)
}

class SunlightRollsTest {
    @Test
    fun `a sun-shy goblin in sunlight makes its perception check with disadvantage`() {
        // Given
        val fight = inSunlight(aLightShyGoblin("sun-shy"))
        val expected = 4 to 3

        // When
        val actual = fight.perceptionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sun-shy goblin out of a fight makes its check with one d20`() {
        // Given
        val outside = DndState(listOf(aLightShyGoblin("sun-shy")))
        val expected = 15 to 14

        // When
        val actual = outside.perceptionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin sensitive on its saves too saves with disadvantage in sunlight`() {
        // Given
        val fight = inSunlight(aLightShyGoblin("sun-shy-saving"))
        val expected = 4 to 6

        // When
        val actual = fight.dexteritySaveOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin sensitive only on attacks and checks saves with one d20 in sunlight`() {
        // Given
        val fight = inSunlight(aLightShyGoblin("sun-shy"))
        val expected = 15 to 17

        // When
        val actual = fight.dexteritySaveOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sunlit fight with no map puts the sun-shy goblin in sunlight for its initiative`() {
        // Given: the fighter rolls 15 for 18, the goblin keeps 9 of 12 and 9 for 11
        val expected = listOf(PLAYER, SUN_SHY_IN_THE_GLADE) to listOf(d20(15), d20(12), d20(9))

        // When
        val (state, rolled) = begun(aFightWithNoMap(sunlight = true), 15, 12, 9)

        // Then
        assertEquals(expected, state.combat?.order to rolled)
    }

    @Test
    fun `a fight with no map under no sky leaves the sun-shy goblin one d20 for its initiative`() {
        // Given: the goblin rolls 12 for 14
        val expected = listOf(PLAYER, SUN_SHY_IN_THE_GLADE) to listOf(d20(15), d20(12))

        // When
        val (state, rolled) = begun(aFightWithNoMap(sunlight = false), 15, 12, 9)

        // Then
        assertEquals(expected, state.combat?.order to rolled)
    }

    @Test
    fun `a bright-shy goblin hampered only on its attacks rolls one d20 for its initiative in bright light`() {
        // Given: the goblin rolls 12 for 14
        val expected = listOf(PLAYER, BRIGHT_SHY_IN_THE_GLADE) to listOf(d20(15), d20(12))

        // When
        val (state, rolled) = begun(aFightWithNoMap(sunlight = true, goblin = "bright-shy"), 15, 12, 9)

        // Then
        assertEquals(expected, state.combat?.order to rolled)
    }

    @Test
    fun `a sunlit fight does not field a goblin its sunlight would burn`() {
        // Given: only the fighter rolls
        val expected = listOf(PLAYER) to listOf(d20(15))

        // When
        val (state, rolled) = begun(aFightWithNoMap(sunlight = true, goblin = "sun-burnt"), 15, 12, 9)

        // Then
        assertEquals(expected, state.combat?.order to rolled)
    }

    @Test
    fun `a fight under no sky fields a goblin sunlight would burn`() {
        // Given: the goblin rolls 12 for 14
        val expected = listOf(PLAYER, ActorId("glade:sun-burnt-1")) to listOf(d20(15), d20(12))

        // When
        val (state, rolled) = begun(aFightWithNoMap(sunlight = false, goblin = "sun-burnt"), 15, 12, 9)

        // Then
        assertEquals(expected, state.combat?.order to rolled)
    }

    @Test
    fun `a sun-shy goblin with no square in a sunlit fight makes its check with one d20`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), terrain = SUNLIT_GROUND)
        val unplaced = DndState(fight.actors.values.toList() + aLightShyGoblin("sun-shy"), combat = fight.combat)
        val expected = 15 to 14

        // When
        val actual = unplaced.perceptionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sunlit fight on a map is fought on that map's ground in sunlight`() {
        // Given
        val expected = true

        // When
        val actual = begun(aFightWithNoMap(sunlight = true, battlemap = ROADSIDE_FIGHT.battlemap), 15, 12, 9).first.combat?.terrain?.sunlit

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sunlit fight with no map is fought on ground in sunlight`() {
        // Given
        val expected = true

        // When
        val actual = begun(aFightWithNoMap(sunlight = true), 15, 12, 9).first.combat?.terrain?.sunlit

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sun-shy goblin in a sunlit fight with no map slashes with disadvantage`() {
        // Given
        val (state, _) = begun(aFightWithNoMap(sunlight = true), 15, 12, 9)
        val dice = ScriptedDice(listOf(15, 4))
        val expected = face(4)

        // When
        val events = LIGHT_RULES.runFrame(DndFrame.AttackRoll(SUN_SHY_IN_THE_GLADE, SCIMITAR, PLAYER), state, dice).events
        val actual = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
            .filterIsInstance<DndEvent.RollReported>().first().natural

        // Then
        assertEquals(expected, actual)
    }
}
