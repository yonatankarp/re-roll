package com.yonatankarp.reroll.headless

import it.krzeminski.snakeyaml.engine.kmp.api.Load

// The goblin ambush from seeds u8a and bot-6 leaves the old game's recording at the hero's Heroic Inspiration reroll:
// the old game rolled both d20s of a roll with Advantage again, and this one rolls one beside the one kept (#359). What
// comes after is recorded from this game's own run in the test resources' kotlin-after-359, read only here.

/** The view this game showed at the moment [name] of the goblin ambush after the reroll, its JSON read as YAML. */
internal fun viewAfterTheReroll(name: String): Any? = Load().loadOne(
    requireNotNull(object {}.javaClass.getResource("/kotlin-after-359/goblin-ambush/$name.json")) { "No view $name" }.readText(),
)

/** How many answers of u8a roll as the old game recorded them: those before the reroll. */
internal const val BEFORE_THE_REROLL = 7

/** How many of bot-6's second-round cues play as the old game recorded them: those before the first die after the reroll. */
internal const val BOT_6_BEFORE_THE_REROLLS_DICE = 2

/**
 * How many of bot-6's second-round cues play as this game recorded them before #312's spellbook: those before Tobin's
 * turn. Lys, a wizard companion, writes six level 1 spells in her book where she learned four, and her two more picks
 * draw two more dice as the party is made, so Tobin and Lys take their second-round turns the other way about (#312 W1).
 */
internal const val BOT_6_BEFORE_LYS_BOOK = 13
