package com.yonatankarp.reroll.application.port.input.save

/** Every save kept, of every adventure, by its card, the newest first. */
interface ListSaves {
    operator fun invoke(): List<ListedSave>
}
