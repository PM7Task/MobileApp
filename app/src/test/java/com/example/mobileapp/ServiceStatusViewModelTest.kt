package com.example.mobileapp

import com.example.mobileapp.domain.ServiceStatus
import com.example.mobileapp.domain.ServiceStatusRepository
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import com.example.mobileapp.feature.status.StatusUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceStatusViewModelTest {
    @Test
    fun coalescesRefreshesWhileCheckIsRunningAndAllowsRetryAfterCompletion() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val pending = CompletableDeferred<ServiceStatus>()
            var requests = 0
            val repository = object : ServiceStatusRepository {
                override suspend fun check(): ServiceStatus {
                    requests++
                    return if (requests == 1) pending.await() else ServiceStatus.Available
                }
            }
            val model = ServiceStatusViewModel(repository) { true }
            runCurrent()
            model.refresh()
            runCurrent()
            assertEquals(1, requests)
            assertEquals(StatusUiState.Checking, model.state.value)

            pending.complete(ServiceStatus.Offline)
            runCurrent()
            assertEquals(StatusUiState.Result(ServiceStatus.Offline), model.state.value)
            model.refresh()
            runCurrent()
            assertEquals(2, requests)
            assertEquals(StatusUiState.Result(ServiceStatus.Available), model.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun waitsForPermissionBeforeMakingAnyRequest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var permitted = false
            var requests = 0
            val repository = object : ServiceStatusRepository {
                override suspend fun check(): ServiceStatus {
                    requests++
                    return ServiceStatus.Available
                }
            }
            val model = ServiceStatusViewModel(repository) { permitted }
            runCurrent()
            assertEquals(0, requests)
            assertEquals(StatusUiState.Result(ServiceStatus.LocalPermissionRequired), model.state.value)

            permitted = true
            model.refresh()
            runCurrent()
            assertEquals(1, requests)
            assertEquals(StatusUiState.Result(ServiceStatus.Available), model.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
