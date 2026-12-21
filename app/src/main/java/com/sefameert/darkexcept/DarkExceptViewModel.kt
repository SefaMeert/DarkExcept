package com.sefameert.darkexcept

import android.app.Application
import android.content.ContentResolver
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sefameert.darkexcept.data.AppEntry
import com.sefameert.darkexcept.data.ForceInvertRepository
import com.sefameert.darkexcept.data.InstalledAppsRepository
import com.sefameert.darkexcept.data.RootCommandRunner
import com.sefameert.darkexcept.data.SettingsKeys
import com.sefameert.darkexcept.data.SystemState
import com.sefameert.darkexcept.logic.Compatibility
import com.sefameert.darkexcept.logic.CompatibilityFacts
import com.sefameert.darkexcept.logic.CompatibilityStatus
import com.sefameert.darkexcept.logic.PackageNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class RootStatus { CHECKING, GRANTED, DENIED }

enum class UiError {
    ROOT_REQUIRED,
    NOT_COMPATIBLE,
    READ_FAILED,
    WRITE_FAILED,
    INVALID_PACKAGE,
    APPS_FAILED,
}

data class UiState(
    val rootStatus: RootStatus = RootStatus.CHECKING,
    val compatibility: CompatibilityStatus = CompatibilityStatus.CHECKING,
    val forceInvertEnabled: Boolean = false,
    val excludedPackages: Set<String> = emptySet(),
    val apps: List<AppEntry> = emptyList(),
    val appsLoading: Boolean = true,
    val mainToggleBusy: Boolean = false,
    val pendingPackages: Set<String> = emptySet(),
    val error: UiError? = null,
) {
    val canWrite: Boolean
        get() = rootStatus == RootStatus.GRANTED && compatibility == CompatibilityStatus.SUPPORTED
}

class DarkExceptViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ForceInvertRepository = ForceInvertRepository(RootCommandRunner()),
    private val appsRepository: InstalledAppsRepository = InstalledAppsRepository(application),
) : AndroidViewModel(application) {

    private val contentResolver: ContentResolver = application.contentResolver
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val refreshMutex = Mutex()
    private var debounceJob: Job? = null

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            scheduleSettingsRefresh()
        }
    }

    init {
        registerObservers()
        loadApps()
        refreshSystem()
    }

    fun refreshSystem() {
        viewModelScope.launch {
            refreshMutex.withLock {
                val snapshot = withContext(Dispatchers.IO) {
                    val root = repository.isRootAvailable()
                    if (!root) {
                        Snapshot(false, emptySet(), null)
                    } else {
                        Snapshot(true, repository.observedSettingKeys(), repository.readState())
                    }
                }

                val compatibility = Compatibility.evaluate(
                    CompatibilityFacts(
                        sdkInt = android.os.Build.VERSION.SDK_INT,
                        rootGranted = snapshot.root,
                        observedSettingKeys = snapshot.observedKeys,
                    ),
                )

                _uiState.update { state ->
                    state.copy(
                        rootStatus = if (snapshot.root) RootStatus.GRANTED else RootStatus.DENIED,
                        compatibility = compatibility,
                        forceInvertEnabled = snapshot.state?.forceInvertEnabled
                            ?: state.forceInvertEnabled,
                        excludedPackages = snapshot.state?.excludedPackages?.toSet()
                            ?: state.excludedPackages,
                        error = if (snapshot.root && snapshot.state == null) {
                            UiError.READ_FAILED
                        } else {
                            state.error
                        },
                    )
                }
            }
        }
    }

    fun setForceInvertEnabled(enabled: Boolean) {
        val state = _uiState.value
        if (!state.canWrite) {
            _uiState.update { it.copy(error = blockedError(state)) }
            return
        }
        if (state.mainToggleBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(mainToggleBusy = true, error = null) }
            val result = refreshMutex.withLock {
                withContext(Dispatchers.IO) {
                    repository.setForceInvertEnabled(enabled)
                }
            }
            _uiState.update {
                it.copy(
                    mainToggleBusy = false,
                    forceInvertEnabled = result.actual ?: it.forceInvertEnabled,
                    error = if (result.success) null else UiError.WRITE_FAILED,
                )
            }
        }
    }

    fun setPackageExcluded(packageName: String, excluded: Boolean) {
        val state = _uiState.value
        if (!state.canWrite) {
            _uiState.update { it.copy(error = blockedError(state)) }
            return
        }
        if (packageName in state.pendingPackages) return
        if (!PackageNames.isValid(packageName)) {
            _uiState.update { it.copy(error = UiError.INVALID_PACKAGE) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(pendingPackages = it.pendingPackages + packageName, error = null)
            }
            val result = refreshMutex.withLock {
                withContext(Dispatchers.IO) {
                    repository.setPackageExcluded(packageName, excluded)
                }
            }
            _uiState.update {
                it.copy(
                    pendingPackages = it.pendingPackages - packageName,
                    excludedPackages = result.actualList?.toSet() ?: it.excludedPackages,
                    error = if (result.success) null else UiError.WRITE_FAILED,
                )
            }
        }
    }

    private fun blockedError(state: UiState): UiError =
        if (state.rootStatus != RootStatus.GRANTED) UiError.ROOT_REQUIRED else UiError.NOT_COMPATIBLE

    private fun loadApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                runCatching { appsRepository.loadInstalledApps() }.getOrNull()
            }
            _uiState.update {
                it.copy(
                    apps = apps ?: it.apps,
                    appsLoading = false,
                    error = if (apps == null) UiError.APPS_FAILED else it.error,
                )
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
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            refreshSystem()
        }
    }

    override fun onCleared() {
        contentResolver.unregisterContentObserver(settingsObserver)
        super.onCleared()
    }

    private data class Snapshot(
        val root: Boolean,
        val observedKeys: Set<String>,
        val state: SystemState?,
    )

    private companion object {
        const val DEBOUNCE_MILLIS = 250L
    }
}
