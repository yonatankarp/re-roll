package com.yonatankarp.reroll.application.port.input.store

import kotlin.jvm.JvmInline

/** A package a store offers, by the id its store.json gives it: lower-case letters, digits, dots and dashes. */
@JvmInline
value class PackageId private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val PATTERN = Regex("[a-z0-9][a-z0-9.-]*")

        /** The package [text] names, or null where it names none. */
        fun parse(text: String): PackageId? = if (PATTERN.matches(text)) PackageId(text) else null

        /** For a package written in code, where a bad id is a programming error. */
        fun of(text: String): PackageId = requireNotNull(parse(text)) { "Not a package id: $text" }
    }
}
