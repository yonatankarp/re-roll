package com.yonatankarp.reroll.application.port.input.update

/** A system and processor a release has an installer for, and the kind of package it is installed from. */
enum class Platform {
    /** A Mac with Apple silicon, from a DMG. */
    MAC_ARM64,

    /** A Mac with an Intel processor, from a DMG. */
    MAC_X64,

    /** Windows on a 64-bit Intel or AMD processor, from an MSI. */
    WINDOWS_X64,

    /** Linux on a 64-bit Intel or AMD processor, from a DEB, for the systems that install them (Debian, Ubuntu). */
    LINUX_X64_DEB,

    /** Linux on a 64-bit Intel or AMD processor, from an RPM, for the systems that install them (Fedora, openSUSE). */
    LINUX_X64_RPM,
}
