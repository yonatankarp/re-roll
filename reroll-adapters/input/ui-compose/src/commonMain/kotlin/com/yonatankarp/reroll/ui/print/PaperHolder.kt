package com.yonatankarp.reroll.ui.print

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.told
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Holds what the party's drawer shows of putting a sheet on paper ([paper]) through [cases], each page naming
 * [adventure] and the scene the sheet was printed in: the official sheet looked for each time the drawer opens ([look]), so one the player has put in their
 * content folder since is offered and one taken away is not, and one that cannot be looked for is not offered; a sheet
 * printed ([print]) or the official sheet filled from it ([fill]), one at a time, and what went wrong told until the
 * next press. Each in [scope], on [worker], off the thread that draws. It is a ViewModel, kept by the run's navigation entry.
 */
class PaperHolder(
    private val cases: PrintCases,
    private val adventure: String,
    scope: CoroutineScope,
    private val worker: CoroutineContext = Dispatchers.Default,
) : ViewModel(scope) {
    private val shown = MutableStateFlow(Paper())

    val paper: StateFlow<Paper> = shown.asStateFlow()

    /** Looks for the official sheet in the player's content folder. */
    fun look() {
        viewModelScope.launch {
            val found = told({ false }) { withContext(worker) { cases.find() } }
            shown.update { it.copy(official = found) }
        }
    }

    /** Puts [sheet] on paper, printed in the [scene] titled so, where the story stands in one with a title. */
    fun print(sheet: Sheet, scene: String?) =
        onPaper(CANT_PRINT) { cases.print(sheet, listOfNotNull(adventure, scene).joinToString(" · ")) }

    /** Fills the official sheet from [sheet]. */
    fun fill(sheet: Sheet) = onPaper(CANT_FILL) { cases.fill(sheet) }

    private fun onPaper(failed: String, work: () -> Unit) {
        if (shown.value.working) return
        shown.update { it.copy(working = true, notice = null) }
        viewModelScope.launch {
            val notice = told({ said -> Notice(failed, listOf(said)) }) {
                withContext(worker) { work() }
                null
            }
            shown.update { it.copy(working = false, notice = notice) }
        }
    }
}

/** The words for a sheet that could not be put on paper. */
internal const val CANT_PRINT = "The sheet couldn't be printed."

/** The words for an official sheet that could not be filled. */
internal const val CANT_FILL = "The official sheet couldn't be filled."
