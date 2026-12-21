package com.yonatankarp.reroll.fidelity.readaloud

/**
 * A saved page in a book's markup with invented words: a heading whose chunk id is not its id, a read-aloud box to
 * pass over and one with a link, entities and runs of spaces, then the next heading and its own box.
 */
const val SAVED_PAGE = """
<h2 class="x" id="First" data-content-chunk-id="not-this">First</h2>
<aside class="text--quote-box"><p>Skip me.</p></aside>
<aside class="note text--quote-box wide">
<p>One &amp; <a href="#">done</a>&#x2014;truly.</p>
<p class="x">Two&#39;s  here,&nbsp;&quot;now&quot;.</p>
</aside>
<h3 id="Next">Next</h3>
<aside class="text--quote-box"><p>Under next.</p></aside>"""

/** A scenes file with a comment before it, a scene with a flow list, a comment between scenes, and a scene with no text. */
const val SCENES = "# The scenes.\n- id: a\n  text: old\n  choices:\n    - { label: Go, effects: [{ kind: goto, scene: b }] }\n# Part two\n" +
    "- id: b\n  text: kept\n- id: c\n  art: assets/c.webp\n"

/** Scene a from the second box under First, and c from the box under Next. */
val FIRST_AND_NEXT = mapOf("a" to ReadAloudSource("First", listOf(1), null), "c" to ReadAloudSource("Next", listOf(0), null))
