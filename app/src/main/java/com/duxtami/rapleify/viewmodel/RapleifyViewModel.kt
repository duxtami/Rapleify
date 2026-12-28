package com.duxtami.rapleify.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duxtami.rapleify.RapleifyApplication
import com.duxtami.rapleify.carrier.CarrierConfigEngine
import com.duxtami.rapleify.carrier.DeviceInspector
import com.duxtami.rapleify.carrier.LiveTelephonyMonitor
import com.duxtami.rapleify.data.CustomFontStore
import com.duxtami.rapleify.data.FontTooLargeException
import com.duxtami.rapleify.data.model.AppFont
import com.duxtami.rapleify.data.model.AppTheme
import com.duxtami.rapleify.data.model.ApplyResult
import com.duxtami.rapleify.data.model.DeviceCompatibility
import com.duxtami.rapleify.data.model.DiagnosticReport
import com.duxtami.rapleify.data.model.LiveNetworkStatus
import com.duxtami.rapleify.data.model.NavBarStyle
import com.duxtami.rapleify.data.model.NetworkMode
import com.duxtami.rapleify.data.model.RapleifyPreferences
import com.duxtami.rapleify.data.model.ShizukuState
import com.duxtami.rapleify.data.model.SimSlotInfo
import com.duxtami.rapleify.data.model.ThemeMode
import com.duxtami.rapleify.status.FontScalePreset
import com.duxtami.rapleify.status.FontWeightPreset
import com.duxtami.rapleify.status.StatusBarIconSlot
import com.duxtami.rapleify.status.SystemStatusBarController
import com.duxtami.rapleify.status.SystemStatusBarState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ALL_SIMS_SENTINEL = -2

data class RapleifyUiState(
    val shizukuState: ShizukuState = ShizukuState.Checking,
    val liveNetwork: LiveNetworkStatus = LiveNetworkStatus(),
    val simSlots: List<SimSlotInfo> = emptyList(),
    val prefs: RapleifyPreferences = RapleifyPreferences(),
    val customTypeface: Typeface? = null,
    val fontBusy: Boolean = false,
    val compatibility: DeviceCompatibility = DeviceInspector.inspect(),
    val currentBootId: String = "",
    val statusBar: SystemStatusBarState = SystemStatusBarState(),
    val isBusy: Boolean = false,
    val isCollectingDiagnostics: Boolean = false,
    val lastApplyResult: ApplyResult? = null,
    val diagnostics: DiagnosticReport? = null,
    val showLimitationSheet: Boolean = false
) {
    val isAllSimsSelected: Boolean
        get() = simSlots.size > 1 && prefs.selectedSubId == ALL_SIMS_SENTINEL

    val activeSubId: Int
        get() = when {
            prefs.selectedSubId == ALL_SIMS_SENTINEL ->
                simSlots.firstOrNull { it.isDefaultData }?.subscriptionId
                    ?: simSlots.firstOrNull()?.subscriptionId
                    ?: -1
            prefs.selectedSubId >= 0 && (simSlots.isEmpty() || simSlots.any { it.subscriptionId == prefs.selectedSubId }) ->
                prefs.selectedSubId
            simSlots.any { it.isDefaultData } -> simSlots.first { it.isDefaultData }.subscriptionId
            simSlots.isNotEmpty() -> simSlots.first().subscriptionId
            else -> -1
        }

    val targetSubIds: List<Int>
        get() = when {
            isAllSimsSelected -> simSlots.map { it.subscriptionId }.distinct()
            activeSubId >= 0 -> listOf(activeSubId)
            else -> emptyList()
        }

    val appliedModeForCurrentBoot: NetworkMode
        get() = if (prefs.lastAppliedBootId.isNotBlank() && prefs.lastAppliedBootId == currentBootId) {
            NetworkMode.fromKey(prefs.lastAppliedModeKey)
        } else {
            NetworkMode.ORIGINAL
        }

    val needsRebootReapply: Boolean
        get() = prefs.desiredMode != NetworkMode.ORIGINAL &&
            prefs.lastAppliedBootId.isNotBlank() &&
            prefs.lastAppliedBootId != currentBootId
}

class RapleifyViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RapleifyApplication
    private val prefsRepo = app.preferencesRepository
    private val shizukuManager = app.shizukuManager
    private val telephonyMonitor = LiveTelephonyMonitor(application)
    private val configEngine = CarrierConfigEngine(application, shizukuManager)
    private val statusBarController = SystemStatusBarController(shizukuManager)

    private val bootId = DeviceInspector.readBootId()
    private val compatibility = DeviceInspector.inspect()

    private val fontStore by lazy {
        CustomFontStore(app.noBackupFilesDir) { file -> Typeface.Builder(file).build() }
    }
    private val customTypeface = MutableStateFlow<Typeface?>(null)
    private val fontBusy = MutableStateFlow(false)
    private val _isBusy = MutableStateFlow(false)
    private val _isCollectingDiagnostics = MutableStateFlow(false)
    private val _lastApplyResult = MutableStateFlow<ApplyResult?>(null)
    private val _diagnostics = MutableStateFlow<DiagnosticReport?>(null)
    private val _showLimitationSheet = MutableStateFlow(false)
    private val _statusBar = MutableStateFlow(SystemStatusBarState())
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val baseFlow = combine(
        shizukuManager.state,
        telephonyMonitor.status,
        telephonyMonitor.simSlots,
        prefsRepo.preferencesFlow,
        _statusBar
    ) { shizuku, network, sims, prefs, statusBar ->
        Base(shizuku, network, sims, prefs, statusBar)
    }

    private val metaFlow = combine(
        _isBusy,
        _isCollectingDiagnostics,
        _lastApplyResult,
        _diagnostics,
        _showLimitationSheet
    ) { busy, diagBusy, lastRes, diag, sheet ->
        Meta(busy, diagBusy, lastRes, diag, sheet)
    }

    val uiState: StateFlow<RapleifyUiState> = combine(
        baseFlow, metaFlow, customTypeface, fontBusy
    ) { base, meta, typeface, loadingFont ->
        RapleifyUiState(
            shizukuState = base.shizuku,
            liveNetwork = base.network,
            simSlots = base.sims,
            prefs = base.prefs.copy(
                appFont = base.prefs.appFont.availableOrDefault(typeface != null, base.prefs.appTheme.defaultFont)
            ),
            customTypeface = typeface,
            fontBusy = loadingFont,
            compatibility = compatibility,
            currentBootId = bootId,
            statusBar = base.statusBar,
            isBusy = meta.busy,
            isCollectingDiagnostics = meta.diagBusy,
            lastApplyResult = meta.lastResult,
            diagnostics = meta.diagnostics,
            showLimitationSheet = meta.showSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RapleifyUiState(
            compatibility = compatibility,
            currentBootId = bootId
        )
    )

    init {
        updateFont {
            customTypeface.value = withContext(Dispatchers.IO) { fontStore.load() }
        }
        consumePendingBrokerResult()
        viewModelScope.launch {
            shizukuManager.state.collect { s ->
                if (s is ShizukuState.Ready && !_statusBar.value.loaded) {
                    refreshSystemStatusBar()
                } else if (s !is ShizukuState.Ready && _statusBar.value.loaded) {
                    _statusBar.value = SystemStatusBarState()
                }
            }
        }
    }

    fun onStart() {
        shizukuManager.start()
        telephonyMonitor.refreshSimsAndStart(uiState.value.activeSubId)
        consumePendingBrokerResult()
        refreshSystemStatusBar()
    }

    fun onStop() {
        telephonyMonitor.stop()
        shizukuManager.stop()
    }

    fun onPhoneStatePermissionResult() {
        telephonyMonitor.refreshSimsAndStart(uiState.value.activeSubId)
    }

    fun refreshAll() {
        shizukuManager.refreshState()
        telephonyMonitor.refreshSimsAndStart(uiState.value.activeSubId)
        consumePendingBrokerResult()
        refreshSystemStatusBar()
    }

    fun refreshSystemStatusBar() {
        viewModelScope.launch {
            statusBarController.readState()?.let { _statusBar.value = it }
        }
    }

    fun requestShizukuPermission() {
        shizukuManager.requestPermission()
    }

    fun reconnectShizuku() {
        shizukuManager.reconnect()
        refreshSystemStatusBar()
        _snackbarEvents.tryEmit("Reconnecting…")
    }

    fun getShizukuLaunchIntent(): Intent? = shizukuManager.launchShizukuManagerIntent()

    fun selectSubId(subId: Int) {
        viewModelScope.launch {
            prefsRepo.saveSelectedSubId(subId)
            val monitorSub = if (subId == ALL_SIMS_SENTINEL) uiState.value.activeSubId else subId
            telephonyMonitor.refreshSimsAndStart(monitorSub)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.saveThemeMode(mode) }
    }

    fun setNavBarStyle(style: NavBarStyle) {
        viewModelScope.launch { prefsRepo.saveNavBarStyle(style) }
    }

    fun setAppTheme(theme: AppTheme) {
        viewModelScope.launch { prefsRepo.saveAppTheme(theme) }
    }

    fun setAppFont(font: AppFont) {
        if (fontBusy.value || (font == AppFont.CUSTOM && customTypeface.value == null)) return
        viewModelScope.launch { prefsRepo.saveAppFont(font) }
    }

    fun importFont(uri: Uri) {
        updateFont {
            val typeface = withContext(Dispatchers.IO) {
                require(uri.scheme == "content")
                requireNotNull(app.contentResolver.openInputStream(uri)).use(fontStore::replace)
            }
            customTypeface.value = typeface
            prefsRepo.saveAppFont(AppFont.CUSTOM)
        }
    }

    fun removeFont() {
        updateFont {
            withContext(Dispatchers.IO) { fontStore.remove() }
            customTypeface.value = null
            prefsRepo.clearCustomFontSelection()
        }
    }

    private fun updateFont(block: suspend () -> Unit) {
        if (!fontBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: FontTooLargeException) {
                _snackbarEvents.tryEmit("Choose a font of 20 MB or less.")
            } catch (_: Exception) {
                _snackbarEvents.tryEmit("Couldn’t update the font. Try a valid TTF or OTF file.")
            } finally {
                fontBusy.value = false
            }
        }
    }

    fun openLimitationSheet() {
        _showLimitationSheet.value = true
    }

    fun dismissLimitationSheet() {
        _showLimitationSheet.value = false
    }

    fun toggleStatusBarIcon(slot: StatusBarIconSlot, hidden: Boolean) {
        viewModelScope.launch {
            val (ok, next) = statusBarController.setIconHidden(slot, hidden)
            if (next != null) _statusBar.value = next
            if (!ok) _snackbarEvents.tryEmit("Failed to update ${slot.title.lowercase()}")
        }
    }

    fun showAllStatusBarIcons() {
        viewModelScope.launch {
            val (ok, next) = statusBarController.showAllIcons()
            if (next != null) _statusBar.value = next
            _snackbarEvents.tryEmit(if (ok) "All status bar icons restored." else "Failed to restore icons.")
        }
    }

    fun toggleBatteryPercent(enabled: Boolean) {
        viewModelScope.launch {
            val (ok, next) = statusBarController.setBatteryPercent(enabled)
            if (next != null) _statusBar.value = next
            if (!ok) _snackbarEvents.tryEmit("Failed to update battery %.")
        }
    }

    fun toggleClockSeconds(enabled: Boolean) {
        viewModelScope.launch {
            val (ok, next) = statusBarController.setClockSeconds(enabled)
            if (next != null) _statusBar.value = next
            if (!ok) _snackbarEvents.tryEmit("Failed to update clock seconds.")
        }
    }

    fun setFontWeightPreset(preset: FontWeightPreset) {
        viewModelScope.launch {
            val (ok, next) = statusBarController.setFontWeight(preset)
            if (next != null) _statusBar.value = next
            if (!ok) _snackbarEvents.tryEmit("Failed to update text weight.")
        }
    }

    fun setFontScalePreset(preset: FontScalePreset) {
        viewModelScope.launch {
            val (ok, next) = statusBarController.setFontScale(preset)
            if (next != null) _statusBar.value = next
            if (!ok) _snackbarEvents.tryEmit("Failed to update text size.")
        }
    }

    fun resetTextStyle() {
        viewModelScope.launch {
            val (ok, next) = statusBarController.resetTextStyle()
            if (next != null) _statusBar.value = next
            _snackbarEvents.tryEmit(if (ok) "Text size & weight reset." else "Failed to reset text style.")
        }
    }

    fun applyNetworkMode(
        mode: NetworkMode,
        hideLtePlus: Boolean = uiState.value.prefs.hideLtePlus,
        hideDataRatWhenOff: Boolean = uiState.value.prefs.hideDataRatWhenOff,
        customCarrierName: String = uiState.value.prefs.customCarrierName,
        forceClearFirst: Boolean = false
    ) {
        if (!mode.isSupportedViaShizuku) {
            _showLimitationSheet.value = true
            return
        }
        val state = uiState.value
        if (state.isBusy) return
        val cleanName = customCarrierName.trim().take(48)

        viewModelScope.launch {
            _isBusy.value = true
            val prevMode = state.appliedModeForCurrentBoot
            val clearFirst = forceClearFirst ||
                (prevMode != NetworkMode.ORIGINAL && mode == NetworkMode.ORIGINAL) ||
                (prevMode == NetworkMode.STRICT_NR && mode == NetworkMode.HIDE_PLUS) ||
                (state.prefs.hideLtePlus && !hideLtePlus) ||
                (state.prefs.hideDataRatWhenOff && !hideDataRatWhenOff) ||
                (state.prefs.customCarrierName.isNotEmpty() && cleanName.isEmpty())
            val result = configEngine.applyMode(
                subIds = state.targetSubIds,
                mode = mode,
                hideLtePlus = hideLtePlus,
                hideDataRatWhenOff = hideDataRatWhenOff,
                compatibility = compatibility,
                clearFirst = clearFirst,
                customCarrierName = cleanName
            )
            _lastApplyResult.value = result
            if (!result.isPending) {
                if (result.success) {
                    if (mode == NetworkMode.ORIGINAL && !hideLtePlus && !hideDataRatWhenOff && cleanName.isEmpty()) {
                        prefsRepo.clearAppliedState(bootId, result.timestampMillis)
                    } else {
                        prefsRepo.saveAppliedState(
                            mode = mode,
                            hideLtePlus = hideLtePlus,
                            hideDataRatWhenOff = hideDataRatWhenOff,
                            subId = result.subscriptionId,
                            bootId = bootId,
                            method = result.methodUsed.name,
                            timestampMillis = result.timestampMillis,
                            customCarrierName = cleanName
                        )
                    }
                    _snackbarEvents.tryEmit(result.message)
                } else {
                    _snackbarEvents.tryEmit("Apply failed: ${result.message}")
                }
                _isBusy.value = false
            } else {
                _snackbarEvents.tryEmit(result.message)
                schedulePendingPoll()
            }
            telephonyMonitor.refreshSimsAndStart(state.activeSubId)
        }
    }

    fun toggleHideLtePlus(enabled: Boolean) {
        applyNetworkMode(
            mode = uiState.value.appliedModeForCurrentBoot,
            hideLtePlus = enabled,
            hideDataRatWhenOff = uiState.value.prefs.hideDataRatWhenOff,
            customCarrierName = uiState.value.prefs.customCarrierName
        )
    }

    fun toggleHideDataRatWhenOff(enabled: Boolean) {
        applyNetworkMode(
            mode = uiState.value.appliedModeForCurrentBoot,
            hideLtePlus = uiState.value.prefs.hideLtePlus,
            hideDataRatWhenOff = enabled,
            customCarrierName = uiState.value.prefs.customCarrierName
        )
    }

    fun applyCarrierName(name: String) {
        val clean = name.trim().take(48)
        applyNetworkMode(
            mode = uiState.value.appliedModeForCurrentBoot,
            hideLtePlus = uiState.value.prefs.hideLtePlus,
            hideDataRatWhenOff = uiState.value.prefs.hideDataRatWhenOff,
            customCarrierName = clean,
            forceClearFirst = clean.isEmpty()
        )
    }

    fun resetCarrierName() {
        applyNetworkMode(
            mode = uiState.value.appliedModeForCurrentBoot,
            hideLtePlus = uiState.value.prefs.hideLtePlus,
            hideDataRatWhenOff = uiState.value.prefs.hideDataRatWhenOff,
            customCarrierName = "",
            forceClearFirst = true
        )
    }

    fun restoreDefaults() {
        val state = uiState.value
        if (state.isBusy) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = configEngine.restoreDefaults(state.targetSubIds, compatibility)
            _lastApplyResult.value = result
            if (!result.isPending) {
                if (result.success) {
                    prefsRepo.clearAppliedState(bootId, result.timestampMillis)
                    _snackbarEvents.tryEmit("Default carrier badge restored.")
                } else {
                    _snackbarEvents.tryEmit("Restore failed: ${result.message}")
                }
                _isBusy.value = false
            } else {
                _snackbarEvents.tryEmit(result.message)
                schedulePendingPoll()
            }
            telephonyMonitor.refreshSimsAndStart(state.activeSubId)
        }
    }

    fun collectDiagnostics() {
        if (_isCollectingDiagnostics.value) return
        viewModelScope.launch {
            _isCollectingDiagnostics.value = true
            val report = configEngine.collectDiagnostics(
                subId = uiState.value.activeSubId,
                allSubIds = uiState.value.simSlots.map { it.subscriptionId }
            )
            if (report != null) {
                _diagnostics.value = report
                _snackbarEvents.tryEmit("Diagnostics ready.")
            } else {
                _snackbarEvents.tryEmit("Authorize Shizuku first.")
            }
            _isCollectingDiagnostics.value = false
        }
    }

    private fun schedulePendingPoll() {
        viewModelScope.launch {
            for (waitMs in longArrayOf(2_000L, 2_500L, 3_500L, 4_000L)) {
                delay(waitMs)
                if (_lastApplyResult.value?.isPending != true) {
                    _isBusy.value = false
                    return@launch
                }
                consumePendingBrokerResult()
            }
            _isBusy.value = false
        }
    }

    private fun consumePendingBrokerResult() {
        viewModelScope.launch {
            val pending = configEngine.consumePendingBrokerResult() ?: return@launch
            val result = pending.result
            val hideLte = pending.hideLtePlus
            val hideOff = pending.hideDataRatWhenOff
            val carrierName = pending.customCarrierName
            _lastApplyResult.value = result
            _isBusy.value = false
            if (result.success) {
                if (result.appliedMode == NetworkMode.ORIGINAL && !hideLte && !hideOff && carrierName.isEmpty()) {
                    prefsRepo.clearAppliedState(bootId, result.timestampMillis)
                } else {
                    prefsRepo.saveAppliedState(
                        mode = result.appliedMode,
                        hideLtePlus = hideLte,
                        hideDataRatWhenOff = hideOff,
                        subId = result.subscriptionId,
                        bootId = bootId,
                        method = result.methodUsed.name,
                        timestampMillis = result.timestampMillis,
                        customCarrierName = carrierName
                    )
                }
                _snackbarEvents.tryEmit(result.message)
            } else {
                _snackbarEvents.tryEmit("Apply failed: ${result.message}")
            }
            telephonyMonitor.refreshSimsAndStart(uiState.value.activeSubId)
        }
    }

    private data class Base(
        val shizuku: ShizukuState,
        val network: LiveNetworkStatus,
        val sims: List<SimSlotInfo>,
        val prefs: RapleifyPreferences,
        val statusBar: SystemStatusBarState
    )

    private data class Meta(
        val busy: Boolean,
        val diagBusy: Boolean,
        val lastResult: ApplyResult?,
        val diagnostics: DiagnosticReport?,
        val showSheet: Boolean
    )
}
