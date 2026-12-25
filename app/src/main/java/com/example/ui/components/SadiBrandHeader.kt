package com.example.ui.components

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoldBase
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unique geometric Islamic companion emblem:
 * 8-pointed Rub el Hizb diamond frame + warm golden crescent + directional star tip.
 */
@Composable
fun SadiBrandEmblem(
    modifier: Modifier = Modifier.size(30.dp),
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    goldColor: Color = GoldBase,
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
    isDarkMode: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val sqSize = size.minDimension * 0.62f
        val topLeft = Offset(cx - sqSize / 2f, cy - sqSize / 2f)

        // Square 1 (axis-aligned)
        drawRect(
            color = primaryColor,
            topLeft = topLeft,
            size = Size(sqSize, sqSize),
            style = Stroke(width = w * 0.08f)
        )
        // Square 2 (rotated 45 deg to form Rub el Hizb 8-point star)
        rotate(degrees = 45f, pivot = Offset(cx, cy)) {
            drawRect(
                color = primaryColor,
                topLeft = topLeft,
                size = Size(sqSize, sqSize),
                style = Stroke(width = w * 0.08f)
            )
        }
        // Inner core circle
        drawCircle(
            color = primaryColor.copy(alpha = 0.14f),
            radius = size.minDimension * 0.29f,
            center = Offset(cx, cy)
        )
        if (isDarkMode) {
            // Day-switch Sun inside emblem when Night Mode is active
            val sunR = size.minDimension * 0.135f
            drawCircle(
                color = goldColor,
                radius = sunR,
                center = Offset(cx, cy)
            )
            val rayInner = size.minDimension * 0.185f
            val rayOuter = size.minDimension * 0.245f
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                drawLine(
                    color = goldColor,
                    start = Offset(
                        cx + (rayInner * cos(angle)).toFloat(),
                        cy + (rayInner * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        cx + (rayOuter * cos(angle)).toFloat(),
                        cy + (rayOuter * sin(angle)).toFloat()
                    ),
                    strokeWidth = (w * 0.06f).coerceAtLeast(1.2f)
                )
            }
        } else {
            // Golden Crescent inside emblem (Moon icon next to Sadi)
            drawCircle(
                color = goldColor,
                radius = size.minDimension * 0.19f,
                center = Offset(cx - w * 0.02f, cy)
            )
            drawCircle(
                color = surfaceColor,
                radius = size.minDimension * 0.155f,
                center = Offset(cx + w * 0.045f, cy - h * 0.03f)
            )
            // North/Qibla star dot
            val starR = size.minDimension * 0.07f
            val starCenter = Offset(cx + w * 0.09f, cy - h * 0.07f)
            val starPath = Path().apply {
                moveTo(starCenter.x, starCenter.y - starR)
                lineTo(starCenter.x + starR * 0.35f, starCenter.y - starR * 0.35f)
                lineTo(starCenter.x + starR, starCenter.y)
                lineTo(starCenter.x + starR * 0.35f, starCenter.y + starR * 0.35f)
                lineTo(starCenter.x, starCenter.y + starR)
                lineTo(starCenter.x - starR * 0.35f, starCenter.y + starR * 0.35f)
                lineTo(starCenter.x - starR, starCenter.y)
                lineTo(starCenter.x - starR * 0.35f, starCenter.y - starR * 0.35f)
                close()
            }
            drawPath(starPath, color = goldColor)
        }
    }
}

@Composable
fun SadiHomeTopBar(
    displayName: String,
    bio: String,
    photoSource: String?,
    onEditProfile: (name: String, bio: String, photoPath: String?) -> Unit,
    onNotificationsClick: () -> Unit,
    onLockClick: (() -> Unit)? = null,
    isDarkMode: Boolean = false,
    onToggleDayNight: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    var showEditDialog by remember { mutableStateOf(false) }

    val barShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(
                    shape = barShape,
                    tintColor = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    glassAlpha = if (isDark) 0.62f else 0.74f,
                    cornerRadiusDp = 24.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Top-Left User Profile Pill (Photo, Name, Bio)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showEditDialog = true }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("top_left_profile_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserProfileAvatar(
                        photoUrl = photoSource,
                        displayName = displayName,
                        size = 34.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "প্রোফাইল সম্পাদনা",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Unique Brand Logo Pill + Notification Bell
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val toggleLabel = if (isDarkMode) strings.toggleToDayMode else strings.toggleToNightMode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.80f),
                        shadowElevation = 2.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier.testTag("sadi_brand_badge")
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isDark) 0.10f else 0.36f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (onToggleDayNight != null) {
                                            Modifier.clickable(
                                                role = Role.Button,
                                                onClickLabel = toggleLabel,
                                                onClick = onToggleDayNight
                                            )
                                        } else Modifier
                                    )
                                    .semantics { contentDescription = toggleLabel }
                                    .testTag("day_night_toggle_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    SadiBrandEmblem(
                                        modifier = Modifier.size(19.dp),
                                        isDarkMode = isDarkMode
                                    )
                                }
                            }
                            Text(
                                text = strings.brandName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (onLockClick != null) {
                        IconButton(
                            onClick = onLockClick,
                            modifier = Modifier.testTag("lock_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = strings.lockAppDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = GoldBase,
                                    modifier = Modifier.size(7.dp)
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = strings.notificationsDesc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditUserProfileDialog(
            initialName = displayName,
            initialBio = bio,
            initialPhotoSource = photoSource,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newBio, newPhotoPath ->
                onEditProfile(newName, newBio, newPhotoPath)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun EditUserProfileDialog(
    initialName: String,
    initialBio: String,
    initialPhotoSource: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, bio: String, photoPath: String?) -> Unit
) {
    val context = LocalContext.current
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var bioInput by remember(initialBio) { mutableStateOf(initialBio) }
    var pickedPhotoPath by remember(initialPhotoSource) { mutableStateOf<String?>(null) }
    val previewSource = pickedPhotoPath?.let { "file://$it" } ?: initialPhotoSource

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyImageToAppFiles(context, uri)
            if (savedPath != null) {
                pickedPhotoPath = savedPath
            } else {
                Toast.makeText(context, "ছবি সংরক্ষণ করা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ব্যক্তিগত প্রোফাইল সাজান",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    UserProfileAvatar(
                        photoUrl = previewSource,
                        displayName = nameInput.ifBlank { "সাদি" },
                        size = 76.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(26.dp)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "ছবি পরিবর্তন করুন",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("edit_profile_pick_photo_button")
                ) {
                    Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("গ্যালারি থেকে ছবি বাছুন", fontSize = 12.sp)
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 40) nameInput = it },
                    label = { Text("আপনার নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                OutlinedTextField(
                    value = bioInput,
                    onValueChange = { if (it.length <= 90) bioInput = it },
                    label = { Text("সংক্ষিপ্ত পরিচিতি / বায়ো") },
                    placeholder = { Text("যেমন: সালাত ও নেক আমলের পথিক") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_bio_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = nameInput.trim().ifBlank { "সাদি ব্যবহারকারী" }
                    val cleanBio = bioInput.trim().ifBlank { "সালাত ও দৈনিক আমল সঙ্গী" }
                    onSave(cleanName, cleanBio, pickedPhotoPath)
                },
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

private fun copyImageToAppFiles(context: Context, sourceUri: Uri): String? {
    return try {
        val targetFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
        // Clean up older avatar files
        context.filesDir.listFiles()?.forEach { old ->
            if (old.name.startsWith("profile_avatar_") && old.name != targetFile.name) {
                old.delete()
            }
        }
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        targetFile.absolutePath
    } catch (_: Exception) {
        null
    }
}
