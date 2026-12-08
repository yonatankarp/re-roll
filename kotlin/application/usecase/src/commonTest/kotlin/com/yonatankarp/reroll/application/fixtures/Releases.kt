package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version

/** The installer of [version] for [platform], as a release lists it. */
internal fun anInstaller(platform: Platform, version: String = "1.2.0"): Installer =
    Installer(platform, "https://example.org/re-roll-$version-$platform", "signature-of-$version-$platform")

/** A release of [version] with an installer for each of [platforms]. */
internal fun aRelease(version: String, vararg platforms: Platform = Platform.entries.toTypedArray()): Latest.Found =
    Latest.Found(Version.of(version), platforms.associateWith { anInstaller(it, version) })

/** The bytes of an installer that downloaded and matched its signature. */
internal val SIGNED_INSTALLER: ByteArray = "an installer".encodeToByteArray()

/** An installer downloaded and checked, its bytes [SIGNED_INSTALLER]. */
internal fun aSignedDownload(): Downloaded = Downloaded.Signed(SIGNED_INSTALLER)
