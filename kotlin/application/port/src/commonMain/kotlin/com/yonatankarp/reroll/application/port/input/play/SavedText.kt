package com.yonatankarp.reroll.application.port.input.play

/**
 * A run as its save format writes it: [text] that whoever keeps saves stores as it is, and only the format reads
 * as a save. Two that say the same are equal.
 */
@JvmInline
value class SavedText(val text: String)
