package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.adventure.hauntedHouse
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.fixtures.Call
import com.yonatankarp.reroll.run.fixtures.Croupier
import com.yonatankarp.reroll.run.fixtures.Marked
import com.yonatankarp.reroll.run.fixtures.aSaveOf
import com.yonatankarp.reroll.run.fixtures.casino
import com.yonatankarp.reroll.run.fixtures.logOf
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A save of the house taken up at the goblins' table, as if the adventure had changed since it was saved: the
// goblins have no hallway, so what the log says happened cannot have. And a save the rules break on while it is
// taken up, which is their fault, never the save's. And a save waiting on a decision the rules disown.
class ResumeDamagedTest {
    private val house = Game(D6System, hauntedHouse)
    private val goblins = Game(D6System, goblinAmbush)

    @Test
    fun `a save that enters a scene the adventure does not have is refused as damaged`() {
        // Given
        val save = aSaveOf(house.logOf("hallway", "0"))
        val expected = Resumption.Refused(listOf(Resumption.Finding.Damaged))

        // When
        val actual = goblins.resume(save)

        // Then
        assertEquals(expected, actual)
    }

    // The croupier marks each bet on the floor; taken up by a croupier whose chalk snaps, folding a mark breaks a
    // `require` of its rules.
    @Test
    fun `a broken require in the rules while a save is taken up is a fault and escapes, never a damaged save`() {
        // Given
        val marking = Game(Croupier(onEffect = Call(listOf(Occurrence.Own(Marked)))), casino)
        val save = aSaveOf(marking.logOf("chips", "bet"), system = PluginId.of("croupier"), seed = Seed("chips"))
        val snapped = Game(Croupier(chalkSnaps = true), casino)
        val expected = "The croupier's chalk snaps"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { snapped.resume(save) }.message

        // Then
        assertEquals(expected, actual)
    }

    // The croupier asks the player to cash in after one mark; taken up by one that disowns what it asked, the save is
    // damaged, and by one that owns it, the run waits on it again.
    @Test
    fun `a save waiting on a decision the rules say could not stand there is refused as damaged`() {
        // Given
        val asking = Game(Croupier(onEffect = Call(listOf(Occurrence.Own(Marked))), asksFrom = 1), casino)
        val save = aSaveOf(asking.logOf("chips", "bet"), system = PluginId.of("croupier"), seed = Seed("chips"))
        val disowning = Game(Croupier(onEffect = Call(listOf(Occurrence.Own(Marked))), asksFrom = 1, disowns = true), casino)
        val expected = Resumption.Refused(listOf(Resumption.Finding.Damaged)) to true

        // When
        val actual = disowning.resume(save) to (asking.resume(save) is Resumption.Resumed)

        // Then
        assertEquals(expected, actual)
    }
}
