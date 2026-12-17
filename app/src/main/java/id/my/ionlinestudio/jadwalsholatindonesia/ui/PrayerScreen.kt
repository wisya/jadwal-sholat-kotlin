package id.my.ionlinestudio.jadwalsholatindonesia.ui

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.lazy.LazyColumn
import id.my.ionlinestudio.jadwalsholatindonesia.data.*
import java.time.LocalDate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import id.my.ionlinestudio.jadwalsholatindonesia.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.*

import id.my.ionlinestudio.jadwalsholatindonesia.data.AppThemeMode

@Composable
fun PrayerScreen(
    state: PrayerUiState,
    lifecycle: Lifecycle,
    matches: (String) -> List<UserLocation>,
    onNewDay: () -> Unit,
    onMethod: (Method) -> Unit,
    onSearchCity: (String) -> Unit,
    onUseGps: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val cityName = state.place.cityName
    val prayerTimes = state.prayerTimes
    val themeMode = state.themeMode
    val qiblaDegree = state.qiblaDegree
    val isLoading = state.isLoading
    val locationText = state.locationText
    var settings by remember { mutableStateOf(false) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showQiblaDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(lifecycle, state.day, state.place.zone) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (LocalDate.now(state.place.zone) == state.day) {
                currentTimeMillis = System.currentTimeMillis()
                delay(1000L - currentTimeMillis % 1000L)
            }
            onNewDay()
        }
    }

    val gregorianDateString = remember(state.day) {
        state.day.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id-ID")))
    }
    val hijriDateString = remember(state.day) { hijriLabel(state.day) }

    if (settings) {
        AlertDialog(
            onDismissRequest = { settings = false },
            title = { Text("Pengaturan") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val place = state.place
                    val height = if (place.id == null) "≈ " else ""
                    val source = when (prayerTimes?.source) {
                        Method.STATIC -> "Arsip Kemenag"
                        Method.TIERED -> "Hitung lokal"
                        else -> "Tidak tersedia"
                    }
                    Text("${place.zoneLabel} · $height${Math.round(place.elevation)} m · $source")
                    Spacer(Modifier.height(16.dp))
                    Text("Metode jadwal", fontWeight = FontWeight.Bold)
                    for (method in Method.entries) {
                        val label = when (method) {
                            Method.TIERED -> "Hitung lokal"
                            Method.AUTO -> "Otomatis"
                            Method.STATIC -> "Arsip Kemenag"
                        }
                        Row(Modifier.fillMaxWidth().clickable { onMethod(method) }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = method == state.method, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text(label)
                        }
                    }
                    Text("Otomatis memakai arsip kota jika tersedia, lalu hitungan lokal jika arsip kosong.",
                        style = MaterialTheme.typography.bodySmall)
                    val context = LocalContext.current
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == false) {
                        Text("Tanpa izin alarm presisi, pengingat bisa terlambat.",
                            style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + context.packageName))
                            try {
                                context.startActivity(intent)
                                settings = false
                            } catch (_: android.content.ActivityNotFoundException) {
                                android.widget.Toast.makeText(context,
                                    "Buka Alarm dan pengingat di pengaturan Android.",
                                    android.widget.Toast.LENGTH_LONG).show()
                            }
                        }) { Text("Atur izin alarm") }
                    }
                    TextButton(onClick = onToggleTheme) {
                        Text("Tema · " + when (themeMode) {
                            AppThemeMode.SYSTEM -> "Ikuti sistem"
                            AppThemeMode.DARK -> "Gelap"
                            AppThemeMode.LIGHT -> "Terang"
                        })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { settings = false }) { Text("Selesai") } }
        )
    }
    // Modal Search City
    if (showSearchDialog) {
        CitySearchDialog(
            matches = matches,
            searchQuery = searchQuery,
            onQueryChange = { searchQuery = it },
            onDismiss = { showSearchDialog = false },
            onSearch = { query ->
                onSearchCity(query)
                showSearchDialog = false
            }
        )
    }

    // Modal Qibla
    if (showQiblaDialog) {
        QiblaDialogContent(
            cityName = cityName,
            qiblaDegree = qiblaDegree,
            onDismiss = { showQiblaDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jadwal Sholat",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )

                Row {
                    IconButton(onClick = { onUseGps() }) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = "GPS",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = { showSearchDialog = true }) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = "Cari Kota",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = { showQiblaDialog = true }) {
                        Icon(
                            Icons.Default.Explore,
                            contentDescription = "Arah Kiblat",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = { settings = true }) {
                        Icon(Icons.Default.Settings, "Pengaturan", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // Info Header Lokasi & Tanggal
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RectangleShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = cityName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = gregorianDateString,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hijriDateString.isNotEmpty()) {
                        Text(
                            text = "  |  ",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = hijriDateString,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isLoading && locationText.isNotEmpty()) Text(locationText)
                if (isLoading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = locationText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            if (!isLoading && state.method == Method.STATIC &&
                (prayerTimes == null || state.tomorrow == null)) {
                Text(when {
                    state.place.id == null -> "Arsip memerlukan pilihan kota. Alarm sholat tidak aktif untuk GPS."
                    prayerTimes == null -> "Arsip hari ini kosong. Alarm sholat hari ini tidak aktif."
                    else -> "Arsip besok kosong. Alarm sholat besok tidak akan terjadwal."
                })
                TextButton(onClick = { onMethod(Method.AUTO) }) {
                    Text("Gunakan Otomatis")
                }
            }
            if (prayerTimes != null) {
                val formatter = remember(state.place.zone) {
                    SimpleDateFormat("HH:mm", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone(state.place.zone)
                    }
                }
                val currentPrayer = prayerTimes.current(currentTimeMillis)
                val next = prayerTimes.next(currentTimeMillis)
                val nextPrayerName = next?.label ?: "Subuh (Besok)"
                val nextTimeDate = if (next != null) prayerTimes[next] else state.tomorrow?.fajr

                if (nextTimeDate != null) {
                    val diff = nextTimeDate.time - currentTimeMillis

                    if (diff > 0) {
                        val hours = (diff / (1000 * 60 * 60)) % 24
                        val minutes = (diff / (1000 * 60)) % 60
                        val seconds = (diff / 1000) % 60

                        val countdownStr = String.format(Locale.US, "-%02d:%02d:%02d", hours, minutes, seconds)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            border = BorderStroke(1.dp, WebBorderGreen)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = nextPrayerName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = countdownStr,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Syuruq hanya aktif selama 15 menit pertama
                val isSyuruqActive = currentPrayer == Prayer.SUNRISE && (currentTimeMillis - prayerTimes.sunrise.time <= 15 * 60 * 1000L)

                // Prayer Cards List
                val prayerList = remember(prayerTimes, currentPrayer, isSyuruqActive) {
                    Prayer.entries.map { prayer ->
                        val active = if (prayer == Prayer.SUNRISE) isSyuruqActive else currentPrayer == prayer
                        Triple(prayer.label, formatter.format(prayerTimes[prayer]), active)
                    }
                }

                prayerList.forEach { (name, time, isActive) ->
                    WebPrayerCard(name = name, time = time, isActive = isActive)
                }
            } else if (isLoading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun WebPrayerCard(name: String, time: String, isActive: Boolean) {
    val cardBackground = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val cardBorder = if (isActive) BorderStroke(1.dp, WebBorderGreen) else null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBackground),
        border = cardBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrayerIcon(
                prayerKey = name,
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )

            if (isActive) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "SEKARANG",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = time,
                fontSize = 20.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CitySearchDialog(
    matches: (String) -> List<UserLocation>,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit
) {
    val popularCities = listOf("Jakarta", "Bandung", "Surabaya", "Yogyakarta", "Medan", "Makassar")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pilih Kota", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Ketik nama kota (misal: Bandung)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(searchQuery) })
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (searchQuery.isNotBlank()) {
                    val results = remember(searchQuery) { matches(searchQuery) }
                    if (results.isEmpty()) Text("Kota tidak ditemukan")
                    LazyColumn(Modifier.heightIn(max = 180.dp)) {
                        items(results) { city ->
                            Text("${city.cityName} · ${city.province}", modifier = Modifier
                                .fillMaxWidth().clickable { onSearch(city.id!!) }.padding(vertical = 10.dp))
                        }
                    }
                }

                Text("Kota Populer:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(popularCities) { city ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.clickable { onSearch(city) }
                        ) {
                            Text(
                                text = city,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSearch(searchQuery) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cari")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

private fun hijriLabel(day: LocalDate): String {
    return try {
        val hijrahDate = HijrahDate.from(day)
        val formatter = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.forLanguageTag("id-ID"))
        val parts = hijrahDate.format(formatter).split(" ")
        if (parts.size >= 3) {
            val day = parts[0]
            val monthIndex = (hijrahDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, 11)
            val year = parts[2]
            val hijriMonths = arrayOf(
                "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
                "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban",
                "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
            )
            "$day ${hijriMonths[monthIndex]} $year H"
        } else {
            hijrahDate.format(formatter) + " H"
        }
    } catch (e: Exception) {
        ""
    }
}
