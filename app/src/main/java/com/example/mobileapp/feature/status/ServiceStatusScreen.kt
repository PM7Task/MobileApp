package com.example.mobileapp.feature.status

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.domain.ServiceStatus
import com.example.mobileapp.ui.theme.MobileAppTheme

@Composable
internal fun ServiceStatusRoute(model: ServiceStatusViewModel, onRefresh: () -> Unit, onSettings: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    ServiceStatusScreen(state, onRefresh, onSettings)
}

@Composable
internal fun ServiceStatusScreen(state: StatusUiState, onRefresh: () -> Unit, onSettings: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Scaffold(containerColor = colors.background) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 536.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = Color(0xFF254B39),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.brand_monogram),
                                color = Color(0xFFF5F1E7),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (onSettings != null) {
                        TextButton(onClick = onSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.appearance_open))
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(width = 32.dp, height = 4.dp)
                        .background(Color(0xFFBCA26D), CircleShape))
                    Text(
                        text = stringResource(R.string.connection_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.connection_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
                ConnectionCard(state, onRefresh)
            }
        }
    }
}

@Composable
private fun ConnectionCard(state: StatusUiState, onRefresh: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val status = (state as? StatusUiState.Result)?.status
    val (label, detail) = when (status) {
        null -> R.string.status_checking to R.string.detail_checking
        ServiceStatus.Available -> R.string.status_available to R.string.detail_available
        ServiceStatus.NotConfigured -> R.string.status_not_configured to R.string.detail_not_configured
        ServiceStatus.LocalPermissionRequired -> R.string.status_local_permission to R.string.detail_local_permission
        ServiceStatus.Offline -> R.string.status_offline to R.string.detail_offline
        ServiceStatus.ConnectionError -> R.string.status_connection_error to R.string.detail_connection_error
        ServiceStatus.Timeout -> R.string.status_timeout to R.string.detail_timeout
        ServiceStatus.RateLimited -> R.string.status_rate_limited to R.string.detail_rate_limited
        ServiceStatus.ServiceError -> R.string.status_service_error to R.string.detail_service_error
        ServiceStatus.UnexpectedResponse -> R.string.status_unexpected to R.string.detail_unexpected
    }
    val (indicator, indicatorBackground) = when (status) {
        null, ServiceStatus.Available -> colors.onPrimaryContainer to colors.primaryContainer
        ServiceStatus.NotConfigured, ServiceStatus.LocalPermissionRequired, ServiceStatus.Offline, ServiceStatus.RateLimited ->
            colors.onTertiaryContainer to colors.tertiaryContainer
        else -> colors.onErrorContainer to colors.errorContainer
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier.size(32.dp).background(indicatorBackground, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (status == null) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = indicator,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Box(Modifier.size(8.dp).background(indicator, CircleShape))
                        }
                    }
                    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = stringResource(detail),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (status != ServiceStatus.NotConfigured) {
                Button(
                    onClick = onRefresh,
                    enabled = status != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    val action = if (status == ServiceStatus.LocalPermissionRequired) {
                        R.string.allow_local_network
                    } else {
                        R.string.check_connection
                    }
                    Text(stringResource(action))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ServiceStatusPreview() {
    MobileAppTheme {
        ServiceStatusScreen(StatusUiState.Result(ServiceStatus.Available), onRefresh = {})
    }
}
