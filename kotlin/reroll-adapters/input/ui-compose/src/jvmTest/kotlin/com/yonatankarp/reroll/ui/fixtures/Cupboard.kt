package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.InstallZip
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled

/**
 * Installing a zip in a content folder, answered as [answers] give it in turn, the last given again once they run out,
 * each adventure a zip installs put on the [shelf], if any; it counts the zips installed.
 */
class Cupboard(private vararg val answers: ZipInstalled, private val shelf: Shelving? = null) : InstallZip {
    var installs = 0
        private set

    override fun invoke(): ZipInstalled {
        val answer = answers[minOf(installs, answers.lastIndex)]
        installs++
        if (answer is ZipInstalled.Installed) shelf?.adventures?.addAll(answer.names)
        return answer
    }
}
