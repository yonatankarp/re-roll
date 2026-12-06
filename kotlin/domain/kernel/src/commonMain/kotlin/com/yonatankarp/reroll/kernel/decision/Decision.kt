package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.frame.Frame

/** A question the run stops on until [actor] answers it. */
class Decision(
    val id: String,
    val actor: ActorId,
    val prompt: String,
    options: List<Option>,
    private val resume: Resume,
) {
    val options: List<Option> = options.toList()

    init {
        require(id.isNotBlank()) { "A decision needs an id" }
        require(this.options.isNotEmpty()) { "Decision $id needs at least one option" }
        require(this.options.distinctBy { it.id }.size == this.options.size) {
            "Decision $id has two options with one id"
        }
    }

    fun accepts(answer: Option.Id): Boolean = options.any { it.id == answer }

    /** The frame that carries the run on from this answer. */
    fun answered(answer: Option.Id): Frame {
        require(accepts(answer)) { "Decision $id has no option \"$answer\"" }
        return resume.answered(answer)
    }
}
