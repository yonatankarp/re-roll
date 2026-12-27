package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.InstallZip
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled

/** Installing a zip that throws what it [said] rather than tell it. */
class BrokenInstalls(private val said: String) : InstallZip {
    override fun invoke(): ZipInstalled = throw IllegalStateException(said)
}
