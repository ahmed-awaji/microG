package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.QuickAppRepository
import com.example.model.CloudUiState
import com.example.model.QuickAppTargetTab
import com.example.model.QuickLink
import com.example.model.QuickLinkType
import com.example.model.ScanSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuickAppViewModel(
    private val repository: QuickAppRepository
) : ViewModel() {

    val quickLinksState: StateFlow<CloudUiState<List<QuickLink>>> = repository.observeQuickLinks()
        .map<List<QuickLink>, CloudUiState<List<QuickLink>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(CloudUiState.Error(rootError.message ?: "Failed to load Quick App links"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    val scanHistoryState: StateFlow<CloudUiState<List<ScanSnapshot>>> = repository.observeScanHistory()
        .map<List<ScanSnapshot>, CloudUiState<List<ScanSnapshot>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(CloudUiState.Error(rootError.message ?: "Failed to load scan history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun saveQuickLink(
        existingId: String?,
        title: String,
        targetUrl: String,
        linkType: QuickLinkType,
        targetTab: QuickAppTargetTab,
        description: String?,
        onSuccess: () -> Unit
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existingId.isNullOrBlank()) {
                repository.createQuickLink(title, targetUrl, linkType, targetTab, description)
            } else {
                repository.updateQuickLink(existingId, title, targetUrl, linkType, targetTab, description)
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (existingId.isNullOrBlank()) "QR_SAVED" else "QR_UPDATED"
                    onSuccess()
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Failed to save Quick Link"
                }
            )
        }
    }

    fun deleteQuickLink(linkId: String) {
        viewModelScope.launch {
            val result = repository.deleteQuickLink(linkId)
            result.fold(
                onSuccess = { _actionMessage.value = "QR_DELETED" },
                onFailure = { e -> _actionMessage.value = e.localizedMessage ?: "Failed to delete Quick Link" }
            )
        }
    }

    fun saveScanSnapshot(
        deviceModel: String,
        emuiVersion: String,
        completedPoints: Int,
        hwVariants: Int
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveScanSnapshot(deviceModel, emuiVersion, completedPoints, hwVariants)
            _isSaving.value = false
            result.fold(
                onSuccess = { _actionMessage.value = "SNAPSHOT_SAVED" },
                onFailure = { e -> _actionMessage.value = e.localizedMessage ?: "Failed to save scan snapshot" }
            )
        }
    }

    fun deleteScanSnapshot(scanId: String) {
        viewModelScope.launch {
            val result = repository.deleteScanSnapshot(scanId)
            result.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Failed to delete snapshot"
            }
        }
    }
}
