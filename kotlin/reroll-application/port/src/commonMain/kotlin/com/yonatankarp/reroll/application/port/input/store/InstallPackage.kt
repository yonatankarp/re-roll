package com.yonatankarp.reroll.application.port.input.store

/** Installs a package a store offers, or the newer zip of one installed from it. */
interface InstallPackage {
    /**
     * Installs the package [pkg] of the store [repo], after the packages, from the player's stores, that give it the
     * plugins it needs and the game lacks.
     */
    operator fun invoke(repo: StoreRepo, pkg: PackageId): PackageInstalled
}
