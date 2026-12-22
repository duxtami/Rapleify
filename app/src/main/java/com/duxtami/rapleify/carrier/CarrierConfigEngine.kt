package com.duxtami.rapleify.carrier

import android.content.Context
import android.telephony.SubscriptionManager
import com.duxtami.rapleify.data.model.ApplyResult
import com.duxtami.rapleify.data.model.DeviceCompatibility
import com.duxtami.rapleify.data.model.DiagnosticReport
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.OverridePath
import com.duxtami.rapleify.shizuku.ShizukuManager
import com.duxtami.rapleify.shizuku.ShizukuShellBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PendingBrokerResult(
    val result: ApplyResult,
    val hideLtePlus: Boolean,
    val hideDataRatWhenOff: Boolean,
    val customCarrierName: String
)

/**
 * Orchestrates safe, non-persistent CarrierConfig modifications through Shizuku.
 *
 * Dual-transport resilience:
 * 1. If `RapleifyUserService` binds, uses it.
 * 2. If `UserService` fails (e.g., Android 16 / MediaTek `LoadedApk.makeApplicationInner()` NPE
 *    on Nothing Phone (2a) Plus), seamlessly executes through [ShizukuShellBridge]
 *    (`Shizuku.newProcess()` + `ShizukuBinderWrapper`), which completely bypasses `ServiceStarter`.
 */
class CarrierConfigEngine(
    private val context: Context,
    private val shizukuManager: ShizukuManager
) {

    suspend fun applyMode(
        subIds: List<Int>,
        mode: NetworkMode,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        compatibility: DeviceCompatibility,
        clearFirst: Boolean = false,
        customCarrierName: String = ""
    ): ApplyResult = withContext(Dispatchers.IO) {
        if (!mode.isSupportedViaShizuku) {
            return@withContext ApplyResult(
                success = false,
                subscriptionId = subIds.firstOrNull() ?: -1,
                appliedMode = mode,
                methodUsed = OverridePath.NONE,
                message = "Hiding the entire network technology text requires modifying SystemUI's mobile_type view, which Shizuku (UID 2000) cannot access without root or LSPosed."
            )
        }

        if (!shizukuManager.isBinderAuthorized()) {
            return@withContext ApplyResult(
                success = false,
                subscriptionId = subIds.firstOrNull() ?: -1,
                appliedMode = mode,
                methodUsed = OverridePath.NONE,
                message = "Shizuku is not running or authorized. Open the Shizuku tab to connect."
            )
        }

        val resolvedSubIds = subIds.filter { it >= 0 }.distinct().ifEmpty {
            val def = runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }
                .getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
            if (def >= 0) listOf(def) else emptyList()
        }

        if (resolvedSubIds.isEmpty()) {
            return@withContext ApplyResult(
                success = false,
                subscriptionId = -1,
                appliedMode = mode,
                methodUsed = OverridePath.NONE,
                message = "No active cellular subscription detected. Grant Phone permission to select a SIM slot."
            )
        }

        val cleanName = customCarrierName.trim().take(CarrierConfigKeys.MAX_CARRIER_NAME_LENGTH)
        val isRestore = mode == NetworkMode.ORIGINAL && !hideLtePlus && !hideDataRatWhenOff && cleanName.isEmpty()
        val brokerAction = if (isRestore) {
            RapleifyBrokerInstrumentation.ACTION_RESTORE
        } else {
            RapleifyBrokerInstrumentation.ACTION_APPLY
        }

        // First try fast direct path when device is pre-Oct-2025 (zero restart, 0ms broker cost).
        if (!compatibility.prefersBrokerPath) {
            val (ok, payload) = ShizukuShellBridge.applyDirectViaBinderWrapper(
                subIds = resolvedSubIds,
                isRestore = isRestore,
                mode = mode,
                hideLtePlus = hideLtePlus,
                hideDataRatWhenOff = hideDataRatWhenOff,
                clearFirst = clearFirst,
                customCarrierName = cleanName
            )
            if (ok) {
                return@withContext ApplyResult(
                    success = true,
                    subscriptionId = resolvedSubIds.first(),
                    appliedMode = mode,
                    methodUsed = OverridePath.DIRECT_SHELL_BINDER,
                    message = payload.first,
                    readBackSummary = payload.second.ifBlank { null },
                    verifiedSuppression = if (mode == NetworkMode.ORIGINAL) null else payload.third
                )
            }
        }

        // Persist pending metadata BEFORE either UserService or ShellBridge invokes `am instrument`,
        // because `am instrument` force-stops this process mid-call.
        persistPendingBrokerMeta(
            primarySubId = resolvedSubIds.first(),
            mode = mode,
            hideLtePlus = hideLtePlus,
            hideDataRatWhenOff = hideDataRatWhenOff,
            customCarrierName = cleanName
        )

        // Use UserService for single-SIM only if already bound and no custom carrier name is set
        // (avoids changing the AIDL signature and avoids triggering ServiceStarter's LoadedApk NPE).
        val service = if (resolvedSubIds.size == 1 && cleanName.isEmpty() && !clearFirst) {
            shizukuManager.getBoundUserService()
                ?: if (!shizukuManager.isShellBridgeReady()) shizukuManager.awaitUserService(timeoutMs = 1_200L) else null
        } else {
            null
        }
        if (service != null) {
            val raw = runCatching {
                service.runBrokerInstrumentation(
                    brokerAction,
                    resolvedSubIds.first(),
                    mode.key,
                    hideLtePlus,
                    hideDataRatWhenOff,
                    clearFirst
                )
            }.getOrNull()
            if (raw != null && raw.contains("INSTRUMENTATION_RESULT:")) {
                val parsed = parseBrokerOutput(raw, resolvedSubIds.first(), mode)
                if (parsed.success) {
                    clearAwaitingFlag()
                    return@withContext parsed
                }
            }
        }

        // Primary Android 16 / MediaTek immune path: detached `am instrument` via Shizuku.newProcess().
        if (!shizukuManager.ensureShellBridgeReady()) {
            clearAwaitingFlag()
            // Last-ditch attempt via direct ShizukuBinderWrapper even on newer patch levels.
            val (ok, payload) = ShizukuShellBridge.applyDirectViaBinderWrapper(
                subIds = resolvedSubIds,
                isRestore = isRestore,
                mode = mode,
                hideLtePlus = hideLtePlus,
                hideDataRatWhenOff = hideDataRatWhenOff,
                clearFirst = clearFirst,
                customCarrierName = cleanName
            )
            return@withContext ApplyResult(
                success = ok,
                subscriptionId = resolvedSubIds.first(),
                appliedMode = mode,
                methodUsed = if (ok) OverridePath.DIRECT_SHELL_BINDER else OverridePath.NONE,
                message = if (ok) payload.first else "Shell Bridge unavailable and direct binder rejected: ${payload.first}",
                readBackSummary = payload.second.ifBlank { null },
                verifiedSuppression = if (ok && mode != NetworkMode.ORIGINAL) payload.third else null
            )
        }

        val launch = ShizukuShellBridge.launchBrokerDetached(
            action = brokerAction,
            subIdsCsv = resolvedSubIds.joinToString(","),
            modeKey = mode.key,
            hideLtePlus = hideLtePlus,
            hideDataRatWhenOff = hideDataRatWhenOff,
            clearFirst = clearFirst,
            customCarrierName = cleanName
        )

        if (launch.exitCode != 0) {
            clearAwaitingFlag()
            return@withContext ApplyResult(
                success = false,
                subscriptionId = resolvedSubIds.first(),
                appliedMode = mode,
                methodUsed = OverridePath.BROKER_UIAUTOMATION,
                message = "Failed to launch BrokerInstrumentation (exit ${launch.exitCode}): ${launch.combined}"
            )
        }

        // Wait briefly while the detached broker finishes; if `am instrument` restarts our process,
        // `MainActivity` will automatically reopen and consume the committed result.
        ApplyResult(
            success = true,
            subscriptionId = resolvedSubIds.first(),
            appliedMode = mode,
            methodUsed = OverridePath.BROKER_UIAUTOMATION,
            message = "Running UiAutomation Broker via Shizuku Shell Bridge… app will refresh with verified status.",
            verifiedSuppression = null,
            isPending = true
        )
    }

    private fun persistPendingBrokerMeta(
        primarySubId: Int,
        mode: NetworkMode,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        customCarrierName: String
    ) {
        context.getSharedPreferences(RapleifyBrokerInstrumentation.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(RapleifyBrokerInstrumentation.KEY_AWAITING_BROKER, true)
            .putBoolean(RapleifyBrokerInstrumentation.KEY_HAS_PENDING, false)
            .putInt(RapleifyBrokerInstrumentation.RES_SUB_ID, primarySubId)
            .putString(RapleifyBrokerInstrumentation.RES_MODE, mode.key)
            .putBoolean("pending_hide_lte_plus", hideLtePlus)
            .putBoolean("pending_hide_data_off", hideDataRatWhenOff)
            .putString("pending_carrier_name", customCarrierName)
            .putLong(RapleifyBrokerInstrumentation.KEY_TS, System.currentTimeMillis())
            .commit()
    }

    private fun clearAwaitingFlag() {
        context.getSharedPreferences(RapleifyBrokerInstrumentation.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(RapleifyBrokerInstrumentation.KEY_AWAITING_BROKER, false)
            .commit()
    }

    suspend fun restoreDefaults(
        subIds: List<Int>,
        compatibility: DeviceCompatibility
    ): ApplyResult = applyMode(
        subIds = subIds,
        mode = NetworkMode.ORIGINAL,
        hideLtePlus = false,
        hideDataRatWhenOff = false,
        compatibility = compatibility
    )

    suspend fun collectDiagnostics(
        subId: Int,
        allSubIds: List<Int> = emptyList()
    ): DiagnosticReport? = withContext(Dispatchers.IO) {
        if (!shizukuManager.isBinderAuthorized()) return@withContext null
        val resolvedSubId = if (subId >= 0) subId else {
            runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }.getOrDefault(-1)
        }
        val resolvedAll = allSubIds.filter { it >= 0 }.distinct()
            .ifEmpty { if (resolvedSubId >= 0) listOf(resolvedSubId) else emptyList() }

        // Prefer ShizukuShellBridge (instant, works even when UserService hits LoadedApk NPE).
        val raw = if (shizukuManager.ensureShellBridgeReady()) {
            ShizukuShellBridge.collectDiagnosticsRaw(resolvedSubId, resolvedAll)
        } else {
            val svc = shizukuManager.awaitUserService(timeoutMs = 1_200L) ?: return@withContext null
            runCatching { svc.collectReadOnlyDiagnostics(resolvedSubId) }.getOrNull()
                ?: return@withContext null
        }

        var uid: Int? = null
        val props = linkedMapOf<String, String>()
        val cfg = linkedMapOf<String, String>()
        val overlays = mutableListOf<String>()
        var hasCcSvc = false

        raw.lineSequence().forEach { line ->
            when {
                line.startsWith("UID=") -> uid = line.removePrefix("UID=").trim().toIntOrNull()
                line.startsWith("PROP:") -> {
                    val body = line.removePrefix("PROP:")
                    val idx = body.indexOf('=')
                    if (idx > 0) props[body.substring(0, idx)] = body.substring(idx + 1)
                }
                line.startsWith("CARRIER_CONFIG_SERVICE=") -> {
                    hasCcSvc = line.removePrefix("CARRIER_CONFIG_SERVICE=").trim().toBooleanStrictOrNull() ?: false
                }
                line.startsWith("CFG:") -> {
                    val body = line.removePrefix("CFG:")
                    val idx = body.indexOf('=')
                    if (idx > 0) cfg[body.substring(0, idx)] = body.substring(idx + 1)
                }
                line.startsWith("OVERLAY:") -> overlays.add(line.removePrefix("OVERLAY:"))
            }
        }

        val nothingVersion = props["ro.build.nothing.version"]
            ?: props["ro.nothing.version.id"]
            ?: "Not reported"
        val deviceSummary = "${props["ro.product.manufacturer"] ?: "?"} ${props["ro.product.model"] ?: "?"} (${props["ro.product.device"] ?: "?"})"

        DiagnosticReport(
            collectedAtMillis = System.currentTimeMillis(),
            serviceUid = uid,
            deviceSummary = deviceSummary,
            nothingOsInfo = nothingVersion,
            securityPatch = props["ro.build.version.security_patch"] ?: "Unknown",
            carrierConfigServicePresent = hasCcSvc,
            currentConfigReadback = cfg,
            systemUiOverlays = overlays,
            rawDetails = raw
        )
    }

    /**
     * Consumes any result committed by [RapleifyBrokerInstrumentation] before restart, or recovers
     * the raw log from `/data/local/tmp/rapleify_broker.log` if `am instrument` failed before
     * reaching `onStart()`.
     */
    suspend fun consumePendingBrokerResult(): PendingBrokerResult? =
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(
                RapleifyBrokerInstrumentation.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val hasPending = prefs.getBoolean(RapleifyBrokerInstrumentation.KEY_HAS_PENDING, false)
            val awaiting = prefs.getBoolean(RapleifyBrokerInstrumentation.KEY_AWAITING_BROKER, false)

            if (hasPending) {
                val ok = prefs.getBoolean(RapleifyBrokerInstrumentation.RES_OK, false)
                val subId = prefs.getInt(RapleifyBrokerInstrumentation.RES_SUB_ID, -1)
                val mode = NetworkMode.fromKey(prefs.getString(RapleifyBrokerInstrumentation.RES_MODE, null))
                val msg = prefs.getString(RapleifyBrokerInstrumentation.RES_MESSAGE, null).orEmpty()
                val readBack = prefs.getString(RapleifyBrokerInstrumentation.RES_READBACK, null).orEmpty()
                val extraKeys = prefs.getString(RapleifyBrokerInstrumentation.RES_EXTRA_KEYS, null).orEmpty()
                val liveTelephony = prefs.getString(RapleifyBrokerInstrumentation.RES_LIVE_TELEPHONY, null).orEmpty()
                val suppressed = prefs.getBoolean(RapleifyBrokerInstrumentation.RES_SUPPRESSED, false)
                val ts = prefs.getLong(RapleifyBrokerInstrumentation.KEY_TS, System.currentTimeMillis())
                val hideLte = prefs.getBoolean("pending_hide_lte_plus", false)
                val hideOff = prefs.getBoolean("pending_hide_data_off", false)
                val carrierName = prefs.getString("pending_carrier_name", "").orEmpty()

                prefs.edit()
                    .putBoolean(RapleifyBrokerInstrumentation.KEY_HAS_PENDING, false)
                    .putBoolean(RapleifyBrokerInstrumentation.KEY_AWAITING_BROKER, false)
                    .apply()

                val combinedSummary = formatBrokerSummary(readBack, liveTelephony, extraKeys)
                val res = ApplyResult(
                    success = ok,
                    subscriptionId = subId,
                    appliedMode = mode,
                    methodUsed = OverridePath.BROKER_UIAUTOMATION,
                    message = msg,
                    readBackSummary = combinedSummary,
                    verifiedSuppression = if (mode == NetworkMode.ORIGINAL) null else suppressed,
                    timestampMillis = ts
                )
                return@withContext PendingBrokerResult(res, hideLte, hideOff, carrierName)
            }

            if (awaiting && shizukuManager.isBinderAuthorized()) {
                val log = ShizukuShellBridge.readBrokerLog()
                if (log.isNotBlank() && log.contains("EXIT=")) {
                    val subId = prefs.getInt(RapleifyBrokerInstrumentation.RES_SUB_ID, -1)
                    val mode = NetworkMode.fromKey(prefs.getString(RapleifyBrokerInstrumentation.RES_MODE, null))
                    val hideLte = prefs.getBoolean("pending_hide_lte_plus", false)
                    val hideOff = prefs.getBoolean("pending_hide_data_off", false)
                    val carrierName = prefs.getString("pending_carrier_name", "").orEmpty()
                    prefs.edit().putBoolean(RapleifyBrokerInstrumentation.KEY_AWAITING_BROKER, false).apply()
                    val parsed = parseBrokerOutput(log, subId, mode)
                    return@withContext PendingBrokerResult(parsed, hideLte, hideOff, carrierName)
                }
            }

            null
        }

    private fun parseBrokerOutput(raw: String, subId: Int, mode: NetworkMode): ApplyResult {
        val kv = mutableMapOf<String, String>()
        var code: Int? = null
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("INSTRUMENTATION_RESULT:")) {
                val pair = trimmed.removePrefix("INSTRUMENTATION_RESULT:").trim()
                val idx = pair.indexOf('=')
                if (idx > 0) kv[pair.substring(0, idx)] = pair.substring(idx + 1)
            } else if (trimmed.startsWith("INSTRUMENTATION_CODE:")) {
                code = trimmed.removePrefix("INSTRUMENTATION_CODE:").trim().toIntOrNull()
            }
        }

        val ok = kv[RapleifyBrokerInstrumentation.RES_OK]?.toBooleanStrictOrNull()
            ?: (code == -1)
        val msg = kv[RapleifyBrokerInstrumentation.RES_MESSAGE]
            ?: if (ok) "Applied via BrokerInstrumentation." else raw.take(360).replace('\n', ' ')
        val readBack = kv[RapleifyBrokerInstrumentation.RES_READBACK].orEmpty()
        val liveTelephony = kv[RapleifyBrokerInstrumentation.RES_LIVE_TELEPHONY].orEmpty()
        val extraKeys = kv[RapleifyBrokerInstrumentation.RES_EXTRA_KEYS].orEmpty()
        val suppressed = kv[RapleifyBrokerInstrumentation.RES_SUPPRESSED]?.toBooleanStrictOrNull()

        return ApplyResult(
            success = ok,
            subscriptionId = subId,
            appliedMode = mode,
            methodUsed = OverridePath.BROKER_UIAUTOMATION,
            message = msg,
            readBackSummary = formatBrokerSummary(readBack, liveTelephony, extraKeys),
            verifiedSuppression = if (mode == NetworkMode.ORIGINAL) null else suppressed
        )
    }

    private fun formatBrokerSummary(
        readBack: String,
        liveTelephony: String,
        extraKeys: String
    ): String? {
        val out = buildString {
            if (liveTelephony.isNotBlank()) {
                appendLine("=== LIVE TELEPHONY ===")
                appendLine(liveTelephony.replace(";;", "\n"))
            }
            if (readBack.isNotBlank()) {
                if (isNotEmpty()) appendLine()
                appendLine("=== CARRIER CONFIG READ-BACK ===")
                appendLine(readBack.replace(";;", "\n"))
            }
            if (extraKeys.isNotBlank()) {
                if (isNotEmpty()) appendLine()
                appendLine("=== VENDOR & NR KEYS ===")
                appendLine(extraKeys.replace(";;", "\n"))
            }
        }.trim()
        return out.ifBlank { null }
    }
}
