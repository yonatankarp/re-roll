package com.yonatankarp.reroll.tools.architecture.tavern

/** An implementation that binds both of [Exchange]'s parameters. */
class GoldExchange : Exchange<Gold, Gold> {
    override fun trade(paid: Gold): List<Gold> = listOf(paid)
}
