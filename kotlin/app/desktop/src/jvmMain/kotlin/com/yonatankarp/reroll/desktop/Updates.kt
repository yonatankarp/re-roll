package com.yonatankarp.reroll.desktop

import com.yonatankarp.reroll.application.usecase.CheckForUpdateService
import com.yonatankarp.reroll.application.usecase.InstallUpdateService
import com.yonatankarp.reroll.github.release.GitHubReleases
import com.yonatankarp.reroll.github.release.ReleaseKey
import com.yonatankarp.reroll.kernel.version.Version
import com.yonatankarp.reroll.ui.update.UpdateCases
import java.net.URI

/**
 * How an installed game is updated: from the newest release on GitHub, its installer checked against [key] and run on
 * this computer. None for a game run from its sources, which has no [installed] version, or built without a key.
 */
fun updatesOf(installed: String?, key: String? = RELEASE_KEY): UpdateCases? {
    val version = installed?.let(Version::parse) ?: return null
    val releases = GitHubReleases(LATEST, ReleaseKey.of(key ?: return null))
    val computer = ThisComputer(version)
    return UpdateCases(CheckForUpdateService(releases, computer), InstallUpdateService(releases, computer))
}

/**
 * The public half of the release key the installers are signed with, X.509 in base64; none until the owner makes the
 * key pair (kotlin/docs/ui-slices.md, "U6 in detail"), so until then no copy of the game looks for updates.
 */
private val RELEASE_KEY: String? = null

/** The latest.json of the newest release, which GitHub's latest download link leads to. */
private val LATEST: URI = URI.create("https://github.com/yonatankarp/re-roll/releases/latest/download/latest.json")
