package com.rusmotrim.app

import com.rusmotrim.app.data.api.SmotrimPlatformRepository
import com.rusmotrim.app.desktop.DesktopVideoPlayerLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopSmokeTest {
    @Test
    fun desktopPathsAndPlayersDetectCleanly() {
        val players = DesktopVideoPlayerLauncher.detectInstalledPlayers()
        assertTrue(players.isNotEmpty())
        assertEquals("1.03", BuildConfig.VERSION_NAME)
        assertTrue(SmotrimPlatformRepository.BUILTIN_CHANNELS.size >= 14)
    }
}
