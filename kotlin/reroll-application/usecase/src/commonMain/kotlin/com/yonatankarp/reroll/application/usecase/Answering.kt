package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.decision.Decision

/**
 * The sheet with each row's answer as it is drawn while [decision] is waited on: offered where the decision asks the
 * sheet's actor and offers that option, so another's sheet never answers for them; not offered, with its hint saying
 * when it will be, where it has one; and left off otherwise, as an answer with nothing to say of when is no use shown.
 */
internal fun Sheet.answering(decision: Decision<*, *>?): Sheet = Sheet(
    actor, title, subtitle, summary, tags,
    sections.map { section -> Sheet.Section(section.title, section.layout, section.mark, section.rows.map { it.answering(this, decision) }) },
    nextFight, picture,
)

private fun Sheet.Row.answering(sheet: Sheet, decision: Decision<*, *>?): Sheet.Row {
    val answer = answer ?: return this
    val offered = decision != null && decision.actor == sheet.actor && decision.accepts(answer.option)
    return when {
        offered -> copy(answer = answer.copy(offered = true))
        answer.hint != null -> copy(answer = answer.copy(offered = false))
        else -> copy(answer = null)
    }
}
