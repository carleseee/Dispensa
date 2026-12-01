package com.carlese.dispensa.app

import android.content.Context
import kotlinx.coroutines.launch
import android.os.Build
import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import java.util.Locale
import androidx.annotation.StringRes
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import com.carlese.dispensa.app.data.UpdateCheckScheduler
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlese.dispensa.app.data.AppearanceRepository
import com.carlese.dispensa.app.data.AppearanceSettings
import com.carlese.dispensa.app.data.AppUpdateManager
import com.carlese.dispensa.app.data.ExpiryAlertWorker
import com.carlese.dispensa.app.data.backup.RecoveryBackupManager
import com.carlese.dispensa.app.data.firebase.configureAppCheck
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.remote.ScannedProductLookup
import com.carlese.dispensa.app.data.repository.DispensaRepository
import com.carlese.dispensa.app.data.repository.GuestSession
import com.carlese.dispensa.app.data.repository.RecipeAiRepository
import com.carlese.dispensa.app.data.repository.authStateFlow
import com.carlese.dispensa.app.data.repository.onGoogleSignInClicked
import com.carlese.dispensa.app.data.repository.signOutUser
import com.carlese.dispensa.app.data.security.HouseSecurity
import com.carlese.dispensa.app.ui.components.AddSpaceDialog
import com.carlese.dispensa.app.ui.screens.AccountDialog
import com.carlese.dispensa.app.ui.screens.AiChefTab
import com.carlese.dispensa.app.ui.screens.AuthScreen
import com.carlese.dispensa.app.ui.screens.BarcodeScannerScreen
import com.carlese.dispensa.app.ui.screens.DispensaTab
import com.carlese.dispensa.app.ui.screens.HouseTab
import com.carlese.dispensa.app.ui.screens.PlanningTab
import com.carlese.dispensa.app.ui.screens.ProductFormSheet
import com.carlese.dispensa.app.ui.screens.SettingsScreen
import com.carlese.dispensa.app.ui.screens.ShoppingTab
import com.carlese.dispensa.app.ui.theme.AppThemeMode
import com.carlese.dispensa.app.ui.theme.DispensaTheme
import com.carlese.dispensa.app.ui.viewmodel.BarcodeLookupUiState
import com.carlese.dispensa.app.ui.viewmodel.DispensaViewModel
import com.carlese.dispensa.app.ui.viewmodel.HouseDashboardData
import com.carlese.dispensa.app.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

enum class DispensaTabDestination(
    val route: String,
    val label: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISPENSA("dispensa", "Dispensa", R.string.nav_pantry, Icons.Rounded.Kitchen, Icons.Outlined.Kitchen),
    SHOPPING("shopping", "Spesa", R.string.nav_shopping, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
    PLANNING("planning", "Planning", R.string.nav_planning, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    AI_CHEF("ai_chef", "Chef AI", R.string.nav_chef, Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    HOUSE("house", "Casa", R.string.nav_house, Icons.Rounded.Home, Icons.Outlined.Home)
}

class MainActivity : ComponentActivity() {
    private val openUpdatesFromNotif = mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        val languageCode = AppearanceRepository.getInstance(newBase).settings.value.language.code
        val locale = Locale.forLanguageTag(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATES, false)) {
            openUpdatesFromNotif.value = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySplashWindowBackground()

        openUpdatesFromNotif.value =
            intent?.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATES, false) == true

        // Step 1: Configure Firebase App Check with launch intent before any UI or Firebase ops
        configureAppCheck(this, intent)
        GuestSession.initialize(this)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val appearanceRepository = remember { AppearanceRepository.getInstance(context) }
            val appearance by appearanceRepository.settings.collectAsStateWithLifecycle()

            DispensaTheme(
                themeMode = appearance.themeMode,
                accentColor = appearance.accentColor,
                amoledPureBlack = appearance.amoledPureBlack
            ) {
                DispensaRootApp(
                    appearance = appearance,
                    onUpdateAppearance = { transform ->
                        val previousLanguage = appearanceRepository.settings.value.language
                        appearanceRepository.update(transform)
                        if (appearanceRepository.settings.value.language != previousLanguage) {
                            // Recreate so attachBaseContext can apply the new locale.
                            recreate()
                        }
                    },
                    openUpdatesOnLaunch = openUpdatesFromNotif.value,
                    onConsumeOpenUpdates = { openUpdatesFromNotif.value = false }
                )
            }
        }
    }
    private fun applySplashWindowBackground() {
        val appearance = AppearanceRepository.getInstance(this).settings.value
        val systemDark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val dark = when (appearance.themeMode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> systemDark
        }
        val color = when {
            dark && appearance.amoledPureBlack -> AndroidColor.BLACK
            dark -> AndroidColor.rgb(0x0B, 0x11, 0x20)
            else -> AndroidColor.rgb(0xF8, 0xFA, 0xFC)
        }
        window.setBackgroundDrawable(ColorDrawable(color))
    }
}

@Composable
fun DispensaRootApp(
    appearance: AppearanceSettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    openUpdatesOnLaunch: Boolean,
    onConsumeOpenUpdates: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val guestActive by GuestSession.active.collectAsStateWithLifecycle()

    val user = currentUser
    if (guestActive) {
        key(GuestSession.uid()) {
            DispensaMainShell(
                currentUserId = GuestSession.uid(),
                userDisplayName = "Ospite",
                userEmail = null,
                userPhotoUrl = null,
                appearance = appearance,
                onUpdateAppearance = onUpdateAppearance,
                openUpdatesOnLaunch = openUpdatesOnLaunch,
                onConsumeOpenUpdates = onConsumeOpenUpdates
            )
        }
    } else if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            DispensaMainShell(
                currentUserId = user.uid,
                userDisplayName = when {
                    !user.displayName.isNullOrBlank() -> user.displayName!!
                    user.isAnonymous -> "Ospite"
                    !user.email.isNullOrBlank() -> user.email!!.substringBefore("@")
                    else -> "Utente"
                },
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString(),
                appearance = appearance,
                onUpdateAppearance = onUpdateAppearance,
                openUpdatesOnLaunch = openUpdatesOnLaunch,
                onConsumeOpenUpdates = onConsumeOpenUpdates
            )
        }
    }
}

@Composable
fun DispensaMainShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    appearance: AppearanceSettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    openUpdatesOnLaunch: Boolean,
    onConsumeOpenUpdates: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DispensaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance()
                val guestUid = currentUserId.takeIf { it == GuestSession.uid() }
                val security = HouseSecurity(context.applicationContext, db, guestUid = guestUid)
                DispensaViewModel(
                    repository = DispensaRepository(
                        db = db,
                        security = security,
                        guestUid = guestUid
                    ),
                    appContext = context.applicationContext,
                    aiRepository = RecipeAiRepository(context.applicationContext),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    recoveryBackup = if (guestUid == null) {
                        RecoveryBackupManager(context.applicationContext, db, security)
                    } else null
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val selectedHouseIdOverride by viewModel.selectedHouseIdOverride.collectAsStateWithLifecycle()
    val aiState by viewModel.aiRecipesState.collectAsStateWithLifecycle()
    val replacingRecipeIndex by viewModel.replacingRecipeIndex.collectAsStateWithLifecycle()
    val barcodeLookupState by viewModel.barcodeLookupState.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val driveConsentIntent by viewModel.driveConsentIntent.collectAsStateWithLifecycle()

    val driveConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            viewModel.completeDriveConsent(result.data)
        } else {
            viewModel.onDriveConsentCancelled()
        }
    }

    LaunchedEffect(driveConsentIntent) {
        val pending = driveConsentIntent ?: return@LaunchedEffect
        viewModel.consumeDriveConsent()
        runCatching {
            driveConsentLauncher.launch(
                IntentSenderRequest.Builder(pending.intentSender).build()
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(DispensaTabDestination.DISPENSA) }
    var selectedSpaceId by remember { mutableStateOf<String?>(null) }

    var showScannerScreen by remember { mutableStateOf(false) }
    var showProductSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PantryItem?>(null) }
    var scannedLookupForSheet by remember { mutableStateOf<ScannedProductLookup?>(null) }
    var showAddSpaceDialog by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }
    var aiAntiWasteTrigger by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val availableUpdate by com.carlese.dispensa.app.data.AppUpdateManager.availableRelease
        .collectAsStateWithLifecycle()
    var askedUpdatePermission by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAccountDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(openUpdatesOnLaunch) {
        if (openUpdatesOnLaunch) {
            showSettings = true
        }
    }

    val updateNotificationTitle = stringResource(R.string.update_notification_title)
    val updateNotificationChannel = stringResource(R.string.update_notification_channel)
    LaunchedEffect(appearance.autoCheckUpdates) {
        UpdateCheckScheduler.sync(context.applicationContext, appearance.autoCheckUpdates)
    }

    // Re-check whenever the app returns to the foreground (throttled to 6h internally).
    LaunchedEffect(appearance.autoCheckUpdates, updateNotificationTitle) {
        if (!appearance.autoCheckUpdates) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            AppUpdateManager.checkAndNotifyIfAvailable(
                context = context.applicationContext,
                title = updateNotificationTitle,
                channelName = updateNotificationChannel
            )
        }
    }

    val updatePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch(Dispatchers.IO) {
                AppUpdateManager.checkAndNotifyIfAvailable(
                    context = context.applicationContext,
                    title = updateNotificationTitle,
                    channelName = updateNotificationChannel,
                    force = true
                )
            }
        }
    }

    LaunchedEffect(availableUpdate, appearance.autoCheckUpdates) {
        if (
            availableUpdate != null &&
            appearance.autoCheckUpdates &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedUpdatePermission &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            askedUpdatePermission = true
            updatePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(appearance.expiryAlertsEnabled, appearance.expiryAlertDays) {
        ExpiryAlertWorker.sync(
            context = context.applicationContext,
            enabled = appearance.expiryAlertsEnabled
        )
    }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(barcodeLookupState) {
        if (barcodeLookupState is BarcodeLookupUiState.Ready) {
            val result = (barcodeLookupState as BarcodeLookupUiState.Ready).lookup
            scannedLookupForSheet = result
            editingItem = null
            showScannerScreen = false
            showProductSheet = true
            viewModel.resetBarcodeLookup()
        }
    }

    DisposableEffect(Unit) {
        onDispose { }
    }

    BackHandler(enabled = showSettings) { showSettings = false }
    BackHandler(enabled = showAccountDialog) { showAccountDialog = false }
    BackHandler(enabled = showScannerScreen) { showScannerScreen = false }
    BackHandler(enabled = showProductSheet) {
        showProductSheet = false
        editingItem = null
        scannedLookupForSheet = null
    }

    if (showSettings) {
        SettingsScreen(
            appearance = appearance,
            onUpdateAppearance = onUpdateAppearance,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            onSync = { viewModel.syncNow() },
            onSignOut = { signOutUser(context, credentialManager, scope) },
            onSignInWithGoogle = {
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = { GuestSession.stop(context) },
                    onAuthError = { msg -> viewModel.showFeedback(msg) },
                    scope = scope
                )
            },
            onBack = { showSettings = false },
            openUpdatesOnLaunch = openUpdatesOnLaunch,
            onConsumeOpenUpdates = onConsumeOpenUpdates
        )
        return
    }

    val dashboardData = (dashboardState as? UiState.Success)?.data
    val shoppingBadgeCount = dashboardData?.shoppingItems?.count { !it.checked } ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    DispensaTabDestination.entries.forEach { dest ->
                        val selected = currentTab == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = dest },
                            icon = {
                                TabIconWithBadge(
                                    dest = dest,
                                    selected = selected,
                                    shoppingBadgeCount = shoppingBadgeCount
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) }
                        )
                    }
                }
            }

            val imeVisible = WindowInsets.isImeVisible
            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && !imeVisible) {
                        DispensaBottomBar(
                            currentTab = currentTab,
                            shoppingBadgeCount = shoppingBadgeCount,
                            onSelectTab = { currentTab = it }
                        )
                    }
                },
                floatingActionButton = {
                    if (currentTab == DispensaTabDestination.DISPENSA && dashboardData?.activeHouse != null) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (fabExpanded) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        onClick = {
                                            fabExpanded = false
                                            editingItem = null
                                            scannedLookupForSheet = null
                                            showProductSheet = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        shadowElevation = 2.dp
                                    ) {
                                        Text(
                                            text = stringResource(R.string.fab_manual_entry),
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SmallFloatingActionButton(
                                        onClick = {
                                            fabExpanded = false
                                            editingItem = null
                                            scannedLookupForSheet = null
                                            showProductSheet = true
                                        },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.testTag("fab_manual_add")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.fab_manual_entry))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        onClick = {
                                            fabExpanded = false
                                            showScannerScreen = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        shadowElevation = 2.dp
                                    ) {
                                        Text(
                                            text = stringResource(R.string.fab_scan_barcode),
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SmallFloatingActionButton(
                                        onClick = {
                                            fabExpanded = false
                                            showScannerScreen = true
                                        },
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.testTag("fab_scan_barcode")
                                    ) {
                                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = stringResource(R.string.fab_scan_barcode))
                                    }
                                }
                            }

                            FloatingActionButton(
                                onClick = { fabExpanded = !fabExpanded },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("dispensa_main_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.fab_add_product)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        when (val state = dashboardState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator()
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = stringResource(R.string.sync_house_loading),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                            is UiState.Error -> {
                                val keyHouse by viewModel.keyUnavailableHouse.collectAsStateWithLifecycle()
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.error,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        if (keyHouse != null) {
                                            Button(
                                                onClick = { viewModel.retryRestore() },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(stringResource(R.string.recovery_retry))
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.retryDashboard() },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.action_retry))
                                        }
                                        TextButton(
                                            onClick = {
                                                signOutUser(context, credentialManager, scope)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(stringResource(R.string.action_leave))
                                        }
                                    }
                                }
                            }
                            is UiState.Success -> {
                                MainTabContent(
                                    currentTab = currentTab,
                                    data = state.data,
                                    currentUserId = currentUserId,
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    userPhotoUrl = userPhotoUrl,
                                    activeHouseOverrideId = selectedHouseIdOverride,
                                    onAccountClick = { showAccountDialog = true },
                                    selectedSpaceId = selectedSpaceId,
                                    aiState = aiState,
                                    replacingRecipeIndex = replacingRecipeIndex,
                                    aiAntiWasteTrigger = aiAntiWasteTrigger,
                                    onConsumeAntiWasteTrigger = { aiAntiWasteTrigger = false },
                                    onSelectSpace = { selectedSpaceId = it },
                                    onAddSpaceClick = { showAddSpaceDialog = true },
                                    onEditItem = { item ->
                                        editingItem = item
                                        scannedLookupForSheet = null
                                        showProductSheet = true
                                    },
                                    onNavigateToAiChefAntiWaste = {
                                        aiAntiWasteTrigger = true
                                        currentTab = DispensaTabDestination.AI_CHEF
                                    },
                                    onNavigateToChefAi = {
                                        currentTab = DispensaTabDestination.AI_CHEF
                                    },
                                    onNavigateToHouse = {
                                        currentTab = DispensaTabDestination.HOUSE
                                    },
                                    onSignOut = {
                                        signOutUser(context, credentialManager, scope)
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onSignInWithGoogle = {
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = { GuestSession.stop(context) },
                                            onAuthError = { msg -> viewModel.showFeedback(msg) },
                                            scope = scope
                                        )
                                    },
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen CameraX + ML Kit Barcode Scanner overlay
        if (showScannerScreen) {
            BarcodeScannerScreen(
                onBarcodeDetected = { barcode ->
                    viewModel.lookupBarcode(barcode)
                },
                onManualEntryClick = {
                    showScannerScreen = false
                    editingItem = null
                    scannedLookupForSheet = null
                    showProductSheet = true
                },
                onClose = { showScannerScreen = false }
            )
        }

        // Loading overlay during Open Food Facts barcode lookup
        if (barcodeLookupState is BarcodeLookupUiState.Loading) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.barcode_lookup_title)) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(stringResource(R.string.barcode_lookup_message))
                    }
                },
                confirmButton = {}
            )
        }
    }

    // Add/Edit Product Modal Sheet
    if (showProductSheet && dashboardData?.activeHouse != null) {
        val activeHouse = dashboardData.activeHouse
        ProductFormSheet(
            houseId = activeHouse.id,
            spaces = dashboardData.spaces,
            initialItem = editingItem,
            scannedLookup = scannedLookupForSheet,
            defaultSpaceId = selectedSpaceId,
            onDismiss = {
                showProductSheet = false
                editingItem = null
                scannedLookupForSheet = null
            },
            onSave = { item ->
                viewModel.savePantryItem(activeHouse, item)
                showProductSheet = false
                editingItem = null
                scannedLookupForSheet = null
            },
            onScanBarcodeClick = {
                showProductSheet = false
                showScannerScreen = true
            }
        )
    }

    // Add Storage Space Dialog
    if (showAddSpaceDialog && dashboardData?.activeHouse != null) {
        val activeHouse = dashboardData.activeHouse
        AddSpaceDialog(
            onDismiss = { showAddSpaceDialog = false },
            onConfirm = { name, description, iconKey ->
                viewModel.addSpace(
                    house = activeHouse,
                    name = name,
                    description = description,
                    iconKey = iconKey,
                    sortOrder = dashboardData.spaces.size
                )
                showAddSpaceDialog = false
            }
        )
    }

    // Account dialog opened from the header avatar (same actions as Simple Proxy).
    if (showAccountDialog) {
        AccountDialog(
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            userPhotoUrl = userPhotoUrl,
            onDismiss = { showAccountDialog = false },
            onSync = {
                viewModel.syncNow()
                showAccountDialog = false
            },
            onSignOut = {
                showAccountDialog = false
                signOutUser(context, credentialManager, scope)
            },
            onSignInWithGoogle = {
                showAccountDialog = false
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = { GuestSession.stop(context) },
                    onAuthError = { msg -> viewModel.showFeedback(msg) },
                    scope = scope
                )
            }
        )
    }
}

/**
 * Compact bottom navigation matching the HTML mockup: 24dp icons inside a
 * 52x36dp pill, 10.5sp labels and a 64dp bar above the system navigation inset.
 */
@Composable
private fun DispensaBottomBar(
    currentTab: DispensaTabDestination,
    shoppingBadgeCount: Int,
    onSelectTab: (DispensaTabDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DispensaTabDestination.entries.forEach { dest ->
                val selected = currentTab == dest
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(
                            selected = selected,
                            onClick = { onSelectTab(dest) },
                            role = Role.Tab
                        )
                        .testTag("nav_tab_${dest.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        TabIconWithBadge(
                            dest = dest,
                            selected = selected,
                            shoppingBadgeCount = shoppingBadgeCount,
                            iconSize = 24.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = stringResource(dest.labelRes),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    dest: DispensaTabDestination,
    selected: Boolean,
    shoppingBadgeCount: Int,
    iconSize: Dp = 24.dp
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == DispensaTabDestination.SHOPPING && shoppingBadgeCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(shoppingBadgeCount.coerceAtMost(99).toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes), modifier = Modifier.size(iconSize))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes), modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun MainTabContent(
    currentTab: DispensaTabDestination,
    data: HouseDashboardData,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    activeHouseOverrideId: String?,
    onAccountClick: () -> Unit,
    selectedSpaceId: String?,
    aiState: com.carlese.dispensa.app.ui.viewmodel.AiRecipesUiState,
    replacingRecipeIndex: Int?,
    aiAntiWasteTrigger: Boolean,
    onConsumeAntiWasteTrigger: () -> Unit,
    onSelectSpace: (String?) -> Unit,
    onAddSpaceClick: () -> Unit,
    onEditItem: (PantryItem) -> Unit,
    onNavigateToAiChefAntiWaste: () -> Unit,
    onNavigateToChefAi: () -> Unit,
    onNavigateToHouse: () -> Unit,
    onSignOut: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    viewModel: DispensaViewModel
) {
    val activeHouse = data.activeHouse
    when (currentTab) {
        DispensaTabDestination.DISPENSA -> {
            DispensaTab(
                data = data,
                userDisplayName = userDisplayName,
                userPhotoUrl = userPhotoUrl,
                isGuest = userEmail.isNullOrBlank(),
                activeHouseOverrideId = activeHouseOverrideId,
                onAccountClick = onAccountClick,
                onOpenSettings = onOpenSettings,
                selectedSpaceId = selectedSpaceId,
                onSelectSpace = onSelectSpace,
                onAddSpaceClick = onAddSpaceClick,
                onEditItem = onEditItem,
                onChangeQuantity = { item, delta ->
                    if (activeHouse != null) viewModel.updateItemQuantity(activeHouse, item, delta)
                },
                onMoveToShopping = { item ->
                    if (activeHouse != null) viewModel.moveItemToShoppingList(activeHouse, item, removeFromPantry = false)
                },
                onMoveItemToSpace = { item, spaceId ->
                    if (activeHouse != null) viewModel.moveItemToSpace(activeHouse, item, spaceId)
                },
                onSetExpiryAlert = { item, days ->
                    if (activeHouse != null) viewModel.updateItemExpiryAlertDays(activeHouse, item, days)
                },
                onDeleteItem = { item ->
                    if (activeHouse != null) viewModel.deletePantryItem(activeHouse, item.id)
                },
                onNavigateToAiChefAntiWaste = onNavigateToAiChefAntiWaste,
                onSelectHouse = { viewModel.selectHouse(it) },
                onNavigateToHouse = onNavigateToHouse
            )
        }
        DispensaTabDestination.SHOPPING -> {
            ShoppingTab(
                data = data,
                onAddManualShoppingItem = { name, quantity, unit, packageSize ->
                    if (activeHouse != null) {
                        viewModel.addShoppingItem(
                            house = activeHouse,
                            name = name,
                            quantity = quantity,
                            unit = unit,
                            packageSize = packageSize,
                            suggestedSpaceId = data.spaces.firstOrNull()?.id.orEmpty()
                        )
                    }
                },
                onAcceptSuggestion = { suggestion ->
                    if (activeHouse != null) {
                        viewModel.addShoppingItem(
                            house = activeHouse,
                            name = suggestion.name,
                            unit = suggestion.unit,
                            category = suggestion.category,
                            suggestedSpaceId = suggestion.spaceId,
                            sourceReason = suggestion.reasonCode
                        )
                    }
                },
                onToggleChecked = { item ->
                    if (activeHouse != null) viewModel.toggleShoppingChecked(activeHouse, item)
                },
                onDeleteShoppingItem = { item ->
                    if (activeHouse != null) viewModel.deleteShoppingItem(activeHouse, item.id)
                },
                onUpdateShoppingItem = { item ->
                    if (activeHouse != null) viewModel.updateShoppingItem(activeHouse, item)
                },
                onMoveToPantry = { items, spaceId ->
                    if (activeHouse != null) {
                        viewModel.moveCheckedShoppingToPantry(activeHouse, items, spaceId)
                    }
                }
            )
        }
        DispensaTabDestination.AI_CHEF -> {
            AiChefTab(
                data = data,
                isGuest = userEmail.isNullOrBlank(),
                aiState = aiState,
                initialAntiWasteTrigger = aiAntiWasteTrigger,
                onConsumeAntiWasteTrigger = onConsumeAntiWasteTrigger,
                onGenerateRecipes = { mealFilter, antiWasteOnly, preference ->
                    viewModel.generateAiRecipes(
                        items = data.items,
                        spaces = data.spaces,
                        mealFilter = mealFilter,
                        antiWasteOnly = antiWasteOnly,
                        customPreference = preference
                    )
                },
                onReplaceRecipe = { index, mealFilter, antiWasteOnly, preference ->
                    viewModel.replaceAiRecipe(
                        index = index,
                        items = data.items,
                        spaces = data.spaces,
                        mealFilter = mealFilter,
                        antiWasteOnly = antiWasteOnly,
                        customPreference = preference
                    )
                },
                replacingRecipeIndex = replacingRecipeIndex,
                onSaveRecipe = { recipe, favorite ->
                    if (activeHouse != null) viewModel.saveAiRecipe(activeHouse, recipe, favorite)
                },
                onToggleSavedFavorite = { saved, favorite ->
                    if (activeHouse != null) {
                        viewModel.setSavedRecipeFavorite(activeHouse, saved, favorite)
                    }
                },
                onSendToPlanning = { recipe, recipeId, dateEpochDay, mealType ->
                    if (activeHouse != null) {
                        viewModel.addRecipeToPlanning(
                            activeHouse,
                            recipe,
                            recipeId,
                            dateEpochDay,
                            mealType
                        )
                    }
                },
                onDeleteGeneratedRecipe = { index -> viewModel.removeGeneratedRecipe(index) },
                onAddMissingToShopping = { missing ->
                    if (activeHouse != null) {
                        viewModel.addMissingIngredientsToShopping(
                            house = activeHouse,
                            ingredients = missing,
                            defaultSpaceId = data.spaces.firstOrNull()?.id.orEmpty()
                        )
                    }
                },
                onDeleteSavedRecipe = { saved ->
                    if (activeHouse != null) viewModel.deleteSavedRecipe(activeHouse, saved.id)
                },
                onUpdateSavedRecipe = { saved, title, description, prep, servings, difficulty, dishType ->
                    if (activeHouse != null) {
                        viewModel.updateRecipeDetails(
                            activeHouse, saved, title, description,
                            prep, servings, difficulty, dishType
                        )
                    }
                }
            )
        }
        DispensaTabDestination.PLANNING -> {
            PlanningTab(
                data = data,
                aiState = aiState,
                isGuest = userEmail.isNullOrBlank(),
                onAddGeneratedRecipe = { recipe, dateEpochDay, mealType ->
                    if (activeHouse != null) {
                        viewModel.addRecipeToPlanning(
                            activeHouse,
                            recipe,
                            null,
                            dateEpochDay,
                            mealType
                        )
                    }
                },
                onAddSavedRecipe = { recipe, dateEpochDay, mealType ->
                    if (activeHouse != null) {
                        viewModel.addSavedRecipeToPlanning(activeHouse, recipe, dateEpochDay, mealType)
                    }
                },
                onAddFreeMeal = { title, availableIngredients, missingIngredients, dateEpochDay, mealType, dishType, prep, servings, difficulty ->
                    if (activeHouse != null) {
                        viewModel.addFreeMealToPlanning(
                            activeHouse,
                            title,
                            availableIngredients,
                            missingIngredients,
                            dateEpochDay,
                            mealType,
                            dishType,
                            prep,
                            servings,
                            difficulty
                        )
                    }
                },
                onDeletePlannedMeal = { meal ->
                    if (activeHouse != null) viewModel.deletePlannedMeal(activeHouse, meal.id)
                },
                onAddMissingToShopping = { missing ->
                    if (activeHouse != null) {
                        viewModel.addMissingIngredientsToShopping(
                            house = activeHouse,
                            ingredients = missing,
                            defaultSpaceId = data.spaces.firstOrNull()?.id.orEmpty(),
                            sourceReason = "PLANNING"
                        )
                    }
                },
                onOpenChefAi = onNavigateToChefAi
            )
        }
        DispensaTabDestination.HOUSE -> {
            HouseTab(
                data = data,
                currentUserId = currentUserId,
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                onSelectHouse = { viewModel.selectHouse(it) },
                onCreateHouse = { viewModel.createHouse(it) },
                onRenameHouse = { house, name -> viewModel.renameHouse(house, name) },
                onDeleteHouse = { house -> viewModel.deleteHouse(house) },
                onJoinHouse = { viewModel.joinHouse(it) },
                onSyncMembers = { viewModel.syncHouseMembersNow(it) },
                onRenameMember = { member, name ->
                    if (activeHouse != null) viewModel.renameMember(activeHouse, member, name)
                },
                onRemoveMember = { member ->
                    if (activeHouse != null) viewModel.removeMember(activeHouse, member)
                },
                onAddSpaceClick = onAddSpaceClick,
                onUpdateSpace = { space, name, description, iconKey ->
                    if (activeHouse != null) {
                        viewModel.updateSpace(activeHouse, space, name, description, iconKey)
                    }
                },
                onDeleteSpace = { space, targetSpaceId ->
                    if (activeHouse != null) viewModel.deleteSpace(activeHouse, space, targetSpaceId)
                },
                onShowFeedback = { viewModel.showFeedback(it) },
                onSignInWithGoogle = onSignInWithGoogle,
                onSignOutClick = onSignOut
            )
        }
    }
}