package id.my.ionlinestudio.jadwalsholatindonesia.ui

import android.app.Application
import android.location.LocationManager
import androidx.core.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.my.ionlinestudio.jadwalsholatindonesia.AlarmScheduler
import id.my.ionlinestudio.jadwalsholatindonesia.JadwalSholatWidget
import id.my.ionlinestudio.jadwalsholatindonesia.data.*
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class PrayerUiState(
    val place: UserLocation = UserLocation(-7.8014, 110.3644, "Yogyakarta", 0.0),
    val day: LocalDate = LocalDate.now(),
    val prayerTimes: PrayerTimes? = null,
    val tomorrow: PrayerTimes? = null,
    val method: Method = Method.TIERED,
    val locationText: String = "",
    val isLoading: Boolean = true,
    val qiblaDegree: Double = 0.0,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val locationPrefs = LocationPreferences(application)
    private val schedules = locationPrefs.schedules
    private val _uiState = MutableStateFlow(PrayerUiState(themeMode = locationPrefs.getThemeMode()))
    val uiState = _uiState.asStateFlow()
    private var refresh: Job? = null
    private var gps: CancellationSignal? = null

    fun needsLocation() = !locationPrefs.hasLocation()
    fun matches(query: String) = schedules.search(query)

    fun loadSavedLocation() {
        refresh?.cancel()
        refresh = viewModelScope.launch {
            val state = withContext(Dispatchers.IO) {
                val p = locationPrefs.getLocation()
                val method = locationPrefs.method
                val date = LocalDate.now(p.zone)
                PrayerUiState(p, date, schedules.get(p, method, date),
                    schedules.get(p, method, date.plusDays(1)), method,
                    isLoading = false, qiblaDegree = Tiered.qibla(p.latitude, p.longitude))
            }
            _uiState.update { state.copy(themeMode = it.themeMode) }
            AlarmScheduler.scheduleAllPrayers(getApplication())
            JadwalSholatWidget.updateAllWidgets(getApplication())
        }
    }

    fun setMethod(method: Method) {
        locationPrefs.saveMethod(method)
        loadSavedLocation()
    }

    fun searchCity(query: String) {
        val place = matches(query).firstOrNull()
        if (place == null) {
            _uiState.update { it.copy(locationText = "Kota tidak ditemukan") }
            return
        }
        select(place)
    }

    private fun select(place: UserLocation) {
        gps?.cancel()
        locationPrefs.saveLocation(place)
        loadSavedLocation()
    }

    fun cycleThemeMode() {
        val nextMode = when (_uiState.value.themeMode) {
            AppThemeMode.SYSTEM -> AppThemeMode.DARK
            AppThemeMode.DARK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
        }
        locationPrefs.saveThemeMode(nextMode)
        _uiState.update { it.copy(themeMode = nextMode) }
    }

    fun fetchLocationAndPrayers() {
        val app = getApplication<Application>()
        val manager = app.getSystemService(LocationManager::class.java) ?: return
        gps?.cancel()
        val signal = CancellationSignal()
        gps = signal
        fun failed() {
            _uiState.update { it.copy(locationText = "GPS tidak tersedia. Pilih kota secara manual.", isLoading = false) }
        }
        _uiState.update { it.copy(locationText = "Mengambil GPS…", isLoading = true) }
        try {
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) return failed()
            LocationManagerCompat.getCurrentLocation(manager, LocationManager.GPS_PROVIDER,
                signal, ContextCompat.getMainExecutor(app)) { location ->
                if (!signal.isCanceled) {
                    val place = location?.let { schedules.gps(it.latitude, it.longitude) }
                    if (place == null) failed() else select(place)
                }
            }
        } catch (_: SecurityException) {
            failed()
        }
    }

    override fun onCleared() {
        gps?.cancel()
        super.onCleared()
    }
}
