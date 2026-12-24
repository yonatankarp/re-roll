package com.yonatankarp.reroll.yaml.plugin

import com.yonatankarp.reroll.kernel.plugin.Distribution
import kotlin.test.Test
import kotlin.test.assertEquals

class ManifestDistributionTest {
    @Test
    fun `a manifest keeps whether it is shipped or private`() {
        // Given
        val manifests = listOf(TOME, tomeWith("distribution", "distribution: private"))
        val expected = listOf(Distribution.Shipped, Distribution.Private)

        // When
        val actual = manifests.map { (manifestOf(it) as ManifestRead.Written).manifest.distribution }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a world manifest keeps its distribution`() {
        // Given
        val world = "id: realm\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n"

        // When
        val actual = (manifestOf(world) as ManifestRead.Written).manifest.distribution

        // Then
        assertEquals(Distribution.Private, actual)
    }
}
