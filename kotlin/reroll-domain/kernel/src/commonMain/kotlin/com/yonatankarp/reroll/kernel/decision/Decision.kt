package com.yonatankarp.reroll.kernel.decision

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.frame.Frame

/**
 * A question the run stops on until [actor] answers it. [resume] is the asker's own class, so whoever asked can
 * read back what it asked about. A [revisable] decision is a step that can be gone back over, as the steps of making
 * a character are: its answer may be taken back while the decision that follows it is one too. Where it has a [text],
 * the player may type the answer instead, the options being suggestions. Two decisions that ask the same of the same
 * actor, with the same options in the same order, the same resume, alike revisable and alike typed, are equal, so a run
 * waiting on one compares by what it waits on.
 */
@ConsistentCopyVisibility
data class Decision<out F : Frame, out R : Resume<F>> private constructor(
    val id: String,
    val actor: ActorId,
    val prompt: String,
    val options: List<Option>,
    val resume: R,
    val revisable: Boolean,
    val text: TextAnswer?,
) {
    init {
        require(id.isNotBlank()) { "A decision needs an id" }
        require(options.isNotEmpty()) { "Decision $id needs at least one option" }
        require(options.distinctBy { it.id }.size == options.size) { "Decision $id has two options with one id" }
    }

    /** Whether [answer] is one of the options offered. */
    fun accepts(answer: Option.Id): Boolean = options.any { it.id == answer }

    /** Whether [answer] may be given: an option offered, or text the player may type. */
    fun takes(answer: Option.Id): Boolean = accepts(answer) || text?.takes(answer.value) == true

    /** The asker's frame that carries the run on from this answer, an option or typed text. */
    fun answered(answer: Option.Id): F {
        require(takes(answer)) { "Decision $id has no option \"$answer\"" }
        return resume.answered(answer)
    }

    companion object {
        /**
         * The decision, with [options] kept as they are now whatever becomes of the list given, a step that can be gone
         * back over only when [revisable], and answered by typing only where it has a [text].
         */
        operator fun <F : Frame, R : Resume<F>> invoke(
            id: String,
            actor: ActorId,
            prompt: String,
            options: List<Option>,
            resume: R,
            revisable: Boolean = false,
            text: TextAnswer? = null,
        ): Decision<F, R> = Decision(id, actor, prompt, options.toList(), resume, revisable, text)
    }
}
