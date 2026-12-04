package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import com.example.ui.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Notifications
import com.example.ui.icons.outlined.Public
import com.example.ui.icons.outlined.ReceiptLong
import com.example.ui.icons.outlined.StickyNote2
import com.example.ui.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Notifications
import com.example.ui.icons.rounded.Public
import com.example.ui.icons.rounded.ReceiptLong
import com.example.ui.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.cloud.CloudSyncRepository
import com.example.cloud.GoogleAuthHelper
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.data.LedgerRepository
import com.example.data.UiState
import com.example.data.local.OccasionDiaryDatabase
import com.example.drive.LocalBackupManager
import com.example.reminders.ReminderReceiver
import com.example.ui.components.QuickNeondraSheet
import com.example.ui.screens.ActivityDetailScreen
import com.example.ui.screens.ActivityEditorScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DuesScreen
import com.example.ui.screens.FamiliesScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WorldScreen
import com.example.ui.screens.WorldWebViewHolder
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.stringsForLanguage
import com.example.ui.viewmodel.DuesViewModel
import com.example.ui.viewmodel.LedgerViewModel
import com.example.ui.viewmodel.NotesViewModel

const val ROUTE_DUES = "dues"
const val ROUTE_FAMILIES = "families"
const val ROUTE_NOTES = "notes"
const val ROUTE_WORLD = "world"
const val ROUTE_REMINDERS = "reminders"
const val ROUTE_DETAIL = "detail"
const val ROUTE_EDITOR = "editor"
const val ROUTE_CATEGORIES = "categories"

private enum class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    NOTES(ROUTE_NOTES, R.string.nav_notes, Icons.Rounded.StickyNote2, Icons.Outlined.StickyNote2),
    DUES(ROUTE_DUES, R.string.nav_dues, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    EVENTS(ROUTE_FAMILIES, R.string.nav_events, Icons.Rounded.EventNote, Icons.Outlined.EventNote),
    WORLD(ROUTE_WORLD, R.string.nav_world, Icons.Rounded.Public, Icons.Outlined.Public),
    REMINDERS(ROUTE_REMINDERS, R.string.nav_reminders, Icons.Rounded.Notifications, Icons.Outlined.Notifications)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        ReminderReceiver.ensureNotificationChannel(this)
        setContent {
            val context = LocalContext.current
            val appContext = context.applicationContext
            val repository = remember(appContext) {
                (appContext as? OccasionDiaryApplication)?.repository
                    ?: LedgerRepository(OccasionDiaryDatabase.getInstance(appContext))
            }
            val cloudSyncRepository = remember(appContext) {
                (appContext as? OccasionDiaryApplication)?.cloudSyncRepository
                    ?: CloudSyncRepository(appContext)
            }
            val viewModel: LedgerViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        LedgerViewModel(
                            repository = repository,
                            cloudSyncRepository = cloudSyncRepository
                        )
                    }
                }
            )
            val systemDark = isSystemInDarkTheme()
            val initialDark = remember(systemDark) {
                ThemePreferences.isDarkMode(context, systemDark)
            }
            LaunchedEffect(systemDark) {
                viewModel.initBackupPrefs(context)
                viewModel.initThemePrefs(context, systemDark)
            }
            val storedDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val activeDarkMode = storedDarkMode ?: initialDark
            val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
            val appStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
            val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
            val biometricEnabled by viewModel.biometricUnlockEnabled.collectAsStateWithLifecycle()
            val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            var lastStoppedAtMillis by remember { mutableLongStateOf(0L) }
            DisposableEffect(lifecycleOwner, appLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            lastStoppedAtMillis = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (appLockEnabled && lastStoppedAtMillis > 0L &&
                                System.currentTimeMillis() - lastStoppedAtMillis >= 20_000L
                            ) {
                                viewModel.lockAppIfEnabled()
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            CompositionLocalProvider(
                LocalAppLanguage provides appLanguage,
                LocalAppStrings provides appStrings
            ) {
                MyApplicationTheme(darkTheme = activeDarkMode) {
                    var showSplash by rememberSaveable { mutableStateOf(true) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        OccasionDiaryAppShell(
                            viewModel = viewModel,
                            cloudSyncRepository = cloudSyncRepository,
                            isDarkMode = activeDarkMode
                        )
                        if (appLockEnabled && isAppLocked && !showSplash) {
                            AppLockScreen(
                                biometricEnabled = biometricEnabled,
                                onVerifyPin = { pin -> viewModel.verifyPin(context, pin) },
                                onUnlocked = { viewModel.unlockApp() }
                            )
                        }
                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut()
                        ) {
                            SplashScreen(onFinished = { showSplash = false })
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
fun OccasionDiaryAppShell(
    viewModel: LedgerViewModel,
    cloudSyncRepository: CloudSyncRepository,
    isDarkMode: Boolean
) {
    val context = LocalContext.current

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val localBackupStatus by viewModel.localBackupStatus.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val selectedSingleFamilyId by viewModel.selectedSingleFamilyId.collectAsStateWithLifecycle()
    val singleFamilyComparisonState by viewModel.singleFamilyComparisonState.collectAsStateWithLifecycle()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val authScope = rememberCoroutineScope()

    var didAttemptCategorySeed by remember { mutableStateOf(false) }
    LaunchedEffect(dashboardState) {
        val data = (dashboardState as? UiState.Success)?.data
        if (!didAttemptCategorySeed && data != null) {
            didAttemptCategorySeed = true
            viewModel.seedDefaultCategoriesIfEmpty()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(LocalBackupManager.XLSX_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            viewModel.exportOfflineBackupToUri(context, uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importOfflineBackupFromUri(context, uri)
        }
    }

    val strings = LocalAppStrings.current
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
    val hasAppPin by viewModel.hasAppPin.collectAsStateWithLifecycle()
    val biometricUnlockEnabled by viewModel.biometricUnlockEnabled.collectAsStateWithLifecycle()
    val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
    val lastUndoTrashId by viewModel.lastUndoTrashId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage, lastUndoTrashId) {
        val msg = actionMessage ?: return@LaunchedEffect
        val undoId = lastUndoTrashId
        if (undoId != null) {
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = strings.undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreTrashedItem(context, undoId)
            } else {
                viewModel.clearUndoTrashId()
            }
        } else {
            snackbarHostState.showSnackbar(msg)
        }
        viewModel.clearActionMessage()
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var selectedActivityId by remember { mutableStateOf<String?>(null) }
    var editingActivity by remember { mutableStateOf<ActivityRecord?>(null) }
    var prefilledFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var prefilledDateMillis by remember { mutableStateOf<Long?>(null) }
    var prefilledEventName by remember { mutableStateOf<String?>(null) }
    var prefilledEventType by remember { mutableStateOf<String?>(null) }

    var showQuickNeondraSheet by remember { mutableStateOf(false) }
    var prefilledQuickNeondraFamily by remember { mutableStateOf<FamilyProfile?>(null) }
    var prefilledQuickNeondraEventDate by remember { mutableStateOf<Long?>(null) }
    var prefilledQuickNeondraEventName by remember { mutableStateOf<String?>(null) }
    var prefilledQuickNeondraEventType by remember { mutableStateOf<String?>(null) }
    var isWorldFullScreen by remember { mutableStateOf(false) }
    val worldWebViewHolder = remember { WorldWebViewHolder() }
    DisposableEffect(worldWebViewHolder) {
        onDispose {
            worldWebViewHolder.destroyPermanently()
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != ROUTE_WORLD) {
            isWorldFullScreen = false
        }
    }

    val allActivities = (dashboardState as? UiState.Success)?.data?.activities ?: emptyList()
    val catalog = (dashboardState as? UiState.Success)?.data?.catalog ?: DropdownCatalog()

    if (showQuickNeondraSheet) {
        QuickNeondraSheet(
            catalog = catalog,
            isSaving = isSaving,
            prefilledFamily = prefilledQuickNeondraFamily,
            prefilledEventDateMillis = prefilledQuickNeondraEventDate,
            prefilledEventName = prefilledQuickNeondraEventName,
            prefilledEventType = prefilledQuickNeondraEventType,
            onDismiss = {
                showQuickNeondraSheet = false
                prefilledQuickNeondraFamily = null
                prefilledQuickNeondraEventDate = null
                prefilledQuickNeondraEventName = null
                prefilledQuickNeondraEventType = null
            },
            onSaveNeondra = { name, fatherName, address, eventType, eventDetail, amount, direction, keepOpenForNext ->
                viewModel.saveQuickNeondra(
                    context = context,
                    name = name,
                    fatherName = fatherName,
                    address = address,
                    eventType = eventType,
                    eventDetail = eventDetail,
                    amount = amount,
                    direction = direction,
                    eventDateMillis = prefilledQuickNeondraEventDate ?: System.currentTimeMillis()
                ) {
                    if (!keepOpenForNext) {
                        showQuickNeondraSheet = false
                        prefilledQuickNeondraFamily = null
                        prefilledQuickNeondraEventDate = null
                        prefilledQuickNeondraEventName = null
                        prefilledQuickNeondraEventType = null
                    }
                }
            }
        )
    }

    val showChrome = currentRoute in TopTab.entries.map { it.route } &&
        !(isWorldFullScreen && currentRoute == ROUTE_WORLD)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = when (tab) {
                                TopTab.DUES -> strings.navDues
                                TopTab.EVENTS -> strings.navEvents
                                TopTab.NOTES -> strings.navNotes
                                TopTab.WORLD -> strings.navWorld
                                TopTab.REMINDERS -> strings.navSettings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useNavigationRail) {
                    NavigationRail {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = when (tab) {
                                TopTab.DUES -> strings.navDues
                                TopTab.EVENTS -> strings.navEvents
                                TopTab.NOTES -> strings.navNotes
                                TopTab.WORLD -> strings.navWorld
                                TopTab.REMINDERS -> strings.navSettings
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_NOTES,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_FAMILIES) {
                        FamiliesScreen(
                            state = dashboardState,
                            onSaveFamily = { fam -> viewModel.saveFamily(context, fam) },
                            onDeleteFamily = { id -> viewModel.deleteFamily(context, id) },
                            onNewActivityForFamily = { fam ->
                                editingActivity = null
                                prefilledFamily = fam
                                prefilledDateMillis = null
                                prefilledEventName = null
                                prefilledEventType = null
                                navController.navigate(ROUTE_EDITOR)
                            },
                            onQuickNeondraForFamily = { fam ->
                                prefilledQuickNeondraFamily = fam
                                prefilledQuickNeondraEventDate = null
                                prefilledQuickNeondraEventName = null
                                prefilledQuickNeondraEventType = null
                                showQuickNeondraSheet = true
                            },
                            onQuickNeondraForEvent = { eventName, eventDateMillis, eventType ->
                                prefilledQuickNeondraFamily = null
                                prefilledQuickNeondraEventName = eventName
                                prefilledQuickNeondraEventDate = eventDateMillis
                                prefilledQuickNeondraEventType = eventType
                                showQuickNeondraSheet = true
                            },
                            onNewActivityForEvent = { eventName, eventDateMillis, eventType ->
                                editingActivity = null
                                prefilledFamily = null
                                prefilledDateMillis = eventDateMillis
                                prefilledEventName = eventName
                                prefilledEventType = eventType
                                navController.navigate(ROUTE_EDITOR)
                            },
                            onQuickNeondraClick = {
                                prefilledQuickNeondraFamily = null
                                prefilledQuickNeondraEventDate = null
                                prefilledQuickNeondraEventName = null
                                prefilledQuickNeondraEventType = null
                                showQuickNeondraSheet = true
                            },
                            onAddClick = {
                                editingActivity = null
                                prefilledFamily = null
                                prefilledDateMillis = null
                                prefilledEventName = null
                                prefilledEventType = null
                                navController.navigate(ROUTE_EDITOR)
                            },
                            onEditActivityClick = { act ->
                                editingActivity = act
                                prefilledFamily = null
                                prefilledDateMillis = null
                                prefilledEventName = null
                                prefilledEventType = null
                                navController.navigate(ROUTE_EDITOR)
                            },
                            onRenameEventGroup = { activityIds, eventIds, newTitle ->
                                viewModel.renameEventGroup(
                                    activityIds = activityIds,
                                    eventIds = eventIds,
                                    newTitle = newTitle
                                )
                            },
                            onDeleteEventGroup = { activityIds, eventIds ->
                                viewModel.deleteEventGroup(
                                    context = context,
                                    activityIds = activityIds,
                                    eventIds = eventIds
                                )
                            },
                            selectedSingleFamilyId = selectedSingleFamilyId,
                            singleFamilyComparisonState = singleFamilyComparisonState,
                            onSelectSingleFamily = viewModel::selectSingleFamilyForCompare,
                            onActivityClick = { act ->
                                selectedActivityId = act.id
                                navController.navigate(ROUTE_DETAIL)
                            }
                        )
                    }

                    composable(ROUTE_NOTES) {
                        val notesViewModel: NotesViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer {
                                    NotesViewModel(cloudSyncRepository = cloudSyncRepository)
                                }
                            }
                        )
                        LaunchedEffect(Unit) {
                            notesViewModel.init(context)
                        }
                        val notesUiState by notesViewModel.uiState.collectAsStateWithLifecycle()
                        NotesScreen(
                            uiState = notesUiState,
                            onSearchQueryChange = notesViewModel::setSearchQuery,
                            onCategoryFilterChange = notesViewModel::setCategoryFilter,
                            onShowArchivedChange = notesViewModel::setShowArchived,
                            onToggleGridView = notesViewModel::toggleGridView,
                            onSortOrderChange = notesViewModel::setSortOrder,
                            onSaveNote = { noteId, title, content, checklist, isChecklistMode, isPinned, isArchived, colorTone, category, attachments ->
                                notesViewModel.saveNote(
                                    context = context,
                                    noteId = noteId,
                                    title = title,
                                    content = content,
                                    checklist = checklist,
                                    isChecklistMode = isChecklistMode,
                                    isPinned = isPinned,
                                    isArchived = isArchived,
                                    colorTone = colorTone,
                                    category = category,
                                    attachments = attachments
                                )
                            },
                            onTogglePin = { id -> notesViewModel.togglePin(context, id) },
                            onToggleArchive = { id -> notesViewModel.toggleArchive(context, id) },
                            onToggleChecklistItem = { noteId, itemId ->
                                notesViewModel.toggleChecklistItem(context, noteId, itemId)
                            },
                            onDuplicateNote = { id -> notesViewModel.duplicateNote(context, id) },
                            onDeleteNote = { id ->
                                notesViewModel.deleteNote(
                                    context = context,
                                    noteId = id,
                                    onMovedToTrash = { trashId, msg ->
                                        viewModel.notifyExternalTrashAdded(trashId, msg)
                                    }
                                )
                            }
                        )
                    }

                    composable(ROUTE_WORLD) {
                        WorldScreen(
                            isFullScreen = isWorldFullScreen,
                            onToggleFullScreen = { isWorldFullScreen = it },
                            webViewHolder = worldWebViewHolder
                        )
                    }

                    composable(ROUTE_DUES) {
                        val duesViewModel: DuesViewModel = viewModel(
                            factory = viewModelFactory {
                                initializer {
                                    DuesViewModel(cloudSyncRepository = cloudSyncRepository)
                                }
                            }
                        )
                        LaunchedEffect(Unit) {
                            duesViewModel.init(context)
                        }
                        val duesUiState by duesViewModel.uiState.collectAsStateWithLifecycle()
                        DuesScreen(
                            uiState = duesUiState,
                            onSearchQueryChange = duesViewModel::setSearchQuery,
                            onBalanceFilterChange = duesViewModel::setBalanceFilter,
                            onSortOrderChange = duesViewModel::setSortOrder,
                            onSaveAccount = { accountId, name, phone, note ->
                                duesViewModel.saveAccount(context, accountId, name, phone, note)
                            },
                            onDeleteAccount = { accountId ->
                                duesViewModel.deleteAccount(
                                    context = context,
                                    accountId = accountId,
                                    onMovedToTrash = { trashId, msg ->
                                        viewModel.notifyExternalTrashAdded(trashId, msg)
                                    }
                                )
                            },
                            onSaveTransaction = { txId, accountId, type, amount, note, dateMillis, receiptPath ->
                                duesViewModel.saveTransaction(
                                    context = context,
                                    transactionId = txId,
                                    accountId = accountId,
                                    type = type,
                                    amount = amount,
                                    note = note,
                                    dateMillis = dateMillis,
                                    receiptPath = receiptPath
                                )
                            },
                            onDeleteTransaction = { txId ->
                                duesViewModel.deleteTransaction(
                                    context = context,
                                    transactionId = txId,
                                    onMovedToTrash = { trashId, msg ->
                                        viewModel.notifyExternalTrashAdded(trashId, msg)
                                    }
                                )
                            }
                        )
                    }

                    composable(ROUTE_REMINDERS) {
                        RemindersScreen(
                            state = dashboardState,
                            backupStatus = localBackupStatus,
                            cloudSyncStatus = cloudSyncStatus,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = { enabled ->
                                viewModel.setDarkMode(context, enabled)
                            },
                            appLanguage = appLanguage,
                            onSelectAppLanguage = { lang ->
                                viewModel.setAppLanguage(context, lang)
                            },
                            appLockEnabled = appLockEnabled,
                            hasAppPin = hasAppPin,
                            biometricUnlockEnabled = biometricUnlockEnabled,
                            onEnableAppLockWithPin = { pin ->
                                viewModel.enableAppLockWithPin(context, pin)
                            },
                            onToggleAppLock = { enabled ->
                                viewModel.toggleAppLock(context, enabled)
                            },
                            onToggleBiometricUnlock = { enabled ->
                                viewModel.setBiometricUnlockEnabled(context, enabled)
                            },
                            onLockAppNow = {
                                viewModel.lockAppIfEnabled()
                            },
                            trashItems = trashItems,
                            onRestoreTrashItem = { trashId ->
                                viewModel.restoreTrashedItem(context, trashId)
                            },
                            onDeleteTrashItemForever = { trashId ->
                                viewModel.permanentlyDeleteTrashedItem(context, trashId)
                            },
                            onEmptyTrash = {
                                viewModel.emptyTrash(context)
                            },
                            onExportBackupClick = {
                                exportBackupLauncher.launch(LocalBackupManager.DEFAULT_BACKUP_FILE_NAME)
                            },
                            onImportBackupClick = {
                                importBackupLauncher.launch(
                                    arrayOf(
                                        LocalBackupManager.XLSX_MIME_TYPE,
                                        "application/vnd.ms-excel",
                                        "application/json",
                                        "*/*"
                                    )
                                )
                            },
                            onGoogleSignInClick = {
                                viewModel.onCloudSignInStarted()
                                GoogleAuthHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = authScope,
                                    onAuthSuccess = { user -> viewModel.onCloudSignInSuccess(context, user) },
                                    onAuthError = { msg -> viewModel.onCloudSignInError(msg) },
                                    onAuthCancelled = { reason -> viewModel.onCloudSignInCancelled(reason) }
                                )
                            },
                            onCloudSignOutClick = {
                                viewModel.signOutCloud(context, credentialManager)
                            },
                            onToggleAutoSync = { enabled ->
                                viewModel.setAutoSyncEnabled(context, enabled)
                            },
                            onCloudSyncNowClick = {
                                viewModel.syncNow(context)
                            },
                            onCloudBackupClick = {
                                viewModel.backupToCloud(context)
                            },
                            onCloudRestoreClick = { replaceLocal ->
                                viewModel.restoreFromCloud(context, replaceLocal)
                            },
                            onClearCloudDataClick = {
                                viewModel.clearCloudData(context)
                            },
                            onManageCategoriesClick = {
                                navController.navigate(ROUTE_CATEGORIES)
                            },
                            onActivityClick = { act ->
                                selectedActivityId = act.id
                                navController.navigate(ROUTE_DETAIL)
                            },
                            onToggleReminder = { act, enabled ->
                                viewModel.toggleReminder(context, act, enabled)
                            }
                        )
                    }

                    composable(ROUTE_CATEGORIES) {
                        CategoriesScreen(
                            state = dashboardState,
                            onBack = { navController.popBackStack() },
                            onSaveCategory = { category, previousName ->
                                viewModel.saveCategory(
                                    context = context,
                                    category = category,
                                    previousName = previousName
                                )
                            },
                            onDeleteCategory = { categoryId ->
                                viewModel.deleteCategory(context, categoryId)
                            },
                            onSeedDefaults = {
                                viewModel.seedDefaultCategoriesIfEmpty()
                            }
                        )
                    }

                    composable(ROUTE_DETAIL) {
                        val selectedRecord = allActivities.firstOrNull { it.id == selectedActivityId }
                        if (selectedRecord == null) {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        } else {
                            val related = remember(allActivities, selectedRecord) {
                                allActivities.filter { other ->
                                    (!selectedRecord.familyDocId.isNullOrBlank() && other.familyDocId == selectedRecord.familyDocId) ||
                                        (FamilyIdentityMatcher.normalizeField(other.name) == FamilyIdentityMatcher.normalizeField(selectedRecord.name) &&
                                            FamilyIdentityMatcher.normalizeField(other.fatherName) == FamilyIdentityMatcher.normalizeField(selectedRecord.fatherName) &&
                                            FamilyIdentityMatcher.normalizeField(other.address) == FamilyIdentityMatcher.normalizeField(selectedRecord.address))
                                }
                            }
                            ActivityDetailScreen(
                                record = selectedRecord,
                                relatedRecords = related,
                                catalog = catalog,
                                onBack = { navController.popBackStack() },
                                onEdit = {
                                    editingActivity = selectedRecord
                                    prefilledFamily = null
                                    prefilledDateMillis = null
                                    prefilledEventName = null
                                    prefilledEventType = null
                                    navController.navigate(ROUTE_EDITOR)
                                },
                                onDelete = {
                                    viewModel.deleteActivity(context, selectedRecord.id) {
                                        navController.popBackStack()
                                    }
                                },
                                onToggleReminder = { enabled ->
                                    viewModel.toggleReminder(context, selectedRecord, enabled)
                                },
                                onCalendarSynced = {
                                    viewModel.markCalendarSynced(context, selectedRecord.id)
                                }
                            )
                        }
                    }

                    composable(ROUTE_EDITOR) {
                        ActivityEditorScreen(
                            initialRecord = editingActivity,
                            prefilledFamily = prefilledFamily,
                            prefilledDateMillis = prefilledDateMillis,
                            prefilledEventName = prefilledEventName,
                            prefilledEventType = prefilledEventType,
                            catalog = catalog,
                            isSaving = isSaving,
                            onBack = { navController.popBackStack() },
                            onQuickCreateCategory = { newCategory ->
                                viewModel.saveCategory(
                                    context = context,
                                    category = newCategory,
                                    previousName = null
                                )
                            },
                            onSave = { record, _, keepOpenForNext ->
                                viewModel.saveActivity(context, record) { saved ->
                                    selectedActivityId = saved.id
                                    if (!keepOpenForNext) {
                                        navController.popBackStack()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
