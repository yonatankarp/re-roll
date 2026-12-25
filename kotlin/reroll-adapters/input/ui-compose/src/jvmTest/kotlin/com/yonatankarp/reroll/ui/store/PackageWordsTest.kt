package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.ui.fixtures.LANTERN_ROAD
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// A package's size on its row at the edge where tenths give way to whole megabytes, and what the Store calls the machine.
class PackageWordsTest {
    private fun sized(bytes: Long) = OfferedPackage(LANTERN_ROAD, "The Lantern Road", listOf(PackageKind.Adventure), bytes, PackageStatus.Install).words()

    @Test
    fun `the last size under ten megabytes keeps its tenth`() = assertEquals("Adventure · 9.9 MB", sized(10_433_331))

    @Test
    fun `the first size that rounds to ten megabytes reads whole`() = assertEquals("Adventure · 10 MB", sized(10_433_332))

    @Test
    fun `a phone is a device, not a computer`() = assertEquals("device", deviceAt(WidthClass.Phone))
}
