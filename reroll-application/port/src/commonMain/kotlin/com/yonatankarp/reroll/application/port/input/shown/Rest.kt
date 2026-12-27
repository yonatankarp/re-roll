package com.yonatankarp.reroll.application.port.input.shown

/**
 * A rest a scene offers, as the camp shows it in full: its [name], how long it takes ([hours]), its [icon], and what it
 * would come to for each of the party, a line each ([preview]). Its lines are kept as they are now whatever becomes of
 * the list given.
 */
@ConsistentCopyVisibility
data class Rest private constructor(val name: String, val hours: String, val icon: Icon, val preview: List<String>) {
    companion object {
        operator fun invoke(name: String, hours: String, icon: Icon, preview: List<String>): Rest = Rest(name, hours, icon, preview.toList())
    }
}
