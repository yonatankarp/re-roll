package com.yonatankarp.reroll.dnd.shop

import kotlin.jvm.JvmInline

/**
 * Who sells in a shop, by name. What a merchant has sold is kept under that name, so coming back to the same merchant,
 * at any price, finds limited stock as the last visit left it.
 */
@JvmInline
value class Merchant private constructor(private val name: String) {
    override fun toString(): String = name

    companion object {
        fun parse(name: String): Merchant? = if (name.isNotBlank()) Merchant(name) else null

        fun of(name: String): Merchant = requireNotNull(parse(name)) { "A merchant has a name" }
    }
}
