package com.example.ui.screens.gift

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SadiTopAppBar
import com.example.ui.components.bounceClick
import com.example.ui.components.rememberBreathingScale
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald50
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.GoldBase
import com.example.ui.components.GlassCard
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusPerformedLight

@Composable
fun DeveloperGiftScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }
    var isContentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isContentVisible = true
    }

    val contactNumber = "01581782822"
    val developerName = "Abu Said"

    BackHandler {
        onNavigateBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "ডেভেলপারের উপহার",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        AnimatedVisibility(
            visible = isContentVisible,
            enter = fadeIn(animationSpec = tween(400)) + slideInVertically(
                animationSpec = tween(400),
                initialOffsetY = { 40 }
            )
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .testTag("gift_lazy_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Elegant Crescent Moon & Header Hero
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gift_hero_card"),
                        shape = RoundedCornerShape(24.dp),
                        tintColor = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Subtle Islamic Crescent Emblem
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                GoldBase.copy(alpha = 0.25f),
                                                MaterialTheme.colorScheme.surface
                                            )
                                        )
                                    )
                                    .border(2.dp, GoldBase.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                IslamicCrescentCanvas(modifier = Modifier.size(46.dp))
                            }

                            Text(
                                text = "A Small Gift for You",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = GoldDark,
                                letterSpacing = 0.5.sp
                            )

                            Text(
                                text = "আপনার জন্য ছোট্ট একটি উপহার — সাদি (Sadi)",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "একটি বিনীত প্রচেষ্টা, খাঁটি দ্বীনি অনুভূতি ও দোয়ার নিদর্শন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )

                            // 100% Free & No Ads Badges
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 1.dp
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = StatusPerformedLight,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "১০০% সম্পূর্ণ ফ্রি",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 1.dp
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "কোনো বিজ্ঞাপন নেই",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quranic Verse Card: Surah Adh-Dhariyat 51:55
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gift_quranic_verse_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatQuote,
                                    contentDescription = null,
                                    tint = GoldBase,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "পবিত্র কুরআনের বাণী",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldDark
                                )
                            }

                            // Arabic text
                            Text(
                                text = "وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                lineHeight = 34.sp
                            )

                            // Bengali translation
                            Text(
                                text = "“আর আপনি উপদেশ দিতে থাকুন, কেননা উপদেশ মুমিনদের উপকারে আসবে।”",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp
                            )

                            // Verse reference
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "— সূরা আয-যারিয়াত (Adh-Dhariyat), আয়াত: ৫৫",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Heartfelt Developer Message Card (Exact Bengali text)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gift_developer_message_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "ডেভেলপারের আন্তরিক বার্তা",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Abu Said",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                            // Exact Message from prompt
                            val messageParagraphs = listOf(
                                "প্রিয় ভাই ও বোনেরা, আসসালামু আলাইকুম।",
                                "আপনাদের জন্য আমার পক্ষ থেকে ছোট্ট একটি উপহার—সাদি (Sadi)। আমার আন্তরিক আশা, এই অ্যাপটি আপনাদের নামাজের হিসাব রাখতে, কাজা নামাজের প্রতি যত্নবান হতে, জিকির করতে এবং প্রতিদিনের ভালো কাজগুলো মনে রাখতে সাহায্য করবে।",
                                "সাদি একটি সম্পূর্ণ বিনামূল্যের অ্যাপ। এতে কোনো বিজ্ঞাপন দেখানো হবে না। অ্যাপটি ব্যবহার করার জন্য কোনো টাকা দেওয়ার প্রয়োজন নেই।",
                                "আপনারা যদি অ্যাপটিকে উপকারী মনে করেন এবং আমার এই কাজকে এগিয়ে নিতে স্বেচ্ছায় সামর্থ্য অনুযায়ী সহযোগিতা করতে চান, তাহলে নিচে দেওয়া তথ্য ব্যবহার করতে পারেন। সহযোগিতা সম্পূর্ণ ঐচ্ছিক। কোনো অর্থ প্রদান না করেও আপনারা অ্যাপের সব সুবিধা ব্যবহার করতে পারবেন।",
                                "আপনাদের দোয়া, ভালোবাসা এবং মূল্যবান পরামর্শ আমার কাছে অনেক গুরুত্বপূর্ণ।",
                                "আল্লাহ আমাদের সবাইকে সঠিক পথে চলার তাওফিক দিন, আমাদের ইবাদত কবুল করুন এবং আমাদের জীবনকে কল্যাণে পরিপূর্ণ করুন। আমিন।"
                            )

                            messageParagraphs.forEachIndexed { index, paragraph ->
                                Text(
                                    text = paragraph,
                                    style = if (index == 0 || index == messageParagraphs.lastIndex)
                                        MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                    else MaterialTheme.typography.bodyMedium,
                                    color = if (index == messageParagraphs.lastIndex)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }

                // Voluntary Support Card (bKash, Nagad, Rocket)
                item {
                    val breathingScale = rememberBreathingScale(0.995f, 1.005f)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = breathingScale
                                scaleY = breathingScale
                            }
                            .testTag("gift_voluntary_support_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Emerald800),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Emerald400.copy(alpha = 0.45f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Emerald800, Emerald900)
                                    )
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CardGiftcard,
                                        contentDescription = null,
                                        tint = Emerald200,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Voluntary Support — স্বেচ্ছায় সহযোগিতা",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Developer: $developerName",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Emerald200
                                    )
                                }
                            }

                            Text(
                                text = "অ্যাপের সকল ফিচার সবার জন্য চিরতরে উন্মুক্ত ও সম্পূর্ণ ফ্রি। আপনি যদি অ্যাপটি ভালোবাসেন এবং ডেভেলপারকে উৎসাহিত করতে স্বেচ্ছায় হাদিয়া বা সহযোগিতা পাঠাতে চান:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Emerald50.copy(alpha = 0.92f),
                                lineHeight = 19.sp
                            )

                            // Three Mobile Financial Services (bKash, Nagad, Rocket)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaymentServiceRow(
                                    serviceEnglish = "bKash",
                                    serviceBengali = "বিকাশ",
                                    brandColor = Color(0xFFD12053),
                                    badgeText = "পার্সোনাল / সেন্ড মানি"
                                )
                                PaymentServiceRow(
                                    serviceEnglish = "Nagad",
                                    serviceBengali = "নগদ",
                                    brandColor = Color(0xFFF7921E),
                                    badgeText = "পার্সোনাল / সেন্ড মানি"
                                )
                                PaymentServiceRow(
                                    serviceEnglish = "Rocket",
                                    serviceBengali = "রকেট",
                                    brandColor = Color(0xFF8C3494),
                                    badgeText = "পার্সোনাল / সেন্ড মানি"
                                )
                            }

                            // Contact number container & Copy button
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "মোবাইল নম্বর",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = contactNumber,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                letterSpacing = 1.sp
                                            )
                                        }
                                    }

                                    // Functional Copy Number button
                                    Button(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = ClipData.newPlainText("Sadi Developer Support Number", contactNumber)
                                            clipboard?.setPrimaryClip(clip)
                                            isCopied = true
                                            Toast.makeText(
                                                context,
                                                "নম্বরটি সফলভাবে কপি করা হয়েছে ($contactNumber)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isCopied) StatusPerformedLight else MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .bounceClick()
                                            .testTag("gift_copy_number_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isCopied) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                                                contentDescription = "নম্বর কপি করুন",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isCopied) "কপি হয়েছে" else "কপি করুন",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Honest Disclosure & Privacy Policy compliance note
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Emerald200,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .padding(top = 2.dp)
                                )
                                Text(
                                    text = "স্বেচ্ছায় সহযোগিতার জন্য নম্বরটি দেওয়া হয়েছে। এটি কোনো বাণিজ্যিক লেনদেন নয় এবং কোনো আর্থিক বাধ্যবাধকতা নেই। অ্যাপের সকল ফিচার সবসময় সবার জন্য শতভাগ উন্মুক্ত ও বিনামূল্যে থাকবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = Emerald50.copy(alpha = 0.88f),
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // Friendly Closing Dua
                item {
                    Text(
                        text = "جَزَاكُمُ اللَّهُ خَيْرًا (জাযাকুমুল্লাহু খাইরান)\nআল্লাহ আপনাদের নেক আমল কবুল করুন。",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}

@Composable
private fun PaymentServiceRow(
    serviceEnglish: String,
    serviceBengali: String,
    brandColor: Color,
    badgeText: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, brandColor.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(brandColor, CircleShape)
                )
                Text(
                    text = "$serviceEnglish ($serviceBengali)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = brandColor.copy(alpha = 0.1f)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = brandColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Clean Canvas-drawn Islamic crescent moon and star
 */
@Composable
private fun IslamicCrescentCanvas(modifier: Modifier = Modifier) {
    val clipColor = MaterialTheme.colorScheme.primaryContainer
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val goldColor = Color(0xFFC59B27)

        val outerRadius = width * 0.44f
        val innerRadius = width * 0.38f
        val center = Offset(width * 0.46f, height * 0.5f)
        val innerCenter = Offset(width * 0.56f, height * 0.46f)

        // Draw outer circle
        drawCircle(
            color = goldColor,
            radius = outerRadius,
            center = center
        )

        // Clip inner circle to create crescent
        drawCircle(
            color = clipColor,
            radius = innerRadius,
            center = innerCenter
        )

        // Small 4-point star in the arch
        val starCenter = Offset(width * 0.72f, height * 0.42f)
        val starRadius = width * 0.11f
        val starPath = Path().apply {
            moveTo(starCenter.x, starCenter.y - starRadius)
            lineTo(starCenter.x + starRadius * 0.35f, starCenter.y - starRadius * 0.35f)
            lineTo(starCenter.x + starRadius, starCenter.y)
            lineTo(starCenter.x + starRadius * 0.35f, starCenter.y + starRadius * 0.35f)
            lineTo(starCenter.x, starCenter.y + starRadius)
            lineTo(starCenter.x - starRadius * 0.35f, starCenter.y + starRadius * 0.35f)
            lineTo(starCenter.x - starRadius, starCenter.y)
            lineTo(starCenter.x - starRadius * 0.35f, starCenter.y - starRadius * 0.35f)
            close()
        }
        drawPath(starPath, color = goldColor)
    }
}
