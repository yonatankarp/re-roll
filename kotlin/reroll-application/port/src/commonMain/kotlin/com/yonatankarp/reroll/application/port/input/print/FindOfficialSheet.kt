package com.yonatankarp.reroll.application.port.input.print

/** Whether the rule system's own sheet, the form the player keeps a copy of, is in their content folder. */
interface FindOfficialSheet {
    operator fun invoke(): Boolean
}
