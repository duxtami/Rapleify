package com.duxtami.rapleify

import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.ShizukuState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RapleifyStateTest {

    @Test
    fun fromKeyNeverSelectsUnsupportedHideAllTextMode() {
        assertEquals(NetworkMode.ORIGINAL, NetworkMode.fromKey("hide_all_text"))
        assertEquals(NetworkMode.HIDE_PLUS, NetworkMode.fromKey("hide_plus"))
        assertEquals(NetworkMode.STRICT_NR, NetworkMode.fromKey("strict_nr"))
        assertEquals(NetworkMode.ORIGINAL, NetworkMode.fromKey("unknown"))
        assertFalse(NetworkMode.HIDE_ALL_TEXT.isSupportedViaShizuku)
    }

    @Test
    fun shizukuStateFlagsMatchLifecycle() {
        assertFalse(ShizukuState.NotInstalled.isInstalled)
        assertFalse(ShizukuState.NotInstalled.isRunning)

        assertTrue(ShizukuState.Stopped.isInstalled)
        assertFalse(ShizukuState.Stopped.isRunning)

        val needsPerm = ShizukuState.NeedsPermission(serverVersion = 13, serverUid = 2000)
        assertTrue(needsPerm.isInstalled)
        assertTrue(needsPerm.isRunning)
        assertFalse(needsPerm.hasPermission)

        val ready = ShizukuState.Ready(serverVersion = 13, serverUid = 2000, userServiceBound = true, serviceUid = 2000)
        assertTrue(ready.hasPermission)
        assertTrue(ready.isOperational)
        assertFalse(ready.isRootServer)
        assertEquals("UID 2000 (ADB Shell)", ready.identityLabel)

        val bridgeOnly = ShizukuState.Ready(
            serverVersion = 13,
            serverUid = 2000,
            userServiceBound = false,
            shellBridgeReady = true,
            shellBridgeUid = 2000
        )
        assertTrue(bridgeOnly.isOperational)
        assertEquals("Connected (Shell Bridge)", bridgeOnly.shortTitle)
    }
}
