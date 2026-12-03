package com.example.mobileapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mobileapp.data.serviceStatusRepository
import com.example.mobileapp.feature.status.ServiceStatusRoute
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import com.example.mobileapp.ui.theme.MobileAppTheme

class MainActivity : ComponentActivity() {
    private val localPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.refresh()
    }
    private val model by viewModels<ServiceStatusViewModel> {
        viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val connectivity = app.getSystemService(ConnectivityManager::class.java)
                ServiceStatusViewModel(
                    serviceStatusRepository(BuildConfig.API_BASE_URL, connectivity),
                    canReachLocalServer = { canReachLocalServer(app) },
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MobileAppTheme {
                ServiceStatusRoute(model) {
                    if (canReachLocalServer(this)) {
                        model.refresh()
                    } else {
                        localPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    }
                }
            }
        }
    }

}

private fun canReachLocalServer(context: Context): Boolean {
    val needsPermission = BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37 &&
        Uri.parse(BuildConfig.API_BASE_URL).host == "10.0.2.2"
    return !needsPermission ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) ==
        PackageManager.PERMISSION_GRANTED
}
