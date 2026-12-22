package com.sefameert.darkexcept

import android.app.Application
import android.content.ComponentName
import android.content.ContentResolver
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sefameert.darkexcept.data.AppEntry
import com.sefameert.darkexcept.data.CompatibilityPreferences
import com.sefameert.darkexcept.data.CompatibilityRecordPolicy
import com.sefameert.darkexcept.data.ForceInvertRepository
import com.sefameert.darkexcept.data.InstalledAppsRepository
import com.sefameert.darkexcept.data.PrivilegePreferences
import com.sefameert.darkexcept.data.RootCommandRunner
import com.sefameert.darkexcept.data.SettingsKeys
import com.sefameert.darkexcept.logic.Compatibility
import com.sefameert.darkexcept.logic.CompatibilityEvidence
import com.sefameert.darkexcept.logic.CompatibilityStatus
import com.sefameert.darkexcept.logic.PackageNames
import com.sefameert.darkexcept.privilege.AidlSettingsService
import com.sefameert.darkexcept.privilege.AutoConnectPolicy
import com.sefameert.darkexcept.privilege.BackendSelectionPolicy
import com.sefameert.darkexcept.privilege.CompatibilityResultPolicy
import com.sefameert.darkexcept.privilege.CompatibilitySession
import com.sefameert.darkexcept.privilege.CompatibilitySessionAction
import com.sefameert.darkexcept.privilege.CompatibilityState
import com.sefameert.darkexcept.privilege.IShizukuSettingsService
import com.sefameert.darkexcept.privilege.PrivilegeBackend
import com.sefameert.darkexcept.privilege.PrivilegePolicy
import com.sefameert.darkexcept.privilege.SettingsService
import com.sefameert.darkexcept.privilege.ShizukuReadiness
import com.sefameert.darkexcept.privilege.ShizukuSettingsRunner
import com.sefameert.darkexcept.privilege.ShizukuSettingsService
import com.sefameert.darkexcept.privilege.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class RootStatus {
    NOT_CHECKED,
    CHECKING,
    GRANTED,
    UNAVAILABLE,
}

data class UiState(
    val backend: PrivilegeBackend = PrivilegeBackend.ROOT,
    val rootChecking: Boolean = false,
    val rootStatus: RootStatus = RootStatus.NOT_CHECKED,
    val rootDetail: String? = null,
    val binderAvailable: Boolean = false,
    val permissionGranted: Boolean = false,
    val serviceConnected: Boolean = false,
    val connecting: Boolean = false,
    val autoConnectAttempts: Int = 0,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
    val shizukuServerUid: Int? = null,
    val userServiceUid: Int? = null,
    val compatibility: CompatibilityStatus = CompatibilityStatus.UNVERIFIED,
    val forceInvertEnabled: Boolean? = null,
    val excludedPackages: Set<String>? = null,
    val apps: List<AppEntry> = emptyList(),
    val appsLoading: Boolean = true,
    val mainToggleBusy: Boolean = false,
    val pendingPackages: Set<String> = emptySet(),
    val refreshing: Boolean = false,
    val modalError: AppError? = null,
) {
    val privilegeReady: Boolean
        get() = when (backend) {
            PrivilegeBackend.ROOT -> rootStatus == RootStatus.GRANTED
            PrivilegeBackend.SHIZUKU ->
                binderAvailable && permissionGranted && serviceConnected
        }

    val canWrite: Boolean
        get() = privilegeReady && compatibility != CompatibilityStatus.UNSUPPORTED
}

class DarkExceptViewModel @JvmOverloads constructor(
    application: Application,
    private val rootRepository: ForceInvertRepository = ForceInvertRepository(RootCommandRunner()),
    private val appsRepository: InstalledAppsRepository = InstalledAppsRepository(application),
    private val preferences: PrivilegePreferences = PrivilegePreferences(application),
    private val compatibilityPreferences: CompatibilityPreferences =
        CompatibilityPreferences(application),
) : AndroidViewModel(application) {

    private val appPackageName = application.packageName
    private val contentResolver: ContentResolver = application.contentResolver
    private val _uiState = MutableStateFlow(
        UiState(
            backend = preferences.loadBackend(),
            compatibility = initialCompatibilityStatus(),
        ),
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    /** A stored success is shown immediately, so a normal launch has no checking flicker. */
    private fun initialCompatibilityStatus(): CompatibilityStatus {
        val valid = CompatibilityRecordPolicy.isValid(
            record = compatibilityPreferences.load(),
            backend = preferences.loadBackend(),
            sdkInt = android.os.Build.VERSION.SDK_INT,
            fingerprint = android.os.Build.FINGERPRINT,
        )
        return if (valid) CompatibilityStatus.SUPPORTED else CompatibilityStatus.UNVERIFIED
    }

    private val _snackbar = MutableSharedFlow<AppError>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<AppError> = _snackbar.asSharedFlow()

    private val refreshMutex = Mutex()
    private var coldStart = true
    private var compatibilityGeneration = 0
    private val compatibilitySession = CompatibilitySession()
    private var debounceJob: Job? = null
    private var autoConnectJob: Job? = null
    private var shizukuService: SettingsService? = null
    private var shizukuRunner: ShizukuSettingsRunner? = null

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            scheduleSettingsRefresh()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        _uiState.update { it.copy(autoConnectAttempts = 0) }
        updateShizukuStatus()
        maybeAutoConnect()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        onShizukuBinderLost()
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == PERMISSION_REQUEST_CODE) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                _uiState.update {
                    it.copy(
                        permissionGranted = granted,
                        autoConnectAttempts = if (granted) 0 else it.autoConnectAttempts,
                    )
                }
                updateShizukuStatus()
                if (granted) {
                    reevaluateBackend()
                    maybeRunCompatibilityCheck()
                } else {
                    _snackbar.tryEmit(AppError(AppErrorKind.SHIZUKU_PERMISSION_DENIED))
                }
            }
        }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (_uiState.value.backend != PrivilegeBackend.SHIZUKU) {
                runCatching { Shizuku.unbindUserService(userServiceArgs, this, true) }
                return
            }
            if (_uiState.value.serviceConnected) return

            if (binder == null || !binder.pingBinder()) {
                _uiState.update {
                    it.copy(
                        connecting = false,
                        serviceConnected = false,
                        shizukuStatus = ShizukuStatus.ERROR,
                    )
                }
                showModal(AppError(AppErrorKind.SHIZUKU_CONNECTION_FAILED, "Invalid binder"))
                return
            }

            val service = AidlSettingsService(IShizukuSettingsService.Stub.asInterface(binder))
            val uid = runCatching { service.getUid() }.getOrNull()
            shizukuService = service
            shizukuRunner = ShizukuSettingsRunner(service)
            _uiState.update {
                it.copy(
                    connecting = false,
                    serviceConnected = true,
                    userServiceUid = uid,
                    shizukuStatus = ShizukuStatus.CONNECTED,
                )
            }
            refreshSystemState()
            reevaluateBackend()
            maybeRunCompatibilityCheck()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shizukuService = null
            shizukuRunner = null
            _uiState.update {
                val shizukuIsActive = it.backend == PrivilegeBackend.SHIZUKU
                it.copy(
                    connecting = false,
                    serviceConnected = false,
                    userServiceUid = null,
                    shizukuStatus = if (it.binderAvailable) {
                        ShizukuStatus.READY
                    } else {
                        ShizukuStatus.NOT_RUNNING
                    },
                    compatibility = if (shizukuIsActive) {
                        CompatibilityStatus.UNVERIFIED
                    } else {
                        it.compatibility
                    },
                    forceInvertEnabled = if (shizukuIsActive) null else it.forceInvertEnabled,
                    excludedPackages = if (shizukuIsActive) null else it.excludedPackages,
                )
            }
            updateShizukuStatus()
            maybeAutoConnect()
            reevaluateBackend()
            maybeRunCompatibilityCheck()
        }
    }

    private val userServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(appPackageName, ShizukuSettingsService::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
            .tag("darkexcept-settings")
    }

    init {
        registerObservers()
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        loadApps()
        updateShizukuStatus()
        if (_uiState.value.binderAvailable && _uiState.value.permissionGranted) {
            // Shizuku is usable: do not trigger a Root permission prompt just to probe it.
            reevaluateBackend(coldStart = coldStart)
            coldStart = false
            maybeRunCompatibilityCheck()
        } else {
            checkRoot()
        }
        maybeAutoConnect()
        refreshSystemState()
    }

    /**
     * Switches the active backend without user interaction. The persisted preference is a
     * starting hint only; [BackendSelectionPolicy] decides the active method.
     */
    private fun activateBackend(backend: PrivilegeBackend) {
        if (backend == _uiState.value.backend) return

        compatibilityGeneration++
        _uiState.update {
            it.copy(
                backend = backend,
                compatibility = CompatibilityStatus.UNVERIFIED,
                forceInvertEnabled = null,
                excludedPackages = null,
                autoConnectAttempts = if (backend == PrivilegeBackend.SHIZUKU) {
                    0
                } else {
                    it.autoConnectAttempts
                },
            )
        }

        if (backend == PrivilegeBackend.SHIZUKU) {
            updateShizukuStatus()
            maybeAutoConnect()
        }
        refreshSystemState()
        maybeRunCompatibilityCheck()
    }

    /**
     * Re-applies the backend selection policy after a Root or Shizuku status change. A
     * cold start prefers Shizuku when both methods are usable; afterwards the working
     * method is kept until it is lost.
     */
    private fun reevaluateBackend(coldStart: Boolean = false) {
        val state = _uiState.value
        val shizukuAvailable = state.serviceConnected ||
            (
                state.binderAvailable &&
                    state.permissionGranted &&
                    state.shizukuStatus != ShizukuStatus.ERROR &&
                    !AutoConnectPolicy.isExhausted(state.autoConnectAttempts)
                )
        val selected = BackendSelectionPolicy.select(
            active = state.backend,
            rootAvailable = state.rootStatus == RootStatus.GRANTED,
            shizukuAvailable = shizukuAvailable,
            coldStart = coldStart,
        )
        if (selected != null && selected != state.backend) {
            activateBackend(selected)
        } else if (selected == PrivilegeBackend.SHIZUKU) {
            maybeAutoConnect()
        }
    }

    /** Explicit user action from the "Shizuku access" button. */
    fun requestShizukuAccess() {
        if (!_uiState.value.permissionGranted) {
            requestShizukuPermission()
            return
        }
        _uiState.update { it.copy(autoConnectAttempts = 0) }
        activateBackend(PrivilegeBackend.SHIZUKU)
        maybeAutoConnect()
    }

    fun checkRoot() {
        if (_uiState.value.rootChecking) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    rootChecking = true,
                    rootStatus = RootStatus.CHECKING,
                    rootDetail = null,
                )
            }
            val probe = withContext(Dispatchers.IO) { rootRepository.probeRoot() }
            _uiState.update {
                val rootIsActive = it.backend == PrivilegeBackend.ROOT
                it.copy(
                    rootChecking = false,
                    rootStatus = if (probe.available) RootStatus.GRANTED else RootStatus.UNAVAILABLE,
                    rootDetail = probe.detail,
                    compatibility = if (rootIsActive && !probe.available) {
                        CompatibilityStatus.UNVERIFIED
                    } else {
                        it.compatibility
                    },
                    forceInvertEnabled = if (rootIsActive && !probe.available) {
                        null
                    } else {
                        it.forceInvertEnabled
                    },
                    excludedPackages = if (rootIsActive && !probe.available) {
                        null
                    } else {
                        it.excludedPackages
                    },
                )
            }
            if (probe.available && _uiState.value.backend == PrivilegeBackend.ROOT) {
                refreshSystemState()
            }
            reevaluateBackend(coldStart = coldStart)
            coldStart = false
            maybeRunCompatibilityCheck()
        }
    }

    fun requestShizukuPermission() {
        val state = _uiState.value
        if (!state.binderAvailable) {
            _snackbar.tryEmit(AppError(AppErrorKind.SHIZUKU_NOT_RUNNING))
            return
        }
        if (runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            showModal(AppError(AppErrorKind.SHIZUKU_CONNECTION_FAILED, "Shizuku pre-v11"))
            return
        }
        runCatching { Shizuku.requestPermission(PERMISSION_REQUEST_CODE) }
            .onFailure {
                showModal(AppError(AppErrorKind.SHIZUKU_CONNECTION_FAILED, it.message))
            }
    }

    /**
     * Called when the activity returns to the foreground. Re-checks Shizuku once; it does
     * not poll. A permission granted outside the app resets the bounded attempt counter and
     * may trigger auto-connect.
     */
    fun onForeground() {
        val binder = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binder) {
            autoConnectJob?.cancel()
            autoConnectJob = null
            shizukuService = null
            shizukuRunner = null
            _uiState.update {
                val shizukuIsActive = it.backend == PrivilegeBackend.SHIZUKU
                it.copy(
                    serviceConnected = false,
                    connecting = false,
                    userServiceUid = null,
                    compatibility = if (shizukuIsActive) {
                        CompatibilityStatus.UNVERIFIED
                    } else {
                        it.compatibility
                    },
                    forceInvertEnabled = if (shizukuIsActive) null else it.forceInvertEnabled,
                    excludedPackages = if (shizukuIsActive) null else it.excludedPackages,
                )
            }
            updateShizukuStatus()
            checkRootIfNotProbed()
        } else {
            val previousPermission = _uiState.value.permissionGranted
            val granted = runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
            if (AutoConnectPolicy.shouldResetAttempts(previousPermission, granted)) {
                _uiState.update { it.copy(autoConnectAttempts = 0) }
            }
            updateShizukuStatus()
            if (granted) {
                reevaluateBackend()
            }
        }

        if (_uiState.value.backend == PrivilegeBackend.ROOT &&
            _uiState.value.rootStatus == RootStatus.GRANTED
        ) {
            refreshSystemState()
        }
        maybeRunCompatibilityCheck()
    }

    fun refreshSystemState() {
        val repository = activeRepository()
        if (repository == null) {
            _uiState.update {
                it.copy(
                    forceInvertEnabled = null,
                    excludedPackages = null,
                )
            }
            return
        }

        viewModelScope.launch {
            refreshMutex.withLock {
                _uiState.update { it.copy(refreshing = true) }
                val systemState = withContext(Dispatchers.IO) { repository.readState() }
                _uiState.update {
                    it.copy(
                        refreshing = false,
                        forceInvertEnabled = systemState?.forceInvertEnabled,
                        excludedPackages = systemState?.excludedPackages?.toSet(),
                    )
                }
                if (systemState == null) {
                    // A failed read invalidates a stored success until access is healthy again.
                    invalidateCompatibilityRecord()
                    _uiState.update { it.copy(compatibility = CompatibilityStatus.UNVERIFIED) }
                    showModal(
                        AppError(
                            AppErrorKind.SETTINGS_READ_FAILED,
                            "The selected backend could not read the force-invert settings.",
                        ),
                    )
                }
            }
        }
    }

    /**
     * Runs the compatibility probe only when the privilege becomes available, when the
     * active method changes, or when a lost privilege is regained. It shares the refresh
     * mutex with user operations and never polls.
     */
    private fun maybeRunCompatibilityCheck() {
        val state = _uiState.value
        val action = compatibilitySession.onState(
            state = CompatibilityState(
                backend = state.backend,
                rootReady = state.rootStatus == RootStatus.GRANTED,
                shizukuReady = state.shizukuStatus == ShizukuStatus.CONNECTED,
                sdkInt = android.os.Build.VERSION.SDK_INT,
                fingerprint = android.os.Build.FINGERPRINT,
            ),
            records = compatibilityPreferences,
            hint = preferences,
        )

        when (action) {
            CompatibilitySessionAction.RUN_PROBE -> runCompatibilityCheck(state.backend)

            // A valid record already covers this backend, SDK, and system build.
            CompatibilitySessionAction.USE_RECORD -> {
                if (state.compatibility != CompatibilityStatus.SUPPORTED) {
                    _uiState.update { it.copy(compatibility = CompatibilityStatus.SUPPORTED) }
                }
            }

            CompatibilitySessionAction.NONE -> Unit
        }
    }

    private fun runCompatibilityCheck(backend: PrivilegeBackend) {
        val repository = activeRepository() ?: return
        val generation = compatibilityGeneration
        val sdkInt = android.os.Build.VERSION.SDK_INT
        val fingerprint = android.os.Build.FINGERPRINT

        viewModelScope.launch {
            refreshMutex.withLock {
                if (!applyCompatibility(backend, generation, CompatibilityStatus.CHECKING)) {
                    return@withLock
                }
                if (sdkInt < Compatibility.REQUIRED_SDK) {
                    applyCompatibility(backend, generation, CompatibilityStatus.UNSUPPORTED)
                    return@withLock
                }

                // Do not start the write probe while normal reads fail.
                val readable = withContext(Dispatchers.IO) { repository.readState() != null }
                if (!readable) {
                    invalidateCompatibilityRecord()
                    applyCompatibility(backend, generation, CompatibilityStatus.UNVERIFIED)
                    return@withLock
                }

                val result = withContext(Dispatchers.IO) { repository.checkCompatibility() }
                val status = Compatibility.evaluate(
                    CompatibilityEvidence(
                        sdkInt = sdkInt,
                        privilegeGranted = _uiState.value.privilegeReady,
                        enabledKey = result.enabledKey,
                        disableKey = result.disableKey,
                        enableKey = result.enableKey,
                    ),
                )
                if (!applyCompatibility(backend, generation, status)) return@withLock
                compatibilitySession.onProbeResult(
                    backend = backend,
                    currentBackend = _uiState.value.backend,
                    generation = generation,
                    currentGeneration = compatibilityGeneration,
                    sdkInt = sdkInt,
                    fingerprint = fingerprint,
                    status = status,
                    records = compatibilityPreferences,
                )
            }
        }
    }

    private fun invalidateCompatibilityRecord() {
        compatibilitySession.onRecordInvalidated(compatibilityPreferences)
    }

    /**
     * Applies a probe result only if the method and the generation it was started for are
     * still current, so an old method's result can never overwrite a new one.
     */
    private fun applyCompatibility(
        backend: PrivilegeBackend,
        generation: Int,
        status: CompatibilityStatus,
    ): Boolean {
        if (!CompatibilityResultPolicy.isCurrent(
                resultBackend = backend,
                currentBackend = _uiState.value.backend,
                resultGeneration = generation,
                currentGeneration = compatibilityGeneration,
            )
        ) {
            return false
        }
        _uiState.update { it.copy(compatibility = status) }
        return true
    }

    fun setForceInvertEnabled(enabled: Boolean) {
        val state = _uiState.value
        val repository = activeRepository()
        if (repository == null) {
            _snackbar.tryEmit(privilegeError(state))
            return
        }
        if (!state.canWrite) {
            _snackbar.tryEmit(AppError(AppErrorKind.ROM_UNVERIFIED))
            return
        }
        if (state.mainToggleBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(mainToggleBusy = true) }
            val result = refreshMutex.withLock {
                withContext(Dispatchers.IO) {
                    repository.setForceInvertEnabled(enabled)
                }
            }
            _uiState.update {
                it.copy(
                    mainToggleBusy = false,
                    forceInvertEnabled = result.actual,
                    compatibility = if (result.success) {
                        CompatibilityStatus.SUPPORTED
                    } else {
                        it.compatibility
                    },
                )
            }
            if (!result.success) {
                showModal(
                    AppError(
                        AppErrorKind.SETTINGS_WRITE_FAILED,
                        "Requested expanded dark theme = $enabled, actual = ${result.actual}.",
                    ),
                )
            }
        }
    }

    fun setPackageExcluded(packageName: String, excluded: Boolean) {
        val state = _uiState.value
        if (!PackageNames.isValid(packageName)) {
            _snackbar.tryEmit(AppError(AppErrorKind.INVALID_PACKAGE))
            return
        }
        if (packageName in state.pendingPackages) return

        val repository = activeRepository()
        if (repository == null) {
            _snackbar.tryEmit(privilegeError(state))
            return
        }
        if (!state.canWrite) {
            _snackbar.tryEmit(AppError(AppErrorKind.ROM_UNVERIFIED))
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(pendingPackages = it.pendingPackages + packageName)
            }
            val result = refreshMutex.withLock {
                withContext(Dispatchers.IO) {
                    repository.setPackageExcluded(packageName, excluded)
                }
            }
            _uiState.update {
                it.copy(
                    pendingPackages = it.pendingPackages - packageName,
                    excludedPackages = result.actualList?.toSet(),
                    compatibility = if (result.success) {
                        CompatibilityStatus.SUPPORTED
                    } else {
                        it.compatibility
                    },
                )
            }
            if (!result.success) {
                showModal(
                    AppError(
                        AppErrorKind.SETTINGS_WRITE_FAILED,
                        "Package $packageName: requested excluded = $excluded, " +
                            "actual = ${result.actualExcluded}.",
                    ),
                )
            }
        }
    }

    fun dismissModal() {
        _uiState.update { it.copy(modalError = null) }
    }

    private fun activeRepository(): ForceInvertRepository? {
        val state = _uiState.value
        return when (state.backend) {
            PrivilegeBackend.ROOT ->
                if (state.rootStatus == RootStatus.GRANTED) rootRepository else null

            PrivilegeBackend.SHIZUKU -> shizukuRunner?.let { ForceInvertRepository(it) }
        }
    }

    private fun privilegeError(state: UiState): AppError = when (state.backend) {
        PrivilegeBackend.ROOT -> AppError(AppErrorKind.ROOT_UNAVAILABLE, state.rootDetail)
        PrivilegeBackend.SHIZUKU -> AppError(
            AppErrorKind.SHIZUKU_CONNECTION_FAILED,
            "Shizuku status: ${state.shizukuStatus}",
        )
    }

    private fun showModal(error: AppError) {
        _uiState.update { it.copy(modalError = error) }
    }

    private fun updateShizukuStatus() {
        val binder = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val preV11 = if (binder) {
            runCatching { Shizuku.isPreV11() }.getOrDefault(false)
        } else {
            false
        }
        val granted = if (binder && !preV11) {
            runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }
        val rationale = if (binder && !preV11 && !granted) {
            runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)
        } else {
            false
        }
        val serverUid = if (binder) {
            runCatching { Shizuku.getUid() }.getOrNull()
        } else {
            null
        }

        _uiState.update {
            it.copy(
                binderAvailable = binder,
                permissionGranted = granted,
                shizukuServerUid = serverUid,
                shizukuStatus = PrivilegePolicy.shizukuStatus(
                    binderAvailable = binder,
                    preV11 = preV11,
                    permissionGranted = granted,
                    showRationale = rationale,
                    connecting = it.connecting,
                    connected = it.serviceConnected,
                ),
            )
        }
    }

    private fun onShizukuBinderLost() {
        autoConnectJob?.cancel()
        autoConnectJob = null
        shizukuService = null
        shizukuRunner = null
        _uiState.update {
            val shizukuIsActive = it.backend == PrivilegeBackend.SHIZUKU
            it.copy(
                binderAvailable = false,
                permissionGranted = false,
                serviceConnected = false,
                connecting = false,
                shizukuStatus = ShizukuStatus.NOT_RUNNING,
                shizukuServerUid = null,
                userServiceUid = null,
                autoConnectAttempts = 0,
                compatibility = if (shizukuIsActive) {
                    CompatibilityStatus.UNVERIFIED
                } else {
                    it.compatibility
                },
                forceInvertEnabled = if (shizukuIsActive) null else it.forceInvertEnabled,
                excludedPackages = if (shizukuIsActive) null else it.excludedPackages,
            )
        }
        checkRootIfNotProbed()
        reevaluateBackend()
    }

    private fun bindUserService() {
        val state = _uiState.value
        if (state.backend != PrivilegeBackend.SHIZUKU) return
        if (!state.binderAvailable || !state.permissionGranted) return
        if (state.connecting || state.serviceConnected) return

        _uiState.update {
            it.copy(connecting = true, shizukuStatus = ShizukuStatus.CONNECTING)
        }
        runCatching { Shizuku.bindUserService(userServiceArgs, userServiceConnection) }
            .onFailure {
                _uiState.update { state ->
                    state.copy(connecting = false, shizukuStatus = ShizukuStatus.ERROR)
                }
                showModal(AppError(AppErrorKind.SHIZUKU_CONNECTION_FAILED, it.message))
            }
    }

    /**
     * Bounded auto-connect loop. It only runs for the Shizuku backend, waits for each bind
     * result, and stops after [AutoConnectPolicy.MAX_ATTEMPTS] until an external event
     * resets the counter.
     */
    private fun checkRootIfNotProbed() {
        val state = _uiState.value
        if (!state.rootChecking && state.rootStatus == RootStatus.NOT_CHECKED) {
            checkRoot()
        }
    }

    private fun maybeAutoConnect() {
        if (autoConnectJob?.isActive == true) return

        autoConnectJob = viewModelScope.launch {
            while (true) {
                val state = _uiState.value
                if (!AutoConnectPolicy.shouldAttempt(
                        backend = state.backend,
                        binderAvailable = state.binderAvailable,
                        permissionGranted = state.permissionGranted,
                        serviceConnected = state.serviceConnected,
                        connecting = state.connecting,
                        attempts = state.autoConnectAttempts,
                    )
                ) {
                    if (AutoConnectPolicy.isExhausted(state.autoConnectAttempts) &&
                        state.backend == PrivilegeBackend.SHIZUKU &&
                        state.binderAvailable &&
                        state.permissionGranted &&
                        !state.serviceConnected
                    ) {
                        _uiState.update { it.copy(shizukuStatus = ShizukuStatus.ERROR) }
                        checkRootIfNotProbed()
                        reevaluateBackend()
                    }
                    break
                }

                if (state.autoConnectAttempts > 0) {
                    delay(AutoConnectPolicy.delayMillis(state.autoConnectAttempts))
                }

                val current = _uiState.value
                if (!AutoConnectPolicy.shouldAttempt(
                        backend = current.backend,
                        binderAvailable = current.binderAvailable,
                        permissionGranted = current.permissionGranted,
                        serviceConnected = current.serviceConnected,
                        connecting = current.connecting,
                        attempts = current.autoConnectAttempts,
                    )
                ) {
                    break
                }

                _uiState.update { it.copy(autoConnectAttempts = it.autoConnectAttempts + 1) }
                bindUserService()

                val settled = withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                    _uiState.first { !it.connecting }
                }
                if (settled == null) {
                    runCatching {
                        Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
                    }
                    _uiState.update {
                        it.copy(connecting = false, shizukuStatus = ShizukuStatus.ERROR)
                    }
                }

                if (_uiState.value.serviceConnected) break
            }
        }
    }

    private fun loadApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                runCatching { appsRepository.loadInstalledApps() }.getOrNull()
            }
            _uiState.update {
                it.copy(
                    apps = apps ?: it.apps,
                    appsLoading = false,
                )
            }
            if (apps == null) {
                _snackbar.tryEmit(AppError(AppErrorKind.APPS_LOAD_FAILED))
            }
        }
    }

    private fun registerObservers() {
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(SettingsKeys.FORCE_INVERT_ENABLED_SECURE),
            false,
            settingsObserver,
        )
        SettingsKeys.system.forEach { key ->
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(key),
                false,
                settingsObserver,
            )
        }
    }

    private fun scheduleSettingsRefresh() {
        if (activeRepository() == null) return
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            refreshSystemState()
        }
    }

    override fun onCleared() {
        autoConnectJob?.cancel()
        debounceJob?.cancel()
        runCatching { Shizuku.removeBinderReceivedListener(binderReceivedListener) }
        runCatching { Shizuku.removeBinderDeadListener(binderDeadListener) }
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        if (_uiState.value.serviceConnected || _uiState.value.connecting) {
            runCatching {
                Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
            }
        }
        contentResolver.unregisterContentObserver(settingsObserver)
        super.onCleared()
    }

    private companion object {
        const val DEBOUNCE_MILLIS = 250L
        const val PERMISSION_REQUEST_CODE = 1001
        const val CONNECT_TIMEOUT_MS = 15_000L
    }
}
