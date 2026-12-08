package com.yonatankarp.reroll.blackbox

/** How a command names one of the choices on screen. */
sealed interface Pick {
    /** By its place on screen, counted from 1, as a number is read from a case: any number, whole or not. */
    data class Place(val number: Double) : Pick

    /** By its id, or else by its label with the spaces around [text] dropped, in any case. Never read as a number. */
    data class Text(val text: String) : Pick
}
