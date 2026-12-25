package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.navigation.BottomNavItems
import com.example.ui.navigation.Screen

@Composable
fun SadiBottomNav(
    currentRoute: String?,
    onNavigateToRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f
    val dockShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(
                    shape = dockShape,
                    tintColor = scheme.surface,
                    shadowElevation = 6.dp,
                    glassAlpha = if (isDark) 0.66f else 0.78f,
                    cornerRadiusDp = 28.dp
                )
        ) {
            NavigationBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp),
                windowInsets = WindowInsets(0.dp),
                containerColor = Color.Transparent,
                tonalElevation = 0.dp
            ) {
                BottomNavItems.forEach { screen ->
                    val selected = currentRoute == screen.route
                    val isMiddleFeatures = screen == Screen.AllFeatures
                    val label = when (screen) {
                        Screen.Home -> strings.navHome
                        Screen.Prayers -> strings.navPrayers
                        Screen.AllFeatures -> strings.navAllFeatures
                        Screen.History -> strings.navHistory
                        Screen.Profile -> strings.navProfile
                        else -> screen.title
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                onNavigateToRoute(screen.route)
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) screen.selectedIcon else screen.unselectedIcon,
                                contentDescription = label
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = scheme.primary,
                            selectedTextColor = scheme.primary,
                            indicatorColor = if (isMiddleFeatures) {
                                Color.Transparent
                            } else {
                                scheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f)
                            },
                            unselectedIconColor = if (isMiddleFeatures) scheme.primary else scheme.onSurfaceVariant,
                            unselectedTextColor = if (isMiddleFeatures) scheme.primary.copy(alpha = 0.9f) else scheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_item_${screen.route}")
                    )
                }
            }
        }
    }
}
