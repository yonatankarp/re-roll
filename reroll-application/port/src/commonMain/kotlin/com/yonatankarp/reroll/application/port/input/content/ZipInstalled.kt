package com.yonatankarp.reroll.application.port.input.content

/** What came of installing a zip in the player's content folder. */
sealed interface ZipInstalled {
    /** The player picked no zip, so nothing changed. */
    data object NonePicked : ZipInstalled

    /** The zip is installed: the plugins it held, or, holding none, the folders of a book it filled ([names]). */
    data class Installed(val names: List<String>) : ZipInstalled

    /** Nothing was installed, for what [said] tells the player, such as that the zip holds no plugin. */
    data class Refused(val said: String) : ZipInstalled
}
