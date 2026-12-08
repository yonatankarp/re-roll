package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.usecase.CheckForUpdateService
import com.yonatankarp.reroll.application.usecase.InstallUpdateService
import com.yonatankarp.reroll.github.release.GitHubReleases
import com.yonatankarp.reroll.github.release.ReleaseKey
import com.yonatankarp.reroll.kernel.version.Version
import com.yonatankarp.reroll.ui.update.UpdateCases
import java.net.URI

/**
 * How an installed game is updated: from the newest release on GitHub, what it lists checked against [key], and its
 * installer run on this computer. None for a game run from its sources, which has no [installed] version, or for a
 * [key] that is no Ed25519 public key.
 */
fun updatesOf(installed: String?, key: String = RELEASE_KEY): UpdateCases? {
    val version = installed?.let(Version::parse) ?: return null
    // A key that isn't one turns updates off rather than stopping the game.
    val releases = GitHubReleases(LATEST, ReleaseKey.parse(key) ?: return null)
    val computer = ThisComputer(version).apply { sweep() }
    return UpdateCases(CheckForUpdateService(releases, computer), InstallUpdateService(releases, computer))
}

/**
 * The public half of the release key each release's latest.json is signed with, X.509 in base64; its private half is
 * the RE_ROLL_UPDATE_KEY secret the release workflow signs with (kotlin/docs/ui-slices.md, "U6 in detail").
 */
internal const val RELEASE_KEY = "MCowBQYDK2VwAyEA0BbgTTeaHI90vwqclUuwA+BOapaVgdRB887kRyV8H/g="

/** The latest.json of the newest release, which GitHub's latest download link leads to. */
internal val LATEST: URI = URI.create("https://github.com/yonatankarp/re-roll/releases/latest/download/latest.json")
