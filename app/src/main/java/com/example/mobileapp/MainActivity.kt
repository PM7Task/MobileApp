package com.example.mobileapp

import android.net.ConnectivityManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mobileapp.data.serviceStatusRepository
import com.example.mobileapp.feature.status.ServiceStatusRoute
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import com.example.mobileapp.ui.theme.MobileAppTheme

class MainActivity : ComponentActivity() {
    private val model by viewModels<ServiceStatusViewModel> {
        viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val connectivity = app.getSystemService(ConnectivityManager::class.java)
                ServiceStatusViewModel(serviceStatusRepository(BuildConfig.API_BASE_URL, connectivity))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MobileAppTheme {
                ServiceStatusRoute(model)
            }
        }
    }
}