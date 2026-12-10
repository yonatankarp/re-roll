package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.blackbox.fixtures.Answering
import com.yonatankarp.reroll.blackbox.fixtures.Autosaving
import com.yonatankarp.reroll.blackbox.fixtures.Deleting
import com.yonatankarp.reroll.blackbox.fixtures.Listing
import com.yonatankarp.reroll.blackbox.fixtures.Closed
import com.yonatankarp.reroll.blackbox.fixtures.Fetching
import com.yonatankarp.reroll.blackbox.fixtures.Keeping
import com.yonatankarp.reroll.blackbox.fixtures.LANDS
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.aStart
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// A case starts a run of its adventure from the seed it names, and may start it again from another.
class StartingTest {
    private val gate = theGate()

    @Test
    fun `a start shows where the run starts and tells of it`() {
        // Given
        val expected = Played.Shown(gate.screenAt("gate", listOf("The gate stands open.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).play(aStart())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run is started from the seed the case names with the settings chosen`() {
        // Given
        val opening = Opening(gate)
        val settings = mapOf("pace" to "slow", "light" to "dim")
        val expected = listOf(Triple(Seed("dawn-3"), LANDS, mapOf(SystemSetting.Id("pace") to Option.Id("slow"), SystemSetting.Id("light") to Option.Id("dim"))))

        // When
        aBlackBox(opening).play(aStart("dawn-3", settings))
        val actual = opening.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a setting or a choice left blank is no choice`() {
        // Given
        val opening = Opening(gate)
        val settings = mapOf("pace" to " ", "" to "dim", "light" to "dim", " " to "fast")
        val expected = listOf(mapOf(SystemSetting.Id("light") to Option.Id("dim")))

        // When
        aBlackBox(opening).play(aStart(settings = settings))
        val actual = opening.asked.map { it.third }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty seed starts no run`() {
        // Given
        val opening = Opening(gate)
        val expected: Pair<Played, Int> = Played.Stopped("A seed needs at least one character") to 0

        // When
        val actual = aBlackBox(opening).play(aStart("")) to opening.asked.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that cannot be opened stops the case with each of its issues`() {
        // Given
        val issues = listOf(Issue("lands", "scenes.yaml", "unknown scene"), Issue("lands", null, "no ending to come to"))
        val expected = Played.Stopped("[lands] scenes.yaml: unknown scene\n[lands] no ending to come to")

        // When
        val actual = BlackBox({ Closed(issues) }, Answering, Keeping(mutableMapOf()), Fetching(emptyMap()), Autosaving(), Listing(), Deleting())
            .play(aStart())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is played before a start`() {
        // Given
        val commands = listOf(place(1), Command.Act(listOf("0")), Command.Save("dawn"), Command.Load("dawn"), Command.Restart("dawn-4"))
        val expected = commands.map { Played.Stopped("No run has been started") }

        // When
        val actual = commands.map { aBlackBox(Opening(gate)).play(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restart starts the run afresh and tells of its start`() {
        // Given
        val expected = Played.Shown(gate.screenAt("gate", listOf("The gate stands open.")), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1), Command.Restart("dusk-1")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restart starts the adventure from its own seed with the starts settings`() {
        // Given
        val opening = Opening(gate)
        val start = aStart("dawn-3", mapOf("pace" to "slow"))
        val expected = listOf(Seed("dawn-3"), Seed("dusk-1")).map { Triple(it, LANDS, mapOf(SystemSetting.Id("pace") to Option.Id("slow"))) }

        // When
        val box = aBlackBox(opening)
        listOf(start, place(1), Command.Restart("dusk-1")).forEach { box.play(it) }
        val actual = opening.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restart from an empty seed keeps the run where it stood`() {
        // Given
        val expected = listOf(
            Played.Stopped("A seed needs at least one character"),
            Played.Shown(gate.screenAt("inn", listOf("The inn is warm.")), null),
        )

        // When
        val box = aBlackBox(Opening(gate))
        val actual = listOf(aStart(), place(1), Command.Restart(""), Command.Choose(Pick.Text("on"))).map(box::play).drop(2)

        // Then
        assertEquals(expected, actual)
    }
}
