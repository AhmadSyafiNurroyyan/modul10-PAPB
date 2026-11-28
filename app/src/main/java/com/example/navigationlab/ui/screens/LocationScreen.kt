package com.example.navigationlab.ui.screens

import android.Manifest.permission
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigationlab.data.location.DeviceLocation
import com.example.navigationlab.data.location.LocationAccess
import com.example.navigationlab.ui.location.LocationUiState
import com.example.navigationlab.ui.location.LocationViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LOCATION_PERMISSIONS = arrayOf(
    permission.ACCESS_FINE_LOCATION,
    permission.ACCESS_COARSE_LOCATION,
)

@Composable
fun LocationScreen(
    viewModel: LocationViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fine = result[permission.ACCESS_FINE_LOCATION] == true
        val coarse = result[permission.ACCESS_COARSE_LOCATION] == true
        val canAskAgain = context.findActivity()?.let { activity ->
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity, permission.ACCESS_COARSE_LOCATION
            )
        } ?: true
        viewModel.onPermissionResult(fine, coarse, canAskAgain)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.syncPermission()
    }

    LaunchedEffect(Unit) {
        if (uiState.hasPermission && uiState.location == null) {
            viewModel.refreshLocation()
        }
    }

    LocationContent(
        uiState = uiState,
        onRequestPermission = { permissionLauncher.launch(LOCATION_PERMISSIONS) },
        onRefresh = viewModel::refreshLocation,
        onOpenSettings = { context.openAppSettings() },
        onBack = onBack,
    )
}

@Composable
private fun LocationContent(
    uiState: LocationUiState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Lokasi Saya", style = MaterialTheme.typography.headlineMedium)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jenis akses: ")
            AssistChip(onClick = {}, label = { Text(uiState.access.label) })
        }

        when {
            uiState.permissionDenied && !uiState.hasPermission -> PermissionDeniedCard(
                permanentlyDenied = uiState.permanentlyDenied,
                onRequestPermission = onRequestPermission,
                onOpenSettings = onOpenSettings,
            )

            !uiState.hasPermission -> {
                Text("Aplikasi membutuhkan izin lokasi untuk menampilkan posisi Anda saat ini.")
                Button(onClick = onRequestPermission) { Text("Izinkan Akses Lokasi") }
            }

            else -> {
                if (uiState.access == LocationAccess.APPROXIMATE) {
                    ApproximateInfoCard(onRequestPrecise = onRequestPermission)
                }

                Button(
                    onClick = onRefresh,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Text("  Mengambil lokasi...")
                    } else {
                        Text("Perbarui Lokasi")
                    }
                }
            }
        }

        uiState.errorMessage?.let { message ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    message,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }

        val location = uiState.location
        if (location != null) {
            LocationDetailCard(location)
        } else if (uiState.hasPermission && !uiState.isLoading && uiState.errorMessage == null) {
            Text("Lokasi belum diambil. Tekan \"Perbarui Lokasi\".")
        }

        OutlinedButton(onClick = onBack) { Text("Kembali") }
    }
}

@Composable
private fun LocationDetailCard(location: DeviceLocation) {
    val formatter = remember {
        SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.forLanguageTag("id-ID"))
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Lokasi Terakhir", style = MaterialTheme.typography.titleMedium)
            Text("Latitude  : ${"%.6f".format(Locale.US, location.latitude)}")
            Text("Longitude : ${"%.6f".format(Locale.US, location.longitude)}")
            Text(
                "Accuracy  : " + (location.accuracy
                    ?.let { "± ${"%.1f".format(Locale.US, it)} meter" }
                    ?: "tidak tersedia")
            )
            Text("Jenis akses: ${location.access.label}")
            Text(
                "Terakhir diperbarui: ${formatter.format(Date(location.updatedAtMillis))}",
                fontWeight = FontWeight.SemiBold,
            )
            if (location.isFromCache) {
                Text(
                    "Lokasi baru belum tersedia, menampilkan lokasi terakhir yang diketahui perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun PermissionDeniedCard(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Izin lokasi ditolak",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                if (permanentlyDenied) {
                    "Anda memilih untuk tidak ditanya lagi, sehingga dialog izin tidak bisa " +
                        "muncul. Buka Pengaturan aplikasi lalu aktifkan izin Lokasi."
                } else {
                    "Tanpa izin lokasi, aplikasi tidak dapat menampilkan posisi Anda. " +
                        "Tekan \"Minta Izin Lagi\" lalu pilih Precise atau Approximate."
                },
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequestPermission) { Text("Minta Izin Lagi") }
                if (permanentlyDenied) {
                    OutlinedButton(onClick = onOpenSettings) { Text("Buka Pengaturan") }
                }
            }
        }
    }
}

@Composable
private fun ApproximateInfoCard(onRequestPrecise: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Anda hanya memberikan lokasi perkiraan (Approximate). " +
                    "Posisi yang ditampilkan bisa meleset hingga beberapa kilometer.",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = onRequestPrecise) { Text("Minta Lokasi Precise") }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
