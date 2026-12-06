package com.yonatankarp.reroll.kernel.selection

import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Cycle
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.Missing
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.RequirementNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SdkNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SeveralSystems
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.SystemNotMet
import com.yonatankarp.reroll.kernel.selection.Selection.Finding.UnknownSystem
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^1"), Version(2, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^1.3"), Version(1, 2, 9)),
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
            RequirementNotMet(id("a"), id("b"), range("^1.2.4"), Version(1, 2, 3)),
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
            RequirementNotMet(id("a"), id("b"), range("^0.1"), Version(0, 2, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("c"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("d"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
            RequirementNotMet(id("a"), id("c"), range("^3"), Version(1, 0, 0)),
            RequirementNotMet(id("a"), id("d"), range("^4"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^3"), Version(1, 0, 0)),
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("b"), id("c"), range("^3"), Version(1, 0, 0)),
            RequirementNotMet(id("a"), id("c"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("a"), range("^2"), Version(1, 0, 0)),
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
            SystemNotMet(id("a"), id("coins"), range("^2"), Version(1, 0, 0)),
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
            SystemNotMet(id("a"), id("coins"), range("^2"), Version(1, 0, 0)),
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
            SystemNotMet(id("a"), id("coins"), range("^1"), Version(2, 0, 0)),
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
            SystemNotMet(id("a"), id("coins"), range("^1.5"), Version(1, 4, 9)),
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
            SystemNotMet(id("c"), id("coins"), range("^1.1"), Version(1, 0, 0)),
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
            SystemNotMet(id("b"), id("coins"), range("^1.2"), Version(1, 0, 0)),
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
            SystemNotMet(id("a"), id("coins"), range("^1.3"), Version(1, 0, 0)),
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
            SystemNotMet(id("c"), id("coins"), range("^1.1"), Version(1, 0, 0)),
            SystemNotMet(id("b"), id("coins"), range("^1.2"), Version(1, 0, 0)),
            SystemNotMet(id("a"), id("coins"), range("^1.3"), Version(1, 0, 0)),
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
            SeveralSystems.of(id("c"), listOf(id("coins"), id("tiles"))),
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
            SeveralSystems.of(id("c"), listOf(id("coins"), id("tiles"))),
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
            SeveralSystems.of(id("c"), listOf(id("coins"), id("tiles"))),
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
            SeveralSystems.of(id("c"), listOf(id("coins"), id("tiles"), id("zones"))),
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
            SeveralSystems.of(id("c"), listOf(id("cards"), id("coins"), id("tiles"))),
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
            SeveralSystems.of(id("c"), listOf(id("coins"), id("tiles"))),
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
            SystemNotMet(id("a"), id("coins"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("b"), range("^2"), Version(1, 0, 0)),
            SdkNotMet(id("a"), range("^2")),
            SystemNotMet(id("b"), id("coins"), range("^3"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("c"), range("^2"), Version(1, 0, 0)),
            Missing(id("a"), id("x")),
            SdkNotMet(id("c"), range("^3")),
            SdkNotMet(id("a"), range("^2")),
            SystemNotMet(id("b"), id("coins"), range("^1.1"), Version(1, 0, 0)),
            SystemNotMet(id("c"), id("coins"), range("^2"), Version(1, 0, 0)),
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
            RequirementNotMet(id("a"), id("c"), range("^2"), Version(1, 0, 0)),
            Missing(id("a"), id("x")),
            SdkNotMet(id("c"), range("^3")),
            SdkNotMet(id("a"), range("^2")),
            SeveralSystems.of(id("b"), listOf(id("coins"), id("tiles"))),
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
            RequirementNotMet(id("a"), id("c"), range("^2"), Version(1, 0, 0)),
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

class SelectionTest {
    // resolveOrder: the plugin asked for and whatever it requires, at any depth, each once and after what it
    // requires; a plugin's requirements are taken in order of their ids, by code unit, however they were written.
    // Plugins nobody asked for stay out. The last two rows have the shape of the packs under tests/fixtures.
    @Test
    fun aPluginLoadsAfterAllItRequiresWhichLoadInOrderOfTheirIds() {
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
    fun aPluginThatIsNotInstalledIsFoundForWhoeverNeedsIt() {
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
    fun pluginsThatNeedEachOtherAreFoundWhereTheCycleCloses() {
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
    fun aRequiredPluginMustBeOfAVersionItsRangeAccepts() {
        // Given
        val expected = expected(VERSION)

        // When
        val actual = chosen(VERSION)

        // Then
        assertEquals(expected, actual)
    }

    // resolveSystem's first pass: each plugin of the run, in the order they load, against SDK 1.0.0.
    @Test
    fun everyPluginOfTheRunMustBeWrittenForThisSdk() {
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
    fun thePluginsOfARunNameOneInstalledSystemOfAVersionEachAccepts() {
        // Given
        val expected = expected(SYSTEM)

        // When
        val actual = chosen(SYSTEM)

        // Then
        assertEquals(expected, actual)
    }

    // What the load order finds comes first, as it is met; then the SDK, plugin by plugin; then the system.
    @Test
    fun everythingInTheWayIsFoundInTheOrderTypeScriptFindsIt() {
        // Given
        val expected = expected(SEVERAL)

        // When
        val actual = chosen(SEVERAL)

        // Then
        assertEquals(expected, actual)
    }

    // Not a row of the oracle: scanPlugins keeps the first plugin of an id and reports the other ("duplicate plugin
    // id"), so loadRun is never handed two. Whoever reads manifests from disk here does the same, and two with one
    // id reaching the choice is that code's mistake: first, between and last among the installed, and three times.
    @Test
    fun noTwoInstalledPluginsShareAnId() {
        // Given
        val twice = "Plugin b is installed 2 times"
        val installed = mapOf(
            "first" to listOf(plugin("b", version = "2.0.0"), plugin("a"), plugin("b"), plugin("c")),
            "between" to listOf(plugin("a"), plugin("b"), plugin("b", version = "2.0.0"), plugin("c")),
            "last" to listOf(plugin("a"), plugin("c"), plugin("b"), plugin("b")),
            "three times" to listOf(plugin("b"), plugin("b"), plugin("b")),
            "not asked for" to listOf(plugin("a"), plugin("b"), plugin("b")),
        )
        val expected = mapOf(
            "first" to twice,
            "between" to twice,
            "last" to twice,
            "three times" to "Plugin b is installed 3 times",
            "not asked for" to twice,
        )

        // When
        val actual = installed.mapValues { (_, plugins) ->
            assertFailsWith<IllegalArgumentException> {
                Selection.of(plugins, id("a"), listOf(system("coins", "1.0.0")))
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aFindingOfSeveralSystemsKeepsThemWhenTheCallersListChanges() {
        // Given
        val systems = mutableListOf(id("coins"), id("tiles"))
        val finding = SeveralSystems.of(id("a"), systems)
        val expected = listOf(id("coins"), id("tiles"))

        // When
        systems.clear()
        systems += id("zones")
        val actual = finding.systems

        // Then
        assertEquals(expected, actual)
    }
}
