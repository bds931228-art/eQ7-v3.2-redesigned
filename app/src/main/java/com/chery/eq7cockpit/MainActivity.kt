package com.chery.eq7cockpit

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity(), CockpitActions {

    private val uiState = mutableStateOf(CockpitUiState())
    private val prefs by lazy { getSharedPreferences("chery_eq7_prefs", Context.MODE_PRIVATE) }
    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadPersistedSettings()

        lifecycleScope.launch {
            delay(2200L)
            update { it.copy(showSplash = false) }
        }
        lifecycleScope.launch {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            while (true) {
                val (wifi, net) = readNetworkStatus()
                val vol = readMusicVolume()
                update {
                    it.copy(
                        clockText = sdf.format(Date()),
                        wifiConnected = wifi,
                        networkLabel = net,
                        mediaVolume = vol
                    )
                }
                pushHudIfActive()
                delay(1000L)
            }
        }

        setContent {
            CockpitRootShell(state = uiState.value, actions = this)
        }
    }

    private fun update(transform: (CockpitUiState) -> CockpitUiState) {
        uiState.value = transform(uiState.value)
    }

    private fun loadPersistedSettings() {
        val isAr = prefs.getBoolean("isArabic", true)
        val theme = prefs.getString("themeMode", "dark") ?: "dark"
        val tol = prefs.getInt("overspeedTolerance", 5).coerceIn(0, 20)
        val manual = prefs.getInt("manualLimit", 80).coerceIn(20, 160)
        val src = prefs.getString("speedSource", "OSM") ?: "OSM"
        val overspeed = prefs.getBoolean("overspeedEnabled", true)
        val autoStart = prefs.getBoolean("auto_launch_enabled", true)
        val voiceAlerts = prefs.getBoolean("voiceAlerts", true)
        val lockDriving = prefs.getBoolean("lockWhileDriving", false)
        val dataSrc = prefs.getString("dataSource", "demo") ?: "demo"
        val savedBindings = defaultKeyBindings().map { b ->
            val savedCode = prefs.getInt("steering_key_${b.id}", b.keyCode)
            b.copy(keyCode = savedCode)
        }

        update {
            it.copy(
                isArabic = isAr,
                themeMode = theme,
                isDark = theme != "light",
                overspeedToleranceKmh = tol,
                manualLimitKmh = manual,
                speedLimitSource = src,
                speedLimitKmh = if (src == "Manual") manual else 80,
                overspeedEnabled = overspeed,
                autoStartEnabled = autoStart,
                voiceAlertsEnabled = voiceAlerts,
                lockWhileDriving = lockDriving,
                dataSource = dataSrc,
                keyBindings = savedBindings
            )
        }
    }

    private fun readNetworkStatus(): Pair<Boolean, String> {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false to "--"
        val caps = cm.getNetworkCapabilities(net) ?: return false to "--"
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val cell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        return wifi to when {
            cell -> "5G"
            wifi -> "Wi-Fi"
            else -> "--"
        }
    }

    private fun readMusicVolume(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    private fun pushHudIfActive() {
        val s = uiState.value
        if (s.hudOverlayEnabled) {
            val over = s.overspeedEnabled && s.speedKmh > (s.speedLimitKmh + s.overspeedToleranceKmh)
            HudOverlayService.update(
                this, s.speedKmh, s.speedLimitKmh, s.gear,
                s.socPercent, s.rangeKm, s.navTurnText, over, s.isArabic
            )
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val s = uiState.value
            val learnId = s.learningBindingId
            if (learnId != null) {
                prefs.edit().putInt("steering_key_$learnId", event.keyCode).apply()
                val updated = s.keyBindings.map {
                    if (it.id == learnId) it.copy(keyCode = event.keyCode) else it
                }
                update { it.copy(keyBindings = updated, learningBindingId = null) }
                Toast.makeText(this, "تم ربط المفتاح ${event.keyCode}", Toast.LENGTH_SHORT).show()
                return true
            }
            val hit = s.keyBindings.find { it.keyCode == event.keyCode }
            if (hit != null) {
                when (hit.actionId) {
                    "VOICE" -> toggleVoiceOverlay(true)
                    "NEXT" -> mediaNext()
                    "HUD" -> toggleInAppHud(!s.showInAppHud)
                    "HOME" -> selectTab(0)
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun selectTab(tab: Int) = update { it.copy(selectedTab = tab) }
    override fun dismissSplash() = update { it.copy(showSplash = false) }
    override fun toggleVoiceOverlay(show: Boolean) = update { it.copy(showVoiceOverlay = show) }

    override fun triggerVoiceCommand(text: String) {
        update { it.copy(voiceTranscript = "«$text»") }
        when {
            text.contains("المكيف") -> update { it.copy(acLeftTemp = 21f, acRightTemp = 21f, showVoiceOverlay = false) }
            text.contains("البطارية") -> {
                val s = uiState.value
                Toast.makeText(this, "البطارية ${s.socPercent}% والمدى ${s.rangeKm} كم", Toast.LENGTH_SHORT).show()
                update { it.copy(showVoiceOverlay = false) }
            }
            text.contains("الراديو") -> update { it.copy(mediaSource = "FM Radio", mediaPlaying = true, selectedTab = 7, showVoiceOverlay = false) }
        }
    }

    override fun cycleDriveMode() = update {
        val next = when (it.driveMode) {
            "ECO" -> "COMFORT"
            "COMFORT" -> "SPORT"
            else -> "ECO"
        }
        it.copy(driveMode = next)
    }

    override fun setGear(gear: String) = update { it.copy(gear = gear) }
    override fun adjustAcLeft(delta: Float) = update { it.copy(acLeftTemp = (it.acLeftTemp + delta).coerceIn(16f, 30f)) }
    override fun adjustAcRight(delta: Float) = update { it.copy(acRightTemp = (it.acRightTemp + delta).coerceIn(16f, 30f)) }
    override fun toggleSeatHeat() = update { it.copy(seatHeatOn = !it.seatHeatOn) }
    override fun cycleFan() = update { it.copy(fanLevel = (it.fanLevel + 1) % 6) }
    override fun toggleRecirc() = update { it.copy(recircOn = !it.recircOn) }
    override fun toggleDefrostFront() = update { it.copy(defrostFrontOn = !it.defrostFrontOn) }
    override fun toggleDefrostRear() = update { it.copy(defrostRearOn = !it.defrostRearOn) }
    override fun toggleDoorsLock() = update { it.copy(doorsLocked = !it.doorsLocked) }
    override fun toggleLightsAuto() = update { it.copy(lightsAuto = !it.lightsAuto) }

    override fun toggleMediaPlay() = update { it.copy(mediaPlaying = !it.mediaPlaying) }
    override fun mediaNext() = update { it.copy(mediaTitle = "نسيم المساء", mediaProgress = 0.0f) }
    override fun mediaPrev() = update { it.copy(mediaTitle = "طريق السفر", mediaProgress = 0.0f) }
    override fun setMediaSource(source: String) = update { it.copy(mediaSource = source) }
    override fun setMediaProgress(value: Float) = update { it.copy(mediaProgress = value.coerceIn(0f, 1f)) }
    override fun toggleShuffle() = update { it.copy(mediaShuffle = !it.mediaShuffle) }
    override fun toggleRepeat() = update { it.copy(mediaRepeat = !it.mediaRepeat) }
    override fun setMediaVolume(value: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (value * max).toInt(), 0)
        update { it.copy(mediaVolume = value.coerceIn(0f, 1f)) }
    }

    override fun toggleAdas(key: String) = update {
        val next = it.adasStates.toMutableMap().apply { put(key, !(get(key) ?: true)) }
        it.copy(adasStates = next)
    }

    override fun cycleChargeLimit() = update {
        it.copy(chargeLimitPercent = if (it.chargeLimitPercent == 80) 100 else 80)
    }

    override fun runQuickProbe() {
        Toast.makeText(this, "تم تحديث فحص الأنظمة (CarProbe)", Toast.LENGTH_SHORT).show()
    }

    override fun openExternalChargers() {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=EV charging station"))
        try { startActivity(i) } catch (_: Exception) {
            Toast.makeText(this, "لا يوجد تطبيق خرائط مثبت", Toast.LENGTH_SHORT).show()
        }
    }

    override fun openNativeCamera() {
        val i = Intent("android.media.action.STILL_IMAGE_CAMERA")
        try { startActivity(i) } catch (_: Exception) {
            Toast.makeText(this, "تعذر فتح كاميرا النظام", Toast.LENGTH_SHORT).show()
        }
    }

    override fun setCameraLens(lens: String) = update { it.copy(cameraLens = lens) }
    override fun setNavQuery(q: String) = update { it.copy(navQuery = q) }
    override fun toggleEvChargers(show: Boolean) = update { it.copy(showEvChargers = show) }
    override fun toggleInAppHud(show: Boolean) = update { it.copy(showInAppHud = show) }

    override fun toggleHudOverlay(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "يرجى منح صلاحية الظهور فوق التطبيقات", Toast.LENGTH_LONG).show()
            return
        }
        update { it.copy(hudOverlayEnabled = enabled) }
        if (enabled) pushHudIfActive() else HudOverlayService.stop(this)
    }

    override fun toggleAutoStart(enabled: Boolean) {
        prefs.edit().putBoolean("auto_launch_enabled", enabled).apply()
        update { it.copy(autoStartEnabled = enabled) }
    }

    override fun toggleOverspeed(enabled: Boolean) {
        prefs.edit().putBoolean("overspeedEnabled", enabled).apply()
        update { it.copy(overspeedEnabled = enabled) }
    }

    override fun adjustOverspeedTolerance(delta: Int) {
        val next = (uiState.value.overspeedToleranceKmh + delta).coerceIn(0, 20)
        prefs.edit().putInt("overspeedTolerance", next).apply()
        update { it.copy(overspeedToleranceKmh = next) }
    }

    override fun acknowledgeOverspeed() = update {
        it.copy(overspeedSnoozedUntilMs = System.currentTimeMillis() + 30_000L)
    }

    override fun toggleVoiceAlerts(enabled: Boolean) {
        prefs.edit().putBoolean("voiceAlerts", enabled).apply()
        update { it.copy(voiceAlertsEnabled = enabled) }
    }

    override fun toggleLockWhileDriving(enabled: Boolean) {
        prefs.edit().putBoolean("lockWhileDriving", enabled).apply()
        update { it.copy(lockWhileDriving = enabled) }
    }

    override fun setDataSource(source: String) {
        prefs.edit().putString("dataSource", source).apply()
        update { it.copy(dataSource = source) }
    }

    override fun setThemeMode(mode: String) {
        prefs.edit().putString("themeMode", mode).apply()
        update { it.copy(themeMode = mode, isDark = mode != "light") }
    }

    override fun setArabic(arabic: Boolean) {
        prefs.edit().putBoolean("isArabic", arabic).apply()
        update { it.copy(isArabic = arabic) }
    }

    override fun setSpeedLimitSource(source: String) {
        prefs.edit().putString("speedSource", source).apply()
        update {
            it.copy(
                speedLimitSource = source,
                speedLimitKmh = if (source == "Manual") it.manualLimitKmh else 80
            )
        }
    }

    override fun adjustManualLimit(delta: Int) {
        val next = (uiState.value.manualLimitKmh + delta).coerceIn(20, 160)
        prefs.edit().putInt("manualLimit", next).apply()
        update {
            it.copy(
                manualLimitKmh = next,
                speedLimitKmh = if (it.speedLimitSource == "Manual") next else it.speedLimitKmh
            )
        }
    }

    override fun toggleSpeedDialog(show: Boolean) = update { it.copy(showSpeedDialog = show) }
    override fun toggleHexDialog(show: Boolean) = update { it.copy(showHexDialog = show) }
    override fun startKeyLearn(bindingId: String?) = update { it.copy(learningBindingId = bindingId) }

    override fun resetKeyBindings() {
        val editor = prefs.edit()
        defaultKeyBindings().forEach { editor.remove("steering_key_${it.id}") }
        editor.apply()
        update { it.copy(keyBindings = defaultKeyBindings(), learningBindingId = null) }
    }

    override fun toggleTripRecording() = update { it.copy(tripRecording = !it.tripRecording) }
    override fun toggleAutoRecordTrips(enabled: Boolean) = update { it.copy(autoRecordTrips = enabled) }

    override fun addDemoTrip() = update {
        val newId = "T${it.trips.size + 1}"
        val demo = UiTripRecord(
            id = newId, dateLabel = "الآن • تجريبي", routeTitle = "رحلة تجريبية #$newId",
            distanceKm = 15.2f, durationMin = 19, avgSpeed = 48, maxSpeed = 86, efficiencyKwh = 13.6f,
            speedSeries = listOf(0f, 35f, 62f, 86f, 70f, 44f, 58f, 0f),
            powerSeries = listOf(6f, 22f, 28f, -14f, 16f, -10f, 12f, 0f)
        )
        it.copy(trips = listOf(demo) + it.trips)
    }

    override fun openTripDetails(tripId: String) = update { it.copy(activeTripId = tripId, selectedTab = 10) }

    override fun exportTripsCsv() {
        val csv = buildString {
            appendLine("id,date,route,distance_km,duration_min,avg_speed,max_speed,kwh_100km")
            uiState.value.trips.forEach {
                appendLine("${it.id},${it.dateLabel},${it.routeTitle},${it.distanceKm},${it.durationMin},${it.avgSpeed},${it.maxSpeed},${it.efficiencyKwh}")
            }
        }
        shareText("trips.csv", csv)
    }

    override fun exportVhalLog() {
        val s = uiState.value
        val log = "[CarProbe] v3.2\nVHAL_CONNECTED=${s.vhalConnected}\nSPEED=${s.speedKmh}\nSOC=${s.socPercent}\nGEAR=${s.gear}\nRANGE=${s.rangeKm}\n"
        shareText("carprobe_vhal.log", log)
    }

    private fun shareText(title: String, body: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            startActivity(Intent.createChooser(i, title))
        } catch (_: Exception) {
            Toast.makeText(this, "لا يوجد تطبيق مشاركة متاح", Toast.LENGTH_SHORT).show()
        }
    }

    override fun clearTrips() = update { it.copy(trips = emptyList()) }
    override fun simulateSpeed(delta: Int) = update {
        val next = (it.speedKmh + delta).coerceIn(0, 160)
        it.copy(speedKmh = next, gear = if (next > 0) "D" else "P")
    }

    override fun exitApp() {
        HudOverlayService.stop(this)
        finishAffinity()
    }
}
