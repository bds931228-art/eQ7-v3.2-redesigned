package com.chery.eq7cockpit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

interface CockpitActions {
    fun selectTab(tab: Int)
    fun dismissSplash()
    fun toggleVoiceOverlay(show: Boolean)
    fun triggerVoiceCommand(text: String)
    fun cycleDriveMode()
    fun setGear(gear: String)
    fun adjustAcLeft(delta: Float)
    fun adjustAcRight(delta: Float)
    fun toggleSeatHeat()
    fun cycleFan()
    fun toggleRecirc()
    fun toggleDefrostFront()
    fun toggleDefrostRear()
    fun toggleDoorsLock()
    fun toggleLightsAuto()
    fun toggleMediaPlay()
    fun mediaNext()
    fun mediaPrev()
    fun setMediaSource(source: String)
    fun setMediaProgress(value: Float)
    fun toggleShuffle()
    fun toggleRepeat()
    fun setMediaVolume(value: Float)
    fun toggleAdas(key: String)
    fun cycleChargeLimit()
    fun runQuickProbe()
    fun openExternalChargers()
    fun openNativeCamera()
    fun setCameraLens(lens: String)
    fun setNavQuery(q: String)
    fun toggleEvChargers(show: Boolean)
    fun toggleInAppHud(show: Boolean)
    fun toggleHudOverlay(enabled: Boolean)
    fun toggleAutoStart(enabled: Boolean)
    fun toggleOverspeed(enabled: Boolean)
    fun adjustOverspeedTolerance(delta: Int)
    fun acknowledgeOverspeed()
    fun toggleVoiceAlerts(enabled: Boolean)
    fun toggleLockWhileDriving(enabled: Boolean)
    fun setDataSource(source: String)
    fun setThemeMode(mode: String)
    fun setArabic(arabic: Boolean)
    fun setSpeedLimitSource(source: String)
    fun adjustManualLimit(delta: Int)
    fun toggleSpeedDialog(show: Boolean)
    fun toggleHexDialog(show: Boolean)
    fun startKeyLearn(bindingId: String?)
    fun resetKeyBindings()
    fun toggleTripRecording()
    fun toggleAutoRecordTrips(enabled: Boolean)
    fun addDemoTrip()
    fun openTripDetails(tripId: String)
    fun exportTripsCsv()
    fun exportVhalLog()
    fun clearTrips()
    fun simulateSpeed(delta: Int)
    fun exitApp()
}

@Composable
fun CockpitRootShell(state: CockpitUiState, actions: CockpitActions) {
    val colors = CockpitThemeColors.of(state.isDark)
    val dir = if (state.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val isOverspeed = state.overspeedEnabled &&
        state.speedKmh > (state.speedLimitKmh + state.overspeedToleranceKmh) &&
        System.currentTimeMillis() > state.overspeedSnoozedUntilMs

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
        ) {
            if (state.showSplash) {
                SplashScreen(state, colors, actions)
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    CockpitHeaderBar(state, colors, actions)
                    CockpitTabBar(state, colors, actions)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            targetState = state.selectedTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "tab"
                        ) { tab ->
                            when (tab) {
                                0 -> HomeScreen(state, colors, actions)
                                1 -> NavigationScreen(state, colors, actions)
                                2 -> VehicleStatusScreen(state, colors, actions)
                                3 -> EnergyFlowScreen(state, colors, actions)
                                4 -> AdasSafetyScreen(state, colors, actions)
                                5 -> TripsScreen(state, colors, actions)
                                6 -> CamerasScreen(state, colors, actions)
                                7 -> MediaPlayerScreen(state, colors, actions)
                                8 -> SettingsScreen(state, colors, actions)
                                9 -> VhalReportScreen(state, colors, actions)
                                10 -> TripDetailsScreen(state, colors, actions)
                                else -> HomeScreen(state, colors, actions)
                            }
                        }
                    }
                    if (state.selectedTab != 1) {
                        CockpitClimateDock(state, colors, actions)
                    }
                }
            }

            if (state.showInAppHud && !state.showSplash) {
                InAppFloatingHudCard(state, colors, actions)
            }
            if (state.showVoiceOverlay) {
                VoiceAssistantOverlay(state, colors, actions)
            }
            if (isOverspeed && !state.showSplash) {
                OverspeedWarningOverlay(state, colors, actions)
            }
            if (state.showHexDialog) {
                HexRawDialog(state, colors) { actions.toggleHexDialog(false) }
            }
            if (state.showSpeedDialog) {
                SpeedSourceDialog(state, colors, actions)
            }
        }
    }
}

@Composable
private fun CockpitHeaderBar(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.clickable { actions.selectTab(0) }
        ) {
            MetallicCheryMark(modifier = Modifier.size(width = 34.dp, height = 22.dp))
            Text("CHERY eQ7 COCKPIT", color = colors.text, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.cyan.copy(alpha = 0.18f))
                    .border(1.dp, colors.cyan.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("v3.2", color = colors.cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        StatusPill(
            label = if (state.isArabic) "مساعد شيري الصوتي: مستعد" else "Chery Voice: Ready",
            accent = colors.cyan,
            colors = colors,
            icon = Icons.Rounded.GraphicEq,
            onClick = { actions.toggleVoiceOverlay(true) }
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(state.clockText, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${state.outsideTempC}°C", color = colors.muted, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.SignalCellularAlt, null, tint = colors.text, modifier = Modifier.size(14.dp))
                Text(state.networkLabel, color = colors.text, fontSize = 10.sp)
                if (state.wifiConnected) {
                    Icon(Icons.Rounded.Wifi, null, tint = colors.cyan, modifier = Modifier.size(14.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, null, tint = colors.emerald, modifier = Modifier.size(16.dp))
                Text("${state.socPercent}%", color = colors.emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { actions.selectTab(8) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Settings, null, tint = if (state.selectedTab == 8) colors.cyan else colors.text, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { actions.exitApp() }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.PowerSettingsNew, null, tint = colors.muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CockpitTabBar(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val tabs = listOf(
        Triple(0, if (state.isArabic) "الرئيسية" else "Home", Icons.Rounded.Home),
        Triple(1, if (state.isArabic) "الملاحة" else "Navigation", Icons.Rounded.Navigation),
        Triple(2, if (state.isArabic) "حالة المركبة" else "Vehicle", Icons.Rounded.DirectionsCar),
        Triple(3, if (state.isArabic) "تدفق الطاقة" else "Energy", Icons.Rounded.Bolt),
        Triple(4, if (state.isArabic) "السلامة ADAS" else "ADAS", Icons.Rounded.Shield),
        Triple(5, if (state.isArabic) "الرحلات والقياسات" else "Trips", Icons.Rounded.Timeline)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassBottom)
            .border(1.dp, colors.borderSoft, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (id, label, icon) ->
            val selected = state.selectedTab == id
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.cyan.copy(alpha = 0.20f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) colors.cyan.copy(alpha = 0.8f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { actions.selectTab(id) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = if (selected) colors.cyan else colors.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    color = if (selected) colors.text else colors.muted,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CockpitClimateDock(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassBottom)
            .border(1.dp, colors.borderSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { actions.adjustAcLeft(-0.5f) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.KeyboardArrowLeft, null, tint = colors.cyan)
            }
            Text(String.format(Locale.US, "%.1f°C", state.acLeftTemp), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            IconButton(onClick = { actions.adjustAcLeft(0.5f) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.KeyboardArrowRight, null, tint = colors.cyan)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                Icons.Rounded.Air, null,
                tint = if (state.fanLevel > 0) colors.cyan else colors.muted,
                modifier = Modifier.size(20.dp).clickable { actions.cycleFan() }
            )
            Text("${state.fanLevel}", color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Icon(
                Icons.Rounded.AcUnit, null,
                tint = if (state.recircOn) colors.cyan else colors.muted,
                modifier = Modifier.size(20.dp).clickable { actions.toggleRecirc() }
            )
            Icon(
                Icons.Rounded.AirlineSeatReclineNormal, null,
                tint = if (state.seatHeatOn) colors.amber else colors.muted,
                modifier = Modifier.size(20.dp).clickable { actions.toggleSeatHeat() }
            )
            Icon(
                Icons.Rounded.Whatshot, null,
                tint = if (state.defrostFrontOn) colors.amber else colors.muted,
                modifier = Modifier.size(18.dp).clickable { actions.toggleDefrostFront() }
            )
            Icon(
                Icons.Rounded.Bolt, null,
                tint = if (state.defrostRearOn) colors.amber else colors.muted,
                modifier = Modifier.size(18.dp).clickable { actions.toggleDefrostRear() }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatusPill(
                label = if (state.isArabic) (if (state.doorsLocked) "الأبواب: مقفلة" else "الأبواب: مفتوحة")
                        else (if (state.doorsLocked) "Doors: Locked" else "Doors: Open"),
                accent = if (state.doorsLocked) colors.emerald else colors.amber,
                colors = colors,
                icon = if (state.doorsLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                onClick = { actions.toggleDoorsLock() }
            )
            StatusPill(
                label = if (state.isArabic) (if (state.lightsAuto) "الإضاءة: تلقائي" else "الإضاءة: يدوي")
                        else (if (state.lightsAuto) "Lights: Auto" else "Lights: Manual"),
                accent = colors.cyan,
                colors = colors,
                icon = Icons.Rounded.LightMode,
                onClick = { actions.toggleLightsAuto() }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { actions.adjustAcRight(-0.5f) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, null, tint = colors.cyan)
                }
                Text(String.format(Locale.US, "%.1f°C", state.acRightTemp), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                IconButton(onClick = { actions.adjustAcRight(0.5f) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowRight, null, tint = colors.cyan)
                }
            }
        }
    }
}

@Composable
private fun SplashScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(listOf(Color(0xFF143552), Color(0xFF060D15)), radius = 900f)
            )
            .clickable { actions.dismissSplash() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetallicCheryMark(modifier = Modifier.size(width = 48.dp, height = 30.dp))
                Text("CHERY eQ7 COCKPIT", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                StatusPill("v3.2", colors.cyan, colors)
            }
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(width = 420.dp, height = 100.dp)
                        .align(Alignment.BottomCenter)
                        .border(2.dp, colors.cyan.copy(alpha = 0.55f), CircleShape)
                )
                Image(
                    painter = painterResource(id = R.drawable.car_home_studio),
                    contentDescription = "Chery eQ7",
                    modifier = Modifier.height(210.dp),
                    contentScale = ContentScale.Fit
                )
            }
            LinearProgressIndicator(
                progress = { 0.72f },
                modifier = Modifier.width(340.dp).height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = colors.cyan,
                trackColor = Color(0x331ED6FF)
            )
            Text(
                if (state.isArabic) "جارٍ تهيئة أنظمة المركبة والاتصال بـ ⁦VHAL⁩..."
                else "Initializing vehicle systems & connecting to VHAL...",
                color = colors.muted,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun HomeScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(state.speedKmh.toString(), color = colors.text, fontSize = 54.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (state.isArabic) "كم/س" else "km/h", color = colors.muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(if (state.isArabic) "جاهز READY" else "READY", colors.emerald, colors)
                    StatusPill(state.driveMode, colors.cyan, colors, onClick = { actions.cycleDriveMode() })
                }
                CircularBatteryGauge(
                    socPercent = state.socPercent,
                    rangeText = if (state.isArabic) "المدى: ${state.rangeKm} كم" else "Range: ${state.rangeKm} km",
                    colors = colors,
                    sizeDp = 124.dp
                )
                GearSelectorColumn(state.gear, colors) { actions.setGear(it) }
            }
        }

        Box(modifier = Modifier.weight(0.44f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .size(width = 390.dp, height = 84.dp)
                    .background(
                        Brush.radialGradient(listOf(colors.cyan.copy(alpha = 0.28f), Color.Transparent))
                    )
                    .border(1.5.dp, colors.cyan.copy(alpha = 0.5f), CircleShape)
            )
            Image(
                painter = painterResource(id = R.drawable.car_home_studio),
                contentDescription = "Chery eQ7 Studio",
                modifier = Modifier.fillMaxWidth(0.95f).height(250.dp),
                contentScale = ContentScale.Fit
            )
            if (state.dataSource == "demo") {
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill("−15", colors.amber, colors) { actions.simulateSpeed(-15) }
                    StatusPill("+15", colors.cyan, colors) { actions.simulateSpeed(15) }
                    StatusPill("HUD", colors.emerald, colors) {
                        actions.toggleInAppHud(!state.showInAppHud)
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(0.28f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(colors = colors, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(if (state.isArabic) "الطقس" else "Weather", color = colors.muted, fontSize = 12.sp)
                        Text(
                            if (state.isArabic) "مشمس ${state.outsideTempC}°C" else "Sunny ${state.outsideTempC}°C",
                            color = colors.text, fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                    }
                    Icon(Icons.Rounded.WbSunny, null, tint = colors.amber, modifier = Modifier.size(34.dp))
                }
            }

            GlassCard(colors = colors, modifier = Modifier.fillMaxWidth().weight(1f), onClick = { actions.selectTab(7) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RoadCoverArt(modifier = Modifier.size(56.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (state.isArabic) "مشغل الوسائط" else "Media Player", color = colors.muted, fontSize = 11.sp)
                        Text(state.mediaTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                        Text(state.mediaArtist, color = colors.muted, fontSize = 11.sp, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { state.mediaProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = colors.cyan,
                    trackColor = colors.borderSoft
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { actions.mediaPrev() }) { Icon(Icons.Rounded.SkipPrevious, null, tint = colors.text) }
                    IconButton(
                        onClick = { actions.toggleMediaPlay() },
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.cyan.copy(alpha = 0.25f))
                    ) {
                        Icon(if (state.mediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = colors.cyan)
                    }
                    IconButton(onClick = { actions.mediaNext() }) { Icon(Icons.Rounded.SkipNext, null, tint = colors.text) }
                }
            }

            GlassCard(colors = colors, modifier = Modifier.fillMaxWidth(), onClick = { actions.selectTab(1) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Navigation, null, tint = colors.cyan, modifier = Modifier.size(28.dp))
                    Column {
                        Text(if (state.isArabic) "الوجهة التالية" else "Next Destination", color = colors.muted, fontSize = 11.sp)
                        Text(
                            if (state.isArabic) "المنزل (${state.navRemainingKm} كم)" else "Home (${state.navRemainingKm} km)",
                            color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Box(modifier = Modifier.fillMaxSize().padding(10.dp).clip(RoundedCornerShape(18.dp))) {
        LiveOsmMapFrame(isDark = state.isDark, modifier = Modifier.fillMaxSize())

        GlassCard(
            colors = colors,
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp).width(300.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isArabic) "توجيهات الملاحة" else "Navigation", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                StatusPill(
                    label = if (state.showInAppHud) "HUD: نشط" else "شاشة HUD",
                    accent = if (state.showInAppHud) colors.emerald else colors.cyan,
                    colors = colors,
                    onClick = { actions.toggleInAppHud(!state.showInAppHud) }
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(state.navTurnText, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(state.navStreet, color = colors.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("${state.navEtaMin} د • ${state.navRemainingKm} كم", color = colors.emerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("${state.speedKmh} كم/س", color = colors.text, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }
                CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = 48.dp) {
                    actions.toggleSpeedDialog(true)
                }
            }
        }

        if (state.showEvChargers) {
            GlassCard(
                colors = colors,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).width(240.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.EvStation, null, tint = colors.emerald, modifier = Modifier.size(18.dp))
                        Text(if (state.isArabic) "محطات الشحن EV" else "Nearby EV", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.Close, null, tint = colors.muted, modifier = Modifier.size(18.dp).clickable { actions.toggleEvChargers(false) })
                }
                Spacer(Modifier.height(6.dp))
                Text("• محطة الشحن السريع (2.4 كم)", color = colors.text, fontSize = 11.sp)
                Text("• شاحن 120 kW (4.8 كم)", color = colors.muted, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                StatusPill(
                    label = if (state.isArabic) "فتح في الخرائط" else "Open in Maps",
                    accent = colors.emerald,
                    colors = colors,
                    icon = Icons.Rounded.OpenInNew,
                    onClick = { actions.openExternalChargers() }
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp)
                .fillMaxWidth(0.75f)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.glassTop)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, null, tint = colors.cyan)
            OutlinedTextField(
                value = state.navQuery,
                onValueChange = { actions.setNavQuery(it) },
                placeholder = { Text(if (state.isArabic) "ابحث عن وجهة أو محطة شحن..." else "Search destination or EV...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text
                )
            )
            IconButton(onClick = { actions.openExternalChargers() }) {
                Icon(Icons.Rounded.MyLocation, null, tint = colors.emerald)
            }
        }
    }
}

@Composable
private fun VehicleStatusScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Text(
                if (state.isArabic) "فحص الأنظمة (⁦CarProbe⁩)" else "System Check (CarProbe)",
                color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            val items = listOf(
                Triple("حالة VHAL", if (state.vhalConnected) "متصل" else "وضع محاكاة", state.vhalConnected),
                Triple("الخصائص المكتشفة", "${state.vhalPropertyCount}", true),
                Triple("جهد بطارية 12V", "${state.voltage12v} V", true),
                Triple("حرارة المحرك", "${state.batteryTempC}°C", true),
                Triple("سائل التبريد", "${state.coolantTempC}°C", true),
                Triple("نظام الفرامل", "سليم", true)
            )
            items.forEach { (k, v, ok) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            null, tint = if (ok) colors.emerald else colors.amber, modifier = Modifier.size(16.dp)
                        )
                        Text(k, color = colors.text, fontSize = 12.sp)
                    }
                    Text(v, color = if (ok) colors.emerald else colors.amber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Column(modifier = Modifier.weight(0.44f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.car_xray_3d),
                contentDescription = "eQ7 X-Ray",
                modifier = Modifier.weight(1f).fillMaxWidth(0.95f),
                contentScale = ContentScale.Fit
            )
            GlassCard(colors = colors, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                Text(if (state.isArabic) "ضغط وحرارة الإطارات (TPMS)" else "Tire Pressure (TPMS)", color = colors.muted, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("FL", "FR", "RL", "RR").forEachIndexed { idx, name ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${state.tiresBar.getOrElse(idx) { 2.4f }} bar", color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${state.tiresTemp.getOrElse(idx) { 30 }}°C • طبيعي", color = colors.emerald, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Text(if (state.isArabic) "تقرير الحالة والصيانة" else "Status & Maintenance", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text("${state.socPercent}%", color = colors.emerald, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Text(if (state.isArabic) "صحة البطارية SOH: ${state.sohPercent}%" else "Battery SOH: ${state.sohPercent}%", color = colors.text, fontSize = 12.sp)
            Text(if (state.isArabic) "المدى المتبقي: ${state.rangeKm} كم" else "Range: ${state.rangeKm} km", color = colors.muted, fontSize = 12.sp)
            Text(if (state.isArabic) "الخدمة القادمة: بعد 5,720 كم" else "Next Service: 5,720 km", color = colors.muted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { actions.runQuickProbe() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.emerald)
            ) {
                Icon(Icons.Rounded.Refresh, null, tint = Color(0xFF041410), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (state.isArabic) "بدء الفحص السريع" else "Quick Scan", color = Color(0xFF041410), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { actions.selectTab(6) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.cyan)
            ) {
                Icon(Icons.Rounded.Videocam, null, tint = Color(0xFF04131E), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (state.isArabic) "الكاميرات 360°" else "360° Cameras", color = Color(0xFF04131E), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { actions.selectTab(9) },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, colors.cyan.copy(alpha = 0.7f))
            ) {
                Text(if (state.isArabic) "تقرير ⁦VHAL⁩ التفصيلي" else "VHAL Report", color = colors.cyan, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EnergyFlowScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(colors = colors, modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                Text(if (state.isArabic) "الاستهلاك الفوري" else "Live Usage", color = colors.muted, fontSize = 11.sp)
                Text("${state.powerKw} kWh/100km", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            GlassCard(colors = colors, modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                Text(if (state.isArabic) "توفير الطاقة" else "Energy Saving", color = colors.muted, fontSize = 11.sp)
                Text("نشط (${state.driveMode})", color = colors.emerald, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            GlassCard(colors = colors, modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                Text(if (state.isArabic) "استرجاع الطاقة (Regen)" else "Regeneration", color = colors.muted, fontSize = 11.sp)
                Text(if (state.isArabic) "متوسط" else "Medium", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
                Text(if (state.isArabic) "حالة البطارية الرئيسية" else "Main Battery", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularBatteryGauge(state.socPercent, "${state.rangeKm} كم", colors, sizeDp = 122.dp)
                }
                Spacer(Modifier.height(8.dp))
                Text("السعة المتبقية: 56.4 / 67.1 kWh", color = colors.text, fontSize = 11.sp)
                Text("حرارة البطارية: ${state.batteryTempC}°C", color = colors.muted, fontSize = 11.sp)
                Text("كفاءة الطاقة: ممتازة", color = colors.emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Column(modifier = Modifier.weight(0.42f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                Image(
                    painter = painterResource(id = R.drawable.car_energy_3d),
                    contentDescription = "Energy Flow",
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentScale = ContentScale.Fit
                )
                StatusPill(
                    label = if (state.isArabic) "إعدادات الشحن وتحديد الحد: ${state.chargeLimitPercent}%" else "Charge Limit: ${state.chargeLimitPercent}%",
                    accent = colors.emerald,
                    colors = colors,
                    icon = Icons.Rounded.Bolt,
                    onClick = { actions.cycleChargeLimit() }
                )
            }

            GlassCard(colors = colors, modifier = Modifier.weight(0.30f).fillMaxHeight()) {
                Text(if (state.isArabic) "تحليل استهلاك الطاقة" else "Consumption Analysis", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                SmoothAreaLineChart(
                    values = listOf(12f, 15f, 14f, 17f, 13f, 11f, 14.2f),
                    lineColor = colors.cyan,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EnergyDonutChart(
                        segments = listOf(82f to colors.emerald, 11f to colors.cyan, 7f to colors.amber),
                        modifier = Modifier.size(66.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("● الدفع 82%", color = colors.emerald, fontSize = 11.sp)
                        Text("● التكييف 11%", color = colors.cyan, fontSize = 11.sp)
                        Text("● الأنظمة الداخلية 7%", color = colors.amber, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdasSafetyScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Text(if (state.isArabic) "أنظمة مساعدة السائق (ADAS)" else "Active ADAS", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            if (state.dataSource == "demo") {
                Text(if (state.isArabic) "وضع معاينة تجريبي" else "UI Preview Mode", color = colors.amber, fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            val defs = listOf(
                "LKA" to "الحفاظ على المسار",
                "ACC" to "مثبت السرعة التكيفي",
                "BSD" to "النقطة العمياء",
                "AEB" to "الفرملة الطارئة",
                "TSR" to "التعرف على الإشارات",
                "FCW" to "تحذير التصادم الأمامي"
            )
            defs.forEach { (key, title) ->
                val active = state.adasStates[key] ?: true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) colors.emerald.copy(alpha = 0.12f) else colors.borderSoft)
                        .clickable { actions.toggleAdas(key) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$key • $title", color = colors.text, fontSize = 11.sp)
                    Box(Modifier.size(9.dp).clip(CircleShape).background(if (active) colors.emerald else colors.amber))
                }
            }
        }

        Box(modifier = Modifier.weight(0.44f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            AdasRoadCanvas(colors = colors, modifier = Modifier.fillMaxSize())
            Image(
                painter = painterResource(id = R.drawable.car_topdown_3d),
                contentDescription = "ADAS Car",
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 44.dp).height(118.dp),
                contentScale = ContentScale.Fit
            )
            StatusPill(
                label = if (state.isArabic) "حالة الطريق: آمنة | جميع الحساسات نشطة 100%" else "Road Safe | Sensors Active 100%",
                accent = colors.emerald,
                colors = colors,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
            )
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.28f).fillMaxHeight()) {
            Text(if (state.isArabic) "التعرف على الطريق والسرعة" else "Road & Speed", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = 74.dp) {
                    actions.toggleSpeedDialog(true)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "${state.speedKmh} ${if (state.isArabic) "كم/س" else "km/h"}",
                color = colors.text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
            Text(
                if (state.isArabic) "مسافة الأمان: 32 م • ممتازة" else "Safe Distance: 32 m",
                color = colors.emerald, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = { actions.toggleSpeedDialog(true) },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, colors.cyan.copy(alpha = 0.7f))
            ) {
                Text(if (state.isArabic) "مصدر السرعة: ${state.speedLimitSource}" else "Limit Source: ${state.speedLimitSource}", color = colors.cyan, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun TripsScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "المسافة" to "${state.currentTripDistKm} كم",
                "زمن القيادة" to "${state.currentTripMin} د",
                "متوسط السرعة" to "${state.currentTripAvgSpeed} كم/س",
                "أقصى سرعة" to "${state.currentTripMaxSpeed} كم/س",
                "متوسط الاستهلاك" to "${state.currentTripEff} kWh"
            ).forEach { (label, value) ->
                GlassCard(colors = colors, modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                    Text(label, color = colors.muted, fontSize = 10.sp)
                    Text(value, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(colors = colors, modifier = Modifier.weight(0.55f).fillMaxHeight()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (state.isArabic) "سجل الرحلات الأخيرة" else "Recent Trips", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(if (state.tripRecording) "إيقاف" else "بدء", if (state.tripRecording) colors.red else colors.emerald, colors) {
                            actions.toggleTripRecording()
                        }
                        StatusPill("تجريبي+", colors.cyan, colors) { actions.addDemoTrip() }
                        StatusPill("CSV", colors.amber, colors) { actions.exportTripsCsv() }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(state.trips, key = { it.id }) { trip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.borderSoft.copy(alpha = 0.35f))
                                .clickable { actions.openTripDetails(trip.id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(trip.routeTitle, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(trip.dateLabel, color = colors.muted, fontSize = 10.sp)
                            }
                            Text("${trip.distanceKm} كم • ${trip.durationMin} د", color = colors.cyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(0.45f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(colors = colors, modifier = Modifier.fillMaxWidth()) {
                    Text("القياسات الفورية (Telemetry)", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("عداد المسافة: ${state.odometerKm} كم", color = colors.text, fontSize = 11.sp)
                            Text("توفير الكربون: ${state.co2SavedKg.toInt()} كجم", color = colors.emerald, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("كفاءة القيادة: 94%", color = colors.cyan, fontSize = 11.sp)
                            Text("تحديث ⁦VHAL 10Hz⁩", color = colors.muted, fontSize = 10.sp)
                        }
                    }
                }
                GlassCard(colors = colors, modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Text("تقرير إحصائيات الأسبوع", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    WeeklyBarChart(
                        bars = listOf("السبت" to 38f, "الأحد" to 52f, "الإثنين" to 44f, "الثلاثاء" to 64f, "الأربعاء" to 48f),
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
private fun CamerasScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            StatusPill(
                label = if (state.isArabic) "العودة لحالة المركبة" else "Back to Vehicle",
                accent = colors.cyan,
                colors = colors,
                icon = Icons.Rounded.ArrowBack,
                onClick = { actions.selectTab(2) }
            )
            Text(if (state.isArabic) "الكاميرات المحيطية 360°" else "360° Surround Cameras", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            StatusPill(
                label = if (state.isArabic) "فتح كاميرا السيارة" else "Native Camera",
                accent = colors.emerald,
                colors = colors,
                onClick = { actions.openNativeCamera() }
            )
        }
        GlassCard(colors = colors, modifier = Modifier.weight(1f).fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.car_topdown_3d),
                    contentDescription = "360 Camera",
                    modifier = Modifier.height(190.dp),
                    contentScale = ContentScale.Fit
                )
                Text(
                    if (state.isArabic) "العدسة النشطة: ${state.cameraLens} (توصيل الكاميرا الأصلية متاح من الزر أعلاه)"
                    else "Active View: ${state.cameraLens}",
                    color = colors.muted,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            listOf("360°", "أمامية", "خلفية", "جانبية").forEach { lens ->
                StatusPill(lens, if (state.cameraLens == lens) colors.cyan else colors.muted, colors, Modifier.padding(horizontal = 4.dp)) {
                    actions.setCameraLens(lens)
                }
            }
        }
    }
}

@Composable
private fun MediaPlayerScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.68f).fillMaxHeight()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bluetooth", "FM Radio", "USB", "Local").forEach { src ->
                    StatusPill(src, if (state.mediaSource == src) colors.cyan else colors.muted, colors) {
                        actions.setMediaSource(src)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RoadCoverArt(modifier = Modifier.size(132.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.mediaTitle, color = colors.text, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    Text(state.mediaArtist, color = colors.muted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    AnimatedMediaWaveBar(playing = state.mediaPlaying, colors = colors, modifier = Modifier.fillMaxWidth().height(42.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Slider(
                value = state.mediaProgress,
                onValueChange = { actions.setMediaProgress(it) },
                colors = SliderDefaults.colors(thumbColor = colors.cyan, activeTrackColor = colors.cyan)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { actions.toggleShuffle() }) {
                    Icon(Icons.Rounded.Shuffle, null, tint = if (state.mediaShuffle) colors.cyan else colors.muted)
                }
                IconButton(onClick = { actions.mediaPrev() }) {
                    Icon(Icons.Rounded.SkipPrevious, null, tint = colors.text, modifier = Modifier.size(30.dp))
                }
                IconButton(
                    onClick = { actions.toggleMediaPlay() },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(colors.cyan)
                ) {
                    Icon(if (state.mediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color(0xFF04141F), modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { actions.mediaNext() }) {
                    Icon(Icons.Rounded.SkipNext, null, tint = colors.text, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { actions.toggleRepeat() }) {
                    Icon(Icons.Rounded.Repeat, null, tint = if (state.mediaRepeat) colors.cyan else colors.muted)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, null, tint = colors.cyan, modifier = Modifier.size(18.dp))
                Slider(
                    value = state.mediaVolume,
                    onValueChange = { actions.setMediaVolume(it) },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Text("${(state.mediaVolume * 100).toInt()}%", color = colors.muted, fontSize = 11.sp)
            }
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.32f).fillMaxHeight()) {
            Text(if (state.isArabic) "قائمة التشغيل" else "Playlist", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            listOf("طريق السفر", "نسيم المساء", "هدوء المدينة", "رحلة الساحل").forEachIndexed { idx, track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (state.mediaTitle == track) colors.cyan.copy(alpha = 0.16f) else Color.Transparent)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = colors.cyan, modifier = Modifier.size(16.dp))
                    Text("${idx + 1}. $track", color = colors.text, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(colors = colors, modifier = Modifier.weight(0.54f).fillMaxHeight()) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(if (state.isArabic) "إعدادات المقصورة والسلامة" else "Cabin & Safety Settings", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Eq7ToggleRow("التشغيل التلقائي عند الإقلاع", checked = state.autoStartEnabled, colors = colors) { actions.toggleAutoStart(it) }
                Eq7ToggleRow("تنبيه تجاوز السرعة", checked = state.overspeedEnabled, colors = colors) { actions.toggleOverspeed(it) }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (state.isArabic) "هامش التجاوز" else "Overspeed Tolerance", color = colors.muted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("−", colors.cyan, colors) { actions.adjustOverspeedTolerance(-1) }
                        Text("+${state.overspeedToleranceKmh} كم/س", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        StatusPill("+", colors.cyan, colors) { actions.adjustOverspeedTolerance(1) }
                    }
                }
                Eq7ToggleRow("شاشة HUD العائمة فوق التطبيقات", checked = state.hudOverlayEnabled, colors = colors) { actions.toggleHudOverlay(it) }
                Eq7ToggleRow("التنبيهات الصوتية", checked = state.voiceAlertsEnabled, colors = colors) { actions.toggleVoiceAlerts(it) }
                Eq7ToggleRow("قفل الشاشات أثناء السير", checked = state.lockWhileDriving, colors = colors) { actions.toggleLockWhileDriving(it) }

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill("العربية", if (state.isArabic) colors.cyan else colors.muted, colors) { actions.setArabic(true) }
                    StatusPill("English", if (!state.isArabic) colors.cyan else colors.muted, colors) { actions.setArabic(false) }
                    StatusPill("ليلي", if (state.themeMode == "dark") colors.emerald else colors.muted, colors) { actions.setThemeMode("dark") }
                    StatusPill("نهاري", if (state.themeMode == "light") colors.emerald else colors.muted, colors) { actions.setThemeMode("light") }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { actions.selectTab(9) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(colors.cyan, colors.emerald)))
                ) {
                    Text(if (state.isArabic) "تقرير فحص ⁦VHAL (CarProbe)⁩" else "VHAL (CarProbe) Report", color = colors.cyan, fontWeight = FontWeight.Bold)
                }
            }
        }

        GlassCard(colors = colors, modifier = Modifier.weight(0.46f).fillMaxHeight()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (state.isArabic) "تخصيص أزرار عجلة القيادة" else "Steering Wheel Keys", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                StatusPill(if (state.isArabic) "إعادة الضبط" else "Reset", colors.amber, colors) { actions.resetKeyBindings() }
            }
            Box(modifier = Modifier.fillMaxWidth().height(126.dp), contentAlignment = Alignment.Center) {
                SteeringWheelGraphic(highlightedId = state.learningBindingId, colors = colors, modifier = Modifier.size(120.dp))
            }
            state.keyBindings.forEach { b ->
                val learning = state.learningBindingId == b.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (learning) colors.cyan.copy(alpha = 0.22f) else colors.borderSoft.copy(alpha = 0.4f))
                        .clickable { actions.startKeyLearn(if (learning) null else b.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (state.isArabic) b.buttonLabelAr else b.buttonLabelEn, color = colors.text, fontSize = 12.sp)
                    Text(
                        if (learning) "اضغط الزر الآن…" else "← ${b.actionId} (${b.keyCode})",
                        color = if (learning) colors.amber else colors.cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun VhalReportScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusPill("إعادة الفحص", colors.cyan, colors, icon = Icons.Rounded.Refresh) { actions.runQuickProbe() }
            StatusPill("ADAS/TSR: ${state.adasPropertyCount}", colors.emerald, colors)
            StatusPill("خصائص VHAL: ${state.vhalPropertyCount}", colors.cyan, colors)
            StatusPill(if (state.vhalConnected) "متصل" else "غير متصل (محاكاة)", if (state.vhalConnected) colors.emerald else colors.amber, colors)
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(colors = colors, modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text("الخصائص الحيوية (VHAL Core Properties)", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                listOf(
                    "0x11600207" to "PERF_VEHICLE_SPEED = ${state.speedKmh}",
                    "0x11400400" to "GEAR_SELECTION = ${state.gear}",
                    "0x11600309" to "EV_BATTERY_LEVEL = ${state.socPercent}%",
                    "0x11600308" to "RANGE_REMAINING = ${state.rangeKm} km",
                    "0x11600703" to "ENV_OUTSIDE_TEMP = ${state.outsideTempC}°C"
                ).forEach { (hex, desc) ->
                    Text("$hex  $desc", color = colors.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
            GlassCard(colors = colors, modifier = Modifier.weight(1f).fillMaxHeight()) {
                Text("مسح ADAS / TSR Property Scan", color = colors.emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                listOf(
                    "0x11400801" to "LKA_STATUS • مرجعي",
                    "0x11400804" to "ACC_ACTIVE • مرجعي",
                    "0x11400902" to "TSR_SPEED_LIMIT • غير مكشوف",
                    "0x11400950" to "AEB_WARNING • مرجعي"
                ).forEach { (hex, desc) ->
                    Text("$hex  $desc", color = colors.muted, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill("عرض البيانات الخام (Hex)", colors.cyan, colors, icon = Icons.Rounded.Code) { actions.toggleHexDialog(true) }
            StatusPill("تصدير سجل الفحص (.log)", colors.emerald, colors, icon = Icons.Rounded.Download) { actions.exportVhalLog() }
        }
    }
}

@Composable
private fun TripDetailsScreen(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    val trip = state.trips.find { it.id == state.activeTripId } ?: state.trips.firstOrNull() ?: defaultTrips().first()
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            StatusPill("العودة للسجل", colors.cyan, colors, icon = Icons.Rounded.ArrowBack) { actions.selectTab(5) }
            Text("تفاصيل الرحلة: ${trip.routeTitle}", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            StatusPill("تصدير السجل", colors.emerald, colors, icon = Icons.Rounded.Download) { actions.exportTripsCsv() }
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(0.55f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("المسافة" to "${trip.distanceKm} كم", "المدة" to "${trip.durationMin} د", "المتوسط" to "${trip.avgSpeed}", "القصوى" to "${trip.maxSpeed}").forEach { (k, v) ->
                        GlassCard(colors = colors, modifier = Modifier.weight(1f), contentPadding = PaddingValues(10.dp)) {
                            Text(k, color = colors.muted, fontSize = 10.sp)
                            Text(v, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
                GlassCard(colors = colors, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Text("السرعة خلال الرحلة (كم/س)", color = colors.cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    SmoothAreaLineChart(trip.speedSeries, colors.cyan, colors = colors, modifier = Modifier.fillMaxWidth().weight(1f))
                }
                GlassCard(colors = colors, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Text("استهلاك واسترجاع الطاقة (kW)", color = colors.emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    SmoothAreaLineChart(trip.powerSeries, colors.emerald, colors = colors, modifier = Modifier.fillMaxWidth().weight(1f))
                }
            }
            GlassCard(colors = colors, modifier = Modifier.weight(0.45f).fillMaxHeight(), contentPadding = PaddingValues(0.dp)) {
                LiveOsmMapFrame(isDark = state.isDark, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun VoiceAssistantOverlay(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xB8040B12)).clickable { actions.toggleVoiceOverlay(false) },
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            colors = colors,
            modifier = Modifier.width(460.dp).clickable(enabled = false) {},
            accentBorder = colors.cyan
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                VoiceWaveformOrb(colors = colors, modifier = Modifier.size(136.dp))
                Text(state.voiceStatusText, color = colors.emerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Text(state.voiceTranscript, color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("اضبط المكيف على 21°", "ما حالة البطارية؟", "تشغيل الراديو").forEach { cmd ->
                        StatusPill(cmd, colors.cyan, colors) { actions.triggerVoiceCommand(cmd) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { actions.toggleVoiceOverlay(false) }) {
                    Text(if (state.isArabic) "إلغاء" else "Cancel", color = colors.muted)
                }
            }
        }
    }
}

@Composable
private fun InAppFloatingHudCard(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    var offsetX by remember { mutableFloatStateOf(28f) }
    var offsetY by remember { mutableFloatStateOf(96f) }
    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    offsetX += drag.x
                    offsetY += drag.y
                }
            }
            .width(235.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xE807131F))
            .border(1.5.dp, colors.cyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("وضع HUD العائم", color = colors.cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Rounded.Close, null, tint = colors.red, modifier = Modifier.size(16.dp).clickable { actions.toggleInAppHud(false) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${state.speedKmh} كم/س", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = 40.dp)
            }
            Text("${state.gear} • ${state.socPercent}% • ${state.rangeKm} كم", color = colors.emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("↱ ${state.navTurnText}", color = Color(0xFFD7EEFF), fontSize = 11.sp)
        }
    }
}

@Composable
private fun OverspeedWarningOverlay(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(listOf(Color(0x22000000), Color(0xBBFF1E2D)), radius = 920f)
            )
            .border(8.dp, Color(0xCCFF2A36)),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            colors = colors,
            modifier = Modifier.width(420.dp),
            accentBorder = colors.red
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Warning, null, tint = colors.red, modifier = Modifier.size(44.dp))
                Text(
                    if (state.isArabic) "تحذير: تجاوز السرعة المحددة" else "Warning: Speed Limit Exceeded",
                    color = colors.red, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.isArabic) "السرعة الحالية ${state.speedKmh} كم/س — الحد المسموح ${state.speedLimitKmh} كم/س"
                    else "Current ${state.speedKmh} km/h — Limit ${state.speedLimitKmh} km/h",
                    color = colors.text, fontSize = 13.sp, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CockpitSpeedLimitSign(state.speedLimitKmh, sizeDp = 56.dp)
                    StatusPill("${state.speedKmh} كم/س", colors.red, colors)
                }
                Spacer(Modifier.height(8.dp))
                Text("يرجى تخفيف السرعة للحفاظ على مسافة أمان كافية", color = colors.muted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { actions.acknowledgeOverspeed() },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.red)
                ) {
                    Text(if (state.isArabic) "إقرار" else "Acknowledge", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HexRawDialog(state: CockpitUiState, colors: CockpitThemeColors, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("البيانات الخام (Hex)", color = colors.text) },
        text = {
            Text(
                "[CarProbe] 0x11600207 -> 0x${state.speedKmh.toString(16)}\n0x11600309 -> 0x${state.socPercent.toString(16)}\n0x11400400 -> ${state.gear}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
private fun SpeedSourceDialog(state: CockpitUiState, colors: CockpitThemeColors, actions: CockpitActions) {
    AlertDialog(
        onDismissRequest = { actions.toggleSpeedDialog(false) },
        title = { Text("مصدر حد السرعة", color = colors.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("OSM", "Manual", "TSR").forEach { src ->
                        StatusPill(src, if (state.speedLimitSource == src) colors.cyan else colors.muted, colors) {
                            actions.setSpeedLimitSource(src)
                        }
                    }
                }
                if (state.speedLimitSource == "Manual") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusPill("−10", colors.cyan, colors) { actions.adjustManualLimit(-10) }
                        Text("${state.manualLimitKmh} كم/س", fontWeight = FontWeight.Bold)
                        StatusPill("+10", colors.cyan, colors) { actions.adjustManualLimit(10) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { actions.toggleSpeedDialog(false) }) { Text("حسناً") } }
    )
}
