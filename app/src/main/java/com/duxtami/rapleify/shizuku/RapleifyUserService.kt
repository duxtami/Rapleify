package com.duxtami.rapleify.shizuku

import android.annotation.SuppressLint
import android.os.Build
import android.os.IBinder
import android.os.PersistableBundle
import android.os.Process
import androidx.annotation.Keep
import com.duxtami.rapleify.BuildConfig
import com.duxtami.rapleify.carrier.CarrierConfigKeys
import com.duxtami.rapleify.carrier.RapleifyBrokerInstrumentation
import com.duxtami.rapleify.data.model.NetworkMode
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Privileged service executed by Shizuku inside an isolated `app_process` under the shell identity
 * (UID 2000, or UID 0 if the user intentionally started Shizuku with root).
 */
@Keep
class RapleifyUserService @Keep constructor() : IRapleifyUserService.Stub() {

    private val allowedPropPrefixes = listOf(
        "ro.build.",
        "ro.product.",
        "ro.nothing.",
        "sys.boot_id",
        "ro.vendor.nothing.",
        "persist.sys.nothing."
    )

    override fun destroy() {
        exitProcess(0)
    }

    override fun getServiceUid(): Int = Process.myUid()

    override fun runBrokerInstrumentation(
        action: String?,
        subId: Int,
        modeKey: String?,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        clearFirst: Boolean
    ): String {
        val safeAction = when (action) {
            RapleifyBrokerInstrumentation.ACTION_RESTORE,
            RapleifyBrokerInstrumentation.ACTION_INSPECT -> action
            else -> RapleifyBrokerInstrumentation.ACTION_APPLY
        }
        val safeMode = modeKey?.takeIf { m -> NetworkMode.entries.any { it.key == m } }
            ?: NetworkMode.ORIGINAL.key

        val cmd = listOf(
            "am", "instrument", "-w", "-r",
            "-e", RapleifyBrokerInstrumentation.ARG_ACTION, safeAction,
            "-e", RapleifyBrokerInstrumentation.ARG_SUB_ID, subId.toString(),
            "-e", RapleifyBrokerInstrumentation.ARG_MODE, safeMode,
            "-e", RapleifyBrokerInstrumentation.ARG_HIDE_LTE_PLUS, hideLtePlus.toString(),
            "-e", RapleifyBrokerInstrumentation.ARG_HIDE_DATA_RAT_OFF, hideDataRatWhenOff.toString(),
            "-e", RapleifyBrokerInstrumentation.ARG_CLEAR_FIRST, clearFirst.toString(),
            "${BuildConfig.APPLICATION_ID}/.carrier.RapleifyBrokerInstrumentation"
        )
        val output = execCommand(cmd, timeoutSeconds = 18L)
        if (safeAction == RapleifyBrokerInstrumentation.ACTION_APPLY ||
            safeAction == RapleifyBrokerInstrumentation.ACTION_RESTORE
        ) {
            runCatching {
                execCommand(
                    listOf(
                        "am", "start",
                        "-n", "${BuildConfig.APPLICATION_ID}/.MainActivity",
                        "--activity-single-top"
                    ),
                    timeoutSeconds = 4L
                )
            }
        }
        return output
    }

    @SuppressLint("PrivateApi")
    override fun applyDirectCarrierConfig(
        subId: Int,
        isRestore: Boolean,
        modeKey: String?,
        hideLtePlus: Boolean,
        hideDataRatWhenOff: Boolean,
        clearFirst: Boolean
    ): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { HiddenApiBypass.addHiddenApiExemptions("L") }
            }

            val smClass = Class.forName("android.os.ServiceManager")
            val getService = smClass.getMethod("getService", String::class.java)
            val binder = getService.invoke(null, "carrier_config") as? IBinder
                ?: return "OK=false;;MESSAGE=carrier_config binder service unavailable;;READBACK=;;SUPPRESSED=false"

            val stubClass = Class.forName("com.android.internal.telephony.ICarrierConfigLoader\$Stub")
            val asInterface = stubClass.getMethod("asInterface", IBinder::class.java)
            val loader = asInterface.invoke(null, binder)
                ?: return "OK=false;;MESSAGE=Failed to bind ICarrierConfigLoader proxy;;READBACK=;;SUPPRESSED=false"

            val mode = if (isRestore) NetworkMode.ORIGINAL else NetworkMode.fromKey(modeKey)
            val spec = if (isRestore) {
                CarrierConfigKeys.buildSpec(NetworkMode.ORIGINAL, false, false)
            } else {
                CarrierConfigKeys.buildSpec(mode, hideLtePlus, hideDataRatWhenOff)
            }
            val bundle: PersistableBundle? = spec.toPersistableBundle()

            val m3 = runCatching {
                loader.javaClass.getMethod(
                    "overrideConfig",
                    Int::class.javaPrimitiveType,
                    PersistableBundle::class.java,
                    Boolean::class.javaPrimitiveType
                )
            }.getOrNull()

            if (m3 != null) {
                if (clearFirst && !spec.isRestore) {
                    m3.invoke(loader, subId, null, false)
                    Thread.sleep(120L)
                }
                m3.invoke(loader, subId, bundle, false)
            } else {
                val m2 = loader.javaClass.getMethod(
                    "overrideConfig",
                    Int::class.javaPrimitiveType,
                    PersistableBundle::class.java
                )
                if (clearFirst && !spec.isRestore) {
                    m2.invoke(loader, subId, null)
                    Thread.sleep(120L)
                }
                m2.invoke(loader, subId, bundle)
            }

            Thread.sleep(500L)
            val snapshot = readBackViaLoader(loader, subId)
            val suppressed = if (spec.isRestore) false else CarrierConfigKeys.verifySuppressionReadBack(snapshot)
            val encodedSnapshot = snapshot.entries.joinToString("||") { (k, v) -> "$k=$v" }

            val msg = when {
                spec.isRestore -> "Restored default CarrierConfig via direct shell path."
                suppressed -> "Applied ${mode.title} via direct shell path (verified)."
                else -> "Override sent via direct shell path; verify read-back below."
            }
            "OK=true;;MESSAGE=$msg;;READBACK=$encodedSnapshot;;SUPPRESSED=$suppressed"
        } catch (t: Throwable) {
            val cause = t.cause ?: t
            val detail = "${cause.javaClass.simpleName}: ${cause.message ?: "unknown error"}"
                .replace('\n', ' ')
                .replace(";;", " ")
            "OK=false;;MESSAGE=$detail;;READBACK=;;SUPPRESSED=false"
        }
    }

    private fun readBackViaLoader(loader: Any, subId: Int): Map<String, String> {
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
            result[key] = when (val value = bundle.get(key)) {
                null -> "<default/unset>"
                is IntArray -> value.joinToString(prefix = "[", postfix = "]")
                else -> value.toString()
            }
        }
        return result
    }

    override fun getSystemProperty(key: String?): String {
        val clean = key?.trim().orEmpty()
        if (clean.isEmpty() || allowedPropPrefixes.none { clean.startsWith(it) }) return ""
        val out = execCommand(listOf("getprop", clean), timeoutSeconds = 5L)
        return out.substringAfter('\n').trim()
    }

    @SuppressLint("PrivateApi")
    override fun collectReadOnlyDiagnostics(subId: Int): String {
        val sb = StringBuilder()
        sb.appendLine("UID=${Process.myUid()}")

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
            val valOut = getSystemProperty(prop)
            if (valOut.isNotEmpty()) {
                sb.appendLine("PROP:$prop=$valOut")
            }
        }

        val serviceCheck = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                HiddenApiBypass.addHiddenApiExemptions("L")
            }
            val sm = Class.forName("android.os.ServiceManager")
            val svc = sm.getMethod("getService", String::class.java).invoke(null, "carrier_config")
            svc != null
        }.getOrDefault(false)
        sb.appendLine("CARRIER_CONFIG_SERVICE=$serviceCheck")

        if (serviceCheck && subId >= 0) {
            runCatching {
                val sm = Class.forName("android.os.ServiceManager")
                val binder = sm.getMethod("getService", String::class.java)
                    .invoke(null, "carrier_config") as? IBinder
                if (binder != null) {
                    val stub = Class.forName("com.android.internal.telephony.ICarrierConfigLoader\$Stub")
                    val loader = stub.getMethod("asInterface", IBinder::class.java).invoke(null, binder)
                    if (loader != null) {
                        val cfg = readBackViaLoader(loader, subId)
                        cfg.forEach { (k, v) -> sb.appendLine("CFG:$k=$v") }
                    }
                }
            }
        }

        // Read-only SystemUI overlay check so users can verify why RRO isn't usable under shell.
        val overlayRaw = execCommand(listOf("cmd", "overlay", "list", "com.android.systemui"), timeoutSeconds = 6L)
        overlayRaw.lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .take(20)
            .forEach { sb.appendLine("OVERLAY:${it.trim()}") }

        return sb.toString()
    }

    private fun execCommand(args: List<String>, timeoutSeconds: Long): String {
        return try {
            val process = ProcessBuilder(args)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "EXIT=-1\nTimed out after ${timeoutSeconds}s"
            }
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            "EXIT=${process.exitValue()}\n$output"
        } catch (t: Throwable) {
            "EXIT=-2\n${t.javaClass.simpleName}: ${t.message}"
        }
    }
}
