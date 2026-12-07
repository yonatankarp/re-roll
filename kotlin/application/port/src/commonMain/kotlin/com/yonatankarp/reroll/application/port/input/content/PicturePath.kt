package com.yonatankarp.reroll.application.port.input.content

import kotlin.jvm.JvmInline

/**
 * Where a picture of the content is, from the top of the content's storage: folders and a file name, between `/`s,
 * none of them empty, `.` or `..`, nor holding a `\` or a `:`, and the file a picture by its kind (PNG, JPEG, WebP or
 * GIF, its extension in any case). So a path leads nowhere above the storage, whatever system reads it.
 */
@JvmInline
value class PicturePath private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val PICTURE = Regex(".*\\.(png|jpe?g|webp|gif)", RegexOption.IGNORE_CASE)

        fun parse(value: String): PicturePath? {
            val parts = value.split('/')
            val safe = parts.none { it.isEmpty() || it == "." || it == ".." || '\\' in it || ':' in it }
            return PicturePath(value).takeIf { safe && PICTURE.matches(parts.last()) }
        }

        fun of(value: String): PicturePath = requireNotNull(parse(value)) { "Not a picture's path: $value" }
    }
}
