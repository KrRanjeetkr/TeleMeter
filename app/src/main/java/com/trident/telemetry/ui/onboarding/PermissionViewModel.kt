package com.trident.telemetry.ui.onboarding

import androidx.lifecycle.ViewModel
import com.trident.telemetry.data.repository.LauncherRepository
import com.trident.telemetry.data.repository.UsageStatsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class PermissionState(
    val hasUsageAccess: Boolean = false,
    val isDefaultLauncher: Boolean = false
) {
    /** The telemetry dashboard is usable once Usage access is granted. */
    val isReady: Boolean get() = hasUsageAccess
}

@HiltViewModel
class PermissionViewModel @Inject constructor(
    private val usageStatsRepository: UsageStatsRepository,
    private val launcherRepository: LauncherRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PermissionState())
    val state: StateFlow<PermissionState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** Re-evaluate both grants. Called on every ON_RESUME so returning from Settings updates UI. */
    fun refresh() {
        _state.value = PermissionState(
            hasUsageAccess = usageStatsRepository.hasUsageAccess(),
            isDefaultLauncher = launcherRepository.isDefaultLauncher()
        )
    }

    fun usageAccessAction(): String = usageStatsRepository.usageAccessSettingsAction()
    fun homeSettingsAction(): String = launcherRepository.homeSettingsAction()
}
