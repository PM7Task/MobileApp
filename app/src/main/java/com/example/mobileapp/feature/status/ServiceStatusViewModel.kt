package com.example.mobileapp.feature.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.domain.ServiceStatus
import com.example.mobileapp.domain.ServiceStatusRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface StatusUiState {
    data object Checking : StatusUiState
    data class Result(val status: ServiceStatus) : StatusUiState
}

internal class ServiceStatusViewModel(
    private val repository: ServiceStatusRepository,
    private val canReachLocalServer: () -> Boolean,
) : ViewModel() {
    private val mutableState = MutableStateFlow<StatusUiState>(StatusUiState.Checking)
    val state = mutableState.asStateFlow()
    private var check: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (check?.isActive == true) return
        check = viewModelScope.launch {
            mutableState.value = StatusUiState.Checking
            val status = if (canReachLocalServer()) repository.check() else ServiceStatus.LocalPermissionRequired
            mutableState.value = StatusUiState.Result(status)
        }
    }
}
