package id.my.ionlinestudio.jadwalsholatindonesia

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import id.my.ionlinestudio.jadwalsholatindonesia.ui.PrayerScreen
import id.my.ionlinestudio.jadwalsholatindonesia.ui.PrayerViewModel
import id.my.ionlinestudio.jadwalsholatindonesia.ui.theme.JadwalSholatIndonesiaTheme
import id.my.ionlinestudio.jadwalsholatindonesia.ui.theme.WebBackground
import id.my.ionlinestudio.jadwalsholatindonesia.ui.theme.WebLightBackground

class MainActivity : ComponentActivity() {

    private val viewModel: PrayerViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                          ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasLocation) {
            viewModel.fetchLocationAndPrayers()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.loadSavedLocation()

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            val statusBarColor = if (uiState.isDarkTheme) WebBackground else WebLightBackground
            LaunchedEffect(uiState.isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (uiState.isDarkTheme) {
                        SystemBarStyle.dark(statusBarColor.toArgb())
                    } else {
                        SystemBarStyle.light(statusBarColor.toArgb(), statusBarColor.toArgb())
                    },
                    navigationBarStyle = if (uiState.isDarkTheme) {
                        SystemBarStyle.dark(statusBarColor.toArgb())
                    } else {
                        SystemBarStyle.light(statusBarColor.toArgb(), statusBarColor.toArgb())
                    }
                )
            }

            JadwalSholatIndonesiaTheme(darkTheme = uiState.isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PrayerScreen(
                        prayerTimes = uiState.prayerTimes,
                        cityName = uiState.cityName,
                        latitude = uiState.latitude,
                        longitude = uiState.longitude,
                        locationText = uiState.locationText,
                        qiblaDegree = uiState.qiblaDegree,
                        isLoading = uiState.isLoading,
                        isDarkTheme = uiState.isDarkTheme,
                        onSearchCity = { cityName -> viewModel.searchCity(cityName) },
                        onUseGps = { checkPermissionsAndFetch() },
                        onToggleTheme = { viewModel.toggleTheme() }
                    )
                }
            }
        }

        checkPermissionsAndFetch()
    }

    private fun checkPermissionsAndFetch() {
        val permissionsToRequest = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missingPermissions = permissionsToRequest.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            requestPermissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            viewModel.fetchLocationAndPrayers()
        }
    }
}
