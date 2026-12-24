package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAcademicColors
import com.example.util.AppLanguage
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings
import com.example.util.ThemeMode
import com.google.firebase.auth.FirebaseUser

private val DEFAULT_REMINDER_OPTIONS = listOf(5L, 10L, 15L, 30L, 60L)

@Composable
fun SettingsScreen(
    currentUser: FirebaseUser?,
    profile: UserProfile?,
    language: AppLanguage,
    themeMode: ThemeMode,
    localItemCount: Int,
    completedTasksCount: Int,
    isSaving: Boolean,
    isSyncingLocal: Boolean,
    hasNotificationPermission: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSavePreferences: (String, String, Long, Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onSyncLocalData: () -> Unit,
    onShareSchedule: () -> Unit,
    onAddSampleSchedule: () -> Unit,
    onClearCompletedTasks: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val fallbackName = currentUser?.displayName.orEmpty()
        .ifBlank { currentUser?.email?.substringBefore("@").orEmpty() }
        .ifBlank { strings.defaultStudentName }

    var displayName by remember(profile?.displayName, currentUser?.uid) {
        mutableStateOf(profile?.displayName?.ifBlank { fallbackName } ?: fallbackName)
    }
    var institution by remember(profile?.institution, currentUser?.uid) {
        mutableStateOf(profile?.institution.orEmpty())
    }
    var defaultReminderMinutes by remember(profile?.defaultReminderMinutes) {
        mutableLongStateOf(profile?.defaultReminderMinutes ?: 15L)
    }
    var notificationsEnabled by remember(profile?.notificationsEnabled) {
        mutableStateOf(profile?.notificationsEnabled ?: true)
    }
    var nameError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                StatusPill(
                    label = if (currentUser != null) strings.modeCloudBadge else strings.modeLocalBadge,
                    containerColor = if (currentUser != null) academic.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (currentUser != null) academic.successAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 1. GOOGLE ACCOUNT & CLOUD SYNC
        item {
            if (currentUser == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.linearGradient(colors = listOf(academic.heroStart, academic.heroEnd))
                        )
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = strings.signedOutBannerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                        }
                        Text(
                            text = strings.signedOutBannerDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        if (localItemCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = strings.localItemsWaiting(localItemCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (authError != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = authError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                        Button(
                            enabled = !isSigningIn,
                            onClick = {
                                authError = null
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { isSigningIn = false },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isSigningIn = false },
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_google_sign_in_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = academic.heroEnd,
                            ),
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = academic.heroEnd,
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(strings.signingIn, style = MaterialTheme.typography.titleMedium)
                            } else {
                                Surface(
                                    modifier = Modifier.size(24.dp),
                                    shape = CircleShape,
                                    color = academic.heroStart,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "G",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.signInWithGoogle,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }
            } else {
                SettingsCard(title = strings.accountSyncSection, icon = Icons.Filled.CloudDone) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser.displayName?.ifBlank { displayName } ?: displayName,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (!currentUser.email.isNullOrBlank()) {
                                Text(
                                    text = currentUser.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = strings.syncedWithGoogle,
                                style = MaterialTheme.typography.labelSmall,
                                color = academic.successAccent,
                            )
                        }
                    }

                    if (localItemCount > 0) {
                        OutlinedButton(
                            onClick = onSyncLocalData,
                            enabled = !isSyncingLocal,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.syncNowButton + " ($localItemCount)")
                        }
                    }

                    OutlinedButton(
                        onClick = { signOut(credentialManager, scope) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }

        // 2. LANGUAGE SWITCHER (ENGLISH ↔ KISWAHILI)
        item {
            SettingsCard(title = strings.languageSection, icon = Icons.Filled.Language) {
                Text(
                    text = strings.languageDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppLanguage.entries.forEach { option ->
                        val selected = language == option
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onLanguageChange(option) }
                                .testTag("language_option_${option.code}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${option.shortLabel} · ${option.nativeLabel}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. APPEARANCE (SYSTEM / LIGHT / DARK)
        item {
            SettingsCard(title = strings.appearanceSection, icon = Icons.Filled.Palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.SYSTEM -> strings.themeSystem
                            ThemeMode.LIGHT -> strings.themeLight
                            ThemeMode.DARK -> strings.themeDark
                        }
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // 4. STUDENT PROFILE
        item {
            SettingsCard(title = strings.profileSection, icon = Icons.Filled.PersonOutline) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 80) displayName = it },
                    label = { Text(strings.displayNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input"),
                )
                OutlinedTextField(
                    value = institution,
                    onValueChange = { if (it.length <= 100) institution = it },
                    label = { Text(strings.institutionLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_institution_input"),
                )
                if (nameError != null) {
                    Text(
                        text = nameError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        // 5. REMINDERS & NOTIFICATIONS
        item {
            SettingsCard(title = strings.remindersSection, icon = Icons.Filled.NotificationsActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.deviceAlertsLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (hasNotificationPermission) strings.permissionGranted else strings.permissionNeeded,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { checked ->
                            notificationsEnabled = checked
                            if (checked && !hasNotificationPermission) {
                                onRequestNotificationPermission()
                            }
                        },
                        modifier = Modifier.testTag("settings_notifications_switch"),
                    )
                }

                if (!hasNotificationPermission) {
                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.allowNotifications)
                    }
                }

                Text(strings.defaultLeadTimeLabel, style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DEFAULT_REMINDER_OPTIONS) { mins ->
                        FilterChip(
                            selected = defaultReminderMinutes == mins,
                            onClick = { defaultReminderMinutes = mins },
                            label = { Text(DateTimeUtils.formatReminderLead(mins, strings)) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_test_alert_button"),
                    ) {
                        Text(strings.testAlertButton)
                    }
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            if (displayName.isBlank()) {
                                nameError = strings.enterNameErr
                            } else {
                                nameError = null
                                onSavePreferences(
                                    displayName.trim(),
                                    institution.trim(),
                                    defaultReminderMinutes,
                                    notificationsEnabled,
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_save_button"),
                    ) {
                        Text(strings.saveSettingsButton)
                    }
                }
            }
        }

        // 6. STUDY TOOLS & SCHEDULE DATA
        item {
            SettingsCard(title = strings.toolsDataSection, icon = Icons.Filled.AutoAwesome) {
                ToolActionRow(
                    icon = Icons.Filled.Timer,
                    title = strings.openFocusTimerTitle,
                    subtitle = strings.openFocusTimerDesc,
                    accent = academic.classesAccent,
                    container = academic.classesContainer,
                    testTag = "settings_focus_timer_row",
                    onClick = onOpenFocusTimer,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToolActionRow(
                    icon = Icons.Filled.Share,
                    title = strings.shareSchedule,
                    subtitle = strings.shareScheduleDesc,
                    accent = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    testTag = "settings_share_schedule_row",
                    onClick = onShareSchedule,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ToolActionRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = strings.loadSampleTitle,
                    subtitle = strings.loadSampleDesc,
                    accent = academic.assignmentsAccent,
                    container = academic.assignmentsContainer,
                    testTag = "settings_add_sample_row",
                    onClick = onAddSampleSchedule,
                )
                if (completedTasksCount > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToolActionRow(
                        icon = Icons.Filled.DeleteSweep,
                        title = "${strings.clearCompletedTitle} ($completedTasksCount)",
                        subtitle = strings.clearCompletedDesc,
                        accent = academic.examsAccent,
                        container = academic.examsContainer,
                        testTag = "settings_clear_completed_row",
                        onClick = onClearCompletedTasks,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(28.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
private fun ToolActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    container: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(10.dp),
            color = container,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
