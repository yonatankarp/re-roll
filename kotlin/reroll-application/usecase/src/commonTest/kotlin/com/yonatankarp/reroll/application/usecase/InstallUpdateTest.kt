package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Computer
import com.yonatankarp.reroll.application.fixtures.anInstaller
import com.yonatankarp.reroll.application.port.input.update.Installed
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.input.update.Update
import com.yonatankarp.reroll.kernel.version.Version
import kotlin.test.Test
import kotlin.test.assertEquals

// Installing the update to 1.2.0 the player chose, on a Mac with Apple silicon.
class InstallUpdateTest {
    private val installer = anInstaller(Platform.MAC_ARM64, "1.2.0")
    private val update = Update(Version.of("1.2.0"), installer)

    @Test
    fun `the release page of the update chosen is shown`() {
        // Given
        val computer = Computer()
        val expected = listOf(update)

        // When
        InstallUpdateService(computer)(update)
        val actual = computer.shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a release page shown is told as handed over`() {
        // Given
        val expected = Installed.HandedOver

        // When
        val actual = InstallUpdateService(Computer())(update)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page the system cannot open is told with what it said`() {
        // Given
        val computer = Computer(opened = Result.failure(IllegalStateException("xdg-open was not found")))
        val expected = Installed.Failed("xdg-open was not found")

        // When
        val actual = InstallUpdateService(computer)(update)

        // Then
        assertEquals(expected, actual)
    }
}
