package com.yonatankarp.reroll.application.port.input.picture

import kotlin.jvm.JvmInline

/**
 * Where a picture of the content is, from the top of the content's storage: folders and a file name, between `/`s,
 * none of them empty, `.` or `..`, nor holding a `\`, a `:` or a control character, and the file a picture by its kind
 * (PNG, JPEG, WebP or GIF, its extension in any case). So a path leads nowhere above the storage, and names a file,
 * whatever system reads it.
 */
@JvmInline
value class PicturePath private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val PICTURE = Regex(".*\\.(png|jpe?g|webp|gif)", RegexOption.IGNORE_CASE)

        fun parse(value: String): PicturePath? {
            val parts = value.split('/')
            val safe = parts.none {
                it.isEmpty() || it == "." || it == ".." || '\\' in it || ':' in it || it.any(Char::isISOControl)
            }
            return PicturePath(value).takeIf { safe && PICTURE.matches(parts.last()) }
        }

        fun of(value: String): PicturePath = requireNotNull(parse(value)) { "Not a picture's path: $value" }
    }
}
