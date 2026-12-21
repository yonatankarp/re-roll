package com.yonatankarp.reroll.application.port.input.sound

import kotlin.jvm.JvmInline

/**
 * Where a sound of the content is, from the top of the content's storage: folders and a file name, between `/`s, none
 * of them empty, `.` or `..`, nor holding a `\`, a `:` or a control character, and the file an Ogg Opus sound, the one
 * kind the content's sounds come in (`.ogg`, in any case). So a path leads nowhere above the storage, and names a
 * file, whatever system reads it.
 */
@JvmInline
value class SoundPath private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val SOUND = Regex(".*\\.ogg", RegexOption.IGNORE_CASE)

        fun parse(value: String): SoundPath? {
            val parts = value.split('/')
            val safe = parts.none {
                it.isEmpty() || it == "." || it == ".." || '\\' in it || ':' in it || it.any(Char::isISOControl)
            }
            return SoundPath(value).takeIf { safe && SOUND.matches(parts.last()) }
        }

        fun of(value: String): SoundPath = requireNotNull(parse(value)) { "Not a sound's path: $value" }
    }
}
