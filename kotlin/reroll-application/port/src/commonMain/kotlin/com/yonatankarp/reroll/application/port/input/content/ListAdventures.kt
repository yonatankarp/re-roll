package com.yonatankarp.reroll.application.port.input.content

/** The adventures there are to play, a card each, sorted by title. */
interface ListAdventures {
    operator fun invoke(): List<AdventureCard>
}
