package com.yonatankarp.reroll.kernel.library

import com.yonatankarp.reroll.kernel.library.Library.Finding.AlreadyReplaced
import com.yonatankarp.reroll.kernel.library.Library.Finding.DeclaredTwice
import com.yonatankarp.reroll.kernel.library.Library.Finding.NotOwn
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReferenceUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacementCycle
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesAnotherKind
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnknown
import com.yonatankarp.reroll.kernel.library.Library.Finding.ReplacesUnrequired
import com.yonatankarp.reroll.kernel.library.Library.Finding.UnknownReference
import com.yonatankarp.reroll.kernel.selection.id
import kotlin.test.Test
import kotlin.test.assertEquals

// Every table below is printed by scratchpad slice13/oracle-library.ts (its "KT" blocks, put here by
// gen-tests13.py): scanPlugins and loadRun of engine/run/loader.ts over plugins in memory, each issue spelt as the
// finding that stands for it and each entry named for its plugin and its place in it.

// <own>
private val OWN = listOf(
    Case(
        "no entries at all",
        listOf(
            pack("a"),
        ),
        "a",
        built(
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "entries of two kinds",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:token/x", "a 1"),
                card("a:card/y", "a 2"),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 0",
            "a:token/x" to "a 1",
            "a:card/y" to "a 2",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "entries of a plugin and of what it requires",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
                requires = listOf("c"),
            ),
            pack(
                "c",
                card("c:token/x", "c 0"),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 0",
            "b:card/x" to "b 0",
            "c:token/x" to "c 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a plugin left out of the run is not read",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
            pack(
                "b",
                card("a:card/theirs", "b 0"),
                card("b:card/x", "b 1", replaces = "b:card/none", links = listOf("b:card/none")),
                card("b:card/x", "b 2"),
                requires = listOf("a"),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 0",
            "a:card/theirs" to null,
            "b:card/x" to null,
            "b:card/none" to null,
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "the id of another plugin, alone",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
    Case(
        "the id of another plugin, first",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
                card("a:card/x", "a 1"),
                card("a:card/y", "a 2"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
    Case(
        "the id of another plugin, in the middle",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("b:card/x", "a 1"),
                card("a:card/y", "a 2"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
    Case(
        "the id of another plugin, last",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
                card("b:card/x", "a 2"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
    Case(
        "the ids of other plugins, every entry",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
                card("c:token/y", "a 1"),
                card("b:card/x", "a 2"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
            NotOwn(id("a"), content("c:token/y")),
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
    Case(
        "the id of a plugin it requires",
        listOf(
            pack(
                "a",
                card("b:card/mine", "a 0"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/mine")),
        ),
    ),
    Case(
        "the id of a plugin that requires it",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("a:card/theirs", "b 0"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("b"), content("a:card/theirs")),
        ),
    ),
    Case(
        "an entry a plugin it requires has, under that id",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
    Case(
        "in each plugin of the run, in the order they load",
        listOf(
            pack(
                "a",
                card("z:card/a", "a 0"),
                requires = listOf("c", "b"),
            ),
            pack(
                "b",
                card("z:card/b", "b 0"),
            ),
            pack(
                "c",
                card("z:card/c", "c 0"),
                requires = listOf("b"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("b"), content("z:card/b")),
            NotOwn(id("c"), content("z:card/c")),
            NotOwn(id("a"), content("z:card/a")),
        ),
    ),
    Case(
        "an id like its plugin's but longer",
        listOf(
            pack(
                "a",
                card("a.b:card/x", "a 0"),
                card("a-b:card/x", "a 1"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("a.b:card/x")),
            NotOwn(id("a"), content("a-b:card/x")),
        ),
    ),
    Case(
        "what an entry under another's id replaces and links is not read",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0", replaces = "a:card/none", links = listOf("a:card/none")),
                card("a:card/x", "a 1"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
        ),
    ),
)
// </own>

// <twice>
private val TWICE = listOf(
    Case(
        "twice",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/x", "a 1"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "the first and the second entry",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/x", "a 1"),
                card("a:card/y", "a 2"),
                card("a:card/z", "a 3"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "the first and the last entry",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
                card("a:card/x", "a 3"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "the two in the middle",
        listOf(
            pack(
                "a",
                card("a:card/y", "a 0"),
                card("a:card/x", "a 1"),
                card("a:card/x", "a 2"),
                card("a:card/z", "a 3"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "three times",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/x", "a 1"),
                card("a:card/y", "a 2"),
                card("a:card/x", "a 3"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "two ids twice each",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
                card("a:card/y", "a 2"),
                card("a:card/x", "a 3"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/y")),
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "twice in a plugin it requires",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
                card("b:card/x", "b 1"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("b"), content("b:card/x")),
        ),
    ),
    Case(
        "twice in each plugin",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/x", "a 1"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
                card("b:card/x", "b 1"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("b"), content("b:card/x")),
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "the same name in two kinds is two ids",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:token/x", "a 1"),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 0",
            "a:token/x" to "a 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "the same name in two plugins is two ids",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 0",
            "b:card/x" to "b 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "the second copy's replacement and links are not read",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/x", "a 1", replaces = "a:card/none", links = listOf("a:card/none")),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
    Case(
        "the first copy's replacement and links are read",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/none", links = listOf("a:card/none")),
                card("a:card/x", "a 1"),
            ),
        ),
        "a",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
            ReplacesUnknown(id("a"), content("a:card/x"), content("a:card/none")),
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
        ),
    ),
    Case(
        "twice, and under another's id",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
                card("b:card/x", "a 1"),
                card("a:card/x", "a 2"),
                card("a:card/x", "a 3"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
            NotOwn(id("a"), content("b:card/x")),
            DeclaredTwice(id("a"), content("a:card/x")),
        ),
    ),
)
// </twice>

// <replaced>
private val REPLACED = listOf(
    Case(
        "an entry of a required plugin is replaced",
        listOf(
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1", links = listOf("a:card/x")),
            ),
        ),
        "b",
        built(
            "b:card/new" to "b 0",
            "a:card/x" to "b 0",
            "a:card/y" to "a 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a chain of three",
        listOf(
            pack(
                "c",
                card("c:card/newer", "c 0", replaces = "b:card/new"),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "c",
        built(
            "c:card/newer" to "c 0",
            "b:card/new" to "c 0",
            "a:card/x" to "c 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a chain written last link first in one plugin",
        listOf(
            pack(
                "a",
                card("a:card/three", "a 0", replaces = "a:card/two"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card("a:card/one", "a 2"),
            ),
        ),
        "a",
        built(
            "a:card/three" to "a 0",
            "a:card/two" to "a 0",
            "a:card/one" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry of its own plugin",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1", replaces = "a:card/x"),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 1",
            "a:card/y" to "a 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry declared after it",
        listOf(
            pack(
                "a",
                card("a:card/y", "a 0", replaces = "a:card/x"),
                card("a:card/x", "a 1"),
            ),
        ),
        "a",
        built(
            "a:card/y" to "a 0",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry of a plugin required two levels down",
        listOf(
            pack(
                "c",
                card("c:card/new", "c 0", replaces = "a:card/x"),
                requires = listOf("b"),
            ),
            pack("b", requires = listOf("a")),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "c",
        built(
            "c:card/new" to "c 0",
            "a:card/x" to "c 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "two entries each replaced",
        listOf(
            pack(
                "b",
                card("b:card/one", "b 0", replaces = "a:card/x"),
                card("b:token/two", "b 1", replaces = "a:token/y"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:token/y", "a 1"),
            ),
        ),
        "b",
        built(
            "b:card/one" to "b 0",
            "a:card/x" to "b 0",
            "b:token/two" to "b 1",
            "a:token/y" to "b 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "the links of a replaced entry are not followed",
        listOf(
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/none", "z:card/none")),
            ),
        ),
        "b",
        built(
            "b:card/new" to "b 0",
            "a:card/x" to "b 0",
            "a:card/none" to null,
            "z:card/none" to null,
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "what a replaced entry replaces is still checked, and held",
        listOf(
            pack(
                "a",
                card("a:card/one", "a 0"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card("a:card/three", "a 2", replaces = "a:card/two"),
            ),
        ),
        "a",
        built(
            "a:card/one" to "a 2",
            "a:card/two" to "a 2",
            "a:card/three" to "a 2",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a link to a replaced entry",
        listOf(
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                card("b:card/other", "b 1", links = listOf("a:card/x")),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "b",
        built(
            "b:card/new" to "b 0",
            "a:card/x" to "b 0",
            "b:card/other" to "b 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a link to a replaced entry from a plugin that requires only the old one's",
        listOf(
            pack("z", requires = listOf("b", "c"), named = listOf()),
            pack(
                "c",
                card("c:card/other", "c 0", links = listOf("a:card/x")),
                requires = listOf("a"),
            ),
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        built(
            "c:card/other" to "c 0",
            "a:card/x" to "b 0",
            "b:card/new" to "b 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry that replaces itself is nobody's",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/x"),
                card("a:card/y", "a 1"),
            ),
        ),
        "a",
        built(
            "a:card/x" to null,
            "a:card/y" to "a 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "two entries that replace each other are nobody's",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/y"),
                card("a:card/y", "a 1", replaces = "a:card/x"),
                card("a:card/z", "a 2"),
            ),
        ),
        "a",
        built(
            "a:card/x" to null,
            "a:card/y" to null,
            "a:card/z" to "a 2",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "three in a ring that nobody links to",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/y"),
                card("a:card/y", "a 1", replaces = "a:card/z"),
                card("a:card/z", "a 2", replaces = "a:card/x"),
            ),
        ),
        "a",
        built(
            "a:card/x" to null,
            "a:card/y" to null,
            "a:card/z" to null,
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "the links of entries that replace each other are not followed",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/y", links = listOf("a:card/none")),
                card("a:card/y", "a 1", replaces = "a:card/x", links = listOf("a:card/none")),
            ),
        ),
        "a",
        built(
            "a:card/x" to null,
            "a:card/y" to null,
            "a:card/none" to null,
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an adventure over an override of a base",
        listOf(
            pack(
                "ambush",
                card("ambush:card/chief", "ambush 0", links = listOf("base:token/dirty")),
                requires = listOf("override"), named = listOf("base:card/goblin", "ambush:card/chief"),
            ),
            pack("house", requires = listOf("base"), named = listOf("base:card/ghost")),
            pack(
                "base",
                card("base:card/goblin", "base 0", links = listOf("base:token/dirty")),
                card("base:card/ghost", "base 1"),
                card("base:token/dirty", "base 2"),
            ),
            pack(
                "override",
                card("override:token/nasty", "override 0", replaces = "base:token/dirty"),
                requires = listOf("base"),
            ),
        ),
        "ambush",
        built(
            "ambush:card/chief" to "ambush 0",
            "base:token/dirty" to "override 0",
            "base:card/goblin" to "base 0",
            "base:card/ghost" to "base 1",
            "override:token/nasty" to "override 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an adventure over the base alone",
        listOf(
            pack(
                "ambush",
                card("ambush:card/chief", "ambush 0", links = listOf("base:token/dirty")),
                requires = listOf("override"), named = listOf("base:card/goblin", "ambush:card/chief"),
            ),
            pack("house", requires = listOf("base"), named = listOf("base:card/ghost")),
            pack(
                "base",
                card("base:card/goblin", "base 0", links = listOf("base:token/dirty")),
                card("base:card/ghost", "base 1"),
                card("base:token/dirty", "base 2"),
            ),
            pack(
                "override",
                card("override:token/nasty", "override 0", replaces = "base:token/dirty"),
                requires = listOf("base"),
            ),
        ),
        "house",
        built(
            "ambush:card/chief" to null,
            "base:token/dirty" to "base 2",
            "base:card/goblin" to "base 0",
            "base:card/ghost" to "base 1",
            "override:token/nasty" to null,
            "nowhere:card/nothing" to null,
        ),
    ),
)
// </replaced>

// <replacing>
private val REPLACING = listOf(
    Case(
        "an entry nobody declares",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/none"),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/x"), content("a:card/none")),
        ),
    ),
    Case(
        "nothing, first",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/none"),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/x"), content("a:card/none")),
        ),
    ),
    Case(
        "nothing, in the middle",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1", replaces = "a:card/none"),
                card("a:card/z", "a 2"),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/y"), content("a:card/none")),
        ),
    ),
    Case(
        "nothing, last",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2", replaces = "a:card/none"),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/z"), content("a:card/none")),
        ),
    ),
    Case(
        "nothing, every entry",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/none"),
                card("a:card/y", "a 1", replaces = "b:card/none"),
                card("a:card/z", "a 2", replaces = "a:card/none"),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/x"), content("a:card/none")),
            ReplacesUnknown(id("a"), content("a:card/y"), content("b:card/none")),
            ReplacesUnknown(id("a"), content("a:card/z"), content("a:card/none")),
        ),
    ),
    Case(
        "an entry of a plugin left out of the run",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "b:card/x"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/x"), content("b:card/x")),
        ),
    ),
    Case(
        "an entry declared under another's id",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
                card("a:card/x", "a 1", replaces = "b:card/x"),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
            ReplacesUnknown(id("a"), content("a:card/x"), content("b:card/x")),
        ),
    ),
    Case(
        "an entry of a plugin of the run it does not require",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            ReplacesUnrequired(id("b"), content("b:card/new"), content("a:card/x")),
        ),
    ),
    Case(
        "an entry of a plugin that requires it",
        listOf(
            pack(
                "b",
                card("b:card/x", "b 0"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "b:card/x"),
            ),
        ),
        "b",
        refused(
            ReplacesUnrequired(id("a"), content("a:card/x"), content("b:card/x")),
        ),
    ),
    Case(
        "unrequired, first, in the middle and last",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/one", "b 0", replaces = "a:card/x"),
                card("b:card/two", "b 1"),
                card("b:card/three", "b 2", replaces = "a:card/y"),
                card("b:card/four", "b 3"),
                card("b:card/five", "b 4", replaces = "a:card/z"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
            ),
        ),
        "z",
        refused(
            ReplacesUnrequired(id("b"), content("b:card/one"), content("a:card/x")),
            ReplacesUnrequired(id("b"), content("b:card/three"), content("a:card/y")),
            ReplacesUnrequired(id("b"), content("b:card/five"), content("a:card/z")),
        ),
    ),
    Case(
        "an entry of another kind",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:token/y", "a 1", replaces = "a:card/x"),
            ),
        ),
        "a",
        refused(
            ReplacesAnotherKind(id("a"), content("a:token/y")),
        ),
    ),
    Case(
        "another kind, first and last",
        listOf(
            pack(
                "a",
                card("a:token/one", "a 0", replaces = "a:card/x"),
                card("a:card/x", "a 1"),
                card("a:card/y", "a 2"),
                card("a:card/two", "a 3", replaces = "a:token/one"),
            ),
        ),
        "a",
        refused(
            ReplacesAnotherKind(id("a"), content("a:token/one")),
            ReplacesAnotherKind(id("a"), content("a:card/two")),
        ),
    ),
    Case(
        "another kind of a plugin it does not require",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:token/new", "b 0", replaces = "a:card/x"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            ReplacesUnrequired(id("b"), content("b:token/new"), content("a:card/x")),
        ),
    ),
    Case(
        "an entry already replaced, in one plugin",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1", replaces = "a:card/x"),
                card("a:card/z", "a 2", replaces = "a:card/x"),
            ),
        ),
        "a",
        refused(
            AlreadyReplaced(id("a"), content("a:card/z"), content("a:card/x"), content("a:card/y")),
        ),
    ),
    Case(
        "an entry already replaced, by another plugin",
        listOf(
            pack("z", requires = listOf("c", "b"), named = listOf()),
            pack(
                "c",
                card("c:card/new", "c 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            AlreadyReplaced(id("c"), content("c:card/new"), content("a:card/x"), content("b:card/new")),
        ),
    ),
    Case(
        "replaced three times",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/one", "a 1", replaces = "a:card/x"),
                card("a:card/two", "a 2", replaces = "a:card/x"),
                card("a:card/three", "a 3", replaces = "a:card/x"),
            ),
        ),
        "a",
        refused(
            AlreadyReplaced(id("a"), content("a:card/two"), content("a:card/x"), content("a:card/one")),
            AlreadyReplaced(id("a"), content("a:card/three"), content("a:card/x"), content("a:card/one")),
        ),
    ),
    Case(
        "already replaced, by an entry of another kind too",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1", replaces = "a:card/x"),
                card("a:token/z", "a 2", replaces = "a:card/x"),
            ),
        ),
        "a",
        refused(
            ReplacesAnotherKind(id("a"), content("a:token/z")),
        ),
    ),
    Case(
        "the first to replace holds, not one that failed before it",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:token/one", "a 1", replaces = "a:card/x"),
                card("a:card/two", "a 2", replaces = "a:card/x"),
                card("a:card/three", "a 3", replaces = "a:card/x"),
            ),
        ),
        "a",
        refused(
            ReplacesAnotherKind(id("a"), content("a:token/one")),
            AlreadyReplaced(id("a"), content("a:card/three"), content("a:card/x"), content("a:card/two")),
        ),
    ),
    Case(
        "replaces itself twice over",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/x"),
                card("a:card/y", "a 1", replaces = "a:card/x"),
            ),
        ),
        "a",
        refused(
            AlreadyReplaced(id("a"), content("a:card/y"), content("a:card/x"), content("a:card/x")),
            ReplacementCycle(id("a"), content("a:card/y"), content("a:card/y")),
        ),
    ),
    Case(
        "one of each, in the order the entries are declared",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/one", "b 0", replaces = "b:card/none"),
                card("b:card/two", "b 1", replaces = "a:card/x"),
                card("b:token/three", "b 2", replaces = "b:card/four"),
                card("b:card/four", "b 3"),
                card("b:card/five", "b 4", replaces = "b:card/four"),
                card("b:card/six", "b 5", replaces = "b:card/four"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            ReplacesUnknown(id("b"), content("b:card/one"), content("b:card/none")),
            ReplacesUnrequired(id("b"), content("b:card/two"), content("a:card/x")),
            ReplacesAnotherKind(id("b"), content("b:token/three")),
            AlreadyReplaced(id("b"), content("b:card/six"), content("b:card/four"), content("b:card/five")),
        ),
    ),
)
// </replacing>

// <links>
private val LINKS = listOf(
    Case(
        "links that hold",
        listOf(
            pack(
                "b",
                card("b:card/x", "b 0", links = listOf("a:card/x", "b:card/y", "b:card/x")),
                card("b:card/y", "b 1"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "b",
        built(
            "b:card/x" to "b 0",
            "a:card/x" to "a 0",
            "b:card/y" to "b 1",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a link to an entry declared later, and to one two levels down",
        listOf(
            pack(
                "c",
                card("c:card/x", "c 0", links = listOf("c:card/y", "a:card/x")),
                card("c:card/y", "c 1"),
                requires = listOf("b"),
            ),
            pack("b", requires = listOf("a")),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "c",
        built(
            "c:card/x" to "c 0",
            "c:card/y" to "c 1",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a link to nothing",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/none")),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
        ),
    ),
    Case(
        "to nothing, the first of three links",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/none", "a:card/y", "a:card/z")),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
        ),
    ),
    Case(
        "to nothing, the middle of three links",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/y", "a:card/none", "a:card/z")),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
        ),
    ),
    Case(
        "to nothing, the last of three links",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/y", "a:card/z", "a:card/none")),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
        ),
    ),
    Case(
        "to nothing, all three, one of them twice",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/none", "b:token/none", "a:card/none")),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
            UnknownReference(id("a"), content("b:token/none"), content("a:card/x")),
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
        ),
    ),
    Case(
        "to nothing, from the first, a middle and the last entry",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/one")),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2", links = listOf("a:card/two")),
                card("a:card/w", "a 3"),
                card("a:card/v", "a 4", links = listOf("a:card/three")),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/one"), content("a:card/x")),
            UnknownReference(id("a"), content("a:card/two"), content("a:card/z")),
            UnknownReference(id("a"), content("a:card/three"), content("a:card/v")),
        ),
    ),
    Case(
        "to an entry of a plugin left out of the run",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("b:card/x")),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("b:card/x"), content("a:card/x")),
        ),
    ),
    Case(
        "to an entry declared under another's id",
        listOf(
            pack(
                "a",
                card("b:card/x", "a 0"),
                card("a:card/x", "a 1", links = listOf("b:card/x")),
            ),
        ),
        "a",
        refused(
            NotOwn(id("a"), content("b:card/x")),
            UnknownReference(id("a"), content("b:card/x"), content("a:card/x")),
        ),
    ),
    Case(
        "to an entry of a plugin of the run it does not require",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/x", "b 0", links = listOf("a:card/x")),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            ReferenceUnrequired(id("b"), content("a:card/x"), content("b:card/x")),
        ),
    ),
    Case(
        "to an entry of a plugin that requires it",
        listOf(
            pack(
                "b",
                card("b:card/x", "b 0"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("b:card/x")),
            ),
        ),
        "b",
        refused(
            ReferenceUnrequired(id("a"), content("b:card/x"), content("a:card/x")),
        ),
    ),
    Case(
        "unrequired, the first, the middle and the last of five links",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/x", "b 0", links = listOf("a:card/x", "b:card/x", "a:card/y", "b:card/x", "a:card/z")),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
                card("a:card/z", "a 2"),
            ),
        ),
        "z",
        refused(
            ReferenceUnrequired(id("b"), content("a:card/x"), content("b:card/x")),
            ReferenceUnrequired(id("b"), content("a:card/y"), content("b:card/x")),
            ReferenceUnrequired(id("b"), content("a:card/z"), content("b:card/x")),
        ),
    ),
    Case(
        "to nothing and unrequired, as the links are written",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/x", "b 0", links = listOf("a:card/x", "b:card/none", "a:card/y", "a:card/none")),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
            ),
        ),
        "z",
        refused(
            ReferenceUnrequired(id("b"), content("a:card/x"), content("b:card/x")),
            UnknownReference(id("b"), content("b:card/none"), content("b:card/x")),
            ReferenceUnrequired(id("b"), content("a:card/y"), content("b:card/x")),
            UnknownReference(id("b"), content("a:card/none"), content("b:card/x")),
        ),
    ),
    Case(
        "to a replaced entry of a plugin it does not require",
        listOf(
            pack("z", requires = listOf("a", "c"), named = listOf()),
            pack(
                "c",
                card("c:card/x", "c 0", links = listOf("a:card/x")),
            ),
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            ReferenceUnrequired(id("c"), content("a:card/x"), content("c:card/x")),
        ),
    ),
    Case(
        "the links of an entry whose replacement failed are followed",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/none", links = listOf("a:card/nothing")),
            ),
        ),
        "a",
        refused(
            ReplacesUnknown(id("a"), content("a:card/x"), content("a:card/none")),
            UnknownReference(id("a"), content("a:card/nothing"), content("a:card/x")),
        ),
    ),
    Case(
        "the links of an entry replaced by one that fails later are not",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/none")),
                card("a:card/y", "a 1", replaces = "a:card/x", links = listOf("a:card/nothing")),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/nothing"), content("a:card/y")),
        ),
    ),
)
// </links>

// <cycle>
private val CYCLE = listOf(
    Case(
        "a link into two that replace each other",
        listOf(
            pack(
                "a",
                card("a:card/one", "a 0", replaces = "a:card/two"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card("a:card/x", "a 2", links = listOf("a:card/one")),
            ),
        ),
        "a",
        refused(
            ReplacementCycle(id("a"), content("a:card/one"), content("a:card/x")),
        ),
    ),
    Case(
        "a link to each of the two",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/two", "a:card/one")),
                card("a:card/one", "a 1", replaces = "a:card/two"),
                card("a:card/two", "a 2", replaces = "a:card/one"),
            ),
        ),
        "a",
        refused(
            ReplacementCycle(id("a"), content("a:card/two"), content("a:card/x")),
            ReplacementCycle(id("a"), content("a:card/one"), content("a:card/x")),
        ),
    ),
    Case(
        "a link to an entry that replaces itself",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/x"),
                card("a:card/y", "a 1", links = listOf("a:card/x")),
            ),
        ),
        "a",
        refused(
            ReplacementCycle(id("a"), content("a:card/x"), content("a:card/y")),
        ),
    ),
    Case(
        "a link into a ring of three, first, in the middle and last",
        listOf(
            pack(
                "a",
                card("a:card/w", "a 0", links = listOf("a:card/one", "a:card/y", "a:card/y")),
                card("a:card/one", "a 1", replaces = "a:card/two"),
                card("a:card/two", "a 2", replaces = "a:card/three"),
                card("a:card/three", "a 3", replaces = "a:card/one"),
                card("a:card/y", "a 4"),
                card("a:card/v", "a 5", links = listOf("a:card/y", "a:card/two", "a:card/y")),
                card("a:card/u", "a 6", links = listOf("a:card/y", "a:card/y", "a:card/three")),
            ),
        ),
        "a",
        refused(
            ReplacementCycle(id("a"), content("a:card/one"), content("a:card/w")),
            ReplacementCycle(id("a"), content("a:card/two"), content("a:card/v")),
            ReplacementCycle(id("a"), content("a:card/three"), content("a:card/u")),
        ),
    ),
    Case(
        "a link to the start of a chain of four",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/one", "a 1", replaces = "a:card/x"),
                card("a:card/two", "a 2", replaces = "a:card/one"),
                card("a:card/one-again", "a 3", replaces = "a:card/two"),
                card("a:card/y", "a 4", links = listOf("a:card/x")),
            ),
        ),
        "a",
        built(
            "a:card/x" to "a 3",
            "a:card/one" to "a 3",
            "a:card/two" to "a 3",
            "a:card/one-again" to "a 3",
            "a:card/y" to "a 4",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "a link into the two from a plugin that does not require theirs",
        listOf(
            pack("z", requires = listOf("a", "b"), named = listOf()),
            pack(
                "b",
                card("b:card/x", "b 0", links = listOf("a:card/one", "a:card/x")),
            ),
            pack(
                "a",
                card("a:card/one", "a 0", replaces = "a:card/two"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card("a:card/x", "a 2"),
            ),
        ),
        "z",
        refused(
            ReplacementCycle(id("b"), content("a:card/one"), content("b:card/x")),
            ReferenceUnrequired(id("b"), content("a:card/x"), content("b:card/x")),
        ),
    ),
    Case(
        "an entry that would replace one of the two",
        listOf(
            pack(
                "a",
                card("a:card/one", "a 0", replaces = "a:card/two"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card("a:card/x", "a 2", replaces = "a:card/one"),
            ),
        ),
        "a",
        refused(
            AlreadyReplaced(id("a"), content("a:card/x"), content("a:card/one"), content("a:card/two")),
            ReplacementCycle(id("a"), content("a:card/x"), content("a:card/x")),
        ),
    ),
    Case(
        "an entry that would replace one of the two, with links",
        listOf(
            pack(
                "a",
                card("a:card/one", "a 0", replaces = "a:card/two"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card(
                    "a:card/x",
                    "a 2",
                    replaces = "a:card/two",
                    links = listOf("a:card/none", "a:card/one", "a:card/y"),
                ),
                card("a:card/y", "a 3"),
            ),
        ),
        "a",
        refused(
            AlreadyReplaced(id("a"), content("a:card/x"), content("a:card/two"), content("a:card/one")),
            ReplacementCycle(id("a"), content("a:card/x"), content("a:card/x")),
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
            ReplacementCycle(id("a"), content("a:card/one"), content("a:card/x")),
        ),
    ),
    Case(
        "an entry that would replace one that replaces itself",
        listOf(
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/x"),
                card("a:card/y", "a 1", replaces = "a:card/x", links = listOf("a:card/x")),
            ),
        ),
        "a",
        refused(
            AlreadyReplaced(id("a"), content("a:card/y"), content("a:card/x"), content("a:card/x")),
            ReplacementCycle(id("a"), content("a:card/y"), content("a:card/y")),
            ReplacementCycle(id("a"), content("a:card/x"), content("a:card/y")),
        ),
    ),
    Case(
        "entries of two plugins replace each other, the lower not requiring the upper",
        listOf(
            pack("z", requires = listOf("c"), named = listOf()),
            pack(
                "c",
                card("c:card/x", "c 0", links = listOf("b:card/one", "a:card/one")),
                requires = listOf("b"),
            ),
            pack(
                "b",
                card("b:card/one", "b 0", replaces = "a:card/one"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/one", "a 0", replaces = "b:card/one"),
            ),
        ),
        "z",
        refused(
            ReplacesUnrequired(id("a"), content("a:card/one"), content("b:card/one")),
        ),
    ),
)
// </cycle>

// <named>
private val NAMED = listOf(
    Case(
        "an adventure names entries it requires",
        listOf(
            pack(
                "z",
                card("z:card/own", "z 0"),
                requires = listOf("a"), named = listOf("a:card/x", "z:card/own", "a:card/x"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        built(
            "z:card/own" to "z 0",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an adventure names nothing",
        listOf(
            pack("z", requires = listOf("a"), named = listOf()),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        built(
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "names nothing that is declared",
        listOf(
            pack("z", named = listOf("z:card/none")),
        ),
        "z",
        refused(
            UnknownReference(id("z"), content("z:card/none"), null),
        ),
    ),
    Case(
        "names nothing declared, the first of three",
        listOf(
            pack("z", requires = listOf("a"), named = listOf("a:card/none", "a:card/x", "a:card/y")),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
            ),
        ),
        "z",
        refused(
            UnknownReference(id("z"), content("a:card/none"), null),
        ),
    ),
    Case(
        "names nothing declared, the middle of three",
        listOf(
            pack("z", requires = listOf("a"), named = listOf("a:card/x", "a:card/none", "a:card/y")),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
            ),
        ),
        "z",
        refused(
            UnknownReference(id("z"), content("a:card/none"), null),
        ),
    ),
    Case(
        "names nothing declared, the last of three",
        listOf(
            pack("z", requires = listOf("a"), named = listOf("a:card/x", "a:card/y", "a:card/none")),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/y", "a 1"),
            ),
        ),
        "z",
        refused(
            UnknownReference(id("z"), content("a:card/none"), null),
        ),
    ),
    Case(
        "names nothing declared, three times and one twice",
        listOf(
            pack("z", named = listOf("z:card/one", "y:token/two", "z:card/one")),
        ),
        "z",
        refused(
            UnknownReference(id("z"), content("z:card/one"), null),
            UnknownReference(id("z"), content("y:token/two"), null),
            UnknownReference(id("z"), content("z:card/one"), null),
        ),
    ),
    Case(
        "names an entry of a plugin left out of the run",
        listOf(
            pack("z", named = listOf("a:card/x")),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            UnknownReference(id("z"), content("a:card/x"), null),
        ),
    ),
    Case(
        "names an entry of a plugin required two levels down",
        listOf(
            pack("z", requires = listOf("b"), named = listOf("a:card/x")),
            pack("b", requires = listOf("a")),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        built(
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "names a replaced entry",
        listOf(
            pack("z", requires = listOf("b"), named = listOf("a:card/x")),
            pack(
                "b",
                card("b:card/new", "b 0", replaces = "a:card/x"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        built(
            "a:card/x" to "b 0",
            "b:card/new" to "b 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "names one of two that replace each other",
        listOf(
            pack("z", requires = listOf("a"), named = listOf("a:card/y", "a:card/one", "a:card/y", "a:card/two")),
            pack(
                "a",
                card("a:card/one", "a 0", replaces = "a:card/two"),
                card("a:card/two", "a 1", replaces = "a:card/one"),
                card("a:card/y", "a 2"),
            ),
        ),
        "z",
        refused(
            ReplacementCycle(id("z"), content("a:card/one"), null),
            ReplacementCycle(id("z"), content("a:card/two"), null),
        ),
    ),
    Case(
        "what a required adventure names comes first",
        listOf(
            pack("z", requires = listOf("y"), named = listOf("z:card/none")),
            pack("y", named = listOf("y:card/none")),
        ),
        "z",
        refused(
            UnknownReference(id("y"), content("y:card/none"), null),
            UnknownReference(id("z"), content("z:card/none"), null),
        ),
    ),
    Case(
        "what a required adventure names is held to its own requirements",
        listOf(
            pack("z", requires = listOf("a", "y"), named = listOf("a:card/x")),
            pack("y", named = listOf("a:card/x")),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
        ),
        "z",
        refused(
            ReferenceUnrequired(id("y"), content("a:card/x"), null),
        ),
    ),
    Case(
        "an adventure left out of the run names nothing",
        listOf(
            pack("z", named = listOf()),
            pack("y", named = listOf("y:card/none")),
        ),
        "z",
        built(
            "y:card/none" to null,
            "nowhere:card/nothing" to null,
        ),
    ),
)
// </named>

// <several>
private val SEVERAL = listOf(
    Case(
        "one plugin, one of every finding",
        listOf(
            pack(
                "z",
                card("y:card/theirs", "z 0"),
                card("z:card/own", "z 1"),
                card("z:card/own", "z 2"),
                card("z:card/r1", "z 3", replaces = "z:card/gone"),
                card("z:token/r3", "z 4", replaces = "z:card/own"),
                card("z:card/r4", "z 5", replaces = "z:card/own"),
                card("z:card/r5", "z 6", replaces = "z:card/own"),
                card(
                    "z:card/r6",
                    "z 7",
                    replaces = "a:card/one",
                    links = listOf("z:card/gone", "a:card/two", "z:card/own"),
                ),
                requires = listOf("a", "b"), named = listOf("z:card/gone", "a:card/one", "a:card/x"),
            ),
            pack(
                "b",
                card("b:card/r2", "b 0", replaces = "a:card/x", links = listOf("a:card/x")),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
                card("a:card/one", "a 1", replaces = "a:card/two"),
                card("a:card/two", "a 2", replaces = "a:card/one"),
            ),
        ),
        "z",
        refused(
            NotOwn(id("z"), content("y:card/theirs")),
            DeclaredTwice(id("z"), content("z:card/own")),
            ReplacesUnrequired(id("b"), content("b:card/r2"), content("a:card/x")),
            ReplacesUnknown(id("z"), content("z:card/r1"), content("z:card/gone")),
            ReplacesAnotherKind(id("z"), content("z:token/r3")),
            AlreadyReplaced(id("z"), content("z:card/r5"), content("z:card/own"), content("z:card/r4")),
            AlreadyReplaced(id("z"), content("z:card/r6"), content("a:card/one"), content("a:card/two")),
            ReferenceUnrequired(id("b"), content("a:card/x"), content("b:card/r2")),
            ReplacementCycle(id("z"), content("z:card/r6"), content("z:card/r6")),
            UnknownReference(id("z"), content("z:card/gone"), content("z:card/r6")),
            ReplacementCycle(id("z"), content("a:card/two"), content("z:card/r6")),
            UnknownReference(id("z"), content("z:card/gone"), null),
            ReplacementCycle(id("z"), content("a:card/one"), null),
        ),
    ),
    Case(
        "declaring before replacing before links before what is named, plugin by plugin",
        listOf(
            pack(
                "z",
                card("z:card/x", "z 0", replaces = "z:card/gone", links = listOf("z:card/gone")),
                card("a:card/theirs", "z 1"),
                requires = listOf("b"), named = listOf("z:card/gone"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0", links = listOf("b:card/gone")),
                card("b:card/y", "b 1", replaces = "b:card/gone"),
                card("b:card/y", "b 2"),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0", replaces = "a:card/gone"),
                card("a:card/x", "a 1"),
                card("a:card/y", "a 2", links = listOf("a:card/gone")),
            ),
        ),
        "z",
        refused(
            DeclaredTwice(id("a"), content("a:card/x")),
            DeclaredTwice(id("b"), content("b:card/y")),
            NotOwn(id("z"), content("a:card/theirs")),
            ReplacesUnknown(id("a"), content("a:card/x"), content("a:card/gone")),
            ReplacesUnknown(id("b"), content("b:card/y"), content("b:card/gone")),
            ReplacesUnknown(id("z"), content("z:card/x"), content("z:card/gone")),
            UnknownReference(id("a"), content("a:card/gone"), content("a:card/y")),
            UnknownReference(id("b"), content("b:card/gone"), content("b:card/x")),
            UnknownReference(id("z"), content("z:card/gone"), content("z:card/x")),
            UnknownReference(id("z"), content("z:card/gone"), null),
        ),
    ),
    Case(
        "a plugin's entries are read in the order written, not by id",
        listOf(
            pack(
                "a",
                card("a:card/z", "a 0", links = listOf("a:card/none-z")),
                card("a:card/a", "a 1", links = listOf("a:card/none-a")),
                card("a:token/m", "a 2", links = listOf("a:card/none-m")),
            ),
        ),
        "a",
        refused(
            UnknownReference(id("a"), content("a:card/none-z"), content("a:card/z")),
            UnknownReference(id("a"), content("a:card/none-a"), content("a:card/a")),
            UnknownReference(id("a"), content("a:card/none-m"), content("a:token/m")),
        ),
    ),
    Case(
        "plugins are read in the order they load, not as required or by id",
        listOf(
            pack("m", requires = listOf("z", "a"), named = listOf()),
            pack(
                "z",
                card("z:card/x", "z 0", links = listOf("z:card/none")),
                requires = listOf("a"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0", links = listOf("a:card/none")),
            ),
        ),
        "m",
        refused(
            UnknownReference(id("a"), content("a:card/none"), content("a:card/x")),
            UnknownReference(id("z"), content("z:card/none"), content("z:card/x")),
        ),
    ),
)
// </several>

// <reach>
private val REACH = listOf(
    Case(
        "an entry of the second of two requirements",
        listOf(
            pack(
                "z",
                card("z:card/new", "z 0", replaces = "b:card/x"),
                card("z:card/other", "z 1", links = listOf("b:card/y")),
                requires = listOf("a", "b"), named = listOf("b:card/y"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
            pack(
                "b",
                card("b:card/x", "b 0"),
                card("b:card/y", "b 1"),
            ),
        ),
        "z",
        built(
            "z:card/new" to "z 0",
            "b:card/x" to "z 0",
            "z:card/other" to "z 1",
            "b:card/y" to "b 1",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry of what the second of two requires",
        listOf(
            pack(
                "z",
                card("z:card/new", "z 0", replaces = "c:card/x"),
                card("z:card/other", "z 1", links = listOf("c:card/y")),
                requires = listOf("a", "b"), named = listOf("c:card/y"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
            pack("b", requires = listOf("c")),
            pack(
                "c",
                card("c:card/x", "c 0"),
                card("c:card/y", "c 1"),
            ),
        ),
        "z",
        built(
            "z:card/new" to "z 0",
            "c:card/x" to "z 0",
            "z:card/other" to "z 1",
            "c:card/y" to "c 1",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry of the third of three requirements",
        listOf(
            pack(
                "z",
                card("z:card/new", "z 0", replaces = "c:card/x"),
                card("z:card/other", "z 1", links = listOf("c:card/y")),
                requires = listOf("a", "b", "c"), named = listOf("c:card/y"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
            pack("b"),
            pack(
                "c",
                card("c:card/x", "c 0"),
                card("c:card/y", "c 1"),
            ),
        ),
        "z",
        built(
            "z:card/new" to "z 0",
            "c:card/x" to "z 0",
            "z:card/other" to "z 1",
            "c:card/y" to "c 1",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry of what the third of three requires",
        listOf(
            pack(
                "z",
                card("z:card/new", "z 0", replaces = "d:card/x"),
                card("z:card/other", "z 1", links = listOf("d:card/y")),
                requires = listOf("a", "b", "c"), named = listOf("d:card/y"),
            ),
            pack(
                "a",
                card("a:card/x", "a 0"),
            ),
            pack("b"),
            pack("c", requires = listOf("d")),
            pack(
                "d",
                card("d:card/x", "d 0"),
                card("d:card/y", "d 1"),
            ),
        ),
        "z",
        built(
            "z:card/new" to "z 0",
            "d:card/x" to "z 0",
            "z:card/other" to "z 1",
            "d:card/y" to "d 1",
            "a:card/x" to "a 0",
            "nowhere:card/nothing" to null,
        ),
    ),
    Case(
        "an entry of what the first requires, for contrast",
        listOf(
            pack(
                "z",
                card("z:card/new", "z 0", replaces = "c:card/x"),
                card("z:card/other", "z 1", links = listOf("c:card/y")),
                requires = listOf("a", "b"), named = listOf("c:card/y"),
            ),
            pack("a", requires = listOf("c")),
            pack("b"),
            pack(
                "c",
                card("c:card/x", "c 0"),
                card("c:card/y", "c 1"),
            ),
        ),
        "z",
        built(
            "z:card/new" to "z 0",
            "c:card/x" to "z 0",
            "z:card/other" to "z 1",
            "c:card/y" to "c 1",
            "nowhere:card/nothing" to null,
        ),
    ),
)
// </reach>

class LibraryTest {
    // addEntry's first check, for each plugin of the run in the order they load and each entry as listed: an id
    // names its own plugin, or the entry is found and not read, first, in the middle and last. A plugin left out of
    // the run is not read at all.
    @Test
    fun `a plugin declares entries only under its own id`() {
        // Given
        val expected = expected(OWN)

        // When
        val actual = made(OWN)

        // Then
        assertEquals(expected, actual)
    }

    // addEntry's second check: the first entry of an id counts, and each later one is found and not read.
    @Test
    fun `an id is declared once`() {
        // Given
        val expected = expected(TWICE)

        // When
        val actual = made(TWICE)

        // Then
        assertEquals(expected, actual)
    }

    // registry.content: an id finds the entry declared under it, or what replaced that one, however far the chain
    // goes; a replaced entry's references are not followed; and entries that replace each other in a ring load, as
    // long as nothing leads into them, and are found under no id. The last two rows have the shape of the packs
    // under tests/fixtures.
    @Test
    fun `an id finds the entry that replaced its own`() {
        // Given
        val expected = expected(REPLACED)

        // When
        val actual = made(REPLACED)

        // Then
        assertEquals(expected, actual)
    }

    // The replacement pass, entry by entry in the order read, the four checks in this order: the entry replaced
    // is declared, by a plugin this one requires, is of the same kind, and has not been replaced already.
    @Test
    fun `an entry replaces a declared entry of its kind that its plugin requires and nobody replaced before`() {
        // Given
        val expected = expected(REPLACING)

        // When
        val actual = made(REPLACING)

        // Then
        assertEquals(expected, actual)
    }

    // checkReference for each reference of each entry that was not replaced, in the order written: what plays for
    // it must be declared, and the plugin of the id written must be required, directly or through another.
    @Test
    fun `an entry names only entries of plugins its own requires`() {
        // Given
        val expected = expected(LINKS)

        // When
        val actual = made(LINKS)

        // Then
        assertEquals(expected, actual)
    }

    // A ring of replacements is found under whatever names one of its entries, and under an entry that would
    // have replaced one of them, before that entry's own references.
    @Test
    fun `replacements that come back on themselves are found where something leads into them`() {
        // Given
        val expected = expected(CYCLE)

        // When
        val actual = made(CYCLE)

        // Then
        assertEquals(expected, actual)
    }

    // adventureReferences: what each plugin names besides, plugin by plugin in the order they load, after every
    // entry's own references, with no entry it comes from.
    @Test
    fun `what a plugin names outside its entries is held to the same rules`() {
        // Given
        val expected = expected(NAMED)

        // When
        val actual = made(NAMED)

        // Then
        assertEquals(expected, actual)
    }

    // Declaring comes first, for every plugin; then replacing, for every entry; then each entry's ring and its
    // references; then what is named.
    @Test
    fun `everything in the way is found in the order typescript finds it`() {
        // Given
        val expected = expected(SEVERAL)

        // When
        val actual = made(SEVERAL)

        // Then
        assertEquals(expected, actual)
    }

    // requiresTransitively: what a plugin may replace, link to and name is an entry of any plugin it requires,
    // the second and the third as much as the first, and of all that each of those requires in turn.
    @Test
    fun `a plugin requires all that each of its requirements requires`() {
        // Given
        val expected = expected(REACH)

        // When
        val actual = made(REACH)

        // Then
        assertEquals(expected, actual)
    }
}
