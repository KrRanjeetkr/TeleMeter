package com.trident.telemetry.ui.screens.drawer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trident.telemetry.data.repository.InstalledApp
import com.trident.telemetry.data.repository.InstalledAppsProvider
import com.trident.telemetry.data.repository.LauncherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DrawerUiState(
    val loading: Boolean = true,
    val apps: List<InstalledApp> = emptyList(),
    val query: String = ""
)

@HiltViewModel
class DrawerViewModel @Inject constructor(
    private val installedAppsProvider: InstalledAppsProvider,
    private val launcherRepository: LauncherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DrawerUiState())
    val uiState: StateFlow<DrawerUiState> = _uiState.asStateFlow()

    private var allApps: List<InstalledApp> = emptyList()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            installedAppsProvider.refresh()
            allApps = installedAppsProvider.getLaunchable()
            _uiState.update { it.copy(loading = false, apps = filter(allApps, it.query)) }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query, apps = filter(allApps, query)) }
    }

    fun launchApp(packageName: String) {
        launcherRepository.launchApp(packageName)
    }

    fun openAppInfo(packageName: String) {
        launcherRepository.openAppInfo(packageName)
    }

    private fun filter(apps: List<InstalledApp>, query: String): List<InstalledApp> =
        if (query.isBlank()) {
            apps
        } else {
            apps.filter {
                it.appName.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
}
