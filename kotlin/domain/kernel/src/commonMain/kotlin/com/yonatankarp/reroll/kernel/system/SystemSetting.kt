package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.jvm.JvmInline

/** A choice the player makes when starting a game, such as difficulty, kept with the run. */
class SystemSetting(
    val id: Id,
    private val label: String,
    options: List<Option>,
    private val default: Option.Id,
) {
    private val options: List<Option> = options.toList()

    // A broken setting is a programming error in its system, so it fails at startup.
    init {
        require(label.isNotBlank()) { "Setting $id needs a label" }
        require(this.options.distinctBy { it.id }.size == this.options.size) {
            "Setting $id has two options with one id"
        }
        require(this.options.any { it.id == default }) { "Setting $id: its default \"$default\" is not an option" }
    }

    /** The option the run plays with: [chosen] when it is one of this setting's, and the default otherwise. */
    fun resolve(chosen: Option.Id?): Option.Id = options.find { it.id == chosen }?.id ?: default

    /** How a system names one of its settings. */
    @JvmInline
    value class Id(val value: String) {
        init {
            require(value.isNotBlank()) { "A setting id can't be blank" }
        }

        override fun toString(): String = value
    }
}
