package com.yonatankarp.reroll.ui.preferences

import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.TextSize

/**
 * What the player chose that is kept from one time the game is played to the next, and never enters a save: the
 * [textSize], the [sound], and the size of the game's [window], where it has one and it was ever made another size.
 */
data class Preferences(
    val textSize: TextSize = TextSize.Regular,
    val sound: SoundSettings = SoundSettings(),
    val window: Window? = null,
) {
    /** A window [width] by [height], in the screen's density-independent pixels, each between 1 and [MOST]. */
    data class Window(val width: Int, val height: Int) {
        init {
            require(width in 1..MOST && height in 1..MOST) { "No window is $width by $height" }
        }

        companion object {
            /** Far wider and taller than any screen. */
            const val MOST = 100_000
        }
    }

    /** These preferences as they are kept: a line for each, its key, `=` and its value. */
    fun written(): String = buildString {
        appendLine("$TEXT_SIZE=${textSize.name}")
        appendLine("$VOLUME=${sound.volume}")
        appendLine("$AMBIENCE=${sound.ambience.word}")
        appendLine("$MUSIC=${sound.music.word}")
        appendLine("$EFFECTS=${sound.effects.word}")
        appendLine("$NARRATION=${sound.narration.word}")
        window?.let { appendLine("$WINDOW=${it.width}x${it.height}") }
    }

    companion object {
        private const val TEXT_SIZE = "text-size"
        private const val VOLUME = "volume"
        private const val AMBIENCE = "ambience"
        private const val MUSIC = "music"
        private const val EFFECTS = "effects"
        private const val NARRATION = "narration"
        private const val WINDOW = "window"
        private const val ON = "on"
        private const val OFF = "off"
        private val SIZE = Regex("([0-9]{1,6})x([0-9]{1,6})")

        /**
         * The preferences [text] keeps, each read on its own: one missing, or written as no preference is, is the
         * game's own, and the rest are read as they are. A volume beyond its ends is taken at the nearer one; a line
         * that is not a key, `=` and a value, and a key the game does not know, are passed over.
         */
        fun read(text: String): Preferences {
            val kept = text.lineSequence().mapNotNull { line ->
                line.split('=', limit = 2).takeIf { it.size == 2 }?.let { (key, value) -> key.trim() to value.trim() }
            }.toMap()
            val game = Preferences()
            return Preferences(
                kept[TEXT_SIZE]?.let { size -> TextSize.entries.firstOrNull { it.name == size } } ?: game.textSize,
                SoundSettings(
                    kept[VOLUME]?.toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: game.sound.volume,
                    kept[AMBIENCE]?.truth ?: game.sound.ambience,
                    kept[MUSIC]?.truth ?: game.sound.music,
                    kept[EFFECTS]?.truth ?: game.sound.effects,
                    kept[NARRATION]?.truth ?: game.sound.narration,
                ),
                kept[WINDOW]?.let(SIZE::matchEntire)?.destructured?.let { (width, height) -> width.toInt() to height.toInt() }
                    ?.takeIf { (width, height) -> width in 1..Window.MOST && height in 1..Window.MOST }
                    ?.let { (width, height) -> Window(width, height) },
            )
        }

        private val Boolean.word: String get() = if (this) ON else OFF

        private val String.truth: Boolean?
            get() = when (this) {
                ON -> true
                OFF -> false
                else -> null
            }
    }
}
