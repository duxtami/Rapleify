package com.duxtami.rapleify.data.model

sealed class ShizukuState {
    data object Checking : ShizukuState()
    data object NotInstalled : ShizukuState()
    data object Stopped : ShizukuState()
    data class NeedsPermission(val serverVersion: Int, val serverUid: Int) : ShizukuState()
    data class Ready(
        val serverVersion: Int,
        val serverUid: Int,
        val userServiceBound: Boolean,
        val serviceUid: Int? = null,
        val shellBridgeReady: Boolean = false,
        val shellBridgeUid: Int? = null
    ) : ShizukuState() {
        val isRootServer: Boolean get() = serverUid == 0
        val isOperational: Boolean get() = userServiceBound || shellBridgeReady
        val identityLabel: String
            get() = when (serverUid) {
                0 -> "UID 0 (Root)"
                2000 -> "UID 2000 (ADB Shell)"
                else -> "UID $serverUid"
            }
    }
    data class PermissionDenied(val serverVersion: Int, val permanentlyDenied: Boolean = false) : ShizukuState()
    data class Error(val message: String) : ShizukuState()

    val isInstalled: Boolean
        get() = this !is NotInstalled && this !is Checking

    val isRunning: Boolean
        get() = this is NeedsPermission || this is Ready || this is PermissionDenied

    val hasPermission: Boolean
        get() = this is Ready

    val shortTitle: String
        get() = when (this) {
            Checking -> "Checking…"
            NotInstalled -> "Not installed"
            Stopped -> "Stopped"
            is NeedsPermission -> "Permission needed"
            is PermissionDenied -> "Denied"
            is Ready -> when {
                userServiceBound -> "Connected"
                shellBridgeReady -> "Connected (Shell Bridge)"
                else -> "Authorized"
            }
            is Error -> "Error"
        }
}
