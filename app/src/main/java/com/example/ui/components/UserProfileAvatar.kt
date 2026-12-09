package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest

/**
 * Generic local profile avatar. Shows the locally chosen profile photo
 * (a file path) when one is set, otherwise an initial letter.
 * No sign-in and no network account.
 */
@Composable
fun UserProfileAvatar(
    photoUrl: String?,
    displayName: String?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initial = remember(displayName) {
        displayName?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "প্রোফাইল ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    InitialAvatarFallback(initial = initial, size = size)
                },
                error = {
                    InitialAvatarFallback(initial = initial, size = size)
                }
            )
        } else {
            InitialAvatarFallback(initial = initial, size = size)
        }
    }
}

@Composable
private fun InitialAvatarFallback(
    initial: String,
    size: Dp
) {
    val textStyle = if (size >= 56.dp) {
        MaterialTheme.typography.headlineSmall
    } else if (size >= 36.dp) {
        MaterialTheme.typography.titleMedium
    } else {
        MaterialTheme.typography.labelLarge
    }
    Text(
        text = initial,
        style = textStyle,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}
