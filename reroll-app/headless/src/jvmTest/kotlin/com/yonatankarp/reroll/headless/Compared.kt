package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.blackbox.Screen

/**
 * A D&D case as the recorded game showed it beside how it plays here, compared part by part, the recorded log and small
 * print without the Armor Class and DCs this game keeps behind the DM's screen ([behindTheScreen]).
 */
internal class Compared(private val watched: WatchedCase) {
    val name: String get() = "${watched.case.listed.adventure}/${watched.case.listed.name}"

    private val steps: List<Step> = watched.case.shown.indices.map { Step(watched.case.steps[it].second.screen, watched.played[it].first.screenOrNull()) }

    /** The first step whose log differs and the first of its lines that does; none when every step agrees. */
    val log: Pair<Int, Int>? get() = firstDiffering { it.recordedLog() == it.ourLog() }?.let { step ->
        val recorded = steps[step].recordedLog()
        val ours = steps[step].ourLog().orEmpty()
        step to (recorded.indices.firstOrNull { it >= ours.size || recorded[it] != ours[it] } ?: recorded.size)
    }

    /** The first step whose small print differs, but for the rests the recorded scenes offered, which none offers here yet. */
    val details: Int? get() = firstDiffering { it.recorded.details.mapValues { (_, text) -> behindTheScreen(text) } == it.ours?.details }

    /** The first step whose party differs. */
    val party: Int? get() = firstDiffering { it.recorded.party.map(Sheet::read) == it.ours?.party?.map(Sheet::read) }

    /** The first step whose hero's death differs. */
    val death: Int? get() = firstDiffering { it.recorded.playerDied == it.ours?.playerDied }

    /** How the case's last command ended the run here; none when it goes on. */
    val ended get() = steps.last().ours?.ended

    private fun firstDiffering(agrees: (Step) -> Boolean): Int? = steps.indices.firstOrNull { !agrees(steps[it]) }

    private class Step(val recorded: Screen, val ours: Screen?) {
        fun recordedLog(): List<Pair<Any, String>> = recorded.log.map { line -> line.kind to behindTheScreen(line.text) }

        fun ourLog(): List<Pair<Any, String>>? = ours?.log?.map { line -> line.kind to line.text }
    }
}

/** What the recorded cases keep of a sheet: they keep no sections. */
private fun Sheet.read(): List<Any?> = listOf(actor, title, subtitle, summary, tags)

/** Every D&D case as the earlier game recorded it, compared. */
internal val comparedCases: List<Compared> by lazy { earlierDndCases.map(::Compared) }
