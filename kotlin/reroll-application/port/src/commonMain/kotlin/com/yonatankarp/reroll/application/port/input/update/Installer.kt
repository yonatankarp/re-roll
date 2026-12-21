package com.yonatankarp.reroll.application.port.input.update

/**
 * A release's installer for one [platform]: where it is downloaded from ([url]), and the [sha256] (in hex) and [size]
 * in bytes the release's signed latest.json lists for it, that the downloaded installer is checked against before it
 * runs.
 */
data class Installer(val platform: Platform, val url: String, val sha256: String, val size: Long)
