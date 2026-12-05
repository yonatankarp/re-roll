package com.yonatankarp.reroll.kernel

import kotlin.test.Test
import kotlin.test.assertEquals

class IssueTest {
    // The output of the TypeScript formatIssue (engine/kernel/issues.ts) for each row, captured by oracle-2b.ts. It
    // prints an empty file name as no file at all, and a blank one as it stands.
    @Test
    fun printsThePluginThenTheFileIfAnyThenTheMessage() {
        val printed = mapOf(
            Issue("p", "f.yaml", "m") to "[p] f.yaml: m",
            Issue("p", null, "m") to "[p] m",
            Issue("p", "", "m") to "[p] m",
            Issue("p", " ", "m") to "[p]  : m",
            Issue("run", null, "needs one system, found 2") to "[run] needs one system, found 2",
            Issue("srd52", "content/spells/a.yaml", "0.name: Required") to "[srd52] content/spells/a.yaml: 0.name: Required",
        )
        for ((issue, expected) in printed) assertEquals(expected, issue.toString())
    }
}
