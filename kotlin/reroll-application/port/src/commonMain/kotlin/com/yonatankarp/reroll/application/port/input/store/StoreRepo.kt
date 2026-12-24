package com.yonatankarp.reroll.application.port.input.store

import kotlin.jvm.JvmInline

/**
 * A store: a GitHub repository, named `owner/name` by GitHub's own rules (an owner of up to 39 letters, digits and
 * dashes, not starting with a dash; a name of up to 100 letters, digits, dots, dashes and underscores, never `.` or
 * `..`), whose "store" release offers books and adventures to install.
 */
@JvmInline
value class StoreRepo private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val OWNER = Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}")
        private val NAME = Regex("[A-Za-z0-9._-]{1,100}")
        private val GITHUB = Regex("^(?:https?://)?(?:www\\.)?github\\.com/", RegexOption.IGNORE_CASE)
        private val QUERY = Regex("[?#].*$")
        private val GIT = Regex("\\.git$", RegexOption.IGNORE_CASE)

        /**
         * The store [text] names, written as `owner/name` or as any link into the repository on GitHub (its `.git`
         * address, a page of it, with or without `https://` and `www.`), spaces around it passed over; or null.
         */
        fun parse(text: String): StoreRepo? {
            val path = text.trim().replace(GITHUB, "").replace(QUERY, "")
            val parts = path.split('/')
            val owner = parts[0]
            val name = parts.getOrElse(1) { "" }.replace(GIT, "")
            val named = OWNER.matches(owner) && NAME.matches(name) && name != "." && name != ".."
            return if (named) StoreRepo("$owner/$name") else null
        }

        /** For a store written in code, where a bad one is a programming error. */
        fun of(text: String): StoreRepo = requireNotNull(parse(text)) { "Not a store: $text" }
    }
}
