package com.trident.telemetry.ui.screens.storage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trident.telemetry.data.repository.StorageCacheRepository
import com.trident.telemetry.domain.model.StorageSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StorageUiState(
    val loading: Boolean = true,
    val clearing: Boolean = false,
    val summary: StorageSummary = StorageSummary.EMPTY,
    /** Bytes freed by the most recent Clear Cache run, or null if none has run this session. */
    val lastFreedBytes: Long? = null
)

@HiltViewModel
class StorageViewModel @Inject constructor(
    private val storageCacheRepository: StorageCacheRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StorageUiState())
    val uiState: StateFlow<StorageUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            val summary = storageCacheRepository.getStorageSummary()
            _uiState.update { it.copy(loading = false, summary = summary) }
        }
    }

    /**
     * One-tap cleanup for THIS app only: silently deletes its cache, code-cache, external-cache and
     * leftover temp files, then refreshes the summary. It never touches the app's real data (the
     * Room database, DataStore settings and persistent files are left untouched) and never navigates
     * to other apps or system screens. Ignored while a clear is already in progress.
     */
    fun clearCache() {
        if (_uiState.value.clearing) return
        viewModelScope.launch {
            _uiState.update { it.copy(clearing = true, lastFreedBytes = null) }
            val result = storageCacheRepository.clearOwnCacheAndTemp()
            val summary = storageCacheRepository.getStorageSummary()
            _uiState.update {
                it.copy(clearing = false, summary = summary, lastFreedBytes = result.freedBytes)
            }
        }
    }
}
