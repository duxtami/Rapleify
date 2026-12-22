package com.duxtami.rapleify.shizuku

import android.annotation.SuppressLint
import android.os.Build
import android.os.IBinder
import android.os.PersistableBundle
import com.duxtami.rapleify.BuildConfig
import com.duxtami.rapleify.carrier.CarrierConfigKeys
import com.duxtami.rapleify.carrier.RapleifyBrokerInstrumentation
import com.duxtami.rapleify.data.model.NetworkMode
import org.lsposed.hiddenapibypass.HiddenApiBypass
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.ShizukuRemoteProcess
import rikka.shizuku.SystemServiceHelper
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

data class ShellExecResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    val combined: String
        get() = buildString {
            if (stdout.isNotBlank()) append(stdout.trim())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(stderr.trim())
            }
        }
}

/**
 * Direct Shizuku shell & binder bridge that completely bypasses `Shizuku.bindUserService()` /
 * `ServiceStarter`.
 *
 * Why this is critical on Android 16 (API 36) / MediaTek devices such as Nothing Phone (2a) Plus:
 * Shizuku's `ServiceStarter` can crash with a `NullPointerException` inside
 * `android.app.LoadedApk.makeApplicationInner()` (upstream issues RikkaApps/Shizuku #1198, #2541,
 * #2633, #2871), leaving `UserService bound: No` even when Shizuku is running and authorized.
 * Calling `IShizukuService.newProcess()` (via `Shizuku.newProcess`) and `ShizukuBinderWrapper`
 * works directly inside `shizuku_server` (UID 2000) without triggering `LoadedApk`.
 */
object ShizukuShellBridge {

    const val BROKER_LOG_PATH = "/data/local/tmp/rapleify_broker.log"
    const val DIAG_LOG_PATH = "/data/local/tmp/rapleify_diag.log"

    private val allowedPropPrefixes = listOf(
        "ro.build.",
        "ro.product.",
        "ro.nothing.",
        "sys.boot_id",
        "ro.vendor.nothing.",
        "persist.sys.nothing."
    )

    @Volatile
    private var cachedNewProcessMethod: java.lang.reflect.Method? = null

    private fun resolveNewProcessMethod(): java.lang.reflect.Method? {
        cachedNewProcessMethod?.let { return it }
        return runCatching {
            val m = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            m.isAccessible = true
            cachedNewProcessMethod = m
            m
        }.getOrNull()
    }

    /** Executes a shell command under Shizuku's server identity (UID 2000 / 0) with env = null. */
    fun exec(cmd: Array<String>, timeoutSeconds: Long = 12L): ShellExecResult {
        val method = resolveNewProcessMethod()
            ?: return ShellExecResult(-10, "", "Shizuku.newProcess() method unavailable.")

        val process = try {
            // Passing env = null preserves BOOTCLASSPATH / ANDROID_ROOT required by `am` and `cmd`.
            method.invoke(null, cmd, null, null) as? ShizukuRemoteProcess
                ?: return ShellExecResult(-11, "", "Shizuku.newProcess() returned null.")
        } catch (t: Throwable) {
            val cause = t.cause ?: t
            return ShellExecResult(-12, "", "${cause.javaClass.simpleName}: ${cause.message}")
        }

        val outBuf = ByteArrayOutputStream()
        val errBuf = ByteArrayOutputStream()

        val outThread = Thread { drainStream(process.inputStream, outBuf) }.apply {
            isDaemon = true
            name = "rapleify-sh-out"
            start()
        }
        val errThread = Thread { drainStream(process.errorStream, errBuf) }.apply {
            isDaemon = true
            name = "rapleify-sh-err"
            start()
        }

        val exitCode = try {
            val finished = process.waitForTimeout(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                runCatching { process.destroy() }
                -1
            } else {
                process.exitValue()
            }
        } catch (t: Throwable) {
            runCatching { process.destroy() }
            -2
        }

        runCatching { outThread.join(1_000L) }
        runCatching { errThread.join(1_000L) }

        val stdout = outBuf.toString(Charsets.UTF_8.name())
        val stderr = errBuf.toString(Charsets.UTF_8.name())
        return ShellExecResult(exitCode, stdout, stderr)
    }

    /** Probes live command execution via `id -u` (returns 2000 for ADB shell, 0 for root). */
    fun probeShellUid(): Int? {
        val res = exec(arrayOf("id", "-u"), timeoutSeconds = 5L)
        if (res.exitCode != 0) return null
        return res.stdout.trim().toIntOrNull()
    }

    /**
     * Launches `RapleifyBrokerInstrumentation` detached inside `shizuku_server`'s shell context.
     *
     * Because `am instrument` force-stops `com.duxtami.rapleify` before running the instrumentation
     * class, detaching with `trap '' HUP` and a brief 250ms delay ensures our RPC returns cleanly
     * and the instrumentation + Activity relaunch run to completion without getting killed by a
     * broken pipe.
     */
    fun launchBrokerDetached(
        action: String,
        subIdsCsv: String,
        modeKey: String,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        clearFirst: Boolean = false,
        customCarrierName: String = ""
    ): ShellExecResult {
        val safeAction = when (action) {
            RapleifyBrokerInstrumentation.ACTION_RESTORE,
            RapleifyBrokerInstrumentation.ACTION_INSPECT -> action
            else -> RapleifyBrokerInstrumentation.ACTION_APPLY
        }
        val safeMode = modeKey.takeIf { m -> NetworkMode.entries.any { it.key == m } }
            ?: NetworkMode.ORIGINAL.key
        val safeSubIds = subIdsCsv.filter { it.isDigit() || it == ',' || it == '-' }
            .ifBlank { "-1" }
        val cleanName = customCarrierName.trim().take(CarrierConfigKeys.MAX_CARRIER_NAME_LENGTH)
        val carrierNameB64 = if (cleanName.isNotEmpty()) {
            android.util.Base64.encodeToString(
                cleanName.toByteArray(Charsets.UTF_8),
                android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING
            )
        } else {
            ""
        }

        val pkg = BuildConfig.APPLICATION_ID
        val script = buildString {
            append("rm -f ").append(BROKER_LOG_PATH).append("; ")
            append("(trap '' HUP; ")
            append("sleep 0.25; ")
            append("am instrument -w -r ")
            append("-e ").append(RapleifyBrokerInstrumentation.ARG_ACTION).append(' ').append(safeAction).append(' ')
            append("-e ").append(RapleifyBrokerInstrumentation.ARG_SUB_ID).append(' ').append(safeSubIds).append(' ')
            append("-e ").append(RapleifyBrokerInstrumentation.ARG_MODE).append(' ').append(safeMode).append(' ')
            append("-e ").append(RapleifyBrokerInstrumentation.ARG_HIDE_LTE_PLUS).append(' ').append(hideLtePlus).append(' ')
            append("-e ").append(RapleifyBrokerInstrumentation.ARG_HIDE_DATA_RAT_OFF).append(' ').append(hideDataRatWhenOff).append(' ')
            append("-e ").append(RapleifyBrokerInstrumentation.ARG_CLEAR_FIRST).append(' ').append(clearFirst).append(' ')
            if (carrierNameB64.isNotEmpty()) {
                append("-e ").append(RapleifyBrokerInstrumentation.ARG_CARRIER_NAME_B64).append(' ').append(carrierNameB64).append(' ')
            }
            append(pkg).append("/.carrier.RapleifyBrokerInstrumentation ")
            append("> ").append(BROKER_LOG_PATH).append(" 2>&1; ")
            append("RC=\$?; ")
            append("echo \"EXIT=\$RC\" >> ").append(BROKER_LOG_PATH).append("; ")
            append("sleep 0.4; ")
            append("am start -n ").append(pkg).append("/.MainActivity --activity-single-top >/dev/null 2>&1")
            append(") </dev/null >/dev/null 2>&1 &")
        }

        return exec(arrayOf("sh", "-c", script), timeoutSeconds = 5L)
    }

    /** Reads the raw stdout/stderr log left by the most recent detached broker invocation. */
    fun readBrokerLog(): String {
        val res = exec(arrayOf("cat", BROKER_LOG_PATH), timeoutSeconds = 5L)
        return if (res.exitCode == 0) res.stdout.trim() else ""
    }

    /**
     * Direct in-process `ICarrierConfigLoader.overrideConfig()` via `ShizukuBinderWrapper`.
     * Zero `UserService`, zero `LoadedApk`, zero app restart on pre-Oct-2025 builds.
     */
    @SuppressLint("PrivateApi")
    fun applyDirectViaBinderWrapper(
        subIds: List<Int>,
        isRestore: Boolean,
        mode: NetworkMode,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        clearFirst: Boolean = false,
        customCarrierName: String = ""
    ): Pair<Boolean, Triple<String, String, Boolean>> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { HiddenApiBypass.addHiddenApiExemptions("L") }
            }
            val rawBinder = SystemServiceHelper.getSystemService("carrier_config")
                ?: return false to Triple("carrier_config binder service unavailable.", "", false)
            val wrapped = ShizukuBinderWrapper(rawBinder)
            val stubClass = Class.forName("com.android.internal.telephony.ICarrierConfigLoader\$Stub")
            val loader = stubClass.getMethod("asInterface", IBinder::class.java).invoke(null, wrapped)
                ?: return false to Triple("Failed to wrap ICarrierConfigLoader proxy.", "", false)

            val spec = if (isRestore) {
                CarrierConfigKeys.buildSpec(NetworkMode.ORIGINAL, false, false, "")
            } else {
                CarrierConfigKeys.buildSpec(mode, hideLtePlus, hideDataRatWhenOff, customCarrierName)
            }
            val bundle = spec.toPersistableBundle()

            val m3 = runCatching {
                loader.javaClass.getMethod(
                    "overrideConfig",
                    Int::class.javaPrimitiveType,
                    PersistableBundle::class.java,
                    Boolean::class.javaPrimitiveType
                )
            }.getOrNull()
            val m2 = if (m3 == null) {
                loader.javaClass.getMethod(
                    "overrideConfig",
                    Int::class.javaPrimitiveType,
                    PersistableBundle::class.java
                )
            } else null

            for (subId in subIds) {
                if (m3 != null) {
                    if (clearFirst && !spec.isRestore) {
                        m3.invoke(loader, subId, null, false)
                        Thread.sleep(120L)
                    }
                    m3.invoke(loader, subId, bundle, false)
                } else {
                    if (clearFirst && !spec.isRestore) {
                        m2!!.invoke(loader, subId, null)
                        Thread.sleep(120L)
                    }
                    m2!!.invoke(loader, subId, bundle)
                }
            }

            Thread.sleep(500L)
            val primarySub = subIds.first()
            val snapshot = readConfigViaBinderWrapper(loader, primarySub)
            val suppressed = if (spec.isRestore) false else CarrierConfigKeys.verifySuppressionReadBack(snapshot)
            val summary = snapshot.entries.joinToString("\n") { (k, v) -> "$k=$v" }
            val msg = when {
                spec.isRestore -> "Restored default CarrierConfig via direct Shizuku binder."
                suppressed -> "Applied ${mode.title} via direct Shizuku binder (verified)."
                else -> "Override sent via direct Shizuku binder; verify read-back below."
            }
            true to Triple(msg, summary, suppressed)
        } catch (t: Throwable) {
            val cause = t.cause ?: t
            val msg = "${cause.javaClass.simpleName}: ${cause.message ?: "unknown error"}"
            false to Triple(msg, "", false)
        }
    }

    /** Reads CarrierConfig values in-process via `ShizukuBinderWrapper` (zero restart). */
    @SuppressLint("PrivateApi")
    fun readConfigMap(subId: Int): Map<String, String> {
        if (subId < 0) return emptyMap()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                HiddenApiBypass.addHiddenApiExemptions("L")
            }
            val rawBinder = SystemServiceHelper.getSystemService("carrier_config") ?: return emptyMap()
            val wrapped = ShizukuBinderWrapper(rawBinder)
            val stubClass = Class.forName("com.android.internal.telephony.ICarrierConfigLoader\$Stub")
            val loader = stubClass.getMethod("asInterface", IBinder::class.java).invoke(null, wrapped)
                ?: return emptyMap()
            readConfigViaBinderWrapper(loader, subId)
        }.getOrDefault(emptyMap())
    }

    private fun readConfigViaBinderWrapper(loader: Any, subId: Int): Map<String, String> {
        val bundle = runCatching {
            val methods = loader.javaClass.methods.filter { it.name == "getConfigForSubId" }
            val m3 = methods.firstOrNull { it.parameterTypes.size == 3 }
            val m2 = methods.firstOrNull { it.parameterTypes.size == 2 }
            val m1 = methods.firstOrNull { it.parameterTypes.size == 1 }
            when {
                m3 != null -> m3.invoke(loader, subId, "com.android.shell", null) as? PersistableBundle
                m2 != null -> m2.invoke(loader, subId, "com.android.shell") as? PersistableBundle
                m1 != null -> m1.invoke(loader, subId) as? PersistableBundle
                else -> null
            }
        }.getOrNull() ?: return emptyMap()

        val result = linkedMapOf<String, String>()
        for (key in CarrierConfigKeys.INSPECTED_KEYS) {
            result[key] = CarrierConfigKeys.formatConfigValue(bundle.get(key))
        }
        return result
    }

    fun getSafeProperty(key: String): String {
        val clean = key.trim()
        if (clean.isEmpty() || allowedPropPrefixes.none { clean.startsWith(it) }) return ""
        val res = exec(arrayOf("getprop", clean), timeoutSeconds = 5L)
        return if (res.exitCode == 0) res.stdout.trim() else ""
    }

    fun collectDiagnosticsRaw(subId: Int, allSubIds: List<Int> = emptyList()): String {
        val uid = probeShellUid()
        val sb = StringBuilder()
        sb.appendLine("UID=${uid ?: "?"}")
        sb.appendLine("CHANNEL=ShizukuShellBridge (newProcess + ShizukuBinderWrapper)")

        val props = listOf(
            "ro.product.manufacturer",
            "ro.product.model",
            "ro.product.device",
            "ro.build.display.id",
            "ro.build.version.release",
            "ro.build.version.sdk",
            "ro.build.version.security_patch",
            "ro.build.nothing.version",
            "ro.nothing.version.id"
        )
        for (prop in props) {
            val v = getSafeProperty(prop)
            if (v.isNotEmpty()) sb.appendLine("PROP:$prop=$v")
        }

        val iconBlacklist = exec(arrayOf("settings", "get", "secure", "icon_blacklist"), timeoutSeconds = 5L)
        if (iconBlacklist.exitCode == 0) {
            sb.appendLine("ICON_BLACKLIST=${iconBlacklist.stdout.trim()}")
        }

        val hasCcSvc = runCatching { SystemServiceHelper.getSystemService("carrier_config") != null }
            .getOrDefault(false)
        sb.appendLine("CARRIER_CONFIG_SERVICE=$hasCcSvc")

        val targets = allSubIds.filter { it >= 0 }.distinct()
            .ifEmpty { if (subId >= 0) listOf(subId) else emptyList() }

        if (hasCcSvc && targets.isNotEmpty()) {
            for (targetSub in targets) {
                if (targets.size > 1) sb.appendLine("--- SUB $targetSub ---")
                val cfg = readConfigMap(targetSub)
                cfg.forEach { (k, v) -> sb.appendLine("CFG:$k=$v") }

                val extraCfg = readMatchingConfigKeys(targetSub)
                if (extraCfg.isNotEmpty()) {
                    sb.appendLine("MATCHED_VENDOR_AND_NR_KEYS (${extraCfg.size}):")
                    extraCfg.forEach { (k, v) -> sb.appendLine("ALLCFG:$k=$v") }
                }
            }
        }

        // Sanitized live TelephonyDisplayInfo / CarrierAggregation snapshot (no PII/cell IDs).
        val telDump = exec(arrayOf("dumpsys", "telephony.registry"), timeoutSeconds = 6L)
        if (telDump.exitCode == 0 && telDump.stdout.isNotBlank()) {
            val interesting = telDump.stdout.lineSequence()
                .map { it.trim() }
                .filter { line ->
                    line.contains("mTelephonyDisplayInfo", ignoreCase = true) ||
                        line.contains("overrideNetworkType", ignoreCase = true) ||
                        line.contains("mDataConnectionState", ignoreCase = true) ||
                        line.contains("mIsUsingCarrierAggregation", ignoreCase = true) ||
                        line.contains("mNrFrequencyRange", ignoreCase = true) ||
                        line.contains("mRilDataRadioTechnology", ignoreCase = true) ||
                        line.contains("nrState=", ignoreCase = true) ||
                        line.startsWith("Phone Id=", ignoreCase = true)
                }
                .filter { line ->
                    val l = line.lowercase()
                    !l.contains("imsi") && !l.contains("imei") && !l.contains("iccid") &&
                        !l.contains("cellidentity") && !l.contains("location") && !l.contains("number")
                }
                .take(60)
                .toList()
            if (interesting.isNotEmpty()) {
                sb.appendLine("TELEPHONY_REGISTRY:")
                interesting.forEach { sb.appendLine("TEL:$it") }
            }
        }

        // Sanitized CarrierConfig override dump (shows whether overrides are actually held).
        val ccDump = exec(arrayOf("dumpsys", "carrier_config"), timeoutSeconds = 6L)
        if (ccDump.exitCode == 0 && ccDump.stdout.isNotBlank()) {
            val ccLines = ccDump.stdout.lineSequence()
                .map { it.trim() }
                .filter { line ->
                    val l = line.lowercase()
                    l.startsWith("phone ") ||
                        l.contains("moverrideconfigs") ||
                        l.contains("5g_icon") ||
                        l.contains("nr_advanced") ||
                        l.contains("hide_lte_plus") ||
                        l.contains("lte_plus") ||
                        l.contains("always_show_data_rat") ||
                        l.contains("5g_plus") ||
                        l.contains("show_5g") ||
                        l.contains("slice") ||
                        l.contains("mtk_") ||
                        l.contains("nt_") ||
                        l.contains("nothing")
                }
                .filter { line ->
                    val l = line.lowercase()
                    !l.contains("imsi") && !l.contains("imei") && !l.contains("iccid") && !l.contains("spn")
                }
                .take(100)
                .toList()
            if (ccLines.isNotEmpty()) {
                sb.appendLine("CARRIER_CONFIG_DUMP:")
                ccLines.forEach { sb.appendLine("CCDUMP:$it") }
            }
        }

        val overlayRes = exec(arrayOf("cmd", "overlay", "list", "com.android.systemui"), timeoutSeconds = 6L)
        overlayRes.stdout.lineSequence()
            .filter { it.isNotBlank() }
            .take(25)
            .forEach { sb.appendLine("OVERLAY:${it.trim()}") }

        val lastLog = readBrokerLog()
        if (lastLog.isNotBlank()) {
            sb.appendLine("LAST_BROKER_LOG:")
            sb.appendLine(lastLog.take(6000))
        }
        val report = sb.toString().take(60_000)
        runCatching {
            val encoded = android.util.Base64.encodeToString(
                report.toByteArray(Charsets.UTF_8),
                android.util.Base64.NO_WRAP
            )
            exec(
                arrayOf(
                    "sh", "-c",
                    "echo '$encoded' | base64 -d > $DIAG_LOG_PATH && chmod 644 $DIAG_LOG_PATH"
                ),
                timeoutSeconds = 5L
            )
        }
        return report
    }

    @SuppressLint("PrivateApi")
    private fun readMatchingConfigKeys(subId: Int): Map<String, String> {
        if (subId < 0) return emptyMap()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                HiddenApiBypass.addHiddenApiExemptions("L")
            }
            val rawBinder = SystemServiceHelper.getSystemService("carrier_config") ?: return emptyMap()
            val wrapped = ShizukuBinderWrapper(rawBinder)
            val stubClass = Class.forName("com.android.internal.telephony.ICarrierConfigLoader\$Stub")
            val loader = stubClass.getMethod("asInterface", IBinder::class.java).invoke(null, wrapped)
                ?: return emptyMap()
            val bundle = fetchRawBundleViaLoader(loader, subId) ?: return emptyMap()
            val out = linkedMapOf<String, String>()
            bundle.keySet()
                .filter { it !in CarrierConfigKeys.INSPECTED_KEYS && CarrierConfigKeys.isSafeDiagnosticKey(it) }
                .sorted()
                .take(150)
                .forEach { key ->
                    val formatted = when (val value = bundle.get(key)) {
                        null -> "<null>"
                        is IntArray -> value.joinToString(prefix = "[", postfix = "]")
                        is Array<*> -> value.joinToString(prefix = "[", postfix = "]")
                        else -> value.toString()
                    }.replace('\n', ' ').take(120)
                    out[key] = formatted
                }
            out
        }.getOrDefault(emptyMap())
    }

    private fun fetchRawBundleViaLoader(loader: Any, subId: Int): PersistableBundle? = runCatching {
        val methods = loader.javaClass.methods.filter { it.name == "getConfigForSubId" }
        val m3 = methods.firstOrNull { it.parameterTypes.size == 3 }
        val m2 = methods.firstOrNull { it.parameterTypes.size == 2 }
        val m1 = methods.firstOrNull { it.parameterTypes.size == 1 }
        when {
            m3 != null -> m3.invoke(loader, subId, "com.android.shell", null) as? PersistableBundle
            m2 != null -> m2.invoke(loader, subId, "com.android.shell") as? PersistableBundle
            m1 != null -> m1.invoke(loader, subId) as? PersistableBundle
            else -> null
        }
    }.getOrNull()

    private fun drainStream(stream: InputStream?, out: ByteArrayOutputStream) {
        if (stream == null) return
        try {
            stream.use { input ->
                val buffer = ByteArray(4096)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    if (out.size() < 256 * 1024) {
                        out.write(buffer, 0, read)
                    }
                }
            }
        } catch (_: Throwable) {
            // Prevent daemon reader thread crash from propagating.
        }
    }
}
