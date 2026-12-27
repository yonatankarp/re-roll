package com.yonatankarp.reroll.application.port.input.store

/** What came of installing a package from a store. */
sealed interface PackageInstalled {
    /** Installed: the [titles] of the packages that went in, in that order, the one asked for last. */
    data class Installed(val titles: List<String>) : PackageInstalled

    /**
     * Not all of it went in, for what [said] tells the player; the packages that did ([titles], none if nothing did)
     * stay installed.
     */
    data class Refused(val titles: List<String>, val said: String) : PackageInstalled
}
