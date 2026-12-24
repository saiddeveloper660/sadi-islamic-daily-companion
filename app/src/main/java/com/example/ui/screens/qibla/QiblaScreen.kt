package com.example.ui.screens.qibla

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SadiTopAppBar
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.util.QiblaSensorHelper
import com.example.ui.viewmodels.MainViewModel
import kotlin.math.abs

@Composable
fun QiblaScreen(
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    var deviceAzimuth by remember { mutableFloatStateOf(0f) }
    var showCityPicker by remember { mutableStateOf(false) }

    val compassTracker = remember(context) {
        QiblaSensorHelper.CompassTracker(context) { azimuth ->
            deviceAzimuth = azimuth
        }
    }
    val hasCompass = compassTracker.isSensorAvailable

    DisposableEffect(compassTracker) {
        if (hasCompass) {
            compassTracker.start()
        }
        onDispose {
            compassTracker.stop()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val coords = fetchCoarseCoordinates(context)
            if (coords != null) {
                mainViewModel.updatePrayerLocation("বর্তমান অবস্থান (GPS)", coords.first, coords.second)
                Toast.makeText(context, "অবস্থান আপডেট হয়েছে!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "অবস্থান পাওয়া যায়নি, শহর নির্বাচন করুন।", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "শহর নির্বাচন করে কিবলা দিক দেখতে পারবেন।", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler { onNavigateBack() }

    val qiblaBearing = remember(prefs.latitude, prefs.longitude) {
        QiblaSensorHelper.calculateQiblaBearing(prefs.latitude, prefs.longitude)
    }
    val distanceKm = remember(prefs.latitude, prefs.longitude) {
        QiblaSensorHelper.calculateDistanceToMakkahKm(prefs.latitude, prefs.longitude)
    }
    val cardinalDir = remember(qiblaBearing) {
        QiblaSensorHelper.cardinalDirectionBangla(qiblaBearing)
    }

    val angleDelta = remember(qiblaBearing, deviceAzimuth) {
        var diff = ((qiblaBearing - deviceAzimuth + 540f) % 360f) - 180f
        abs(diff)
    }
    val isAligned = hasCompass && angleDelta <= 5f

    val animatedCompassRotation by animateFloatAsState(
        targetValue = if (hasCompass) -deviceAzimuth else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "compass_dial_rotation"
    )
    val animatedQiblaRotation by animateFloatAsState(
        targetValue = if (hasCompass) qiblaBearing - deviceAzimuth else qiblaBearing,
        animationSpec = tween(durationMillis = 180),
        label = "qibla_needle_rotation"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "কিবলা কম্পাস (দিকনির্দেশনা)",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // City & GPS Header Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = prefs.selectedCityName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "মক্কা শরীফ থেকে দূরত্ব: ~${BanglaUtil.toBangla(distanceKm, useBangla)} কিমি",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCityPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("qibla_select_city_button")
                            ) {
                                Icon(imageVector = Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("শহর পরিবর্তন", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val coords = fetchCoarseCoordinates(context)
                                        if (coords != null) {
                                            mainViewModel.updatePrayerLocation("বর্তমান অবস্থান (GPS)", coords.first, coords.second)
                                            Toast.makeText(context, "অবস্থান আপডেট হয়েছে!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "অবস্থান পাওয়া যায়নি, শহর তালিকা ব্যবহার করুন।", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("qibla_gps_button")
                            ) {
                                Icon(imageVector = Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("GPS অবস্থান", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Compass Dial Hero
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_compass_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = if (isAligned) BorderStroke(2.dp, StatusPerformedLight) else null,
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Alignment Status Badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAligned) StatusPerformedLight.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAligned) Icons.Default.CheckCircle else Icons.Default.Explore,
                                    contentDescription = null,
                                    tint = if (isAligned) StatusPerformedLight else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        isAligned -> "মাশাআল্লাহ! সঠিক কিবলামুখী"
                                        hasCompass -> "কিবলা কোণ: ${BanglaUtil.toBangla(qiblaBearing.toInt(), useBangla)}° ($cardinalDir)"
                                        else -> "কিবলা দিক: ${BanglaUtil.toBangla(qiblaBearing.toInt(), useBangla)}° ($cardinalDir)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAligned) StatusPerformedLight else MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Canvas Compass
                        QiblaCompassDialCanvas(
                            dialRotation = animatedCompassRotation,
                            qiblaNeedleRotation = animatedQiblaRotation,
                            isAligned = isAligned,
                            modifier = Modifier.size(250.dp)
                        )

                        // Degree readout row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "কিবলা কোণ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${BanglaUtil.toBangla(qiblaBearing.toInt(), useBangla)}°",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "দিকনির্দেশ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = cardinalDir,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldDark
                                )
                            }
                        }

                        if (!hasCompass) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = GoldDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "এই ডিভাইস বা ইমুলেটরে ম্যাগনেটোমিটার সেন্সর পাওয়া যায়নি। ওপরের ডায়ালটি উত্তর (N) দিকের সাপেক্ষে সঠিক কিবলা কোণ (${BanglaUtil.toBangla(qiblaBearing.toInt(), useBangla)}°) দেখাচ্ছে।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "ফোনটি সমতল রাখুন এবং সোনালী কাবা তীরটি সোজা উপরের দিকে মিলিয়ে নিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text("শহর নির্বাচন করুন", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(PrayerTimeUtil.cityPresets, key = { it.id }) { city ->
                        val selected = prefs.selectedCityName == city.nameBangla
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    mainViewModel.updatePrayerLocation(city.nameBangla, city.latitude, city.longitude)
                                    showCityPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(city.nameBangla, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(city.nameEnglish, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) { Text("বন্ধ করুন") }
            }
        )
    }
}

@Composable
private fun QiblaCompassDialCanvas(
    dialRotation: Float,
    qiblaNeedleRotation: Float,
    isAligned: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val bgCircleColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f - 10.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer ring & soft backdrop
            drawCircle(color = bgCircleColor, radius = radius, center = center)
            drawCircle(
                color = if (isAligned) StatusPerformedLight else primaryColor.copy(alpha = 0.55f),
                radius = radius,
                center = center,
                style = Stroke(width = 4.dp.toPx())
            )

            // Rotating compass degree ticks (North-referenced)
            rotate(degrees = dialRotation, pivot = center) {
                for (deg in 0 until 360 step 15) {
                    val isCardinal = deg % 90 == 0
                    val tickLen = if (isCardinal) 14.dp.toPx() else 7.dp.toPx()
                    val strokeW = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx()
                    val tickColor = if (deg == 0) Color(0xFFDC2626) else outlineColor
                    rotate(degrees = deg.toFloat(), pivot = center) {
                        drawLine(
                            color = tickColor,
                            start = Offset(center.x, center.y - radius + 6.dp.toPx()),
                            end = Offset(center.x, center.y - radius + 6.dp.toPx() + tickLen),
                            strokeWidth = strokeW
                        )
                    }
                }
            }

            // Rotating Qibla Pointer Needle
            rotate(degrees = qiblaNeedleRotation, pivot = center) {
                val needlePath = Path().apply {
                    moveTo(center.x, center.y - radius + 24.dp.toPx())
                    lineTo(center.x + 12.dp.toPx(), center.y + 8.dp.toPx())
                    lineTo(center.x, center.y - 2.dp.toPx())
                    lineTo(center.x - 12.dp.toPx(), center.y + 8.dp.toPx())
                    close()
                }
                drawPath(needlePath, color = if (isAligned) StatusPerformedLight else GoldBase)

                // Kaaba Gold Square emblem near needle tip
                val kaabaSize = 18.dp.toPx()
                drawRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(center.x - kaabaSize / 2f, center.y - radius + 34.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                )
                drawLine(
                    color = GoldBase,
                    start = Offset(center.x - kaabaSize / 2f, center.y - radius + 40.dp.toPx()),
                    end = Offset(center.x + kaabaSize / 2f, center.y - radius + 40.dp.toPx()),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            // Center pivot
            drawCircle(color = primaryColor, radius = 8.dp.toPx(), center = center)
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = center)
        }
    }
}

@SuppressLint("MissingPermission")
private fun fetchCoarseCoordinates(context: Context): Pair<Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null) {
                return loc.latitude to loc.longitude
            }
        }
        null
    } catch (_: Exception) {
        null
    }
}
