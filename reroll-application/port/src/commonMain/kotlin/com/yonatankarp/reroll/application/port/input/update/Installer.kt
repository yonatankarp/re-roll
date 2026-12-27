package com.yonatankarp.reroll.application.port.input.update

/**
 * A release's archive for one [platform]: where it is downloaded from ([url]), and the [sha256] (in hex) and [size]
 * in bytes the release's signed latest.json lists for it. The game opens the release's page for the player to download
 * it from, so [url] tells which release it is.
 */
data class Installer(val platform: Platform, val url: String, val sha256: String, val size: Long)
