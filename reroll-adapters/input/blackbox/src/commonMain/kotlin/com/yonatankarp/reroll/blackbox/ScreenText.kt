package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.shown.Line

/**
 * This screen as plain text, for a player at a terminal: each line told, a scene set apart; the player's figures; the
 * ending; the prompt, unless it is a scene's text just told or empty; and the choices, numbered from 1,
 * those that end the adventure early said so.
 */
fun Screen.text(): String {
    val out = mutableListOf<String>()
    for (line in log) {
        out += when (line.kind) {
            Line.Kind.Scene -> "\n${line.text}\n"
            Line.Kind.Event -> "  ${line.text}"
        }
    }
    party.firstOrNull()?.takeIf { it.summary.isNotEmpty() }?.let { player ->
        out += "\n${player.title}: ${player.summary.joinToString(", ") { "${it.label} ${it.value}" }}"
    }
    ended?.let { out += "\nThe end${ending?.let { name -> ": $name" }.orEmpty()} (${it.word})." }
    if (!prompt.isNullOrEmpty() && log.none { it.kind == Line.Kind.Scene && it.text == prompt }) out += "\n$prompt"
    choices.forEachIndexed { index, choice ->
        out += "  ${index + 1}. ${choice.label}${if (choice.id in endsEarly) " (ends the adventure)" else ""}"
    }
    return out.joinToString("\n")
}
