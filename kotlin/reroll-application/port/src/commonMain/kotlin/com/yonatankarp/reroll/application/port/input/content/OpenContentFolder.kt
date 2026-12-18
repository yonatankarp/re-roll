package com.yonatankarp.reroll.application.port.input.content

/** Shows the player's content folder, where their own adventures and rules go, as their system shows a folder. */
interface OpenContentFolder {
    operator fun invoke()
}
