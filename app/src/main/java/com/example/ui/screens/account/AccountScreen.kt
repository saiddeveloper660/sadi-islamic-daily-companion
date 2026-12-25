package com.example.ui.screens.account

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.UserProfileRepository
import com.example.ui.components.AccountProfileCard
import com.example.ui.components.SadiTopAppBar
import com.example.ui.viewmodels.AuthSessionViewModel
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.UserProfileViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.saiddeveloper660.sadi.R

@Composable
fun AccountScreen(
    authViewModel: AuthSessionViewModel,
    mainViewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val useBangla = prefs.useBanglaNumerals

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
    ) {
        SadiTopAppBar(
            title = "সাদি অ্যাকাউন্ট",
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "account_header") {
                Spacer(modifier = Modifier.height(4.dp))
                com.example.ui.components.GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    tintColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mosque,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "সাদি প্রোফাইল ও নিরাপত্তা",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Google অ্যাকাউন্ট দিয়ে লগইন করলে আপনার নাম, ইমেইল ও ছবি স্বয়ংক্রিয়ভাবে যুক্ত হবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item(key = "account_auth_card") {
                val user = sessionState.currentUser
                if (user == null) {
                    AccountProfileCard(
                        sessionState = sessionState,
                        useBanglaNumerals = useBangla,
                        onSignInClick = { authViewModel.startGoogleSignIn(context) },
                        onSignOutConfirmed = { authViewModel.signOut(context) }
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        val profileViewModel: UserProfileViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val databaseId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(databaseId)
                                    UserProfileViewModel(
                                        repository = UserProfileRepository(db),
                                        currentUserId = uid
                                    )
                                }
                            }
                        )

                        LaunchedEffect(uid) {
                            profileViewModel.syncProfileIfNeeded(user)
                        }

                        val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
                        val isSyncing by profileViewModel.isSyncing.collectAsStateWithLifecycle()
                        val syncMessage by profileViewModel.syncMessage.collectAsStateWithLifecycle()
                        val syncError by profileViewModel.syncError.collectAsStateWithLifecycle()

                        AccountProfileCard(
                            sessionState = sessionState,
                            useBanglaNumerals = useBangla,
                            onSignInClick = { authViewModel.startGoogleSignIn(context) },
                            onSignOutConfirmed = { authViewModel.signOut(context) },
                            profileState = profileState,
                            isSyncingProfile = isSyncing,
                            syncMessage = syncMessage,
                            syncError = syncError,
                            onRetrySyncClick = { profileViewModel.syncProfileIfNeeded(user, force = true) }
                        )
                    }
                }
            }

            item(key = "account_benefits") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "নিরাপত্তা ও সুবিধা",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        AccountBenefitRow(
                            icon = Icons.Default.VerifiedUser,
                            title = "পাসওয়ার্ড ছাড়াই নিরাপদ প্রবেশ",
                            description = "Google Credential Manager ও Firebase Auth ব্যবহার করে নিরাপদ সেশন সংরক্ষণ।"
                        )
                        AccountBenefitRow(
                            icon = Icons.Default.Sync,
                            title = "ডুপ্লিকেট অ্যাকাউন্ট নয়",
                            description = "একই Google অ্যাকাউন্ট দিয়ে বারবার লগইন করলে আপনার মূল প্রোফাইলই আপডেট থাকবে।"
                        )
                        AccountBenefitRow(
                            icon = Icons.Default.Security,
                            title = "অফলাইন ডেটা সুরক্ষিত",
                            description = "সাইন ইন বা সাইন আউট করলেও ডিভাইসে থাকা নামাজ, কাজা, তাসবিহ ও ডায়েরির তথ্য অক্ষুণ্ণ থাকে।"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AccountBenefitRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
