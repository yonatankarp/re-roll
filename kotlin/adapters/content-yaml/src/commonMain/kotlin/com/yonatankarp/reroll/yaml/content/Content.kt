package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.library.Library

/** What comes of reading the content of a run's plugins: its library, or everything in the way. */
sealed interface Content<out T : ContentEntry> {
    class Read<out T : ContentEntry> internal constructor(val library: Library<T>) : Content<T>

    /** [issues] is never empty, each in the order it was found. */
    class Refused internal constructor(issues: List<Issue>) : Content<Nothing> {
        val issues: List<Issue> = issues.toList()

        init {
            require(this.issues.isNotEmpty()) { "Content is refused for something" }
        }
    }
}
