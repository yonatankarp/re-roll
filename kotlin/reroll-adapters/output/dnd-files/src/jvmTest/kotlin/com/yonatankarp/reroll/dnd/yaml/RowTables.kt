package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.assertEquals

/**
 * Each named row of a table read on its own: a row whose reading throws reads as what it threw, so the other rows
 * are still read and compared.
 */
fun <R> Map<String, R>.eachRead(read: (R) -> Any?): Map<String, Any?> =
    mapValues { (_, row) -> runCatching { read(row) }.getOrElse { thrown -> "threw $thrown" } }

/** That every row of a table reads as [expected] says, the failure naming each row that does not. */
fun assertRows(expected: Map<String, Any?>, actual: Map<String, Any?>) =
    assertEquals(expected, actual, "rows that differ: ${(expected.keys + actual.keys).filter { expected[it] != actual[it] }}")
