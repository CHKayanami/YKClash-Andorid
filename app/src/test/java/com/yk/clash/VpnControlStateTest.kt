package com.yk.clash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnControlStateTest {
    @Test fun initialDisconnectedStateIsIdleAndToggleable() {
        val state = VpnControlState()
        assertFalse(state.isBusy("已断开"))
        assertTrue(state.canToggle("已断开", alwaysOnActive = false))
        assertEquals("未连接", state.displayStatus("已断开"))
    }

    @Test fun preparingBlocksRepeatTogglesAndShowsConnecting() {
        val state = VpnControlState()
        state.preparing = true
        assertTrue(state.isBusy("已断开"))
        assertFalse(state.canToggle("已断开", alwaysOnActive = false))
        assertEquals("正在连接", state.displayStatus("已断开"))
    }

    @Test fun startTransitionStaysLockedAcrossStartingAndClearsWhenConnected() {
        val state = VpnControlState()
        state.preparing = true
        state.beginStarting(1_000L)
        assertFalse(state.preparing)
        assertTrue(state.isBusy("已断开"))
        assertFalse(state.canToggle("已断开", alwaysOnActive = false))
        assertEquals("正在连接", state.displayStatus("已断开"))

        state.sync("已断开", "", 1_200L)
        assertEquals(PendingVpnAction.STARTING, state.pendingAction)
        assertTrue(state.isBusy("已断开"))

        state.sync("正在连接", "", 1_400L)
        assertNull(state.pendingAction)
        assertTrue(state.isBusy("正在连接"))
        assertFalse(state.canToggle("正在连接", alwaysOnActive = false))
        assertEquals("正在连接", state.displayStatus("正在连接"))

        state.sync("已连接", "", 2_000L)
        assertFalse(state.isBusy("已连接"))
        assertTrue(state.canToggle("已连接", alwaysOnActive = false))
        assertEquals("已连接", state.displayStatus("已连接"))
    }

    @Test fun quickStartFailureWithErrorReleasesPendingLock() {
        val state = VpnControlState()
        state.beginStarting(1_000L)
        state.sync("已断开", "无法创建 VPN 接口", 1_100L)
        assertNull(state.pendingAction)
        assertFalse(state.isBusy("已断开"))
        assertTrue(state.canToggle("已断开", alwaysOnActive = false))
    }

    @Test fun stopTransitionStaysLockedAcrossStoppingAndClearsWhenDisconnected() {
        val state = VpnControlState()
        state.beginStopping(1_000L)
        assertTrue(state.isBusy("已连接"))
        assertFalse(state.canToggle("已连接", alwaysOnActive = false))
        assertEquals("正在断开", state.displayStatus("已连接"))

        state.sync("正在断开", "", 1_200L)
        assertNull(state.pendingAction)
        assertTrue(state.isBusy("正在断开"))
        assertFalse(state.canToggle("正在断开", alwaysOnActive = false))
        assertEquals("正在断开", state.displayStatus("正在断开"))

        state.sync("已断开", "", 1_800L)
        assertFalse(state.isBusy("已断开"))
        assertTrue(state.canToggle("已断开", alwaysOnActive = false))
        assertEquals("未连接", state.displayStatus("已断开"))
    }

    @Test fun waitingReconnectRemainsToggleableAndAlwaysOnDisablesToggle() {
        val state = VpnControlState()
        assertFalse(state.isBusy("等待重连"))
        assertTrue(state.canToggle("等待重连", alwaysOnActive = false))
        assertEquals("等待重连", state.displayStatus("等待重连"))
        assertFalse(state.canToggle("已断开", alwaysOnActive = true))
        assertFalse(state.canToggle("已连接", alwaysOnActive = true))
    }

    @Test fun pendingActionExpiresAfterTimeout() {
        val state = VpnControlState(timeoutMs = 5_000L)
        state.beginStarting(1_000L)
        state.sync("已断开", "", 5_999L)
        assertEquals(PendingVpnAction.STARTING, state.pendingAction)

        state.sync("已断开", "", 6_000L)
        assertNull(state.pendingAction)
        assertFalse(state.isBusy("已断开"))
    }
}
