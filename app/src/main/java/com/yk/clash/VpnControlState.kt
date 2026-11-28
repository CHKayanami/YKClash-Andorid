package com.yk.clash

enum class PendingVpnAction { STARTING, STOPPING }

class VpnControlState(private val timeoutMs: Long = 5_000L) {
    var preparing: Boolean = false
    var pendingAction: PendingVpnAction? = null
        private set
    private var pendingSince: Long = 0L

    fun beginStarting(nowMs: Long) {
        preparing = false
        pendingAction = PendingVpnAction.STARTING
        pendingSince = nowMs
    }

    fun beginStopping(nowMs: Long) {
        preparing = false
        pendingAction = PendingVpnAction.STOPPING
        pendingSince = nowMs
    }

    fun clearPending() {
        pendingAction = null
    }

    fun sync(serviceState: String, serviceError: String, nowMs: Long) {
        val action = pendingAction ?: return
        val expired = nowMs - pendingSince >= timeoutMs
        val settled = when (action) {
            PendingVpnAction.STARTING -> serviceState != "已断开" || serviceError.isNotBlank() || expired
            PendingVpnAction.STOPPING -> serviceState == "已断开" || serviceState == "正在断开" || expired
        }
        if (settled) pendingAction = null
    }

    fun isBusy(serviceState: String): Boolean =
        preparing || pendingAction != null || serviceState == "正在连接" || serviceState == "正在断开"

    fun canToggle(serviceState: String, alwaysOnActive: Boolean): Boolean =
        !alwaysOnActive && !isBusy(serviceState)

    fun displayStatus(serviceState: String): String = when {
        serviceState == "正在连接" || preparing || pendingAction == PendingVpnAction.STARTING -> "正在连接"
        serviceState == "正在断开" || pendingAction == PendingVpnAction.STOPPING -> "正在断开"
        serviceState == "已断开" -> "未连接"
        else -> serviceState
    }
}
