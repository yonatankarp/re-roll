package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The sheet of one of the party, the [actor] it shows: its [title] and the line under it, when it has one
 * ([subtitle]); the few figures kept in view, such as hit points ([summary]); and words such as its conditions
 * ([tags]). Its lists are kept as they are now whatever becomes of those given.
 */
@ConsistentCopyVisibility
data class Sheet private constructor(
    val actor: ActorId,
    val title: String,
    val subtitle: String?,
    val summary: List<Row>,
    val tags: List<String>,
) {
    /** A figure on a sheet: what it is ([label]) and what it stands at ([value]), already written out. */
    data class Row(val label: String, val value: String)

    companion object {
        operator fun invoke(actor: ActorId, title: String, subtitle: String?, summary: List<Row>, tags: List<String>): Sheet =
            Sheet(actor, title, subtitle, summary.toList(), tags.toList())
    }
}
