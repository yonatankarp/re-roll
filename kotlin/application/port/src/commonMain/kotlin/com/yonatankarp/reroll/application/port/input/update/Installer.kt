package com.yonatankarp.reroll.application.port.input.update

/**
 * A release's installer for one [platform]: where it is downloaded from ([url]), and its [signature], made with the
 * game's own release key, that the downloaded installer is checked against before it runs.
 */
data class Installer(val platform: Platform, val url: String, val signature: String)
