package com.duxtami.rapleify.carrier

import android.app.Activity
import android.app.Instrumentation
import android.app.UiAutomation
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.telephony.CarrierConfigManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.annotation.Keep
import com.duxtami.rapleify.data.model.NetworkMode
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Method

/**
 * Self-targeted Instrumentation launched by Shizuku (`ShizukuShellBridge` or `RapleifyUserService`)
 * via `am instrument -w -r`.
 *
 * Supports targeting either a single subscription ID (`"2"`) or multiple comma-separated IDs
 * (`"1,2"`) so Dual-SIM devices can update both SIMs in a single pass.
 *
 * Safety:
 * - Always calls `overrideConfig(..., persistent = false)` (in-memory only, reverts on reboot).
 * - Never writes signal-strength threshold keys or modifies SystemUI packages/overlays.
 * - Drops shell permission identity in `finally`.
 * - Commits the verified apply/read-back result synchronously to `rapleify_broker_result`.
 */
@Keep
class RapleifyBrokerInstrumentation : Instrumentation() {

    private var args: Bundle = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        args = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        val result = Bundle()
        var uiAutomation: UiAutomation? = null
        var adopted = false

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { HiddenApiBypass.addHiddenApiExemptions("L") }
            }

            val action = args.getString(ARG_ACTION) ?: ACTION_APPLY
            val rawSubIds = args.getString(ARG_SUB_ID).orEmpty()
            val modeKey = args.getString(ARG_MODE) ?: NetworkMode.ORIGINAL.key
            val hideLtePlus = args.getString(ARG_HIDE_LTE_PLUS)?.toBooleanStrictOrNull() ?: false
            val hideDataRatWhenOff =
                args.getString(ARG_HIDE_DATA_RAT_OFF)?.toBooleanStrictOrNull() ?: false
            val clearFirst = args.getString(ARG_CLEAR_FIRST)?.toBooleanStrictOrNull() ?: false
            val customCarrierName = args.getString(ARG_CARRIER_NAME_B64)
                ?.takeIf { it.isNotBlank() }
                ?.let { encoded ->
                    runCatching {
                        String(
                            android.util.Base64.decode(
                                encoded,
                                android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING
                            ),
                            Charsets.UTF_8
                        )
                    }.getOrDefault("")
                }
                .orEmpty()
                .trim()
                .take(CarrierConfigKeys.MAX_CARRIER_NAME_LENGTH)

            val ctx = targetContext ?: context
            val subIds = parseSubIds(rawSubIds)

            if (subIds.isEmpty()) {
                finishWithResult(
                    ok = false,
                    subId = -1,
                    modeKey = modeKey,
                    action = action,
                    message = "No active cellular subscription ID found.",
                    readBack = "",
                    suppressed = false,
                    result = result,
                    ctx = ctx
                )
                return
            }

            uiAutomation = connectUiAutomationWithRetries()
            if (uiAutomation == null) {
                finishWithResult(
                    ok = false,
                    subId = subIds.first(),
                    modeKey = modeKey,
                    action = action,
                    message = "UiAutomation connection unavailable. Check Shizuku status.",
                    readBack = "",
                    suppressed = false,
                    result = result,
                    ctx = ctx
                )
                return
            }

            adopted = adoptCarrierPermissions(uiAutomation)
            val ccm = ctx.getSystemService(CarrierConfigManager::class.java)
            if (ccm == null) {
                finishWithResult(
                    ok = false,
                    subId = subIds.first(),
                    modeKey = modeKey,
                    action = action,
                    message = "CarrierConfigManager system service is unavailable on this device.",
                    readBack = "",
                    suppressed = false,
                    result = result,
                    ctx = ctx
                )
                return
            }

            val subLabel = if (subIds.size > 1) "SIMs ${subIds.joinToString(",")}" else "sub ${subIds.first()}"

            when (action) {
                ACTION_INSPECT -> {
                    val snapshots = subIds.map { it to readBackConfig(ccm, it) }
                    val encoded = encodeMultiSnapshot(snapshots)
                    val suppressed = CarrierConfigKeys.verifySuppressionReadBack(snapshots.first().second)
                    val extra = scanExtraVendorKeysMulti(ccm, subIds)
                    val liveSummary = readLiveTelephonySummary(ctx, subIds)
                    result.putString(RES_EXTRA_KEYS, extra)
                    result.putString(RES_LIVE_TELEPHONY, liveSummary)
                    finishWithResult(
                        ok = true,
                        subId = subIds.first(),
                        modeKey = modeKey,
                        action = action,
                        message = "Read active CarrierConfig for $subLabel.",
                        readBack = encoded,
                        suppressed = suppressed,
                        result = result,
                        ctx = ctx,
                        extraKeys = extra,
                        liveTelephony = liveSummary
                    )
                }

                ACTION_RESTORE -> {
                    for (subId in subIds) {
                        invokeOverrideConfig(ccm, subId, null)
                    }
                    Thread.sleep(750L)
                    val snapshots = subIds.map { it to readBackConfig(ccm, it) }
                    val encoded = encodeMultiSnapshot(snapshots)
                    val extra = scanExtraVendorKeysMulti(ccm, subIds)
                    val liveSummary = readLiveTelephonySummary(ctx, subIds)
                    result.putString(RES_EXTRA_KEYS, extra)
                    result.putString(RES_LIVE_TELEPHONY, liveSummary)
                    finishWithResult(
                        ok = true,
                        subId = subIds.first(),
                        modeKey = NetworkMode.ORIGINAL.key,
                        action = action,
                        message = "Restored default carrier configuration for $subLabel.",
                        readBack = encoded,
                        suppressed = false,
                        result = result,
                        ctx = ctx,
                        extraKeys = extra,
                        liveTelephony = liveSummary
                    )
                }

                else -> {
                    val mode = NetworkMode.fromKey(modeKey)
                    val spec = CarrierConfigKeys.buildSpec(
                        mode = mode,
                        hideLtePlus = hideLtePlus,
                        hideDataRatWhenOff = hideDataRatWhenOff,
                        customCarrierName = customCarrierName
                    )
                    val bundle = spec.toPersistableBundle()
                    // AOSP CarrierConfigLoader.overrideConfig() MERGES non-null bundles via putAll().
                    // Clear stale overrides first when toggling options off or switching modes down.
                    if (clearFirst && !spec.isRestore) {
                        for (subId in subIds) {
                            invokeOverrideConfig(ccm, subId, null)
                        }
                        Thread.sleep(150L)
                    }
                    for (subId in subIds) {
                        invokeOverrideConfig(ccm, subId, bundle)
                    }
                    Thread.sleep(750L)

                    val snapshots = subIds.map { it to readBackConfig(ccm, it) }
                    val allVerified = if (spec.isRestore) {
                        false
                    } else if (mode == NetworkMode.HIDE_PLUS || mode == NetworkMode.STRICT_NR) {
                        snapshots.all { (_, snap) -> CarrierConfigKeys.verifySuppressionReadBack(snap) }
                    } else {
                        true
                    }
                    val combinedReadBack = encodeMultiSnapshot(snapshots)
                    val extra = scanExtraVendorKeysMulti(ccm, subIds)
                    val liveSummary = readLiveTelephonySummary(ctx, subIds)
                    result.putString(RES_EXTRA_KEYS, extra)
                    result.putString(RES_LIVE_TELEPHONY, liveSummary)

                    val message = when {
                        spec.isRestore -> "Restored default carrier configuration for $subLabel."
                        mode == NetworkMode.HIDE_PLUS || mode == NetworkMode.STRICT_NR -> {
                            if (allVerified) {
                                if (customCarrierName.isNotEmpty()) {
                                    "Applied ${mode.title} + carrier name \"$customCarrierName\" to $subLabel."
                                } else {
                                    "Applied ${mode.title} to $subLabel (CarrierConfig keys verified). If 5G+/5G++ stays on the status bar, tap this log to share diagnostics or run Read-only diagnostics in Shizuku."
                                }
                            } else {
                                "Override sent to $subLabel, but Telephony read-back did not confirm all NR Advanced keys on this ROM."
                            }
                        }
                        customCarrierName.isNotEmpty() -> "Applied carrier name \"$customCarrierName\" to $subLabel."
                        else -> "Applied CarrierConfig overrides for $subLabel."
                    }
                    finishWithResult(
                        ok = true,
                        subId = subIds.first(),
                        modeKey = mode.key,
                        action = action,
                        message = message,
                        readBack = combinedReadBack,
                        suppressed = allVerified,
                        result = result,
                        ctx = ctx,
                        extraKeys = extra,
                        liveTelephony = liveSummary
                    )
                }
            }
        } catch (t: Throwable) {
            val detail = buildString {
                append(t.javaClass.simpleName)
                t.cause?.let { append(" -> ").append(it.javaClass.simpleName) }
                append(": ")
                append(t.cause?.message ?: t.message ?: "unknown error")
            }.replace('\n', ' ')
            finishWithResult(
                ok = false,
                subId = -1,
                modeKey = args.getString(ARG_MODE) ?: NetworkMode.ORIGINAL.key,
                action = args.getString(ARG_ACTION) ?: ACTION_APPLY,
                message = detail,
                readBack = "",
                suppressed = false,
                result = result,
                ctx = targetContext ?: context
            )
        } finally {
            if (adopted && uiAutomation != null) {
                runCatching { uiAutomation.dropShellPermissionIdentity() }
            }
        }
    }

    private fun parseSubIds(raw: String): List<Int> {
        val parsed = raw.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it >= 0 && it != SubscriptionManager.INVALID_SUBSCRIPTION_ID }
            .distinct()
        if (parsed.isNotEmpty()) return parsed
        val fallback = runCatching { SubscriptionManager.getDefaultDataSubscriptionId() }
            .getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        return if (fallback >= 0) listOf(fallback) else emptyList()
    }

    private fun connectUiAutomationWithRetries(): UiAutomation? {
        repeat(5) { attempt ->
            val uia = runCatching { uiAutomation }.getOrNull()
            if (uia != null) return uia
            if (attempt < 4) {
                runCatching { Thread.sleep(400L) }
            }
        }
        return null
    }

    private fun adoptCarrierPermissions(uiAutomation: UiAutomation): Boolean {
        return try {
            uiAutomation.adoptShellPermissionIdentity(
                "android.permission.MODIFY_PHONE_STATE",
                "android.permission.READ_PRIVILEGED_PHONE_STATE"
            )
            true
        } catch (_: SecurityException) {
            uiAutomation.adoptShellPermissionIdentity()
            true
        }
    }

    private fun invokeOverrideConfig(
        ccm: CarrierConfigManager,
        subId: Int,
        bundle: PersistableBundle?
    ) {
        val clazz = ccm.javaClass
        val method3: Method? = runCatching {
            clazz.getMethod(
                "overrideConfig",
                Int::class.javaPrimitiveType,
                PersistableBundle::class.java,
                Boolean::class.javaPrimitiveType
            )
        }.getOrNull()

        if (method3 != null) {
            // persistent = false guarantees in-memory safety and clean revert on reboot.
            method3.invoke(ccm, subId, bundle, false)
            return
        }

        val method2 = clazz.getMethod(
            "overrideConfig",
            Int::class.javaPrimitiveType,
            PersistableBundle::class.java
        )
        method2.invoke(ccm, subId, bundle)
    }

    @Suppress("DEPRECATION")
    private fun readBackConfig(ccm: CarrierConfigManager, subId: Int): Map<String, String> {
        val bundle = runCatching { ccm.getConfigForSubId(subId) }.getOrNull() ?: return emptyMap()
        val out = linkedMapOf<String, String>()
        for (key in CarrierConfigKeys.INSPECTED_KEYS) {
            out[key] = CarrierConfigKeys.formatConfigValue(bundle.get(key))
        }
        return out
    }

    private fun encodeSnapshot(snapshot: Map<String, String>): String =
        snapshot.entries.joinToString(separator = ";;") { (k, v) ->
            "$k=${v.replace(";;", " ").replace('\n', ' ')}"
        }

    private fun encodeMultiSnapshot(snapshots: List<Pair<Int, Map<String, String>>>): String =
        if (snapshots.size == 1) {
            encodeSnapshot(snapshots.first().second)
        } else {
            snapshots.joinToString(";;") { (id, snap) ->
                "[sub $id];;" + encodeSnapshot(snap)
            }
        }

    private fun scanExtraVendorKeysMulti(ccm: CarrierConfigManager, subIds: List<Int>): String {
        return subIds.joinToString(";;") { subId ->
            val keys = scanExtraVendorKeys(ccm, subId)
            if (subIds.size == 1) keys else "[sub $subId];;$keys"
        }
    }

    @Suppress("DEPRECATION")
    private fun scanExtraVendorKeys(ccm: CarrierConfigManager, subId: Int): String {
        val bundle = runCatching { ccm.getConfigForSubId(subId) }.getOrNull() ?: return ""
        val extras = bundle.keySet()
            .filter { it !in CarrierConfigKeys.INSPECTED_KEYS && CarrierConfigKeys.isSafeDiagnosticKey(it) }
            .sorted()
            .take(150)
        return extras.joinToString(";;") { key ->
            val formatted = when (val value = bundle.get(key)) {
                null -> "<null>"
                is IntArray -> value.joinToString(prefix = "[", postfix = "]")
                is Array<*> -> value.joinToString(prefix = "[", postfix = "]")
                else -> value.toString()
            }.replace(";;", " ").replace('\n', ' ').take(100)
            "$key=$formatted"
        }
    }

    @Suppress("DEPRECATION")
    private fun readLiveTelephonySummary(ctx: Context?, subIds: List<Int>): String {
        val baseTm = ctx?.getSystemService(TelephonyManager::class.java) ?: return ""
        return subIds.joinToString(";;") { subId ->
            runCatching {
                val tm = baseTm.createForSubscriptionId(subId)
                val netType = tm.dataNetworkType
                val roaming = tm.isNetworkRoaming
                val dataEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching { tm.isDataEnabled }.getOrNull()
                } else null
                val ssSummary = runCatching {
                    val ss = tm.serviceState?.toString().orEmpty()
                    val nrState = Regex("nrState=([A-Z_0-9]+)").find(ss)?.groupValues?.get(1)
                    val nrFreq = Regex("nrFrequencyRange=([A-Z_0-9]+)").find(ss)?.groupValues?.get(1)
                    val ca = Regex("mIsUsingCarrierAggregation=(true|false)").find(ss)?.groupValues?.get(1)
                    val rilRat = Regex("mRilDataRadioTechnology=([^,}\\s]+)").find(ss)?.groupValues?.get(1)
                    val drs = Regex("mDataRegState=([^,}\\s]+)").find(ss)?.groupValues?.get(1)
                    buildList {
                        nrState?.let { add("nrState=$it") }
                        nrFreq?.let { add("nrFreq=$it") }
                        ca?.let { add("isCA=$it") }
                        rilRat?.let { add("rilRat=$it") }
                        drs?.let { add("dataReg=$it") }
                    }.joinToString(",")
                }.getOrDefault("")
                if (ssSummary.isNotBlank()) {
                    "sub=$subId,dataNetType=$netType,roaming=$roaming,dataEnabled=$dataEnabled,$ssSummary"
                } else {
                    "sub=$subId,dataNetType=$netType,roaming=$roaming,dataEnabled=$dataEnabled"
                }
            }.getOrDefault("sub=$subId,error=unavailable")
        }
    }

    private fun finishWithResult(
        ok: Boolean,
        subId: Int,
        modeKey: String,
        action: String,
        message: String,
        readBack: String,
        suppressed: Boolean,
        result: Bundle,
        ctx: Context?,
        extraKeys: String = "",
        liveTelephony: String = ""
    ) {
        val cleanMsg = message.replace('\n', ' ').replace('\r', ' ')
        result.putString(RES_OK, ok.toString())
        result.putString(RES_SUB_ID, subId.toString())
        result.putString(RES_MODE, modeKey)
        result.putString(RES_ACTION, action)
        result.putString(RES_MESSAGE, cleanMsg)
        result.putString(RES_READBACK, readBack)
        result.putString(RES_SUPPRESSED, suppressed.toString())
        result.putString(RES_SDK, Build.VERSION.SDK_INT.toString())

        ctx?.let {
            runCatching {
                it.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putBoolean(KEY_HAS_PENDING, true)
                    .putBoolean(KEY_AWAITING_BROKER, false)
                    .putBoolean(RES_OK, ok)
                    .putInt(RES_SUB_ID, subId)
                    .putString(RES_MODE, modeKey)
                    .putString(RES_ACTION, action)
                    .putString(RES_MESSAGE, cleanMsg)
                    .putString(RES_READBACK, readBack)
                    .putString(RES_EXTRA_KEYS, extraKeys)
                    .putString(RES_LIVE_TELEPHONY, liveTelephony)
                    .putBoolean(RES_SUPPRESSED, suppressed)
                    .putLong(KEY_TS, System.currentTimeMillis())
                    .commit()
            }
        }

        finish(if (ok) Activity.RESULT_OK else Activity.RESULT_CANCELED, result)
    }

    companion object {
        const val ARG_ACTION = "action"
        const val ARG_SUB_ID = "subId"
        const val ARG_MODE = "mode"
        const val ARG_HIDE_LTE_PLUS = "hideLtePlus"
        const val ARG_HIDE_DATA_RAT_OFF = "hideDataRatWhenOff"
        const val ARG_CLEAR_FIRST = "clearFirst"
        const val ARG_CARRIER_NAME_B64 = "carrierNameB64"

        const val ACTION_APPLY = "apply"
        const val ACTION_RESTORE = "restore"
        const val ACTION_INSPECT = "inspect"

        const val RES_OK = "ok"
        const val RES_SUB_ID = "subId"
        const val RES_MODE = "mode"
        const val RES_ACTION = "action"
        const val RES_MESSAGE = "message"
        const val RES_READBACK = "readBack"
        const val RES_SUPPRESSED = "suppressed"
        const val RES_SDK = "sdk"
        const val RES_EXTRA_KEYS = "extraKeys"
        const val RES_LIVE_TELEPHONY = "liveTelephony"

        const val PREFS_NAME = "rapleify_broker_result"
        const val KEY_HAS_PENDING = "has_pending"
        const val KEY_AWAITING_BROKER = "awaiting_broker"
        const val KEY_TS = "timestamp"
    }
}
