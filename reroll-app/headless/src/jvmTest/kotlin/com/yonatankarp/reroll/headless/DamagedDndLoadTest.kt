// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Started
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.usecase.LoadRunService
import com.yonatankarp.reroll.application.usecase.StartRunService
import com.yonatankarp.reroll.json.store.FileSaveStore
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

// A D&D goblin ambush saved in its first fight, the fighter having swapped Initiative with an ally, its log then
// changed to hold what no run could have: each is taken up as damaged, never thrown while it is folded.

private val GOBLIN_AMBUSH = PluginId.of("goblin-ambush")

private val A_PLAYERS_CARD = SaveCard(SaveCard.Kind.Manual, Instant.parse("2026-12-08T12:00:00Z"), null, null, null, false)

/** The roadside fight's Initiative order as the fight began. */
private const val THE_ORDER =
    """"order":["player","companion-2","companion-1","companion-3","roadside:goblin-warrior-1","roadside:goblin-warrior-2"]"""

/** The fighter's Alert swapping places with the first companion. */
private const val THE_SWAP = """"kind":"dnd5.5e:initiativeSwapped","actor":"player","ally":"companion-1""""

/** The second goblin, as the fight's beginning fields it. */
private const val THE_SECOND_GOBLINS_ID = """"id":"roadside:goblin-warrior-2""""

/** The fight beginning, as the log holds it. */
private const val THE_FIGHT_BEGINS = """{"kind":"dnd5.5e:combatStarted""""

/** The second goblin's stat block, the last thing the fight's beginning fields before its order. */
private const val THE_SECOND_GOBLINS_STAT_BLOCK = ""","monster":"srd52:monster/goblin-warrior"}],"order""""

/** How the fighter's character being chosen begins, as the log holds it. */
private const val THE_HERO_CHOSEN = """{"kind":"dnd5.5e:characterChosen","actor":"player""""

/** The first companion's side, as the run's start keeps it. */
private const val THE_FIRST_COMPANIONS_SIDE = """"id":"companion-1","side":"Party""""

/** How many squares across the roadside fight's map is: the first column off its grid. */
private const val THE_ROADSIDE_MAPS_WIDTH = 16

/** The most a count can hold. */
private const val THE_MOST = Int.MAX_VALUE

private val THE_DAMAGED_FINDING = listOf(Loaded.Finding.Unresumable(Resumption.Finding.Damaged))

/** A creature no one in the roadside fight is. */
private const val NOBODY = "nobody"

/** The first goblin's attack roll with its first printed action at [target], as a log holds it pushed. */
private fun theGoblinsAttackPushedAt(target: String) =
    """{"kind":"framePushed","frame":{"kind":"dnd5.5e:attackRoll","attacker":"roadside:goblin-warrior-1",""" +
        """"action":{"is":"printed","index":0},"target":"$target","withoutModifier":false}}"""

/** The first goblin's burst of 7 cold round [target], catching the fighter, as a log holds it pushed. */
private fun theGoblinsBurstPushedAt(target: String) =
    """{"kind":"framePushed","frame":{"kind":"dnd5.5e:burst","attacker":"roadside:goblin-warrior-1",""" +
        """"action":{"is":"printed","index":0},"target":"$target","rolled":{"Cold":7},"caught":["player"],"released":[]}}"""

/** A frame taken off the stack, as a log holds it. */
private const val POPPED = """{"kind":"framePopped"}"""

/** The fighter's save with [pushed] stacked and taken off again just before the Initiative swap, in the fight. */
private fun theFindingsWithPushedInTheFight(pushed: String): List<Loaded.Finding> =
    theFindingsLoading { it.with("{$THE_SWAP", "$pushed,$POPPED,{$THE_SWAP") }

/** The goblin ambush with the fighter pregen, in the roadside fight, the fighter swapped with the first companion. */
private fun aFighterInTheRoadsideFight(): Session {
    val started = when (val opened = StartRunService(theDndAdventures(), NumberedSeeds("bot"), autosave = null)(GOBLIN_AMBUSH, emptyMap())) {
        is Started.Playing -> opened.session
        is Started.Refused -> error("Refused: ${opened.issues}")
    }
    return listOf("srd52:pregen/fighter", "0", "companion-1").fold(started) { session, option ->
        when (val answered = session.answer(Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("Refused: ${answered.reason}")
        }
    }
}

/** The findings that keep the fighter's save, with [changed] made to its text, from being taken up: none when it is. */
private fun theFindingsLoading(changed: (String) -> String): List<Loaded.Finding> {
    val store = FileSaveStore(Files.createTempDirectory("saves"))
    val name = SaveName(GOBLIN_AMBUSH, "roadside")
    store.write(name, SavedText(changed(aFighterInTheRoadsideFight().saved().text)), A_PLAYERS_CARD)
    return when (val restored = LoadRunService(theDndAdventures(), store)(name)) {
        is Restored.Playing -> emptyList()
        is Restored.Refused -> restored.findings
        Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable -> error("Not taken up: $restored")
    }
}

/** The text with [written] replaced by [instead], which it must hold. */
private fun String.with(written: String, instead: String): String {
    require(written in this) { "The save does not hold $written" }
    return replace(written, instead)
}

/** The whole event of the log that begins with [start], which the text must hold. */
private fun String.eventBeginning(start: String): String {
    val from = indexOf(start)
    require(from >= 0) { "The save does not hold $start" }
    var depth = 0
    val end = (from until length).first { at ->
        depth += when (this[at]) {
            '{' -> 1
            '}' -> -1
            else -> 0
        }
        depth == 0
    }
    return substring(from, end + 1)
}

class DamagedDndLoadTest {
    @Test
    fun `the fight saved as it was is taken up`() {
        // Given
        val expected = emptyList<Loaded.Finding>()

        // When
        val actual = theFindingsLoading { it.with(THE_ORDER, THE_ORDER) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun with someone in its order who is not there is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_ORDER, THE_ORDER.replace("[\"player\",", "[\"nobody\",\"player\",")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun with the player twice in its order is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_ORDER, THE_ORDER.replace("[\"player\",", "[\"player\",\"player\",")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun with a goblin left out of its order is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_ORDER, THE_ORDER.replace(",\"roadside:goblin-warrior-2\"", "")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an initiative swap with someone not in the order is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_SWAP, THE_SWAP.replace("companion-1", "nobody")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing someone who is not there is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val healed = """{"kind":"dnd5.5e:healed","actor":"nobody","amount":1},"""

        // When
        val actual = theFindingsLoading { it.with(THE_FIGHT_BEGINS, healed + THE_FIGHT_BEGINS) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damaging someone who is not there in the fight is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val damaged = """"kind":"dnd5.5e:damaged","actor":"nobody","amount":1,"critical":false,"massive":false},{"""

        // When
        val actual = theFindingsLoading { it.with(THE_SWAP, damaged + THE_SWAP) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving past the most feet there can be in a turn is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val moved = """"kind":"dnd5.5e:moved","actor":"player","to":{"x":0,"y":0},"feet":${Int.MAX_VALUE}},{"""

        // When
        val actual = theFindingsLoading { it.with(THE_SWAP, moved + moved + THE_SWAP) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun with a goblin that shares the player's id is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_SECOND_GOBLINS_ID, THE_SECOND_GOBLINS_ID.replace("roadside:goblin-warrior-2", "player")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the most hit points there can be is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val healed = """{"kind":"dnd5.5e:healed","actor":"player","amount":${Int.MAX_VALUE}},"""

        // When
        val actual = theFindingsLoading { it.with(THE_FIGHT_BEGINS, healed + THE_FIGHT_BEGINS) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spending a resource past the most there can be is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val spent = """{"kind":"dnd5.5e:resourceSpent","actor":"player","resource":"hitDice","amount":${Int.MAX_VALUE}},"""

        // When
        val actual = theFindingsLoading { it.with(THE_FIGHT_BEGINS, spent + spent + THE_FIGHT_BEGINS) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an initiative swap by someone not in the order is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_SWAP, THE_SWAP.replace("\"actor\":\"player\"", "\"actor\":\"nobody\"")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `experience points past the most there can be are damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val awarded = """{"kind":"dnd5.5e:xpAwarded","amount":$THE_MOST},"""

        // When
        val actual = theFindingsLoading { it.with(THE_FIGHT_BEGINS, awarded + awarded + THE_FIGHT_BEGINS) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `treasure past the most gold there can be is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val found = """{"kind":"dnd5.5e:treasureFound","actor":"player","gold":$THE_MOST,"items":[],"stowed":[]},"""

        // When
        val actual = theFindingsLoading { it.with(THE_FIGHT_BEGINS, found + found + THE_FIGHT_BEGINS) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `selling for more gold than there can be is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val sold = """{"kind":"dnd5.5e:traded","actor":"player","merchant":"the-peddler","item":"srd52:item/dagger",""" +
            """"price":$THE_MOST,"bought":false,"stowed":false},"""

        // When
        val actual = theFindingsLoading { it.with(THE_FIGHT_BEGINS, sold + sold + THE_FIGHT_BEGINS) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin given the hero's character is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { save ->
            val goblinChosen = save.eventBeginning(THE_HERO_CHOSEN)
                .replace(""""actor":"player"""", """"actor":"roadside:goblin-warrior-1"""")
            save.with("{$THE_SWAP", "$goblinChosen,{$THE_SWAP")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun with a goblin that has no stat block is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val noStatBlock = """}],"order""""

        // When
        val actual = theFindingsLoading { it.with(THE_SECOND_GOBLINS_STAT_BLOCK, noStatBlock) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion fighting for the goblins from the start is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsLoading { it.with(THE_FIRST_COMPANIONS_SIDE, THE_FIRST_COMPANIONS_SIDE.replace("Party", "Enemy")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving to the first square off the fight's grid is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING
        val moved = """"kind":"dnd5.5e:moved","actor":"player","to":{"x":$THE_ROADSIDE_MAPS_WIDTH,"y":0},"feet":5},{"""

        // When
        val actual = theFindingsLoading { it.with(THE_SWAP, moved + THE_SWAP) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's attack roll at the fighter stacked in the fight is taken up`() {
        // Given
        val expected = emptyList<Loaded.Finding>()

        // When
        val actual = theFindingsWithPushedInTheFight(theGoblinsAttackPushedAt("player"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's attack roll at someone not in the fight is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsWithPushedInTheFight(theGoblinsAttackPushedAt(NOBODY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's burst round the fighter stacked in the fight is taken up`() {
        // Given
        val expected = emptyList<Loaded.Finding>()

        // When
        val actual = theFindingsWithPushedInTheFight(theGoblinsBurstPushedAt("player"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's burst round someone not in the fight is damaged`() {
        // Given
        val expected = THE_DAMAGED_FINDING

        // When
        val actual = theFindingsWithPushedInTheFight(theGoblinsBurstPushedAt(NOBODY))

        // Then
        assertEquals(expected, actual)
    }
}
