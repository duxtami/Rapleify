package com.duxtami.rapleify.carrier

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.duxtami.rapleify.data.model.LiveNetworkStatus
import com.duxtami.rapleify.data.model.SimSlotInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Strictly read-only monitor reporting active SIM slots, live network technology,
 * NR Advanced (5G+) display state, signal bars level, and Wi-Fi status.
 *
 * Gracefully degrades if READ_PHONE_STATE is not granted.
 */
class LiveTelephonyMonitor(private val context: Context) {

    private val _status = MutableStateFlow(LiveNetworkStatus())
    val status: StateFlow<LiveNetworkStatus> = _status.asStateFlow()

    private val _simSlots = MutableStateFlow<List<SimSlotInfo>>(emptyList())
    val simSlots: StateFlow<List<SimSlotInfo>> = _simSlots.asStateFlow()

    private var registeredSubId: Int = SubscriptionManager.INVALID_SUBSCRIPTION_ID
    private var telephonyCallback: Any? = null
    @Suppress("DEPRECATION")
    private var legacyListener: PhoneStateListener? = null

    fun hasReadPhoneStatePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun refreshSimsAndStart(preferredSubId: Int = -1) {
        val hasPerm = hasReadPhoneStatePermission()
        val defaultDataSubId = runCatching {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)

        val slots = if (hasPerm) {
            runCatching {
                val sm = context.getSystemService(SubscriptionManager::class.java)
                val list = sm?.activeSubscriptionInfoList.orEmpty()
                list.map { info ->
                    val mccMnc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val mcc = info.mccString.orEmpty()
                        val mnc = info.mncString.orEmpty()
                        if (mcc.isNotBlank() && mnc.isNotBlank()) "$mcc-$mnc" else null
                    } else null
                    SimSlotInfo(
                        subscriptionId = info.subscriptionId,
                        slotIndex = info.simSlotIndex,
                        displayName = info.displayName?.toString()?.ifBlank { "SIM ${info.simSlotIndex + 1}" }
                            ?: "SIM ${info.simSlotIndex + 1}",
                        carrierName = info.carrierName?.toString()?.ifBlank { "Carrier" } ?: "Carrier",
                        isDefaultData = info.subscriptionId == defaultDataSubId,
                        mccMnc = mccMnc
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        _simSlots.value = slots
        val targetSubId = when {
            preferredSubId >= 0 && (slots.isEmpty() || slots.any { it.subscriptionId == preferredSubId }) -> preferredSubId
            defaultDataSubId >= 0 -> defaultDataSubId
            slots.isNotEmpty() -> slots.first().subscriptionId
            else -> SubscriptionManager.INVALID_SUBSCRIPTION_ID
        }

        updateTransportSnapshot(hasPerm, targetSubId)
        registerListenerIfNeeded(targetSubId, hasPerm)
    }

    fun stop() {
        unregisterCurrent()
    }

    private fun updateTransportSnapshot(hasPerm: Boolean, subId: Int) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val onWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val onCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val baseTm = context.getSystemService(TelephonyManager::class.java)
        val tm = if (subId >= 0 && baseTm != null) {
            runCatching { baseTm.createForSubscriptionId(subId) }.getOrDefault(baseTm)
        } else baseTm

        val dataEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && tm != null && hasPerm) {
            runCatching { tm.isDataEnabled }.getOrNull()
        } else null

        val networkTypeLabel = if (hasPerm && tm != null) {
            runCatching { networkTypeToLabel(tm.dataNetworkType) }.getOrDefault("Unknown")
        } else {
            if (onCell) "Cellular" else if (onWifi) "Wi-Fi" else "Unavailable"
        }

        val current = _status.value
        val level = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && tm != null) {
                tm.signalStrength?.level ?: current.signalLevel
            } else current.signalLevel
        }.getOrDefault(current.signalLevel)

        _status.value = current.copy(
            dataNetworkTypeLabel = if (current.dataNetworkTypeLabel == "Unknown" || !hasPerm) networkTypeLabel else current.dataNetworkTypeLabel,
            effectiveBadge = if (current.effectiveBadge == "—") networkTypeLabel else current.effectiveBadge,
            signalLevel = level.coerceIn(0, 4),
            isConnectedCellular = onCell || tm?.dataState == TelephonyManager.DATA_CONNECTED,
            isOnWifi = onWifi,
            isMobileDataEnabled = dataEnabled,
            hasPhoneStatePermission = hasPerm
        )
    }

    @SuppressLint("MissingPermission")
    private fun registerListenerIfNeeded(subId: Int, hasPerm: Boolean) {
        if (!hasPerm) {
            unregisterCurrent()
            return
        }
        if (registeredSubId == subId && (telephonyCallback != null || legacyListener != null)) return
        unregisterCurrent()

        val baseTm = context.getSystemService(TelephonyManager::class.java) ?: return
        val tm = if (subId >= 0) {
            runCatching { baseTm.createForSubscriptionId(subId) }.getOrDefault(baseTm)
        } else baseTm

        registeredSubId = subId

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cb = object : TelephonyCallback(),
                TelephonyCallback.DisplayInfoListener,
                TelephonyCallback.SignalStrengthsListener {
                override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) {
                    applyDisplayInfo(info)
                }

                override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                    _status.value = _status.value.copy(signalLevel = signalStrength.level.coerceIn(0, 4))
                }
            }
            runCatching {
                tm.registerTelephonyCallback(context.mainExecutor, cb)
                telephonyCallback = cb
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                override fun onDisplayInfoChanged(info: TelephonyDisplayInfo) {
                    applyDisplayInfo(info)
                }

                override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                    signalStrength?.let {
                        _status.value = _status.value.copy(signalLevel = it.level.coerceIn(0, 4))
                    }
                }
            }
            @Suppress("DEPRECATION")
            runCatching {
                tm.listen(
                    listener,
                    PhoneStateListener.LISTEN_DISPLAY_INFO_CHANGED or
                        PhoneStateListener.LISTEN_SIGNAL_STRENGTHS
                )
                legacyListener = listener
            }
        }
    }

    private fun applyDisplayInfo(info: TelephonyDisplayInfo) {
        val baseLabel = networkTypeToLabel(info.networkType)
        val overrideType = info.overrideNetworkType
        val overrideLabel = overrideTypeToLabel(overrideType)
        val effectiveBadge = when (overrideType) {
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE -> "5G+"
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA -> "5G"
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO -> "4G+"
            else -> baseLabel
        }
        val isNrAdv = overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED ||
            overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE

        _status.value = _status.value.copy(
            dataNetworkTypeLabel = baseLabel,
            overrideNetworkTypeLabel = overrideLabel,
            effectiveBadge = effectiveBadge,
            isNrAdvancedActive = isNrAdv,
            isConnectedCellular = info.networkType != TelephonyManager.NETWORK_TYPE_UNKNOWN
        )
    }

    @Suppress("DEPRECATION")
    private fun unregisterCurrent() {
        val baseTm = context.getSystemService(TelephonyManager::class.java)
        val tm = if (registeredSubId >= 0 && baseTm != null) {
            runCatching { baseTm.createForSubscriptionId(registeredSubId) }.getOrDefault(baseTm)
        } else baseTm

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (telephonyCallback as? TelephonyCallback)?.let { cb ->
                runCatching { tm?.unregisterTelephonyCallback(cb) }
            }
        }
        legacyListener?.let { listener ->
            runCatching { tm?.listen(listener, PhoneStateListener.LISTEN_NONE) }
        }
        telephonyCallback = null
        legacyListener = null
        registeredSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID
    }

    private fun networkTypeToLabel(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G"
        TelephonyManager.NETWORK_TYPE_HSPAP -> "H+"
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA -> "H"
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE -> "E"
        TelephonyManager.NETWORK_TYPE_GPRS -> "G"
        TelephonyManager.NETWORK_TYPE_IWLAN -> "Wi-Fi Calling"
        else -> "Unknown"
    }

    private fun overrideTypeToLabel(type: Int): String = when (type) {
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED -> "NR Advanced (5G+)"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE -> "NR NSA mmWave (5G+)"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA -> "NR NSA (5G)"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO -> "LTE Adv Pro (5G E / 4G+)"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA -> "LTE CA (4G+)"
        TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE -> "None"
        else -> "Code $type"
    }
}
