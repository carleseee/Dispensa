package com.carlese.dispensa.app.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.Manifest
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.carlese.dispensa.app.ui.components.DispensaSwitch
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.AppLanguage
import com.carlese.dispensa.app.data.AppUpdateManager
import com.carlese.dispensa.app.data.AppearanceSettings
import com.carlese.dispensa.app.ui.theme.AppAccentColor
import com.carlese.dispensa.app.ui.theme.AppThemeMode
import com.carlese.dispensa.app.ui.theme.LocalDispensaAccent
import com.carlese.dispensa.app.ui.theme.LocalOnDispensaAccent
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private object DispensaSupportLinks {
    const val KO_FI = "https://ko-fi.com/carlese"
    const val BUG_REPORT = "https://github.com/carleseee/Dispensa/issues/new"
    const val UPDATES = "https://github.com/carleseee/Dispensa/releases"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appearance: AppearanceSettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    userDisplayName: String,
    userEmail: String?,
    onSync: () -> Unit,
    onSignOut: () -> Unit,
    onSignInWithGoogle: () -> Unit = {},
    onBack: () -> Unit,
    openUpdatesOnLaunch: Boolean = false,
    onConsumeOpenUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    val canUseAmoled = appearance.themeMode != AppThemeMode.LIGHT
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val syncStarted = stringResource(R.string.settings_sync_started)

    var showUpdateDialog by remember { mutableStateOf(false) }
    var forceUpdateCheck by remember { mutableStateOf(true) }
    var showBugReportDialog by remember { mutableStateOf(false) }
    var expiryDaysExpanded by remember { mutableStateOf(false) }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationsGranted = granted }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!notificationsGranted) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    LaunchedEffect(openUpdatesOnLaunch) {
        if (openUpdatesOnLaunch) {
            forceUpdateCheck = false
            showUpdateDialog = true
            onConsumeOpenUpdates()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Google account
                item(key = "account") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(
                            if (userEmail.isNullOrBlank()) {
                                stringResource(R.string.settings_account)
                            } else {
                                stringResource(R.string.settings_account_google)
                            }
                        )
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (userEmail.isNullOrBlank()) {
                                            stringResource(R.string.settings_account)
                                        } else {
                                            stringResource(R.string.settings_account_google)
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        Icons.Rounded.Cloud,
                                        contentDescription = null,
                                        tint = LocalDispensaAccent.current
                                    )
                                }
                                Text(
                                    text = userDisplayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        if (userEmail.isNullOrBlank()) {
                                            R.string.settings_guest_sync
                                        } else {
                                            R.string.settings_connected_firebase
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!userEmail.isNullOrBlank() && !appearance.lastSyncTime.isNullOrBlank()) {
                                    Text(
                                        text = "${stringResource(R.string.last_sync)}: ${appearance.lastSyncTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (userEmail.isNullOrBlank()) {
                                    Button(
                                        onClick = onSignInWithGoogle,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = LocalDispensaAccent.current,
                                            contentColor = LocalOnDispensaAccent.current
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.settings_sign_in_google))
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onSync()
                                                scope.launch { snackbarHostState.showSnackbar(syncStarted) }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = LocalDispensaAccent.current,
                                                contentColor = LocalOnDispensaAccent.current
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.settings_sync))
                                        }
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.settings_disconnect))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Language
                item(key = "language") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_language))
                        var langMenuExpanded by remember { mutableStateOf(false) }
                        val current = appearance.language
                        Surface(
                            onClick = { langMenuExpanded = !langMenuExpanded },
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = current.flag,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = current.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    imageVector = if (langMenuExpanded) Icons.Rounded.KeyboardArrowUp
                                    else Icons.Rounded.ArrowDropDown,
                                    contentDescription = stringResource(R.string.settings_language)
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = langMenuExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    AppLanguage.entries.forEachIndexed { index, language ->
                                        val selected = language == appearance.language
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (selected) LocalDispensaAccent.current
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    onUpdateAppearance { it.copy(language = language) }
                                                    langMenuExpanded = false
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = language.flag,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    text = language.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) LocalOnDispensaAccent.current
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = LocalOnDispensaAccent.current,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (index < AppLanguage.entries.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                thickness = 0.5.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Theme + AMOLED + accent
                item(key = "theme") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_theme))
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val themeOptions = listOf(
                                    AppThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                                    AppThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                                    AppThemeMode.LIGHT to stringResource(R.string.settings_theme_light)
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    themeOptions.forEachIndexed { index, (mode, label) ->
                                        SegmentedButton(
                                            shape = SegmentedButtonDefaults.itemShape(index, themeOptions.size),
                                            selected = appearance.themeMode == mode,
                                            onClick = { onUpdateAppearance { it.copy(themeMode = mode) } },
                                            colors = SegmentedButtonDefaults.colors(
                                                activeContainerColor = LocalDispensaAccent.current,
                                                activeContentColor = LocalOnDispensaAccent.current,
                                                activeBorderColor = LocalDispensaAccent.current,
                                                inactiveContainerColor = Color.Transparent,
                                                inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                                inactiveBorderColor = MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            Text(label)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canUseAmoled) {
                                            onUpdateAppearance {
                                                it.copy(amoledPureBlack = !it.amoledPureBlack)
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_amoled),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (canUseAmoled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    DispensaSwitch(
                                        checked = appearance.amoledPureBlack,
                                        onCheckedChange = null,
                                        enabled = canUseAmoled
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_accent),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        AppAccentColor.entries.forEach { accent ->
                                            val selected = appearance.accentColor == accent
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.swatch)
                                                    .then(
                                                        if (selected) Modifier.border(
                                                            2.dp,
                                                            MaterialTheme.colorScheme.onSurface,
                                                            CircleShape
                                                        )
                                                        else Modifier
                                                    )
                                                    .clickable {
                                                        onUpdateAppearance { it.copy(accentColor = accent) }
                                                    }
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = stringResource(accent.labelRes),
                                                        tint = accent.checkOnSwatch,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Expiry alerts
                item(key = "expiry_alerts") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.expiry_alerts_title))
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SupportHeader(
                                    icon = Icons.Rounded.NotificationsActive,
                                    text = stringResource(R.string.expiry_alerts_subtitle)
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                SwitchRow(
                                    label = stringResource(R.string.expiry_alerts_enable),
                                    checked = appearance.expiryAlertsEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateAppearance { it.copy(expiryAlertsEnabled = enabled) }
                                        if (enabled) ensureNotificationPermission()
                                    }
                                )
                                if (appearance.expiryAlertsEnabled) {
                                    ExposedDropdownMenuBox(
                                        expanded = expiryDaysExpanded,
                                        onExpandedChange = { expiryDaysExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = stringResource(
                                                R.string.expiry_alerts_days_value,
                                                appearance.expiryAlertDays
                                            ),
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(stringResource(R.string.expiry_alerts_days)) },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(
                                                    expanded = expiryDaysExpanded
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expiryDaysExpanded,
                                            onDismissRequest = { expiryDaysExpanded = false }
                                        ) {
                                            listOf(1, 2, 3, 5, 7, 14).forEach { days ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            stringResource(
                                                                R.string.expiry_alerts_days_value,
                                                                days
                                                            )
                                                        )
                                                    },
                                                    onClick = {
                                                        onUpdateAppearance { it.copy(expiryAlertDays = days) }
                                                        expiryDaysExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    if (!notificationsGranted) {
                                        Text(
                                            text = stringResource(R.string.expiry_alerts_permission_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = { ensureNotificationPermission() },
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.expiry_alerts_permission))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Support
                item(key = "support") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_support))
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_kofi),
                                        contentDescription = stringResource(R.string.settings_donate),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_support_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SupportButton(
                                    icon = Icons.Rounded.Favorite,
                                    label = stringResource(R.string.settings_donate),
                                    onClick = { openUrl(context, DispensaSupportLinks.KO_FI) }
                                )
                            }
                        }
                    }
                }

                // Bug report
                item(key = "bug") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_bug))
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SupportHeader(
                                    icon = Icons.Rounded.BugReport,
                                    text = stringResource(R.string.settings_bug_subtitle)
                                )
                                SupportButton(
                                    icon = Icons.Rounded.BugReport,
                                    label = stringResource(R.string.settings_bug),
                                    onClick = { showBugReportDialog = true }
                                )
                            }
                        }
                    }
                }

                // Updates
                item(key = "updates") {
                    val installedVersion = remember(context) {
                        AppUpdateManager.getInstalledVersionName(context)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitle(stringResource(R.string.settings_updates))
                            Text(
                                text = "v$installedVersion",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SupportHeader(
                                    icon = Icons.Rounded.SystemUpdate,
                                    text = stringResource(R.string.settings_updates_subtitle)
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                SwitchRow(
                                    label = stringResource(R.string.update_auto_check),
                                    checked = appearance.autoCheckUpdates,
                                    onCheckedChange = { enabled ->
                                        onUpdateAppearance { it.copy(autoCheckUpdates = enabled) }
                                    }
                                )
                                OutlinedButton(
                                    onClick = {
                                        forceUpdateCheck = true
                                        showUpdateDialog = true
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.update_check_button))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            forceFreshCheck = forceUpdateCheck,
            onDismiss = { showUpdateDialog = false }
        )
    }

    if (showBugReportDialog) {
        BugReportDialog(
            language = appearance.language,
            onDismiss = { showBugReportDialog = false }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun SupportHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SupportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        DispensaSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
