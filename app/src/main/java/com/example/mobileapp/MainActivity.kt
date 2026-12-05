package com.example.mobileapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mobileapp.core.security.SessionState
import com.example.mobileapp.data.AppearancePreferences
import com.example.mobileapp.domain.ServiceStatusRepository
import com.example.mobileapp.feature.auth.AuthViewModel
import com.example.mobileapp.feature.applications.CandidateApplicationsViewModel
import com.example.mobileapp.feature.applications.StaffApplicationsViewModel
import com.example.mobileapp.feature.candidates.RecruitingDirectoryViewModel
import com.example.mobileapp.feature.settings.AppearanceViewModel
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import com.example.mobileapp.feature.vacancies.VacanciesViewModel
import com.example.mobileapp.feature.vacancies.StaffVacanciesViewModel

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject
    internal lateinit var statusRepository: ServiceStatusRepository
    private val auth by viewModels<AuthViewModel>()
    private val vacancies by viewModels<VacanciesViewModel>()
    private val applications by viewModels<CandidateApplicationsViewModel>()
    private val staffApplications by viewModels<StaffApplicationsViewModel>()
    private val recruitingDirectory by viewModels<RecruitingDirectoryViewModel>()
    private val staffVacancies by viewModels<StaffVacanciesViewModel>()
    private val appearance by viewModels<AppearanceViewModel> {
        viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                AppearanceViewModel(AppearancePreferences(app))
            }
        }
    }
    private val localPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            model.refresh()
            if (auth.session.value is SessionState.Locked) auth.retrySession()
        }
    }
    private val model by viewModels<ServiceStatusViewModel> {
        viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                ServiceStatusViewModel(
                    statusRepository,
                    canReachLocalServer = { canReachLocalServer(app) },
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Navigation handles only routes created inside the app until verified app links are available.
        intent = Intent(intent).apply {
            replaceExtras(null as Bundle?)
            setDataAndType(null, null)
        }
        enableEdgeToEdge()
        setContent {
            SmartHireApp(
                model,
                appearance,
                auth,
                onThemeApplied = ::updateSystemBars,
                onLocalPermission = ::requestLocalNetwork,
                onRefresh = {
                    if (canReachLocalServer(this)) model.refresh() else requestLocalNetwork()
                },
                vacancies = vacancies,
                staffVacancies = staffVacancies,
                applications = applications,
                staffApplications = staffApplications,
                recruitingDirectory = recruitingDirectory,
            )
        }
    }

    private fun requestLocalNetwork() {
        if (Build.VERSION.SDK_INT >= 37 && !canReachLocalServer(this)) {
            localPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    private fun updateSystemBars(darkTheme: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}

internal fun canReachLocalServer(context: Context): Boolean {
    if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37 && BuildConfig.API_BASE_URL.toUri().host == "10.0.2.2") {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) ==
            PackageManager.PERMISSION_GRANTED
    }
    return true
}
