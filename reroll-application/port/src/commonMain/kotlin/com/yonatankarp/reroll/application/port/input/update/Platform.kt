package com.yonatankarp.reroll.application.port.input.update

/** A system and processor a release has an archive for. */
enum class Platform {
    /** A Mac with Apple silicon, from a ZIP. */
    MAC_ARM64,

    /** A Mac with an Intel processor, from a ZIP. */
    MAC_X64,

    /** Windows on a 64-bit Intel or AMD processor, from a ZIP. */
    WINDOWS_X64,

    /** Linux on a 64-bit Intel or AMD processor, from a tarball. */
    LINUX_X64,
}
