package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Cycle
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.InstalledTwice
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SdkNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SeveralSystems
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SystemNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.UnknownSystem
import kotlin.test.Test
import kotlin.test.assertEquals

// Every table below is printed by scratchpad slice12/oracle-selection.ts (its "KT" blocks, put here by
// gen-tests12.py): scanPlugins and loadRun of engine/run/loader.ts over manifests in memory, each issue spelt as the
// finding that stands for it.

// <order>
private val ORDER = listOf(
    Case(
        "alone",
        listOf(
            plugin("a"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
    Case(
        "a chain",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("c", "b", "a"), "coins 1.0.0"),
    ),
    Case(
        "a chain, installed the other way",
        listOf(
            plugin("c"),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("a", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("c", "b", "a"), "coins 1.0.0"),
    ),
    Case(
        "the middle of a chain",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "b",
        listOf(system("coins", "1.0.0")),
        selected(listOf("c", "b"), "coins 1.0.0"),
    ),
    Case(
        "the end of a chain",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "c",
        listOf(system("coins", "1.0.0")),
        selected(listOf("c"), "coins 1.0.0"),
    ),
    Case(
        "requirements by id, not as written",
        listOf(
            plugin("a", requires = listOf("z" to "^1", "m" to "^1", "b" to "^1")),
            plugin("b"),
            plugin("m"),
            plugin("z"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "m", "z", "a"), "coins 1.0.0"),
    ),
    Case(
        "ids sort by code unit",
        listOf(
            plugin(
                "a",
                requires = listOf("b2" to "^1", "b10" to "^1", "b.x" to "^1", "b-x" to "^1", "b" to "^1", "0b" to "^1"),
            ),
            plugin("b"),
            plugin("b-x"),
            plugin("b.x"),
            plugin("b10"),
            plugin("b2"),
            plugin("0b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("0b", "b", "b-x", "b.x", "b10", "b2", "a"), "coins 1.0.0"),
    ),
    Case(
        "a diamond",
        listOf(
            plugin("a", requires = listOf("c" to "^1", "b" to "^1")),
            plugin("b", requires = listOf("d" to "^1")),
            plugin("c", requires = listOf("d" to "^1")),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("d", "b", "c", "a"), "coins 1.0.0"),
    ),
    Case(
        "a requirement of a requirement, also its own",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("c", "b", "a"), "coins 1.0.0"),
    ),
    Case(
        "a later requirement needs an earlier one",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1")),
            plugin("b"),
            plugin("c", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "c", "a"), "coins 1.0.0"),
    ),
    Case(
        "required twice",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "b" to "^1")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "a"), "coins 1.0.0"),
    ),
    Case(
        "required twice around another",
        listOf(
            plugin("a", requires = listOf("c" to "^1", "b" to "^1", "c" to "^1")),
            plugin("b"),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "c", "a"), "coins 1.0.0"),
    ),
    Case(
        "an adventure over an override of a base",
        listOf(
            plugin("ambush", requires = listOf("override" to "^1")),
            plugin("house", requires = listOf("base" to "^1")),
            plugin("base"),
            plugin("override", requires = listOf("base" to "^1")),
        ),
        "ambush",
        listOf(system("coins", "1.0.0")),
        selected(listOf("base", "override", "ambush"), "coins 1.0.0"),
    ),
    Case(
        "an adventure over the base alone",
        listOf(
            plugin("ambush", requires = listOf("override" to "^1")),
            plugin("house", requires = listOf("base" to "^1")),
            plugin("base"),
            plugin("override", requires = listOf("base" to "^1")),
        ),
        "house",
        listOf(system("coins", "1.0.0")),
        selected(listOf("base", "house"), "coins 1.0.0"),
    ),
)
// </order>

// <missing>
private val MISSING = listOf(
    Case(
        "nothing installed",
        listOf(),
        "x",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("x"), id("x")),
        ),
    ),
    Case(
        "the one asked for is not installed",
        listOf(
            plugin("a"),
            plugin("b"),
        ),
        "x",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("x"), id("x")),
        ),
    ),
    Case(
        "no system and nothing installed",
        listOf(),
        "x",
        listOf(),
        refused(
            Missing(id("x"), id("x")),
        ),
    ),
    Case(
        "its one requirement",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
        ),
    ),
    Case(
        "the first of three",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1", "d" to "^1")),
            plugin("c"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
        ),
    ),
    Case(
        "the middle of three",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1", "d" to "^1")),
            plugin("b"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("c")),
        ),
    ),
    Case(
        "the last of three",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1", "d" to "^1")),
            plugin("b"),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("d")),
        ),
    ),
    Case(
        "the first and the last of three",
        listOf(
            plugin("a", requires = listOf("d" to "^1", "c" to "^1", "b" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
            Missing(id("a"), id("d")),
        ),
    ),
    Case(
        "all three, written last first",
        listOf(
            plugin("a", requires = listOf("d" to "^1", "c" to "^1", "b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
            Missing(id("a"), id("c")),
            Missing(id("a"), id("d")),
        ),
    ),
    Case(
        "two levels down",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("b"), id("c")),
        ),
    ),
    Case(
        "required twice and missing",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
            Missing(id("a"), id("b")),
        ),
    ),
    Case(
        "missed by two plugins",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1")),
            plugin("b", requires = listOf("x" to "^1")),
            plugin("c", requires = listOf("x" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("b"), id("x")),
            Missing(id("c"), id("x")),
        ),
    ),
    Case(
        "missed below and beside",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "x" to "^1")),
            plugin("b", requires = listOf("x" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("b"), id("x")),
            Missing(id("a"), id("x")),
        ),
    ),
)
// </missing>

// <cycle>
private val CYCLE = listOf(
    Case(
        "needs itself",
        listOf(
            plugin("a", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("a")),
        ),
    ),
    Case(
        "needs itself twice",
        listOf(
            plugin("a", requires = listOf("a" to "^1", "a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("a")),
            Cycle(id("a"), id("a")),
        ),
    ),
    Case(
        "two",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
        ),
    ),
    Case(
        "two, asked for the other",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("a" to "^1")),
        ),
        "b",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("b"), id("a")),
        ),
    ),
    Case(
        "three",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("c")),
        ),
    ),
    Case(
        "below the one asked for",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("b"), id("c")),
        ),
    ),
    Case(
        "two cycles through the one asked for",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1")),
            plugin("b", requires = listOf("a" to "^1")),
            plugin("c", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
            Cycle(id("a"), id("c")),
        ),
    ),
    Case(
        "a cycle between a first and a last requirement",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1", "d" to "^1")),
            plugin("b", requires = listOf("d" to "^1")),
            plugin("c"),
            plugin("d", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("b"), id("d")),
        ),
    ),
    Case(
        "a cycle and a missing plugin",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "x" to "^1")),
            plugin("b", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
            Missing(id("a"), id("x")),
        ),
    ),
)
// </cycle>

// <version>
private val VERSION = listOf(
    Case(
        "a newer major",
        listOf(
            plugin("a", requires = listOf("b" to "^2")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "an older major",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", version = "2.0.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^1"), version("2.0.0")),
        ),
    ),
    Case(
        "a newer minor",
        listOf(
            plugin("a", requires = listOf("b" to "^1.3")),
            plugin("b", version = "1.2.9"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^1.3"), version("1.2.9")),
        ),
    ),
    Case(
        "a newer patch",
        listOf(
            plugin("a", requires = listOf("b" to "^1.2.4")),
            plugin("b", version = "1.2.3"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^1.2.4"), version("1.2.3")),
        ),
    ),
    Case(
        "below one, another minor",
        listOf(
            plugin("a", requires = listOf("b" to "^0.1")),
            plugin("b", version = "0.2.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^0.1"), version("0.2.0")),
        ),
    ),
    Case(
        "met by a later minor",
        listOf(
            plugin("a", requires = listOf("b" to "^1.2")),
            plugin("b", version = "1.10.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "a"), "coins 1.0.0"),
    ),
    Case(
        "met exactly",
        listOf(
            plugin("a", requires = listOf("b" to "^1.2.3")),
            plugin("b", version = "1.2.3"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "a"), "coins 1.0.0"),
    ),
    Case(
        "the first of three",
        listOf(
            plugin("a", requires = listOf("b" to "^2", "c" to "^1", "d" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "the middle of three",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^2", "d" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("c"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "the last of three",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1", "d" to "^2")),
            plugin("b"),
            plugin("c"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("d"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "all three, written last first",
        listOf(
            plugin("a", requires = listOf("d" to "^4", "c" to "^3", "b" to "^2")),
            plugin("b"),
            plugin("c"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
            RequirementNotMet(id("a"), id("c"), range("^3"), version("1.0.0")),
            RequirementNotMet(id("a"), id("d"), range("^4"), version("1.0.0")),
        ),
    ),
    Case(
        "twice, one range met",
        listOf(
            plugin("a", requires = listOf("b" to "^2", "b" to "^1")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "twice, neither range met, as written",
        listOf(
            plugin("a", requires = listOf("b" to "^3", "b" to "^2")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^3"), version("1.0.0")),
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "by two plugins",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^2")),
            plugin("b", requires = listOf("c" to "^3")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("b"), id("c"), range("^3"), version("1.0.0")),
            RequirementNotMet(id("a"), id("c"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "a missing plugin has no version",
        listOf(
            plugin("a", requires = listOf("b" to "^2")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
        ),
    ),
    Case(
        "before what its requirement lacks",
        listOf(
            plugin("a", requires = listOf("b" to "^2")),
            plugin("b", requires = listOf("x" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
            Missing(id("b"), id("x")),
        ),
    ),
    Case(
        "its own version, needing itself",
        listOf(
            plugin("a", requires = listOf("a" to "^2")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("a"), range("^2"), version("1.0.0")),
            Cycle(id("a"), id("a")),
        ),
    ),
    Case(
        "not asked of a plugin left out",
        listOf(
            plugin("a"),
            plugin("b", requires = listOf("a" to "^2")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
)
// </version>

// <sdk>
private val SDK = listOf(
    Case(
        "a later major",
        listOf(
            plugin("a", sdk = "^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("a"), range("^2")),
        ),
    ),
    Case(
        "an earlier major",
        listOf(
            plugin("a", sdk = "^0.9"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("a"), range("^0.9")),
        ),
    ),
    Case(
        "a later minor",
        listOf(
            plugin("a", sdk = "^1.1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("a"), range("^1.1")),
        ),
    ),
    Case(
        "a later patch",
        listOf(
            plugin("a", sdk = "^1.0.1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("a"), range("^1.0.1")),
        ),
    ),
    Case(
        "this one, written in full",
        listOf(
            plugin("a", sdk = "^1.0.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
    Case(
        "this one, to its minor",
        listOf(
            plugin("a", sdk = "^1.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
    Case(
        "the first loaded",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c", sdk = "^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("c"), range("^2")),
        ),
    ),
    Case(
        "the middle one loaded",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", sdk = "^3", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("b"), range("^3")),
        ),
    ),
    Case(
        "the last loaded",
        listOf(
            plugin("a", sdk = "^4", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("a"), range("^4")),
        ),
    ),
    Case(
        "all three, in the order loaded",
        listOf(
            plugin("a", sdk = "^4", requires = listOf("b" to "^1")),
            plugin("b", sdk = "^3", requires = listOf("c" to "^1")),
            plugin("c", sdk = "^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SdkNotMet(id("c"), range("^2")),
            SdkNotMet(id("b"), range("^3")),
            SdkNotMet(id("a"), range("^4")),
        ),
    ),
    Case(
        "not asked of a plugin left out",
        listOf(
            plugin("a"),
            plugin("b", sdk = "^2", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
)
// </sdk>

// <system>
private val SYSTEM = listOf(
    Case(
        "the one of several it names",
        listOf(
            plugin("a"),
        ),
        "a",
        listOf(system("tiles", "3.0.0"), system("coins", "1.4.2"), system("cards", "1.0.0")),
        selected(listOf("a"), "coins 1.4.2"),
    ),
    Case(
        "the first of two with one id",
        listOf(
            plugin("a", system = "coins@^2"),
        ),
        "a",
        listOf(system("coins", "2.5.0"), system("coins", "1.0.0")),
        selected(listOf("a"), "coins 2.5.0"),
    ),
    Case(
        "the first of two with one id, which is too old",
        listOf(
            plugin("a", system = "coins@^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0"), system("coins", "2.5.0")),
        refused(
            SystemNotMet(id("a"), id("coins"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "none installed",
        listOf(
            plugin("a"),
        ),
        "a",
        listOf(),
        refused(
            UnknownSystem(id("a"), id("coins")),
        ),
    ),
    Case(
        "another installed",
        listOf(
            plugin("a"),
        ),
        "a",
        listOf(system("tiles", "1.0.0")),
        refused(
            UnknownSystem(id("a"), id("coins")),
        ),
    ),
    Case(
        "unknown to each of a chain",
        listOf(
            plugin("a", system = "runes@^1", requires = listOf("b" to "^1")),
            plugin("b", system = "runes@^1", requires = listOf("c" to "^1")),
            plugin("c", system = "runes@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0"), system("tiles", "1.0.0")),
        refused(
            UnknownSystem(id("c"), id("runes")),
            UnknownSystem(id("b"), id("runes")),
            UnknownSystem(id("a"), id("runes")),
        ),
    ),
    Case(
        "a later major",
        listOf(
            plugin("a", system = "coins@^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SystemNotMet(id("a"), id("coins"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "an earlier major",
        listOf(
            plugin("a"),
        ),
        "a",
        listOf(system("coins", "2.0.0")),
        refused(
            SystemNotMet(id("a"), id("coins"), range("^1"), version("2.0.0")),
        ),
    ),
    Case(
        "a later minor",
        listOf(
            plugin("a", system = "coins@^1.5"),
        ),
        "a",
        listOf(system("coins", "1.4.9")),
        refused(
            SystemNotMet(id("a"), id("coins"), range("^1.5"), version("1.4.9")),
        ),
    ),
    Case(
        "met by a later minor",
        listOf(
            plugin("a", system = "coins@^1.5"),
        ),
        "a",
        listOf(system("coins", "1.12.0")),
        selected(listOf("a"), "coins 1.12.0"),
    ),
    Case(
        "too old for the first loaded",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c", system = "coins@^1.1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SystemNotMet(id("c"), id("coins"), range("^1.1"), version("1.0.0")),
        ),
    ),
    Case(
        "too old for the middle one loaded",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", system = "coins@^1.2", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SystemNotMet(id("b"), id("coins"), range("^1.2"), version("1.0.0")),
        ),
    ),
    Case(
        "too old for the last loaded",
        listOf(
            plugin("a", system = "coins@^1.3", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SystemNotMet(id("a"), id("coins"), range("^1.3"), version("1.0.0")),
        ),
    ),
    Case(
        "too old for all three, in the order loaded",
        listOf(
            plugin("a", system = "coins@^1.3", requires = listOf("b" to "^1")),
            plugin("b", system = "coins@^1.2", requires = listOf("c" to "^1")),
            plugin("c", system = "coins@^1.1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SystemNotMet(id("c"), id("coins"), range("^1.1"), version("1.0.0")),
            SystemNotMet(id("b"), id("coins"), range("^1.2"), version("1.0.0")),
            SystemNotMet(id("a"), id("coins"), range("^1.3"), version("1.0.0")),
        ),
    ),
    Case(
        "two systems, both installed",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", system = "tiles@^1", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0"), system("tiles", "1.0.0")),
        refused(
            SeveralSystems(id("c"), listOf(id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "two systems, neither installed",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", system = "tiles@^1", requires = listOf("c" to "^1")),
            plugin("c"),
        ),
        "a",
        listOf(),
        refused(
            SeveralSystems(id("c"), listOf(id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "two systems, the later id loaded first",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c", system = "tiles@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SeveralSystems(id("c"), listOf(id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "three systems, named in order of id",
        listOf(
            plugin("a", system = "coins@^1", requires = listOf("b" to "^1")),
            plugin("b", system = "zones@^1", requires = listOf("c" to "^1")),
            plugin("c", system = "tiles@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SeveralSystems(id("c"), listOf(id("coins"), id("tiles"), id("zones"))),
        ),
    ),
    Case(
        "three systems, loaded last id first",
        listOf(
            plugin("a", system = "cards@^1", requires = listOf("b" to "^1")),
            plugin("b", system = "coins@^1", requires = listOf("c" to "^1")),
            plugin("c", system = "tiles@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            SeveralSystems(id("c"), listOf(id("cards"), id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "two systems, one of them twice and too old",
        listOf(
            plugin("a", system = "tiles@^1", requires = listOf("b" to "^1")),
            plugin("b", system = "coins@^2", requires = listOf("c" to "^1")),
            plugin("c", system = "tiles@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0"), system("tiles", "1.0.0")),
        refused(
            SeveralSystems(id("c"), listOf(id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "two systems among the plugins left in",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("c", system = "tiles@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("b", "a"), "coins 1.0.0"),
    ),
    Case(
        "not asked of a plugin left out",
        listOf(
            plugin("a"),
            plugin("b", system = "coins@^9", requires = listOf("a" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
)
// </system>

// <several>
private val SEVERAL = listOf(
    Case(
        "a missing requirement and an unknown system",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(),
        refused(
            Missing(id("a"), id("b")),
            UnknownSystem(id("a"), id("coins")),
        ),
    ),
    Case(
        "a missing requirement and a system too old",
        listOf(
            plugin("a", system = "coins@^2", requires = listOf("b" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("a"), id("b")),
            SystemNotMet(id("a"), id("coins"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "a version, an SDK and a system",
        listOf(
            plugin("a", sdk = "^2", requires = listOf("b" to "^2")),
            plugin("b", system = "coins@^3"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
            SdkNotMet(id("a"), range("^2")),
            SystemNotMet(id("b"), id("coins"), range("^3"), version("1.0.0")),
        ),
    ),
    Case(
        "one of everything, with a system too old",
        listOf(
            plugin("a", sdk = "^2", requires = listOf("x" to "^1", "c" to "^2", "b" to "^1")),
            plugin("b", system = "coins@^1.1", requires = listOf("a" to "^1")),
            plugin("c", sdk = "^3", system = "coins@^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
            RequirementNotMet(id("a"), id("c"), range("^2"), version("1.0.0")),
            Missing(id("a"), id("x")),
            SdkNotMet(id("c"), range("^3")),
            SdkNotMet(id("a"), range("^2")),
            SystemNotMet(id("b"), id("coins"), range("^1.1"), version("1.0.0")),
            SystemNotMet(id("c"), id("coins"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "one of everything, with two systems",
        listOf(
            plugin("a", sdk = "^2", requires = listOf("x" to "^1", "c" to "^2", "b" to "^1")),
            plugin("b", system = "tiles@^1.1", requires = listOf("a" to "^1")),
            plugin("c", sdk = "^3", system = "coins@^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
            RequirementNotMet(id("a"), id("c"), range("^2"), version("1.0.0")),
            Missing(id("a"), id("x")),
            SdkNotMet(id("c"), range("^3")),
            SdkNotMet(id("a"), range("^2")),
            SeveralSystems(id("b"), listOf(id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "one of everything, with an unknown system",
        listOf(
            plugin("a", sdk = "^2", system = "runes@^1", requires = listOf("x" to "^1", "c" to "^2", "b" to "^1")),
            plugin("b", system = "runes@^1", requires = listOf("a" to "^1")),
            plugin("c", sdk = "^3", system = "runes@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
            RequirementNotMet(id("a"), id("c"), range("^2"), version("1.0.0")),
            Missing(id("a"), id("x")),
            SdkNotMet(id("c"), range("^3")),
            SdkNotMet(id("a"), range("^2")),
            UnknownSystem(id("b"), id("runes")),
            UnknownSystem(id("c"), id("runes")),
            UnknownSystem(id("a"), id("runes")),
        ),
    ),
)
// </several>

// Printed by scratchpad slice13/job1/oracle-duplicates.ts: scanPlugins over three roots and loadRun. A row's plugins
// are in the order the scan met them.
// <twice>
private val TWICE = listOf(
    Case(
        "the one asked for, twice",
        listOf(
            plugin("a"),
            plugin("a"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("a")),
        ),
    ),
    Case(
        "the one asked for, three times",
        listOf(
            plugin("a"),
            plugin("a"),
            plugin("a"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("a")),
            InstalledTwice(id("a")),
        ),
    ),
    Case(
        "twice and not part of the run",
        listOf(
            plugin("a"),
            plugin("b"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
    Case(
        "twice, required only by a plugin left out",
        listOf(
            plugin("a"),
            plugin("c", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        selected(listOf("a"), "coins 1.0.0"),
    ),
    Case(
        "a requirement twice, its second copy first of its root",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("b"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "a requirement twice, its second copy in the middle",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("b"),
            plugin("d"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "a requirement twice, its second copy last",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("d"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "a requirement twice, its first copy first of all",
        listOf(
            plugin("b"),
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "two levels down",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("c" to "^1")),
            plugin("c"),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("c")),
        ),
    ),
    Case(
        "the first copy is the one that loads",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", version = "1.2.0"),
            plugin("b", version = "1.9.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "not part of the run, the first copy would be",
        listOf(
            plugin("a"),
            plugin("b", version = "1.2.0"),
            plugin("b", version = "1.9.0"),
        ),
        "b",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the second copy meets the range",
        listOf(
            plugin("a", requires = listOf("b" to "^2")),
            plugin("b"),
            plugin("b", version = "2.0.0"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the first copy meets the range",
        listOf(
            plugin("a", requires = listOf("b" to "^2")),
            plugin("b", version = "2.0.0"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the second copy requires a missing plugin",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b", requires = listOf("x" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the first copy requires a missing plugin",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("x" to "^1")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Missing(id("b"), id("x")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the second copy requires more",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("b", requires = listOf("c" to "^1")),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the second copy names another system",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b", system = "tiles@^1"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "only the second copy is for another SDK",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b", sdk = "^2"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "two plugins twice, met in the order they load",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("b"),
            plugin("c"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
            InstalledTwice(id("c")),
        ),
    ),
    Case(
        "two plugins twice, met against the order they load",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "c" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("c"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("c")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "three plugins twice, the middle one not part of the run",
        listOf(
            plugin("a", requires = listOf("b" to "^1", "d" to "^1")),
            plugin("b"),
            plugin("c"),
            plugin("d"),
            plugin("d"),
            plugin("c"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("d")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "one three times and one twice",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("a"),
            plugin("b"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("a")),
            InstalledTwice(id("b")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "every plugin of the run twice",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b"),
            plugin("a"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
            InstalledTwice(id("a")),
        ),
    ),
    Case(
        "after a missing plugin and a version not met",
        listOf(
            plugin("a", requires = listOf("b" to "^2", "x" to "^1")),
            plugin("b"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
            Missing(id("a"), id("x")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "in a cycle",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", requires = listOf("a" to "^1")),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            Cycle(id("a"), id("b")),
            InstalledTwice(id("b")),
        ),
    ),
    Case(
        "before the SDK's",
        listOf(
            plugin("a", sdk = "^2", requires = listOf("b" to "^1")),
            plugin("b", sdk = "^3"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
            SdkNotMet(id("b"), range("^3")),
            SdkNotMet(id("a"), range("^2")),
        ),
    ),
    Case(
        "before several systems",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b", system = "tiles@^1"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
            SeveralSystems(id("b"), listOf(id("coins"), id("tiles"))),
        ),
    ),
    Case(
        "before an unknown system",
        listOf(
            plugin("a", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b"),
        ),
        "a",
        listOf(),
        refused(
            InstalledTwice(id("b")),
            UnknownSystem(id("b"), id("coins")),
            UnknownSystem(id("a"), id("coins")),
        ),
    ),
    Case(
        "before a system's version not met",
        listOf(
            plugin("a", system = "coins@^2", requires = listOf("b" to "^1")),
            plugin("b"),
            plugin("b"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            InstalledTwice(id("b")),
            SystemNotMet(id("a"), id("coins"), range("^2"), version("1.0.0")),
        ),
    ),
    Case(
        "with every other kind of finding",
        listOf(
            plugin("a", sdk = "^2", system = "coins@^2", requires = listOf("b" to "^2", "x" to "^1")),
            plugin("b", requires = listOf("a" to "^1")),
            plugin("b"),
            plugin("a"),
        ),
        "a",
        listOf(system("coins", "1.0.0")),
        refused(
            RequirementNotMet(id("a"), id("b"), range("^2"), version("1.0.0")),
            Cycle(id("a"), id("b")),
            Missing(id("a"), id("x")),
            InstalledTwice(id("b")),
            InstalledTwice(id("a")),
            SdkNotMet(id("a"), range("^2")),
            SystemNotMet(id("a"), id("coins"), range("^2"), version("1.0.0")),
        ),
    ),
)
// </twice>

class SelectionTest {
    // resolveOrder: the plugin asked for and whatever it requires, at any depth, each once and after what it
    // requires; a plugin's requirements are taken in order of their ids, by code unit, however they were written.
    // Plugins nobody asked for stay out. The last two rows have the shape of the packs under tests/fixtures.
    @Test
    fun `a plugin loads after all it requires which load in order of their ids`() {
        // Given
        val expected = expected(ORDER)

        // When
        val actual = chosen(ORDER)

        // Then
        assertEquals(expected, actual)
    }

    // A plugin that is not installed is the problem of the plugin that requires it, and of itself when it is the
    // one asked for: first, between and last among three requirements, several at once, once for each time it is
    // required. Then no system is looked for unless some plugin did load.
    @Test
    fun `a plugin that is not installed is found for whoever needs it`() {
        // Given
        val expected = expected(MISSING)

        // When
        val actual = chosen(MISSING)

        // Then
        assertEquals(expected, actual)
    }

    // A plugin met again while its own requirements are still being followed: it is named with the plugin that led
    // back to it. A plugin that requires itself is the shortest cycle.
    @Test
    fun `plugins that need each other are found where the cycle closes`() {
        // Given
        val expected = expected(CYCLE)

        // When
        val actual = chosen(CYCLE)

        // Then
        assertEquals(expected, actual)
    }

    // The installed version of a required plugin is held against the range, once for each time it is required
    // and in the order written when it is required twice; before anything found below that plugin; not at all for
    // a plugin that is missing, and not for the requirements of a plugin the run leaves out.
    @Test
    fun `a required plugin must be of a version its range accepts`() {
        // Given
        val expected = expected(VERSION)

        // When
        val actual = chosen(VERSION)

        // Then
        assertEquals(expected, actual)
    }

    // resolveSystem's first pass: each plugin of the run, in the order they load, against SDK 1.0.0.
    @Test
    fun `every plugin of the run must be written for this sdk`() {
        // Given
        val expected = expected(SDK)

        // When
        val actual = chosen(SDK)

        // Then
        assertEquals(expected, actual)
    }

    // resolveSystem: the system is the first installed one with the id the plugins name. More than one id named
    // is one finding under the plugin that loads first, the ids in order, and nothing more is asked of the systems;
    // an id no installed system has, or a version a plugin's range refuses, is found once for each plugin, in the
    // order they load.
    @Test
    fun `the plugins of a run name one installed system of a version each accepts`() {
        // Given
        val expected = expected(SYSTEM)

        // When
        val actual = chosen(SYSTEM)

        // Then
        assertEquals(expected, actual)
    }

    // What the load order finds comes first, as it is met; then the SDK, plugin by plugin; then the system.
    @Test
    fun `everything in the way is found in the order typescript finds it`() {
        // Given
        val expected = expected(SEVERAL)

        // When
        val actual = chosen(SEVERAL)

        // Then
        assertEquals(expected, actual)
    }

    // The scan keeps the first plugin it meets of an id and reports each later one under that id, and loadRun adds
    // a selected plugin's scan issues after what the load order found and before the SDK's: so a plugin installed
    // twice stops a run that needs it, once for each copy past the first, in the order the copies are met, and
    // stops no other run. Only the first copy is read.
    @Test
    fun `a plugin installed twice stops only a run that needs it`() {
        // Given
        val expected = expected(TWICE)

        // When
        val actual = chosen(TWICE)

        // Then
        assertEquals(expected, actual)
    }
}
