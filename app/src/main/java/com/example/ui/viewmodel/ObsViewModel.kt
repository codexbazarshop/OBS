package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PaymentSmsEntity
import com.example.data.model.AppIconVariant
import com.example.data.model.AppThemeColor
import com.example.data.model.BackgroundAnimStyle
import com.example.data.model.CustomBgMediaType
import com.example.data.model.DeviceSmsMessage
import com.example.data.model.DeviceSmsThread
import com.example.data.model.GatewayConfig
import com.example.data.model.HistoryFilter
import com.example.data.model.PaymentProvider
import com.example.data.model.SimSlot
import com.example.data.model.SmsBoxFilter
import com.example.data.model.SmsSource
import com.example.data.model.SyncStatus
import com.example.data.model.TimeFilter
import com.example.data.network.WebhookResult
import com.example.data.repository.PaymentRepository
import com.example.data.repository.SaveSmsOutcome
import com.example.data.repository.VerifyTrxOutcome
import com.example.util.FormatUtils
import com.example.util.WeekDayItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SnackbarEvent(
    val message: String,
    val undoDeletedRecord: PaymentSmsEntity? = null
)

data class ObsUiState(
    val isLoaded: Boolean = false,
    val config: GatewayConfig = GatewayConfig(),
    val manualModeBypass: Boolean = false,
    val allPayments: List<PaymentSmsEntity> = emptyList(),
    // Today's reset-at-midnight metrics for Home top summary grid
    val todaySmsCount: Int = 0,
    val todayClaimedCount: Int = 0,
    val todayUnclaimedCount: Int = 0,
    val todayClaimedPercent: Int = 0,
    val todayUnclaimedAmount: Double = 0.0,
    val todayReceivedAmount: Double = 0.0,
    // Active filter controls for Home middle section & list
    val selectedTimeFilter: TimeFilter = TimeFilter.TODAY,
    val isCumulativeMode: Boolean = false,
    val weekDays: List<WeekDayItem> = FormatUtils.currentSaturdayWeek(),
    val weekDayHasRecords: Set<Int> = emptySet(),
    val selectedWeekDayIndex: Int? = null,
    val homeFilteredPayments: List<PaymentSmsEntity> = emptyList(),
    val filteredClaimedAmount: Double = 0.0,
    val filteredPendingAmount: Double = 0.0,
    // Queue counts
    val unsentQueueCount: Int = 0,
    // History controls
    val historyQuery: String = "",
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val historyFilteredPayments: List<PaymentSmsEntity> = emptyList(),
    // Native SIM SMS Inbox (History -> SMS tab)
    val allDeviceSmsThreads: List<DeviceSmsThread> = emptyList(),
    val filteredDeviceSmsThreads: List<DeviceSmsThread> = emptyList(),
    val totalDeviceSmsCount: Int = 0,
    val hasDualSimSms: Boolean = false,
    val smsBoxFilter: SmsBoxFilter = SmsBoxFilter.ALL,
    val isLoadingDeviceSms: Boolean = false,
    val hasLoadedDeviceSms: Boolean = false,
    // Verify controls
    val verifyOutcome: VerifyTrxOutcome? = null,
    val recentUnusedPayments: List<PaymentSmsEntity> = emptyList(),
    // Transient async status
    val isTestingConnection: Boolean = false,
    val lastPingResult: WebhookResult? = null,
    val isRetryingSync: Boolean = false,
    val isScanningInbox: Boolean = false,
    val isSyncingClaims: Boolean = false,
    val lastClaimSyncAt: Long? = null,
    val dismissedSmsCount: Int = 0,
    val selectedDetailRecord: PaymentSmsEntity? = null
)

/**
 * Payment-only predicate so History -> "All" shows strictly real money transactions
 * (bKash, Nagad, Rocket, or positive-amount bank/other payment SMS), while History -> "SMS"
 * displays every SIM card message on the phone like a native Messages app.
 */
fun PaymentSmsEntity.isMoneyPaymentRecord(): Boolean =
    amount > 0.0 || provider == PaymentProvider.BKASH || provider == PaymentProvider.NAGAD || provider == PaymentProvider.ROCKET

private data class DeviceSmsState(
    val threads: List<DeviceSmsThread> = emptyList(),
    val boxFilter: SmsBoxFilter = SmsBoxFilter.ALL,
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false
)

private data class FilterInputs(
    val timeFilter: TimeFilter,
    val isCumulative: Boolean,
    val weekDayIndex: Int?,
    val historyQuery: String,
    val historyFilter: HistoryFilter,
    val dayKey: String
)

private data class AsyncInputs(
    val verifyOutcome: VerifyTrxOutcome?,
    val isTesting: Boolean,
    val pingResult: WebhookResult?,
    val isRetrying: Boolean,
    val isScanning: Boolean,
    val isSyncingClaims: Boolean,
    val lastClaimSyncAt: Long?,
    val detailId: Long?
)

class ObsViewModel(
    private val repository: PaymentRepository,
    initialConfig: GatewayConfig = GatewayConfig(),
    initialManualBypass: Boolean = false
) : ViewModel() {

    private val selectedTimeFilter = MutableStateFlow(TimeFilter.TODAY)
    private val isCumulativeMode = MutableStateFlow(false)
    private val selectedWeekDayIndex = MutableStateFlow<Int?>(null)
    private val historyQuery = MutableStateFlow("")
    private val historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val currentDayKey = MutableStateFlow(FormatUtils.currentDayKey())

    private val verifyOutcome = MutableStateFlow<VerifyTrxOutcome?>(null)
    private val isTestingConnection = MutableStateFlow(false)
    private val lastPingResult = MutableStateFlow<WebhookResult?>(null)
    private val isRetryingSync = MutableStateFlow(false)
    private val isScanningInbox = MutableStateFlow(false)
    private val isSyncingClaims = MutableStateFlow(false)
    private val lastClaimSyncAt = MutableStateFlow<Long?>(null)
    private val selectedDetailId = MutableStateFlow<Long?>(null)
    private val deviceSmsState = MutableStateFlow(DeviceSmsState())

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 12)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    private val filterInputsFlow = combine(
        selectedTimeFilter,
        isCumulativeMode,
        selectedWeekDayIndex,
        historyQuery,
        historyFilter
    ) { tf, cum, wd, hq, hf ->
        FilterInputs(tf, cum, wd, hq, hf, currentDayKey.value)
    }.combine(currentDayKey) { inputs, dayKey ->
        inputs.copy(dayKey = dayKey)
    }

    private val asyncInputsFlow = combine(
        verifyOutcome,
        isTestingConnection,
        lastPingResult,
        isRetryingSync,
        isScanningInbox
    ) { vo, testing, ping, retrying, scanning ->
        AsyncInputs(vo, testing, ping, retrying, scanning, false, null, null)
    }.combine(isSyncingClaims) { inputs, syncingClaims ->
        inputs.copy(isSyncingClaims = syncingClaims)
    }.combine(lastClaimSyncAt) { inputs, lastAt ->
        inputs.copy(lastClaimSyncAt = lastAt)
    }.combine(selectedDetailId) { inputs, detailId ->
        inputs.copy(detailId = detailId)
    }

    val uiState: StateFlow<ObsUiState> = combine(
        repository.configFlow,
        repository.manualModeBypassFlow,
        repository.allPaymentsFlow,
        filterInputsFlow,
        asyncInputsFlow
    ) { config, manualBypass, allPayments, filters, async ->
        val nowMs = System.currentTimeMillis()
        val todayStart = FormatUtils.startOfDayMillis(nowMs)

        // Daily counters strictly reset at local midnight (00:00)
        val todayPayments = allPayments.filter { it.timestamp >= todayStart }
        val todayClaimed = todayPayments.filter { it.isUsed }
        val todayUnclaimed = todayPayments.filter { !it.isUsed }
        val todayClaimedAmt = todayClaimed.sumOf { it.amount }
        val todayUnclaimedAmt = todayUnclaimed.sumOf { it.amount }
        val todayPercent = if (todayPayments.isEmpty()) 0 else {
            ((todayClaimed.size * 100.0) / todayPayments.size).toInt().coerceIn(0, 100)
        }

        val weekDays = FormatUtils.currentSaturdayWeek(nowMs)
        val daysWithRecords = weekDays.mapNotNull { day ->
            if (allPayments.any { it.timestamp in day.startMillis until day.endMillis }) day.index else null
        }.toSet()

        val homeFiltered = filterHomePayments(
            payments = allPayments,
            timeFilter = filters.timeFilter,
            isCumulative = filters.isCumulative,
            selectedWeekDay = filters.weekDayIndex?.let { idx -> weekDays.firstOrNull { it.index == idx } },
            nowMs = nowMs
        )
        val filteredClaimed = homeFiltered.filter { it.isUsed }.sumOf { it.amount }
        val filteredPending = homeFiltered.filter { !it.isUsed }.sumOf { it.amount }

        val historyFiltered = filterHistoryPayments(
            payments = allPayments,
            query = filters.historyQuery,
            filter = filters.historyFilter
        )

        val unsentCount = allPayments.count { it.syncStatus != SyncStatus.SYNCED }
        val detailRecord = async.detailId?.let { id -> allPayments.firstOrNull { it.id == id } }

        ObsUiState(
            isLoaded = true,
            config = config,
            manualModeBypass = manualBypass,
            allPayments = allPayments,
            todaySmsCount = todayPayments.size,
            todayClaimedCount = todayClaimed.size,
            todayUnclaimedCount = todayUnclaimed.size,
            todayClaimedPercent = todayPercent,
            todayUnclaimedAmount = todayUnclaimedAmt,
            todayReceivedAmount = todayClaimedAmt,
            selectedTimeFilter = filters.timeFilter,
            isCumulativeMode = filters.isCumulative,
            weekDays = weekDays,
            weekDayHasRecords = daysWithRecords,
            selectedWeekDayIndex = filters.weekDayIndex,
            homeFilteredPayments = homeFiltered,
            filteredClaimedAmount = filteredClaimed,
            filteredPendingAmount = filteredPending,
            unsentQueueCount = unsentCount,
            historyQuery = filters.historyQuery,
            historyFilter = filters.historyFilter,
            historyFilteredPayments = historyFiltered,
            verifyOutcome = async.verifyOutcome,
            recentUnusedPayments = allPayments.filter { !it.isUsed }.take(6),
            isTestingConnection = async.isTesting,
            lastPingResult = async.pingResult,
            isRetryingSync = async.isRetrying,
            isScanningInbox = async.isScanning,
            isSyncingClaims = async.isSyncingClaims,
            lastClaimSyncAt = async.lastClaimSyncAt,
            selectedDetailRecord = detailRecord
        )
    }.combine(deviceSmsState) { state, sms ->
        val filteredThreads = filterDeviceSmsThreads(
            threads = sms.threads,
            query = state.historyQuery,
            boxFilter = sms.boxFilter
        )
        val totalMsgs = sms.threads.sumOf { it.totalCount }
        val dualSim = sms.threads.flatMap { it.simLabels }.toSet().size >= 2
        state.copy(
            allDeviceSmsThreads = sms.threads,
            filteredDeviceSmsThreads = filteredThreads,
            totalDeviceSmsCount = totalMsgs,
            hasDualSimSms = dualSim,
            smsBoxFilter = sms.boxFilter,
            isLoadingDeviceSms = sms.isLoading,
            hasLoadedDeviceSms = sms.hasLoaded
        )
    }.combine(repository.dismissedCountFlow) { state, dismissedCount ->
        state.copy(dismissedSmsCount = dismissedCount)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ObsUiState(
            isLoaded = true,
            config = initialConfig,
            manualModeBypass = initialManualBypass
        )
    )

    init {
        startMidnightResetWatcher()
        startClaimStatusSyncWatcher()
        startAutoDetectSimPaymentWatcher()
    }

    /**
     * Dual-layer safety net alongside SmsPaymentReceiver: automatically scans the newest
     * SIM card inbox messages so bKash / Nagad / Rocket / Bank payments are ALWAYS captured
     * into Home & History (and forwarded if arrived in the last 30 min), even on OEMs that
     * delay or throttle SMS_RECEIVED broadcasts.
     */
    private fun startAutoDetectSimPaymentWatcher() {
        viewModelScope.launch {
            delay(1_200L)
            while (isActive) {
                if (repository.hasReadSmsPermission() && !isScanningInbox.value) {
                    val cfg = repository.getConfigSnapshot()
                    if (cfg.autoDetectSimPayments) {
                        val summary = runCatching {
                            repository.scanSimInboxDetailed(limit = 35, autoForwardRecentMinutes = 30L)
                        }.getOrNull()
                        if (summary != null && summary.importedCount > 0) {
                            val label = summary.providersFound.joinToString(", ") { it.displayName }
                            val fwdNote = if (summary.forwardedCount > 0) " • ${summary.forwardedCount} synced" else ""
                            emitMessage("Auto-detected ${summary.importedCount} unclaimed ($label)$fwdNote")
                            if (cfg.isConfigured && cfg.isOnline && cfg.autoSyncUsedStatus) {
                                syncUsedStatusNow(silent = true)
                            }
                            if (deviceSmsState.value.hasLoaded) {
                                refreshDeviceSmsInbox()
                            }
                        }
                    }
                }
                delay(12_000L)
            }
        }
    }

    private fun startMidnightResetWatcher() {
        viewModelScope.launch {
            while (isActive) {
                val waitMs = FormatUtils.millisUntilNextMidnight()
                delay(waitMs + 250L)
                currentDayKey.value = FormatUtils.currentDayKey()
                selectedWeekDayIndex.value = null
            }
        }
    }

    /**
     * Low-battery automatic two-way status sync: every 15 seconds while the app is open,
     * checks the connected website webhook (`event = "sync_status"`) ONLY when gateway is
     * configured, online, Auto-Sync is ON, and there are unclaimed payments locally.
     */
    private fun startClaimStatusSyncWatcher() {
        viewModelScope.launch {
            delay(2_500L)
            while (isActive) {
                val cfg = repository.getConfigSnapshot()
                if (cfg.isConfigured && cfg.isOnline && cfg.autoSyncUsedStatus && !isSyncingClaims.value) {
                    val outcome = runCatching { repository.syncClaimedStatusFromServer() }.getOrNull()
                    if (outcome != null && outcome.attempted && outcome.supported) {
                        lastClaimSyncAt.value = System.currentTimeMillis()
                        if (outcome.newlyClaimedCount > 0) {
                            emitMessage(outcome.message)
                        }
                    }
                }
                delay(15_000L)
            }
        }
    }

    fun refreshDayClock() {
        val latest = FormatUtils.currentDayKey()
        if (latest != currentDayKey.value) {
            currentDayKey.value = latest
            selectedWeekDayIndex.value = null
        }
    }

    fun isValidWebhookUrl(url: String): Boolean = repository.isValidWebhookUrl(url)

    fun setManualModeBypass(bypass: Boolean) {
        viewModelScope.launch { repository.setManualModeBypass(bypass) }
    }

    fun selectThemeColor(color: AppThemeColor) {
        viewModelScope.launch {
            repository.setThemeColor(color)
        }
    }

    fun selectIconColor(icon: AppIconVariant) {
        viewModelScope.launch {
            repository.setIconColor(icon)
            repository.setCustomLogoPath("")
        }
    }

    fun updateCustomPalette(enabled: Boolean, isLight: Boolean, colorsHex: List<Long>) {
        viewModelScope.launch {
            repository.setCustomPalette(enabled, isLight, colorsHex)
        }
    }

    fun selectBackgroundAnim(style: BackgroundAnimStyle) {
        viewModelScope.launch {
            repository.setBackgroundAnim(style)
            repository.setCustomBackgroundMedia("", CustomBgMediaType.NONE)
            emitMessage("Background animation: ${style.label}")
        }
    }

    fun applyCustomLogoPath(path: String) {
        viewModelScope.launch {
            repository.setCustomLogoPath(path)
        }
    }

    fun clearCustomLogo() {
        viewModelScope.launch {
            repository.setCustomLogoPath("")
            emitMessage("Restored built-in OBS logo")
        }
    }

    fun applyCustomBackgroundMedia(path: String, type: CustomBgMediaType) {
        viewModelScope.launch {
            repository.setCustomBackgroundMedia(path, type)
            if (type == CustomBgMediaType.VIDEO) {
                repository.setCustomBgVideoPaused(false)
            }
        }
    }

    fun clearCustomBackgroundMedia() {
        viewModelScope.launch {
            repository.setCustomBackgroundMedia("", CustomBgMediaType.NONE)
            repository.setCustomBgVideoPaused(false)
            emitMessage("Restored built-in background animation")
        }
    }

    fun setCustomBgDim(dim: Float) {
        viewModelScope.launch {
            repository.setCustomBgDim(dim)
        }
    }

    fun setCustomBgVideoSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setCustomBgVideoSoundEnabled(enabled)
            emitMessage(if (enabled) "Background video sound ON" else "Background video muted")
        }
    }

    fun setCustomBgVideoVolume(volume: Float) {
        viewModelScope.launch {
            repository.setCustomBgVideoVolume(volume)
        }
    }

    fun setCustomBgVideoSpeed(speed: Float) {
        viewModelScope.launch {
            repository.setCustomBgVideoSpeed(speed)
            emitMessage("Video speed: ${speed}x")
        }
    }

    fun setCustomBgVideoPaused(paused: Boolean) {
        viewModelScope.launch {
            repository.setCustomBgVideoPaused(paused)
        }
    }

    fun setAutoDetectSimPayments(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoDetectSimPayments(enabled)
            emitMessage(
                if (enabled) "Auto-Detect bKash/Nagad/Rocket ON"
                else "Auto-Detect SIM Payments paused"
            )
            if (enabled) {
                autoDetectFromSimInbox(silent = true, limit = 60, forwardRecentMinutes = 30L)
            }
        }
    }

    fun autoDetectFromSimInbox(
        silent: Boolean = true,
        limit: Int = 50,
        forwardRecentMinutes: Long = 30L
    ) {
        if (!repository.hasReadSmsPermission() || isScanningInbox.value) return
        viewModelScope.launch {
            val cfg = repository.getConfigSnapshot()
            if (silent && !cfg.autoDetectSimPayments) return@launch
            isScanningInbox.value = true
            try {
                val summary = runCatching {
                    repository.scanSimInboxDetailed(
                        limit = limit,
                        autoForwardRecentMinutes = forwardRecentMinutes
                    )
                }.getOrNull()
                if (summary != null && summary.importedCount > 0) {
                    val label = summary.providersFound.joinToString(", ") { it.displayName }
                    val fwdNote = if (summary.forwardedCount > 0) " • ${summary.forwardedCount} synced" else ""
                    emitMessage("Auto-detected ${summary.importedCount} unclaimed ($label)$fwdNote")
                    if (cfg.isConfigured && cfg.isOnline && cfg.autoSyncUsedStatus) {
                        syncUsedStatusNow(silent = true)
                    }
                } else if (!silent) {
                    emitMessage("No new payment SMS found in SIM inbox")
                }
            } finally {
                isScanningInbox.value = false
            }
        }
    }

    fun selectSmsBoxFilter(filter: SmsBoxFilter) {
        deviceSmsState.value = deviceSmsState.value.copy(boxFilter = filter)
    }

    fun refreshDeviceSmsInbox() {
        if (deviceSmsState.value.isLoading) return
        viewModelScope.launch {
            deviceSmsState.value = deviceSmsState.value.copy(isLoading = true)
            val threads = runCatching { repository.loadDeviceSmsThreads(maxMessages = 600) }
                .getOrDefault(emptyList())
            deviceSmsState.value = deviceSmsState.value.copy(
                threads = threads,
                isLoading = false,
                hasLoaded = true
            )
        }
    }

    fun importDeviceSmsMessage(msg: DeviceSmsMessage) {
        viewModelScope.launch {
            val cfg = repository.getConfigSnapshot()
            when (
                val res = repository.importDeviceSmsMessage(
                    sender = msg.address,
                    rawBody = msg.body,
                    timestamp = msg.dateMillis,
                    simLabel = msg.simLabel,
                    forwardNow = cfg.isOnline && cfg.autoForward
                )
            ) {
                is SaveSmsOutcome.Saved ->
                    emitMessage("Imported ${res.entity.provider.displayName} ${FormatUtils.formatTakaCompact(res.entity.amount)} (${res.entity.trxId})")
                is SaveSmsOutcome.DuplicateBlocked ->
                    emitMessage("Already in History (${res.trxId})")
                is SaveSmsOutcome.Ignored ->
                    emitMessage(res.reason)
            }
        }
    }

    fun saveGatewayConnection(
        projectName: String,
        webhookUrl: String,
        secretApiKey: String,
        simSlot: SimSlot,
        enableBkash: Boolean,
        enableNagad: Boolean,
        enableRocket: Boolean,
        enableAllSms: Boolean,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveGatewayConnection(
                projectName = projectName,
                webhookUrl = webhookUrl,
                secretApiKey = secretApiKey,
                simSlot = simSlot,
                enableBkash = enableBkash,
                enableNagad = enableNagad,
                enableRocket = enableRocket,
                enableAllSms = enableAllSms
            )
            lastPingResult.value = null
            emitMessage("Gateway \"$projectName\" saved & connected")
            onSaved()
        }
    }

    fun updateApiCredentials(projectName: String, webhookUrl: String, secretApiKey: String) {
        if (!repository.isValidWebhookUrl(webhookUrl)) {
            emitMessage("Webhook URL must start with https://")
            return
        }
        viewModelScope.launch {
            repository.updateApiCredentials(projectName, webhookUrl, secretApiKey)
            emitMessage("API configuration saved securely")
        }
    }

    fun testConnection(webhookUrl: String, apiKey: String, projectName: String) {
        viewModelScope.launch {
            isTestingConnection.value = true
            val result = repository.testConnection(webhookUrl, apiKey, projectName)
            lastPingResult.value = result
            isTestingConnection.value = false
            emitMessage(if (result.success) "Ping OK: ${result.message}" else "Ping failed: ${result.message}")
        }
    }

    fun clearPingResult() {
        lastPingResult.value = null
    }

    fun toggleOnline(online: Boolean) {
        viewModelScope.launch {
            repository.setOnline(online)
            if (online) {
                emitMessage("SMS Gateway is now Online")
                // Quietly flush queued offline records if auto-forward is enabled
                val cfg = repository.getConfigSnapshot()
                if (cfg.autoForward && uiState.value.unsentQueueCount > 0) {
                    val summary = repository.retryFailedQueue()
                    if (summary.succeeded > 0) {
                        emitMessage("Synced ${summary.succeeded}/${summary.attempted} queued SMS")
                    }
                }
                if (cfg.autoSyncUsedStatus) {
                    syncUsedStatusNow(silent = true)
                }
            } else {
                emitMessage("Gateway paused — incoming SMS queued offline")
            }
        }
    }

    fun setAutoForward(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoForward(enabled) }
    }

    fun setAutoSyncUsedStatus(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSyncUsedStatus(enabled)
            emitMessage(
                if (enabled) "Auto-Sync Used Status ON (every 15s)"
                else "Auto-Sync Used Status OFF"
            )
            if (enabled) {
                syncUsedStatusNow(silent = true)
            }
        }
    }

    fun syncUsedStatusNow(silent: Boolean = false) {
        if (isSyncingClaims.value) return
        viewModelScope.launch {
            val cfg = repository.getConfigSnapshot()
            if (silent && (!cfg.isConfigured || !cfg.isOnline || !cfg.autoSyncUsedStatus)) return@launch
            isSyncingClaims.value = true
            try {
                val outcome = repository.syncClaimedStatusFromServer()
                if (outcome.attempted && outcome.supported) {
                    lastClaimSyncAt.value = System.currentTimeMillis()
                }
                if (!silent) {
                    emitMessage(outcome.message.ifBlank { "Status check complete" })
                } else if (outcome.newlyClaimedCount > 0) {
                    emitMessage(outcome.message)
                }
            } finally {
                isSyncingClaims.value = false
            }
        }
    }

    fun setDuplicateTrxLock(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDuplicateTrxLock(enabled)
            emitMessage(if (enabled) "Duplicate TrxID Lock ON" else "Duplicate TrxID Lock OFF")
        }
    }

    fun setSimSlot(slot: SimSlot) {
        viewModelScope.launch { repository.setSimSlot(slot) }
    }

    fun setProviderEnabled(
        bkash: Boolean? = null,
        nagad: Boolean? = null,
        rocket: Boolean? = null,
        allSms: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.setProviderEnabled(bkash, nagad, rocket, allSms)
        }
    }

    fun selectTimeFilter(filter: TimeFilter) {
        selectedTimeFilter.value = filter
        selectedWeekDayIndex.value = null
    }

    fun setCumulativeMode(cumulative: Boolean) {
        isCumulativeMode.value = cumulative
    }

    fun toggleWeekDay(dayIndex: Int) {
        selectedWeekDayIndex.value = if (selectedWeekDayIndex.value == dayIndex) null else dayIndex
    }

    fun setHistoryQuery(query: String) {
        historyQuery.value = query
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        historyFilter.value = filter
    }

    fun openDetail(id: Long) {
        selectedDetailId.value = id
    }

    fun closeDetail() {
        selectedDetailId.value = null
    }

    fun addRawManualSms(sender: String, rawSms: String, forwardNow: Boolean) {
        viewModelScope.launch {
            when (val res = repository.addRawManualSms(sender, rawSms, forwardNow)) {
                is SaveSmsOutcome.Saved -> {
                    val syncSuffix = when {
                        res.syncResult == null -> "saved to SQLite queue"
                        res.syncResult.success -> "synced to webhook"
                        else -> "sync failed — queued offline"
                    }
                    emitMessage("${res.entity.provider.displayName} +${FormatUtils.formatTakaCompact(res.entity.amount)} ($syncSuffix)")
                }
                is SaveSmsOutcome.DuplicateBlocked -> {
                    emitMessage("Duplicate TrxID ${res.trxId} blocked by lock")
                }
                is SaveSmsOutcome.Ignored -> {
                    emitMessage(res.reason)
                }
            }
        }
    }

    fun addStructuredManualSms(
        provider: PaymentProvider,
        amount: Double,
        trxId: String,
        sender: String,
        forwardNow: Boolean
    ) {
        viewModelScope.launch {
            when (val res = repository.addStructuredManualSms(provider, amount, trxId, sender, null, forwardNow)) {
                is SaveSmsOutcome.Saved -> {
                    val syncSuffix = when {
                        res.syncResult == null -> "saved offline"
                        res.syncResult.success -> "synced"
                        else -> "queued for retry"
                    }
                    emitMessage("Added ${res.entity.trxId} • $syncSuffix")
                }
                is SaveSmsOutcome.DuplicateBlocked -> {
                    emitMessage("Duplicate TrxID ${res.trxId} blocked by lock")
                }
                is SaveSmsOutcome.Ignored -> emitMessage(res.reason)
            }
        }
    }

    fun injectSampleSms(provider: PaymentProvider? = null) {
        viewModelScope.launch {
            when (val res = repository.injectSamplePayment(provider)) {
                is SaveSmsOutcome.Saved -> {
                    emitMessage("Sample ${res.entity.provider.displayName} ${FormatUtils.formatTakaCompact(res.entity.amount)} (${res.entity.trxId}) added")
                }
                is SaveSmsOutcome.DuplicateBlocked -> emitMessage("Duplicate sample skipped")
                is SaveSmsOutcome.Ignored -> emitMessage(res.reason)
            }
        }
    }

    fun scanSimInbox() {
        viewModelScope.launch {
            if (isScanningInbox.value) return@launch
            isScanningInbox.value = true
            val summary = runCatching {
                repository.scanSimInboxDetailed(limit = 150, autoForwardRecentMinutes = 30L)
            }.getOrNull()
            isScanningInbox.value = false
            if (summary != null && summary.importedCount > 0) {
                val label = summary.providersFound.joinToString(", ") { it.displayName }
                val fwdNote = if (summary.forwardedCount > 0) " • ${summary.forwardedCount} synced" else ""
                emitMessage("Imported ${summary.importedCount} unclaimed ($label)$fwdNote")
                syncUsedStatusNow(silent = true)
            } else {
                emitMessage("No new payment SMS found in SIM inbox")
            }
        }
    }

    fun retrySingleSync(id: Long) {
        viewModelScope.launch {
            isRetryingSync.value = true
            val res = repository.retrySingleSync(id)
            isRetryingSync.value = false
            emitMessage(if (res.success) "Webhook synced (${res.message})" else "Retry failed: ${res.message}")
        }
    }

    fun retryFailedQueue() {
        viewModelScope.launch {
            isRetryingSync.value = true
            val summary = repository.retryFailedQueue()
            isRetryingSync.value = false
            val msg = when {
                summary.attempted == 0 -> "All payment SMS are already synced"
                summary.failed == 0 -> "Synced all ${summary.succeeded} queued SMS"
                summary.succeeded == 0 -> "Failed to sync ${summary.failed} queued SMS (check URL / network)"
                else -> "Synced ${summary.succeeded}, ${summary.failed} still queued"
            }
            emitMessage(msg)
        }
    }

    fun verifyTrxId(trxId: String, providerFilter: PaymentProvider?, markAsUsed: Boolean) {
        if (trxId.trim().isEmpty()) {
            emitMessage("Enter a TrxID to check")
            return
        }
        viewModelScope.launch {
            val outcome = repository.verifyTrxId(trxId, providerFilter, markAsUsed)
            verifyOutcome.value = outcome
            when (outcome) {
                is VerifyTrxOutcome.NewlyMarkedUsed ->
                    emitMessage("Claimed ${FormatUtils.formatTaka(outcome.record.amount)} — TrxID locked")
                is VerifyTrxOutcome.AlreadyUsedBlocked ->
                    emitMessage("Blocked: ${outcome.record.trxId} was already used")
                else -> Unit
            }
        }
    }

    fun clearVerifyOutcome() {
        verifyOutcome.value = null
    }

    fun markRecordUsedById(id: Long) {
        viewModelScope.launch {
            val changed = repository.markRecordUsedById(id)
            emitMessage(if (changed) "Marked as Used — moved to Total Received" else "Already marked as Used")
        }
    }

    fun deleteSms(id: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteSms(id)
            if (selectedDetailId.value == id) selectedDetailId.value = null
            if (deleted != null) {
                _snackbarEvents.tryEmit(
                    SnackbarEvent(
                        message = "Deleted — won't auto-detect again",
                        undoDeletedRecord = deleted
                    )
                )
            }
        }
    }

    fun restoreDeletedSms(entity: PaymentSmsEntity) {
        viewModelScope.launch {
            val restored = repository.restoreDeletedSms(entity)
            if (restored) {
                emitMessage("Restored ${entity.provider.displayName} (${entity.trxId})")
            }
        }
    }

    fun clearUsedHistory() {
        viewModelScope.launch {
            val removed = repository.clearUsedHistory()
            selectedDetailId.value = null
            if (removed > 0) {
                emitMessage("Cleared $removed used record${if (removed == 1) "" else "s"} (won't re-appear)")
            } else {
                emitMessage("No used records to clear")
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            selectedDetailId.value = null
            verifyOutcome.value = null
            emitMessage("History cleared — deleted SMS won't auto-detect again")
        }
    }

    fun resetDismissedBlocklist() {
        viewModelScope.launch {
            repository.resetDismissedBlocklist()
            emitMessage("Deleted SMS blocklist reset — tap Scan SIM Inbox to re-import")
        }
    }

    fun disconnectGateway(onDisconnected: () -> Unit) {
        viewModelScope.launch {
            repository.disconnectGateway()
            lastPingResult.value = null
            emitMessage("Gateway disconnected")
            onDisconnected()
        }
    }

    suspend fun buildExportJson(): String = repository.buildExportJson()

    fun emitMessage(text: String) {
        _snackbarEvents.tryEmit(SnackbarEvent(message = text))
    }

    private fun filterHomePayments(
        payments: List<PaymentSmsEntity>,
        timeFilter: TimeFilter,
        isCumulative: Boolean,
        selectedWeekDay: WeekDayItem?,
        nowMs: Long
    ): List<PaymentSmsEntity> {
        if (selectedWeekDay != null) {
            return payments.filter { it.timestamp in selectedWeekDay.startMillis until selectedWeekDay.endMillis }
        }
        val todayStart = FormatUtils.startOfDayMillis(nowMs)
        val dayMs = FormatUtils.DAY_MS
        val hourMs = FormatUtils.HOUR_MS

        return when (timeFilter) {
            TimeFilter.TODAY -> payments.filter { it.timestamp >= todayStart }
            TimeFilter.YESTERDAY -> {
                val start = todayStart - dayMs
                if (isCumulative) payments.filter { it.timestamp >= start }
                else payments.filter { it.timestamp in start until todayStart }
            }
            TimeFilter.HOURS_12 -> payments.filter { it.timestamp >= nowMs - (12L * hourMs) }
            TimeFilter.HOURS_24 -> {
                val start = nowMs - (24L * hourMs)
                if (isCumulative) payments.filter { it.timestamp >= start }
                else payments.filter { it.timestamp >= start }
            }
            TimeFilter.DAYS_2 -> {
                val start = todayStart - (2L * dayMs)
                val end = todayStart - dayMs
                if (isCumulative) payments.filter { it.timestamp >= start }
                else payments.filter { it.timestamp in start until end }
            }
            TimeFilter.DAYS_5 -> {
                val start = todayStart - (5L * dayMs)
                val end = todayStart - (4L * dayMs)
                if (isCumulative) payments.filter { it.timestamp >= start }
                else payments.filter { it.timestamp in start until end }
            }
            TimeFilter.DAYS_6 -> {
                val start = todayStart - (6L * dayMs)
                val end = todayStart - (5L * dayMs)
                if (isCumulative) payments.filter { it.timestamp >= start }
                else payments.filter { it.timestamp in start until end }
            }
            TimeFilter.ALL_TIME -> payments
        }
    }

    private fun filterHistoryPayments(
        payments: List<PaymentSmsEntity>,
        query: String,
        filter: HistoryFilter
    ): List<PaymentSmsEntity> {
        val moneyOnly = payments.filter { it.isMoneyPaymentRecord() }
        val byChip = when (filter) {
            HistoryFilter.ALL -> moneyOnly
            HistoryFilter.SMS -> emptyList()
            HistoryFilter.BKASH -> moneyOnly.filter { it.provider == PaymentProvider.BKASH && it.amount > 0.0 }
            HistoryFilter.NAGAD -> moneyOnly.filter { it.provider == PaymentProvider.NAGAD && it.amount > 0.0 }
            HistoryFilter.ROCKET -> moneyOnly.filter { it.provider == PaymentProvider.ROCKET && it.amount > 0.0 }
            HistoryFilter.UNUSED -> moneyOnly.filter { !it.isUsed }
            HistoryFilter.USED -> moneyOnly.filter { it.isUsed }
            HistoryFilter.SIM_SMS -> moneyOnly.filter { it.source == SmsSource.SIM_SMS }
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return byChip
        return byChip.filter { item ->
            item.trxId.lowercase().contains(q) ||
                item.sender.lowercase().contains(q) ||
                item.provider.displayName.lowercase().contains(q) ||
                item.amount.toString().contains(q) ||
                FormatUtils.formatTaka(item.amount).lowercase().contains(q) ||
                item.rawSms.lowercase().contains(q)
        }
    }

    private fun filterDeviceSmsThreads(
        threads: List<DeviceSmsThread>,
        query: String,
        boxFilter: SmsBoxFilter
    ): List<DeviceSmsThread> {
        val byBox = when (boxFilter) {
            SmsBoxFilter.ALL -> threads
            SmsBoxFilter.INBOX -> threads.filter { t -> t.messages.any { !it.isOutgoing } }
            SmsBoxFilter.SENT -> threads.filter { t -> t.messages.any { it.isOutgoing } }
            SmsBoxFilter.SIM_1 -> threads.filter { "SIM 1" in it.simLabels }
            SmsBoxFilter.SIM_2 -> threads.filter { "SIM 2" in it.simLabels }
        }
        val q = query.trim().lowercase()
        if (q.isEmpty()) return byBox
        return byBox.filter { t ->
            t.address.lowercase().contains(q) ||
                t.latestBody.lowercase().contains(q) ||
                t.messages.any { it.body.lowercase().contains(q) }
        }
    }

    class Factory(
        private val repository: PaymentRepository,
        private val initialConfig: GatewayConfig,
        private val initialManualBypass: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ObsViewModel(repository, initialConfig, initialManualBypass) as T
        }
    }
}
