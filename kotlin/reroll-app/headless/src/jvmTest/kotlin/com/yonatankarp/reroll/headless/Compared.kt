package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.blackbox.Screen

/**
 * A D&D case as the recorded game showed it beside how it plays here, compared part by part. The party is titled here
 * by its ids where the recorded sheets name the hero and the companions, so each step's parts are compared with every
 * title its sheets give a member read as the recorded one ([titles]), and a ready hero's greeting, which named it,
 * read without the name.
 */
internal class Compared(private val watched: WatchedCase) {
    val name: String get() = "${watched.case.listed.adventure}/${watched.case.listed.name}"

    private val steps: List<Step> = watched.case.shown.indices.map { Step(watched.case.steps[it].second.screen, watched.played[it].first.screenOrNull()) }

    /** Each title the party is given here, read as the recorded one at some step. */
    val titles: Set<String> get() = steps.flatMap { it.titles.keys }.toSet()

    /** The first step whose log differs and the first of its lines that does; none when every step agrees. */
    val log: Pair<Int, Int>? get() = firstDiffering { it.recordedLog() == it.ourLog() }?.let { step ->
        val recorded = steps[step].recordedLog()
        val ours = steps[step].ourLog().orEmpty()
        step to (recorded.indices.firstOrNull { it >= ours.size || recorded[it] != ours[it] } ?: recorded.size)
    }

    /** The first step whose small print differs, but for the rests the recorded scenes offered, which none offers here yet. */
    val details: Int? get() = firstDiffering { it.recorded.details.filterKeys { option -> !option.value.startsWith(REST) } == it.ours?.details }

    /** The first step whose party differs. */
    val party: Int? get() = firstDiffering { it.recorded.party.map { sheet -> sheet.read(sheet.title) } == it.ourParty() }

    /** The first step whose hero's death differs. */
    val death: Int? get() = firstDiffering { it.recorded.playerDied == it.ours?.playerDied }

    /** How the case's last command ended the run here; none when it goes on. */
    val ended get() = steps.last().ours?.ended

    private fun firstDiffering(agrees: (Step) -> Boolean): Int? = steps.indices.firstOrNull { !agrees(steps[it]) }

    private class Step(val recorded: Screen, val ours: Screen?) {
        val titles: Map<String, String> = recorded.party.zip(ours?.party.orEmpty())
            .filter { (was, now) -> was.actor == now.actor && was.title != now.title }
            .associate { (was, now) -> now.title to was.title }

        private val named = titles.map { (here, recorded) -> Regex("""(?<![\w-])${Regex.escape(here)}(?![\w-])""") to recorded }

        private val greeting = titles[PLAYER]?.let { Regex("""^You are playing ${Regex.escape(it)}, an? (.+)\.$""") }

        fun recordedLog(): List<Pair<Any, String>> =
            recorded.log.map { line -> line.kind to (greeting?.let { line.text.replace(it, "You are playing the $1.") } ?: line.text) }

        fun ourLog(): List<Pair<Any, String>>? =
            ours?.log?.map { line -> line.kind to named.fold(line.text) { text, (here, recorded) -> here.replace(text, recorded) } }

        fun ourParty(): List<List<Any?>>? = ours?.party?.map { it.read(titles[it.title] ?: it.title) }
    }
}

/** What the recorded cases keep of a sheet, titled [title]: they keep no sections. */
private fun Sheet.read(title: String): List<Any?> = listOf(actor, title, subtitle, summary, tags)

/** The hero's sheet's title here. */
private const val PLAYER = "player"

/** The options of a rest, offered by the recorded scenes. */
private const val REST = "rest:"

/** Every D&D case, compared. */
internal val comparedCases: List<Compared> by lazy { watchedCases.filter { it.case.listed.pack == "dnd" }.map(::Compared) }
