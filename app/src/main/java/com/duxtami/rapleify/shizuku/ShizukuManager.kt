package com.duxtami.rapleify.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.duxtami.rapleify.BuildConfig
import com.duxtami.rapleify.data.model.ShizukuState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

/**
 * Manages the official Shizuku API lifecycle: installation detection, binder availability,
 * runtime authorization, live Shell Bridge (`Shizuku.newProcess`) probing, and optional
 * `UserService` binding.
 *
 * On Android 16 (API 36) / MediaTek devices such as Nothing Phone (2a) Plus, Shizuku's
 * `ServiceStarter` can crash inside `LoadedApk.makeApplicationInner()`. Probing
 * [ShizukuShellBridge] guarantees Rapleify becomes operational immediately even when
 * `UserService` never binds.
 */
class ShizukuManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<ShizukuState>(ShizukuState.Checking)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    @Volatile
    private var userService: IRapleifyUserService? = null

    @Volatile
    private var userServiceBound = false

    @Volatile
    private var shellBridgeUid: Int? = null

    @Volatile
    private var probingShell = false

    private val serviceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, RapleifyUserService::class.java.name)
        )
            .tag("rapleify_service")
            .daemon(false)
            .processNameSuffix("rapleify_shizuku")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val proxy = if (service != null && service.pingBinder()) {
                IRapleifyUserService.Stub.asInterface(service)
            } else {
                null
            }
            userService = proxy
            userServiceBound = proxy != null
            if (proxy != null) {
                emitReadyState()
            } else {
                refreshState()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
            userServiceBound = false
            refreshState()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userService = null
        userServiceBound = false
        shellBridgeUid = null
        refreshState()
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    refreshState()
                } else {
                    val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
                    val shouldShow = runCatching { Shizuku.shouldShowRequestPermissionRationale() }
                        .getOrDefault(false)
                    _state.value = ShizukuState.PermissionDenied(
                        serverVersion = version,
                        permanentlyDenied = !shouldShow
                    )
                }
            }
        }

    private var listenersRegistered = false

    fun start() {
        if (!listenersRegistered) {
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                Shizuku.addRequestPermissionResultListener(permissionListener)
                listenersRegistered = true
            }
        }
        refreshState()
    }

    fun stop() {
        if (listenersRegistered) {
            runCatching {
                Shizuku.removeBinderReceivedListener(binderReceivedListener)
                Shizuku.removeBinderDeadListener(binderDeadListener)
                Shizuku.removeRequestPermissionResultListener(permissionListener)
                listenersRegistered = false
            }
        }
    }

    fun isShizukuPackageInstalled(): Boolean {
        val pm = context.packageManager
        return SHIZUKU_PACKAGES.any { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }
    }

    fun isBinderAuthorized(): Boolean {
        return runCatching {
            Shizuku.pingBinder() &&
                !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun refreshState() {
        try {
            val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
            if (!binderAlive) {
                userService = null
                userServiceBound = false
                shellBridgeUid = null
                _state.value = if (isShizukuPackageInstalled()) {
                    ShizukuState.Stopped
                } else {
                    ShizukuState.NotInstalled
                }
                return
            }

            if (Shizuku.isPreV11()) {
                _state.value = ShizukuState.Error(
                    "Detected Shizuku pre-v11. Please update Shizuku to v13+."
                )
                return
            }

            val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
            val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
            val granted = runCatching { Shizuku.checkSelfPermission() }
                .getOrDefault(PackageManager.PERMISSION_DENIED) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                shellBridgeUid = null
                _state.value = ShizukuState.NeedsPermission(serverVersion = version, serverUid = uid)
                return
            }

            emitReadyState()
            if (shellBridgeUid == null) {
                probeShellBridgeAsync()
            }
            if (getBoundUserService() == null) {
                bindUserService()
            }
        } catch (t: Throwable) {
            _state.value = ShizukuState.Error(t.message ?: "Unable to query Shizuku service.")
        }
    }

    private fun emitReadyState() {
        val version = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
        val uid = runCatching { Shizuku.getUid() }.getOrDefault(shellBridgeUid ?: 2000)
        val activeProxy = userService
        val alive = activeProxy != null && runCatching { activeProxy.asBinder().pingBinder() }.getOrDefault(false)
        val svcUid = if (alive) runCatching { activeProxy?.serviceUid }.getOrNull() else null
        val bridgeUid = shellBridgeUid
        _state.value = ShizukuState.Ready(
            serverVersion = version,
            serverUid = uid,
            userServiceBound = alive,
            serviceUid = svcUid,
            shellBridgeReady = bridgeUid != null,
            shellBridgeUid = bridgeUid
        )
    }

    private fun probeShellBridgeAsync() {
        if (probingShell) return
        probingShell = true
        scope.launch {
            try {
                val uid = ShizukuShellBridge.probeShellUid()
                if (uid != null) {
                    shellBridgeUid = uid
                    if (isBinderAuthorized()) {
                        emitReadyState()
                    }
                }
            } finally {
                probingShell = false
            }
        }
    }

    fun requestPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                refreshState()
                return
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                refreshState()
                return
            }
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        } catch (t: Throwable) {
            _state.value = ShizukuState.Error("Permission request failed: ${t.message}")
        }
    }

    fun bindUserService() {
        if (!isBinderAuthorized()) return
        runCatching {
            Shizuku.bindUserService(serviceArgs, serviceConnection)
        }
        // Intentionally do not overwrite ShizukuState.Ready with Error if UserService bind throws:
        // ShizukuShellBridge covers Android 16 / MediaTek devices cleanly.
    }

    fun reconnect() {
        runCatching { Shizuku.unbindUserService(serviceArgs, serviceConnection, false) }
        userService = null
        userServiceBound = false
        shellBridgeUid = null
        refreshState()
    }

    /** Returns the already-bound UserService if alive, without triggering a new bind. */
    fun getBoundUserService(): IRapleifyUserService? {
        return userService?.takeIf { runCatching { it.asBinder().pingBinder() }.getOrDefault(false) }
    }

    fun isShellBridgeReady(): Boolean = shellBridgeUid != null

    /** Returns an already-bound UserService if alive, or waits briefly (1.5s) before falling back to ShellBridge. */
    suspend fun awaitUserService(timeoutMs: Long = 1_500L): IRapleifyUserService? {
        getBoundUserService()?.let { return it }
        if (!isBinderAuthorized()) return null

        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val tempConn = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        val proxy = if (service != null && service.pingBinder()) {
                            IRapleifyUserService.Stub.asInterface(service)
                        } else null
                        userService = proxy
                        userServiceBound = proxy != null
                        if (proxy != null) emitReadyState()
                        if (cont.isActive) cont.resume(proxy)
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        userService = null
                        userServiceBound = false
                        refreshState()
                    }
                }
                cont.invokeOnCancellation {
                    if (userService == null) {
                        runCatching { Shizuku.unbindUserService(serviceArgs, tempConn, false) }
                    }
                }
                try {
                    Shizuku.bindUserService(serviceArgs, tempConn)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    fun ensureShellBridgeReady(): Boolean {
        if (!isBinderAuthorized()) return false
        if (shellBridgeUid != null) return true
        val uid = ShizukuShellBridge.probeShellUid()
        if (uid != null) {
            shellBridgeUid = uid
            emitReadyState()
            return true
        }
        return false
    }

    fun launchShizukuManagerIntent() = SHIZUKU_PACKAGES.firstNotNullOfOrNull { pkg ->
        context.packageManager.getLaunchIntentForPackage(pkg)
    }

    companion object {
        const val REQUEST_CODE_SHIZUKU = 4201
        const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download/"
        private val SHIZUKU_PACKAGES = listOf("moe.shizuku.privileged.api", "dev.rikka.shizuku")
    }
}
