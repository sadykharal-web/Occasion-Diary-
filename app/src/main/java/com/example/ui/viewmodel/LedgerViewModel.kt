package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAssistantRepository
import com.example.ai.AiBalanceComparisonResult
import com.example.ai.AiFollowUpChatMessage
import com.example.ai.AiSearchResult
import com.example.ai.SingleFamilyInOutComparison
import com.example.cloud.CloudSyncMappers
import com.example.cloud.CloudSyncPreferences
import com.example.cloud.CloudSyncRepository
import com.example.cloud.CloudSyncStatus
import com.example.cloud.GoogleAuthHelper
import com.example.cloud.authStateFlow
import com.example.data.ActivityCategory
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.data.DuesIdentityMatcher
import com.example.data.DuesStorage
import com.example.data.EventEntry
import com.example.data.FamilyIdentityMatcher
import com.example.data.FamilyProfile
import com.example.data.LedgerRepository
import com.example.data.LedgerSummary
import com.example.data.NotesStorage
import com.example.data.TrashStorage
import com.example.data.TrashedItem
import com.example.data.TrashedItemType
import com.example.data.UiState
import com.example.drive.LocalBackupManager
import com.example.drive.LocalBackupStatus
import com.example.reminders.ReminderScheduler
import com.example.security.AppLockManager
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguagePreferences
import com.example.ui.theme.ThemePreferences
import androidx.credentials.CredentialManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class LedgerFilter(val label: String) {
    ALL("All"),
    IN("In (Received)"),
    OUT("Out (Given)"),
    REMINDERS("Reminders")
}

enum class LedgerSortOrder(val label: String, val shortLabel: String) {
    FN("Sort by: FN", "FN"),
    NAME_AZ("Sort by: Name (A-Z)", "Name (A-Z)"),
    EVENT_NAME("Sort by: Event Name", "Event Name"),
    EVENT_TYPE("Sort by: Event Type", "Event Type")
}

data class DateRangeFilter(
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val presetLabel: String? = null
) {
    val isActive: Boolean
        get() = startDateMillis != null || endDateMillis != null
}

data class LedgerDashboardData(
    val activities: List<ActivityRecord> = emptyList(),
    val families: List<FamilyProfile> = emptyList(),
    val categories: List<ActivityCategory> = emptyList(),
    val events: List<EventEntry> = emptyList(),
    val catalog: DropdownCatalog = DropdownCatalog(),
    val summary: LedgerSummary = LedgerSummary()
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val aiRepository: AiAssistantRepository = AiAssistantRepository(),
    private val cloudSyncRepository: CloudSyncRepository? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LedgerFilter.ALL)
    val selectedFilter: StateFlow<LedgerFilter> = _selectedFilter.asStateFlow()

    private val _selectedAddress = MutableStateFlow<String?>(null)
    val selectedAddress: StateFlow<String?> = _selectedAddress.asStateFlow()

    private val _selectedEventTypes = MutableStateFlow<Set<String>>(emptySet())
    val selectedEventTypes: StateFlow<Set<String>> = _selectedEventTypes.asStateFlow()

    private val _selectedSortOrder = MutableStateFlow(LedgerSortOrder.FN)
    val selectedSortOrder: StateFlow<LedgerSortOrder> = _selectedSortOrder.asStateFlow()

    private val _dateRangeFilter = MutableStateFlow(DateRangeFilter())
    val dateRangeFilter: StateFlow<DateRangeFilter> = _dateRangeFilter.asStateFlow()

    private val _isDarkMode = MutableStateFlow<Boolean?>(null)
    val isDarkMode: StateFlow<Boolean?> = _isDarkMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(AppLanguage.ENGLISH)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(false)
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _hasAppPin = MutableStateFlow(false)
    val hasAppPin: StateFlow<Boolean> = _hasAppPin.asStateFlow()

    private val _biometricUnlockEnabled = MutableStateFlow(true)
    val biometricUnlockEnabled: StateFlow<Boolean> = _biometricUnlockEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _trashItems = MutableStateFlow<List<TrashedItem>>(emptyList())
    val trashItems: StateFlow<List<TrashedItem>> = _trashItems.asStateFlow()

    private val _lastUndoTrashId = MutableStateFlow<String?>(null)
    val lastUndoTrashId: StateFlow<String?> = _lastUndoTrashId.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _localBackupStatus = MutableStateFlow(LocalBackupStatus())
    val localBackupStatus: StateFlow<LocalBackupStatus> = _localBackupStatus.asStateFlow()

    private val _cloudSyncStatus = MutableStateFlow(CloudSyncStatus())
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    private var authObserveJob: Job? = null
    private var cloudListenerJob: Job? = null
    private var trashObserveJob: Job? = null
    private var activeCloudListenerUid: String? = null
    private val syncMutex = Mutex()

    init {
        viewModelScope.launch {
            repository.deduplicateLocalData()
        }
    }

    private val _aiSearchState = MutableStateFlow<UiState<AiSearchResult>?>(null)
    val aiSearchState: StateFlow<UiState<AiSearchResult>?> = _aiSearchState.asStateFlow()

    private val _aiComparisonState = MutableStateFlow<UiState<AiBalanceComparisonResult>?>(null)
    val aiComparisonState: StateFlow<UiState<AiBalanceComparisonResult>?> = _aiComparisonState.asStateFlow()

    private val _multiFamilyAiLoading = MutableStateFlow(false)
    val multiFamilyAiLoading: StateFlow<Boolean> = _multiFamilyAiLoading.asStateFlow()

    private val _multiFamilyAiError = MutableStateFlow<String?>(null)
    val multiFamilyAiError: StateFlow<String?> = _multiFamilyAiError.asStateFlow()

    private val _selectedCompareFamilyIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedCompareFamilyIds: StateFlow<Set<String>> = _selectedCompareFamilyIds.asStateFlow()

    private val _selectedSingleFamilyId = MutableStateFlow<String?>(null)
    val selectedSingleFamilyId: StateFlow<String?> = _selectedSingleFamilyId.asStateFlow()

    private val _singleFamilyComparisonState = MutableStateFlow<UiState<SingleFamilyInOutComparison>?>(null)
    val singleFamilyComparisonState: StateFlow<UiState<SingleFamilyInOutComparison>?> = _singleFamilyComparisonState.asStateFlow()

    private val _singleFamilyAiLoading = MutableStateFlow(false)
    val singleFamilyAiLoading: StateFlow<Boolean> = _singleFamilyAiLoading.asStateFlow()

    private val _singleFamilyAiError = MutableStateFlow<String?>(null)
    val singleFamilyAiError: StateFlow<String?> = _singleFamilyAiError.asStateFlow()

    private val _singleFamilyChatMessages = MutableStateFlow<List<AiFollowUpChatMessage>>(emptyList())
    val singleFamilyChatMessages: StateFlow<List<AiFollowUpChatMessage>> = _singleFamilyChatMessages.asStateFlow()

    private val _singleFamilyChatLoading = MutableStateFlow(false)
    val singleFamilyChatLoading: StateFlow<Boolean> = _singleFamilyChatLoading.asStateFlow()

    private val _singleFamilyChatError = MutableStateFlow<String?>(null)
    val singleFamilyChatError: StateFlow<String?> = _singleFamilyChatError.asStateFlow()

    private val _multiFamilyChatMessages = MutableStateFlow<List<AiFollowUpChatMessage>>(emptyList())
    val multiFamilyChatMessages: StateFlow<List<AiFollowUpChatMessage>> = _multiFamilyChatMessages.asStateFlow()

    private val _multiFamilyChatLoading = MutableStateFlow(false)
    val multiFamilyChatLoading: StateFlow<Boolean> = _multiFamilyChatLoading.asStateFlow()

    private val _multiFamilyChatError = MutableStateFlow<String?>(null)
    val multiFamilyChatError: StateFlow<String?> = _multiFamilyChatError.asStateFlow()

    private var aiSearchJob: Job? = null
    private var singleFamilyAiJob: Job? = null
    private var multiFamilyAiJob: Job? = null
    private var singleFamilyChatJob: Job? = null
    private var multiFamilyChatJob: Job? = null

    val dashboardState: StateFlow<UiState<LedgerDashboardData>> = combine(
        repository.observeActivities(),
        repository.observeFamilies(),
        repository.observeCategories(),
        repository.observeEvents()
    ) { activities, families, categories, events ->
        val mergedNames = (families.map { it.name } + activities.map { it.name })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val mergedFns = (families.map { it.familyId } + activities.map { it.familyId })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedWith(compareBy<String> { it.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it })

        val mergedAddresses = (families.map { it.address } + activities.map { it.address })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val mergedFathers = (families.map { it.fatherName } + activities.map { it.fatherName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val mergedEvents = (
            DropdownCatalog.DEFAULT_EVENT_TYPES +
                categories.map { it.name }
            )
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        val nextFn = FamilyIdentityMatcher.nextUniqueFamilyNumber(families, activities)

        val totalIn = activities
            .filter { it.parsedDirection == ActivityDirection.IN }
            .sumOf { it.totalAmount }
        val totalOut = activities
            .filter { it.parsedDirection == ActivityDirection.OUT }
            .sumOf { it.totalAmount }

        val activeRemindersCount = activities.count {
            it.reminderEnabled && it.reminderAtMillis > System.currentTimeMillis()
        }

        val catalog = DropdownCatalog(
            families = families,
            categories = categories,
            names = mergedNames,
            familyIds = mergedFns,
            addresses = mergedAddresses,
            fatherNames = mergedFathers,
            eventTypes = mergedEvents,
            nextSuggestedFamilyId = nextFn
        )
        val summary = LedgerSummary(
            totalIn = totalIn,
            totalOut = totalOut,
            netBalance = totalIn - totalOut,
            totalEntries = activities.size,
            activeRemindersCount = activeRemindersCount,
            totalFamiliesCount = families.size,
            totalCategoriesCount = categories.size,
            totalEventsCount = events.size
        )

        UiState.Success(
            LedgerDashboardData(
                activities = activities,
                families = families,
                categories = categories,
                events = events,
                catalog = catalog,
                summary = summary
            )
        ) as UiState<LedgerDashboardData>
    }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing offline ledger dashboard", error)
            emit(UiState.Error(error.localizedMessage ?: "Failed to load offline ledger data."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun initBackupPrefs(context: Context) {
        val appContext = context.applicationContext
        _localBackupStatus.value = _localBackupStatus.value.copy(
            lastBackupMillis = LocalBackupManager.getLastBackupMillis(appContext)
        )
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            autoSyncEnabled = CloudSyncPreferences.isAutoSyncEnabled(appContext),
            lastSyncMillis = CloudSyncPreferences.getLastSyncMillis(appContext),
            lastBackupMillis = CloudSyncPreferences.getLastBackupMillis(appContext)
        )
        startObservingCloudAuth(appContext)
    }

    private fun startObservingCloudAuth(appContext: Context) {
        if (cloudSyncRepository == null || authObserveJob != null) return
        val firebaseAuth = runCatching { Firebase.auth }.getOrNull() ?: return
        authObserveJob = viewModelScope.launch {
            firebaseAuth.authStateFlow().collect { user ->
                if (user == null) {
                    stopCloudAutoSyncListener()
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isSignedIn = false,
                        userId = null,
                        userEmail = null,
                        userDisplayName = null,
                        isBusy = false
                    )
                } else {
                    val autoEnabled = CloudSyncPreferences.isAutoSyncEnabled(appContext)
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isSignedIn = true,
                        userId = user.uid,
                        userEmail = user.email,
                        userDisplayName = user.displayName,
                        autoSyncEnabled = autoEnabled,
                        isSigningIn = false,
                        errorMessage = null
                    )
                    if (autoEnabled) {
                        startCloudAutoSyncListener(appContext, user.uid)
                    } else {
                        stopCloudAutoSyncListener()
                    }
                }
            }
        }
    }

    private fun startCloudAutoSyncListener(appContext: Context, uid: String) {
        val repo = cloudSyncRepository ?: return
        if (uid.isBlank()) return
        if (activeCloudListenerUid == uid && cloudListenerJob?.isActive == true) return
        stopCloudAutoSyncListener()
        activeCloudListenerUid = uid
        cloudListenerJob = viewModelScope.launch {
            repo.observeCloudBundle(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Cloud auto-sync listener error", rootError)
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        errorMessage = rootError.localizedMessage ?: "Cloud sync paused"
                    )
                }
                .collect { cloudBundle ->
                    syncMutex.withLock {
                        repository.deduplicateLocalData()
                        val localData = repository.getCurrentLedgerSnapshot()
                        val localDues = DuesStorage.getCurrentSnapshot(appContext)
                        val localNotes = NotesStorage.getCurrentSnapshot(appContext).notes
                        val pendingDelAccIds = DuesStorage.getPendingCloudDeleteAccountIds()
                        val pendingDelTxIds = DuesStorage.getPendingCloudDeleteTxIds()
                        val pendingDelNoteIds = NotesStorage.getPendingCloudDeleteNoteIds()
                        val filteredCloudBundle = if (pendingDelAccIds.isEmpty() && pendingDelTxIds.isEmpty() && pendingDelNoteIds.isEmpty()) {
                            cloudBundle
                        } else {
                            cloudBundle.copy(
                                dueAccounts = cloudBundle.dueAccounts.filterNot {
                                    it.id in pendingDelAccIds ||
                                        CloudSyncMappers.toFirestoreDocId(it.id) in pendingDelAccIds
                                },
                                dueTransactions = cloudBundle.dueTransactions.filterNot {
                                    it.id in pendingDelTxIds ||
                                        CloudSyncMappers.toFirestoreDocId(it.id) in pendingDelTxIds ||
                                        it.accountId in pendingDelAccIds ||
                                        CloudSyncMappers.toFirestoreDocId(it.accountId) in pendingDelAccIds
                                },
                                notes = cloudBundle.notes.filterNot {
                                    it.id in pendingDelNoteIds ||
                                        CloudSyncMappers.toFirestoreDocId(it.id) in pendingDelNoteIds
                                }
                            )
                        }
                        val diff = CloudSyncMappers.computeBidirectionalSyncDiff(
                            localFamilies = localData.families,
                            localCategories = localData.categories,
                            localActivities = localData.activities,
                            localEvents = localData.events,
                            cloud = filteredCloudBundle,
                            localDueAccounts = localDues.accounts,
                            localDueTransactions = localDues.transactions,
                            localNotes = localNotes
                        )
                        if (diff.hasCloudDeletes && diff.pushedCount == 0) {
                            repo.cleanupCloudDuplicates(
                                duplicateFamilyIds = diff.cloudFamilyIdsToDelete,
                                duplicateCategoryIds = diff.cloudCategoryIdsToDelete,
                                duplicateDueAccountIds = diff.cloudDueAccountIdsToDelete,
                                duplicateDueTransactionIds = diff.cloudDueTransactionIdsToDelete,
                                duplicateNoteIds = diff.cloudNoteIdsToDelete
                            )
                        } else if (diff.pushedCount > 0) {
                            repo.pushDiffToCloud(diff, filteredCloudBundle)
                        }
                        if (diff.hasLedgerPullOrRemap) {
                            repository.applyCloudSyncDiff(diff)
                        }
                        if (diff.hasDuesPullOrRemap) {
                            DuesStorage.applyCloudSyncDiff(
                                context = appContext,
                                accountsToPull = diff.dueAccountsToPull,
                                transactionsToPull = diff.dueTransactionsToPull,
                                localAccountIdRemaps = diff.localDueAccountIdRemaps,
                                localTransactionIdRemaps = diff.localDueTransactionIdRemaps,
                                idNormalizer = CloudSyncMappers::toFirestoreDocId
                            )
                        }
                        if (diff.hasNotesPullOrRemap) {
                            NotesStorage.applyCloudSyncDiff(
                                context = appContext,
                                notesToPull = diff.notesToPull,
                                localNoteIdRemaps = diff.localNoteIdRemaps,
                                idNormalizer = CloudSyncMappers::toFirestoreDocId
                            )
                        }
                        if (diff.pushedCount > 0 || diff.pulledCount > 0 || diff.hasLocalRemaps || diff.hasCloudDeletes) {
                            val now = System.currentTimeMillis()
                            CloudSyncPreferences.saveLastSyncMillis(appContext, now)
                            val statusText = when {
                                diff.pushedCount > 0 && diff.pulledCount > 0 ->
                                    "Auto-synced: ${diff.pushedCount} uploaded, ${diff.pulledCount} downloaded"
                                diff.pulledCount > 0 ->
                                    "Auto-synced ${diff.pulledCount} updates from cloud"
                                diff.pushedCount > 0 ->
                                    "Auto-synced ${diff.pushedCount} updates to cloud"
                                else ->
                                    "Cloud sync organized & duplicates cleaned"
                            }
                            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                                lastSyncMillis = now,
                                statusMessage = statusText,
                                errorMessage = null
                            )
                        }
                    }
                }
        }
    }

    private fun stopCloudAutoSyncListener() {
        cloudListenerJob?.cancel()
        cloudListenerJob = null
        activeCloudListenerUid = null
    }

    fun onCloudSignInStarted() {
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            isSigningIn = true,
            errorMessage = null,
            statusMessage = null
        )
    }

    fun onCloudSignInCancelled(reason: String? = null) {
        val detail = reason?.trim().orEmpty()
        val statusMsg = if (detail.isNotEmpty() && !detail.equals("Activity is cancelled by the user.", ignoreCase = true)) {
            "Sign-in did not complete ($detail). Please verify your Google account and network."
        } else {
            "Sign-in was cancelled before completion. Ensure a Google account is active on this device and try again."
        }
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            isSigningIn = false,
            isBusy = false,
            statusMessage = statusMsg
        )
    }

    fun onCloudSignInError(message: String) {
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            isSigningIn = false,
            isBusy = false,
            errorMessage = message
        )
        _actionMessage.value = message
    }

    fun onCloudSignInSuccess(context: Context, signedInUser: FirebaseUser? = null) {
        val appContext = context.applicationContext
        startObservingCloudAuth(appContext)
        val user = signedInUser ?: runCatching { Firebase.auth.currentUser }.getOrNull()
        val autoEnabled = CloudSyncPreferences.isAutoSyncEnabled(appContext)
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            isSignedIn = user != null,
            userId = user?.uid,
            userEmail = user?.email,
            userDisplayName = user?.displayName,
            autoSyncEnabled = autoEnabled,
            isSigningIn = false,
            errorMessage = null,
            statusMessage = "Google account connected"
        )
        _actionMessage.value = "Google account connected for optional backup & sync."
        if (user != null && autoEnabled) {
            syncNow(appContext)
            startCloudAutoSyncListener(appContext, user.uid)
        }
    }

    fun signOutCloud(context: Context, credentialManager: CredentialManager) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(isBusy = true, errorMessage = null)
            withContext(NonCancellable) {
                stopCloudAutoSyncListener()
                GoogleAuthHelper.signOut(credentialManager)
            }
            _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                isSignedIn = false,
                userId = null,
                userEmail = null,
                userDisplayName = null,
                isBusy = false,
                statusMessage = "Signed out • Offline data remains on device"
            )
            _actionMessage.value = "Signed out of Google Cloud Sync. Your device data is untouched."
            CloudSyncPreferences.getLastSyncMillis(appContext)
        }
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        CloudSyncPreferences.setAutoSyncEnabled(appContext, enabled)
        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
            autoSyncEnabled = enabled,
            errorMessage = null
        )
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (enabled && !uid.isNullOrBlank()) {
            syncNow(appContext)
            startCloudAutoSyncListener(appContext, uid)
        } else {
            stopCloudAutoSyncListener()
        }
    }

    fun backupToCloud(context: Context) {
        val repo = cloudSyncRepository ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            syncMutex.withLock {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isBusy = true,
                    statusMessage = null,
                    errorMessage = null
                )
                repository.deduplicateLocalData()
                val currentData = repository.getCurrentLedgerSnapshot()
                val localDues = DuesStorage.getCurrentSnapshot(appContext)
                val localNotes = NotesStorage.getCurrentSnapshot(appContext).notes
                val result = repo.backupAllToCloud(
                    families = currentData.families,
                    categories = currentData.categories,
                    activities = currentData.activities,
                    events = currentData.events,
                    dueAccounts = localDues.accounts,
                    dueTransactions = localDues.transactions,
                    notes = localNotes
                )
                result.onSuccess { count ->
                    val now = System.currentTimeMillis()
                    CloudSyncPreferences.saveLastBackupMillis(appContext, now)
                    CloudSyncPreferences.saveLastSyncMillis(appContext, now)
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        lastBackupMillis = now,
                        lastSyncMillis = now,
                        statusMessage = "$count records backed up to Cloud",
                        errorMessage = null
                    )
                    _actionMessage.value = "Cloud backup completed ($count records)."
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Cloud backup failed."
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        errorMessage = msg
                    )
                    _actionMessage.value = msg
                }
            }
        }
    }

    fun restoreFromCloud(context: Context, replaceLocal: Boolean = false) {
        val repo = cloudSyncRepository ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            syncMutex.withLock {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isBusy = true,
                    statusMessage = null,
                    errorMessage = null
                )
                val fetchRes = repo.fetchCloudBundle()
                fetchRes.onSuccess { bundle ->
                    DuesStorage.clearAllPendingCloudDeletions()
                    NotesStorage.clearAllPendingCloudDeletions()
                    val localRes = if (replaceLocal) {
                        repository.replaceWithCloudBundle(
                            families = bundle.families,
                            categories = bundle.categories,
                            activities = bundle.activities,
                            events = bundle.events
                        )
                    } else {
                        repository.applyCloudRecordsToLocal(
                            families = bundle.families,
                            categories = bundle.categories,
                            activities = bundle.activities,
                            events = bundle.events
                        )
                    }
                    val duesRestoredCount = if (replaceLocal) {
                        DuesStorage.replaceWithCloudRecords(
                            context = appContext,
                            cloudAccounts = bundle.dueAccounts,
                            cloudTransactions = bundle.dueTransactions,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    } else {
                        DuesStorage.mergeCloudRecords(
                            context = appContext,
                            cloudAccounts = bundle.dueAccounts,
                            cloudTransactions = bundle.dueTransactions,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    }
                    val notesRestoredCount = if (replaceLocal) {
                        NotesStorage.replaceWithCloudRecords(
                            context = appContext,
                            cloudNotes = bundle.notes,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    } else {
                        NotesStorage.mergeCloudRecords(
                            context = appContext,
                            cloudNotes = bundle.notes,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    }
                    localRes.onSuccess { ledgerRestoredCount ->
                        val totalRestored = ledgerRestoredCount + duesRestoredCount + notesRestoredCount
                        val now = System.currentTimeMillis()
                        CloudSyncPreferences.saveLastSyncMillis(appContext, now)
                        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                            isBusy = false,
                            lastSyncMillis = now,
                            statusMessage = "Restored $totalRestored records from Cloud",
                            errorMessage = null
                        )
                        _actionMessage.value = "Cloud restore completed ($totalRestored records)."
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Failed to save restored cloud records."
                        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                            isBusy = false,
                            errorMessage = msg
                        )
                        _actionMessage.value = msg
                    }
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Cloud restore failed."
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        errorMessage = msg
                    )
                    _actionMessage.value = msg
                }
            }
        }
    }

    fun syncNow(context: Context) {
        val repo = cloudSyncRepository ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            syncMutex.withLock {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isBusy = true,
                    statusMessage = null,
                    errorMessage = null
                )
                repository.deduplicateLocalData()
                val currentData = repository.getCurrentLedgerSnapshot()
                val localDues = DuesStorage.getCurrentSnapshot(appContext)
                val localNotes = NotesStorage.getCurrentSnapshot(appContext).notes
                val fetchRes = repo.fetchCloudBundle()
                fetchRes.onSuccess { cloudBundle ->
                    val pendingDelAccIds = DuesStorage.getPendingCloudDeleteAccountIds()
                    val pendingDelTxIds = DuesStorage.getPendingCloudDeleteTxIds()
                    val pendingDelNoteIds = NotesStorage.getPendingCloudDeleteNoteIds()
                    val filteredCloudBundle = if (pendingDelAccIds.isEmpty() && pendingDelTxIds.isEmpty() && pendingDelNoteIds.isEmpty()) {
                        cloudBundle
                    } else {
                        cloudBundle.copy(
                            dueAccounts = cloudBundle.dueAccounts.filterNot {
                                it.id in pendingDelAccIds ||
                                    CloudSyncMappers.toFirestoreDocId(it.id) in pendingDelAccIds
                            },
                            dueTransactions = cloudBundle.dueTransactions.filterNot {
                                it.id in pendingDelTxIds ||
                                    CloudSyncMappers.toFirestoreDocId(it.id) in pendingDelTxIds ||
                                    it.accountId in pendingDelAccIds ||
                                    CloudSyncMappers.toFirestoreDocId(it.accountId) in pendingDelAccIds
                            },
                            notes = cloudBundle.notes.filterNot {
                                it.id in pendingDelNoteIds ||
                                    CloudSyncMappers.toFirestoreDocId(it.id) in pendingDelNoteIds
                            }
                        )
                    }
                    val diff = CloudSyncMappers.computeBidirectionalSyncDiff(
                        localFamilies = currentData.families,
                        localCategories = currentData.categories,
                        localActivities = currentData.activities,
                        localEvents = currentData.events,
                        cloud = filteredCloudBundle,
                        localDueAccounts = localDues.accounts,
                        localDueTransactions = localDues.transactions,
                        localNotes = localNotes
                    )
                    val pushRes = if (diff.pushedCount > 0 || diff.hasCloudDeletes) {
                        repo.pushDiffToCloud(diff, filteredCloudBundle)
                    } else {
                        Result.success(0)
                    }
                    if (pushRes.isFailure) {
                        val errMsg = pushRes.exceptionOrNull()?.localizedMessage ?: "Cloud push failed."
                        _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                            isBusy = false,
                            errorMessage = errMsg
                        )
                        _actionMessage.value = errMsg
                        return@onSuccess
                    }
                    if (diff.hasLedgerPullOrRemap) {
                        repository.applyCloudSyncDiff(diff)
                    }
                    if (diff.hasDuesPullOrRemap) {
                        DuesStorage.applyCloudSyncDiff(
                            context = appContext,
                            accountsToPull = diff.dueAccountsToPull,
                            transactionsToPull = diff.dueTransactionsToPull,
                            localAccountIdRemaps = diff.localDueAccountIdRemaps,
                            localTransactionIdRemaps = diff.localDueTransactionIdRemaps,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    }
                    if (diff.hasNotesPullOrRemap) {
                        NotesStorage.applyCloudSyncDiff(
                            context = appContext,
                            notesToPull = diff.notesToPull,
                            localNoteIdRemaps = diff.localNoteIdRemaps,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    }
                    val now = System.currentTimeMillis()
                    CloudSyncPreferences.saveLastSyncMillis(appContext, now)
                    val cleanedCloudCount = diff.cloudFamilyIdsToDelete.size +
                        diff.cloudCategoryIdsToDelete.size +
                        diff.cloudDueAccountIdsToDelete.size +
                        diff.cloudDueTransactionIdsToDelete.size +
                        diff.cloudNoteIdsToDelete.size
                    val msg = when {
                        diff.pushedCount == 0 && diff.pulledCount == 0 && cleanedCloudCount == 0 ->
                            "Already up to date with Cloud"
                        diff.pushedCount == 0 && diff.pulledCount == 0 && cleanedCloudCount > 0 ->
                            "Synced & cleaned $cleanedCloudCount duplicate cloud records"
                        cleanedCloudCount > 0 ->
                            "Synced: ${diff.pushedCount} uploaded, ${diff.pulledCount} downloaded, $cleanedCloudCount duplicates removed"
                        else ->
                            "Synced: ${diff.pushedCount} uploaded, ${diff.pulledCount} downloaded"
                    }
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        lastSyncMillis = now,
                        statusMessage = msg,
                        errorMessage = null
                    )
                    _actionMessage.value = msg
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Cloud sync failed."
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        errorMessage = msg
                    )
                    _actionMessage.value = msg
                }
            }
        }
    }

    fun clearCloudData(context: Context) {
        val repo = cloudSyncRepository ?: return
        val appContext = context.applicationContext
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        val wasAutoSyncEnabled = _cloudSyncStatus.value.autoSyncEnabled
        viewModelScope.launch {
            syncMutex.withLock {
                _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                    isBusy = true,
                    statusMessage = null,
                    errorMessage = null
                )
                stopCloudAutoSyncListener()
                val result = repo.clearAllCloudData()
                result.onSuccess { deletedCount ->
                    CloudSyncPreferences.setAutoSyncEnabled(appContext, false)
                    CloudSyncPreferences.clearSyncTimestamps(appContext)
                    val msg = if (deletedCount > 0) {
                        "Deleted $deletedCount records from Cloud storage • Local device data kept safe"
                    } else {
                        "Cloud storage is already empty • Local device data kept safe"
                    }
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        autoSyncEnabled = false,
                        lastSyncMillis = 0L,
                        lastBackupMillis = 0L,
                        statusMessage = msg,
                        errorMessage = null
                    )
                    _actionMessage.value = if (deletedCount > 0) {
                        "Deleted $deletedCount items from Cloud storage. Offline device data is untouched."
                    } else {
                        "Cloud storage is already empty. Offline device data is untouched."
                    }
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to clear Cloud storage."
                    _cloudSyncStatus.value = _cloudSyncStatus.value.copy(
                        isBusy = false,
                        errorMessage = msg
                    )
                    _actionMessage.value = msg
                    if (wasAutoSyncEnabled && !uid.isNullOrBlank()) {
                        startCloudAutoSyncListener(appContext, uid)
                    }
                }
            }
        }
    }

    private fun shouldAutoSyncToCloud(): Boolean {
        if (cloudSyncRepository == null || !_cloudSyncStatus.value.autoSyncEnabled) return false
        return runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
    }

    private fun launchAutoSyncBlock(block: suspend (CloudSyncRepository) -> Unit) {
        val repo = cloudSyncRepository ?: return
        if (!shouldAutoSyncToCloud()) return
        viewModelScope.launch {
            runCatching { block(repo) }
        }
    }

    fun initThemePrefs(context: Context, systemDark: Boolean) {
        if (_isDarkMode.value == null) {
            _isDarkMode.value = ThemePreferences.isDarkMode(context, systemDark)
        }
        _appLanguage.value = AppLanguagePreferences.getLanguage(context)
        val lockEnabled = AppLockManager.isLockEnabled(context)
        _appLockEnabled.value = lockEnabled
        _hasAppPin.value = AppLockManager.hasPin(context)
        _biometricUnlockEnabled.value = AppLockManager.isBiometricEnabled(context)
        if (lockEnabled) {
            _isAppLocked.value = true
        }
        _trashItems.value = TrashStorage.loadValidItems(context)
        if (trashObserveJob == null) {
            trashObserveJob = viewModelScope.launch {
                TrashStorage.observeItems(context.applicationContext).collect { items ->
                    _trashItems.value = items
                }
            }
        }
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        ThemePreferences.setDarkMode(context, enabled)
        _isDarkMode.value = enabled
    }

    fun setAppLanguage(context: Context, language: AppLanguage) {
        val safeLanguage = if (language == AppLanguage.HINDI) AppLanguage.ENGLISH else language
        AppLanguagePreferences.setLanguage(context, safeLanguage)
        _appLanguage.value = safeLanguage
        _selectedSingleFamilyId.value?.let { selectedId ->
            selectSingleFamilyForCompare(selectedId)
        }
    }

    fun enableAppLockWithPin(context: Context, pin: String) {
        AppLockManager.setPinAndEnableLock(context, pin, enableLock = true)
        _hasAppPin.value = true
        _appLockEnabled.value = true
        _isAppLocked.value = false
        _actionMessage.value = _appLanguage.value.pick(
            en = "App Lock enabled.",
            ur = "ایپ لاک فعال ہو گیا ہے",
            hi = "ऐप लॉक चालू हो गया है।"
        )
    }

    fun toggleAppLock(context: Context, enabled: Boolean) {
        AppLockManager.setLockEnabled(context, enabled)
        _appLockEnabled.value = AppLockManager.isLockEnabled(context)
        if (!enabled) {
            _isAppLocked.value = false
        }
    }

    fun setBiometricUnlockEnabled(context: Context, enabled: Boolean) {
        AppLockManager.setBiometricEnabled(context, enabled)
        _biometricUnlockEnabled.value = enabled
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        return AppLockManager.verifyPin(context, pin)
    }

    fun unlockApp() {
        _isAppLocked.value = false
    }

    fun lockAppIfEnabled() {
        if (_appLockEnabled.value) {
            _isAppLocked.value = true
        }
    }

    fun clearUndoTrashId() {
        _lastUndoTrashId.value = null
    }

    fun notifyExternalTrashAdded(trashId: String, message: String) {
        _lastUndoTrashId.value = trashId
        _actionMessage.value = message
    }

    fun restoreTrashedItem(context: Context, trashId: String) {
        val target = _trashItems.value.firstOrNull { it.trashId == trashId }
            ?: TrashStorage.loadValidItems(context).firstOrNull { it.trashId == trashId }
            ?: return
        viewModelScope.launch {
            _isSaving.value = true
            val currentData = (dashboardState.value as? UiState.Success)?.data
            val workingFamilies = (currentData?.families ?: emptyList()).toMutableList()
            val workingActivities = (currentData?.activities ?: emptyList()).toMutableList()

            target.families.forEach { fam ->
                val savedFam = repository.saveFamilyAndSyncActivities(
                    profile = fam,
                    existingFamilies = workingFamilies,
                    existingActivities = workingActivities
                ).getOrNull()
                if (savedFam != null) {
                    workingFamilies.removeAll { it.id == savedFam.id }
                    workingFamilies.add(savedFam)
                    launchAutoSyncBlock { it.upsertFamily(savedFam) }
                }
            }

            target.activities.forEach { act ->
                val savedAct = repository.saveActivityAndSyncFamily(
                    record = act,
                    existingFamilies = workingFamilies,
                    existingActivities = workingActivities
                ).getOrNull()
                if (savedAct != null) {
                    workingActivities.removeAll { it.id == savedAct.id }
                    workingActivities.add(savedAct)
                    if (savedAct.reminderEnabled) {
                        ReminderScheduler.scheduleReminder(context.applicationContext, savedAct)
                    }
                    launchAutoSyncBlock { it.upsertActivity(savedAct) }
                }
            }

            target.events.forEach { evt ->
                val savedEvt = repository.saveEvent(evt).getOrNull()
                if (savedEvt != null) {
                    launchAutoSyncBlock { it.upsertEvent(savedEvt) }
                }
            }

            if (target.dueAccounts.isNotEmpty() || target.dueTransactions.isNotEmpty()) {
                val accIdsToRestore = target.dueAccounts.flatMap { listOf(it.id, CloudSyncMappers.toFirestoreDocId(it.id)) }
                val txIdsToRestore = target.dueTransactions.flatMap { listOf(it.id, CloudSyncMappers.toFirestoreDocId(it.id)) }
                DuesStorage.clearPendingCloudDeletions(accountIds = accIdsToRestore, txIds = txIdsToRestore)
                DuesStorage.mergeCloudRecords(
                    context = context.applicationContext,
                    cloudAccounts = target.dueAccounts,
                    cloudTransactions = target.dueTransactions,
                    idNormalizer = CloudSyncMappers::toFirestoreDocId
                )
                target.dueAccounts.forEach { acc ->
                    launchAutoSyncBlock { it.upsertDueAccount(acc) }
                }
                target.dueTransactions.forEach { tx ->
                    launchAutoSyncBlock { it.upsertDueTransaction(tx) }
                }
            }

            if (target.notes.isNotEmpty()) {
                val noteIdsToRestore = target.notes.flatMap { listOf(it.id, CloudSyncMappers.toFirestoreDocId(it.id)) }
                NotesStorage.clearPendingCloudDeletions(noteIdsToRestore)
                NotesStorage.mergeCloudRecords(
                    context = context.applicationContext,
                    cloudNotes = target.notes,
                    idNormalizer = CloudSyncMappers::toFirestoreDocId
                )
                target.notes.forEach { note ->
                    launchAutoSyncBlock { it.upsertNote(note) }
                }
            }

            _trashItems.value = TrashStorage.removeItem(context, trashId, deleteReceipts = false)
            if (_lastUndoTrashId.value == trashId) {
                _lastUndoTrashId.value = null
            }
            _isSaving.value = false
            _actionMessage.value = _appLanguage.value.pick(
                en = "Restored \"${target.title}\" from Trash.",
                ur = "\"${target.title}\" کامیابی سے بحال کر دیا گیا",
                hi = "\"${target.title}\" ट्रैश से रीस्टोर हो गया।"
            )
        }
    }

    fun permanentlyDeleteTrashedItem(context: Context, trashId: String) {
        _trashItems.value = TrashStorage.removeItem(context, trashId, deleteReceipts = true)
        if (_lastUndoTrashId.value == trashId) {
            _lastUndoTrashId.value = null
        }
        _actionMessage.value = _appLanguage.value.pick(
            en = "Item permanently deleted.",
            ur = "آئٹم مستقل طور پر حذف ہو گیا",
            hi = "आइटम स्थायी रूप से हटाया गया।"
        )
    }

    fun emptyTrash(context: Context) {
        _trashItems.value = TrashStorage.clearAll(context)
        _lastUndoTrashId.value = null
        _actionMessage.value = _appLanguage.value.pick(
            en = "Trash emptied.",
            ur = "ریسائیکل بن خالی کر دیا گیا",
            hi = "ट्रैश खाली कर दिया गया।"
        )
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: LedgerFilter) {
        _selectedFilter.value = filter
    }

    fun setAddressFilter(address: String?) {
        _selectedAddress.value = address
    }

    fun toggleEventTypeFilter(eventType: String) {
        val clean = eventType.trim()
        if (clean.isEmpty()) return
        val current = _selectedEventTypes.value
        _selectedEventTypes.value = if (clean in current) {
            current - clean
        } else {
            current + clean
        }
    }

    fun clearEventTypeFilters() {
        _selectedEventTypes.value = emptySet()
    }

    fun setSortOrder(order: LedgerSortOrder) {
        _selectedSortOrder.value = order
    }

    fun setDateRangeFilter(startMillis: Long?, endMillis: Long?, presetLabel: String? = null) {
        _dateRangeFilter.value = DateRangeFilter(
            startDateMillis = startMillis,
            endDateMillis = endMillis,
            presetLabel = presetLabel
        )
    }

    fun clearDateRangeFilter() {
        _dateRangeFilter.value = DateRangeFilter()
    }

    fun clearAllLedgerFilters() {
        _searchQuery.value = ""
        _selectedFilter.value = LedgerFilter.ALL
        _selectedAddress.value = null
        _selectedEventTypes.value = emptySet()
        _dateRangeFilter.value = DateRangeFilter()
        _selectedSortOrder.value = LedgerSortOrder.FN
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    // --- EventEntry Operations ---

    fun saveEvent(
        @Suppress("UNUSED_PARAMETER") context: Context,
        entry: EventEntry,
        onSaved: (EventEntry) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveEvent(entry)
            _isSaving.value = false
            result.onSuccess { saved ->
                launchAutoSyncBlock { it.upsertEvent(saved) }
                _actionMessage.value = if (entry.id.isBlank()) {
                    "Event \"${saved.title}\" saved offline on your device."
                } else {
                    "Event \"${saved.title}\" updated offline."
                }
                onSaved(saved)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save event."
            }
        }
    }

    fun deleteEvent(@Suppress("UNUSED_PARAMETER") context: Context, eventId: String) {
        viewModelScope.launch {
            repository.deleteEvent(eventId)
                .onSuccess {
                    launchAutoSyncBlock { it.deleteEvent(eventId) }
                    _actionMessage.value = "Event deleted."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete event."
                }
        }
    }

    fun renameEventGroup(
        activityIds: List<String>,
        eventIds: List<String>,
        newTitle: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.renameEventGroup(
                activityIds = activityIds,
                eventIds = eventIds,
                newTitle = newTitle
            )
            _isSaving.value = false
            result.onSuccess {
                launchAutoSyncBlock {
                    it.renameEventGroup(activityIds, eventIds, newTitle, System.currentTimeMillis())
                }
                _actionMessage.value = "Event updated to \"${newTitle.trim()}\"."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to rename event."
            }
        }
    }

    fun deleteEventGroup(
        context: Context,
        activityIds: List<String>,
        eventIds: List<String>
    ) {
        viewModelScope.launch {
            val currentData = (dashboardState.value as? UiState.Success)?.data
            val deletedActs = currentData?.activities?.filter { it.id in activityIds }.orEmpty()
            val deletedEvts = currentData?.events?.filter { it.id in eventIds }.orEmpty()
            val trashTitle = deletedActs.firstOrNull()?.eventDetail?.ifBlank { deletedActs.firstOrNull()?.eventType.orEmpty() }
                ?: deletedEvts.firstOrNull()?.title
                ?: "Event"

            repository.deleteEventGroup(activityIds = activityIds, eventIds = eventIds)
                .onSuccess {
                    if (deletedActs.isNotEmpty() || deletedEvts.isNotEmpty()) {
                        val trashed = TrashedItem(
                            itemType = TrashedItemType.EVENT_GROUP,
                            title = trashTitle,
                            subtitle = "${deletedActs.size} entries, ${deletedEvts.size} calendar events",
                            activities = deletedActs,
                            events = deletedEvts
                        )
                        _trashItems.value = TrashStorage.addItem(context, trashed)
                        _lastUndoTrashId.value = trashed.trashId
                    }
                    activityIds.forEach { actId ->
                        ReminderScheduler.cancelReminder(context.applicationContext, actId)
                    }
                    launchAutoSyncBlock { it.deleteEventGroup(activityIds, eventIds) }
                    _actionMessage.value = "Event moved to Trash."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete event."
                }
        }
    }

    // --- Offline Search (over Offline Room Data) ---

    fun runAiSearch(query: String, @Suppress("UNUSED_PARAMETER") useOnlineAi: Boolean = false) {
        val data = (dashboardState.value as? UiState.Success)?.data
        if (data == null) {
            _aiSearchState.value = UiState.Error("Your offline ledger data is still loading. Please try again.")
            return
        }
        aiSearchJob?.cancel()
        aiSearchJob = viewModelScope.launch {
            _aiSearchState.value = UiState.Loading
            val result = aiRepository.searchFamiliesAndEvents(
                query = query,
                families = data.families,
                activities = data.activities,
                events = data.events
            )
            _aiSearchState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Search failed.") }
            )
        }
    }

    fun clearAiSearch() {
        aiSearchJob?.cancel()
        _aiSearchState.value = null
    }

    // --- Single-Family In vs Out Entries Comparison ---

    fun selectSingleFamilyForCompare(familyDocId: String) {
        val switchedFamily = _selectedSingleFamilyId.value != familyDocId
        _selectedSingleFamilyId.value = familyDocId
        if (switchedFamily) {
            singleFamilyAiJob?.cancel()
            singleFamilyChatJob?.cancel()
            _singleFamilyAiError.value = null
            _singleFamilyAiLoading.value = false
            _singleFamilyChatMessages.value = emptyList()
            _singleFamilyChatError.value = null
            _singleFamilyChatLoading.value = false
        }
        val data = (dashboardState.value as? UiState.Success)?.data ?: return
        val family = data.families.firstOrNull { it.id == familyDocId } ?: return
        val localResult = aiRepository.compareWithinSingleFamilyLocal(
            family = family,
            activities = data.activities,
            events = data.events,
            language = _appLanguage.value
        )
        _singleFamilyComparisonState.value = UiState.Success(localResult)
    }

    fun runSingleFamilyOnlineAiAnalysis() {
        val data = (dashboardState.value as? UiState.Success)?.data
        if (data == null) {
            _singleFamilyAiError.value = "Your offline ledger data is still loading. Please try again."
            return
        }
        val targetId = _selectedSingleFamilyId.value ?: data.families.firstOrNull()?.id
        val family = data.families.firstOrNull { it.id == targetId }
        if (family == null) {
            _singleFamilyAiError.value = "Please select a family to compare In and Out entries."
            return
        }
        _selectedSingleFamilyId.value = family.id
        if (_singleFamilyComparisonState.value !is UiState.Success) {
            _singleFamilyComparisonState.value = UiState.Success(
                aiRepository.compareWithinSingleFamilyLocal(
                    family = family,
                    activities = data.activities,
                    events = data.events,
                    language = _appLanguage.value
                )
            )
        }
        singleFamilyAiJob?.cancel()
        singleFamilyAiJob = viewModelScope.launch {
            _singleFamilyAiLoading.value = true
            _singleFamilyAiError.value = null
            try {
                val result = aiRepository.analyzeWithinSingleFamilyOnline(
                    family = family,
                    activities = data.activities,
                    events = data.events
                )
                if (_selectedSingleFamilyId.value == family.id) {
                    result.onSuccess { aiComparison ->
                        _singleFamilyComparisonState.value = UiState.Success(aiComparison)
                    }.onFailure { err ->
                        _singleFamilyAiError.value = err.localizedMessage ?: "Online AI comparison failed."
                    }
                }
            } finally {
                _singleFamilyAiLoading.value = false
            }
        }
    }

    fun clearSingleFamilyComparison() {
        singleFamilyAiJob?.cancel()
        singleFamilyChatJob?.cancel()
        _singleFamilyComparisonState.value = null
        _singleFamilyAiLoading.value = false
        _singleFamilyAiError.value = null
        _singleFamilyChatMessages.value = emptyList()
        _singleFamilyChatLoading.value = false
        _singleFamilyChatError.value = null
    }

    fun sendSingleFamilyChatQuestion(question: String, useOnlineAi: Boolean = true) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return
        val comparison = (_singleFamilyComparisonState.value as? UiState.Success)?.data ?: return

        val previousHistory = _singleFamilyChatMessages.value
        val alreadyRecordedUser = previousHistory.lastOrNull()?.let {
            it.isUser && it.text == cleanQuestion
        } == true

        val updatedWithUser = if (alreadyRecordedUser) {
            previousHistory
        } else {
            previousHistory + AiFollowUpChatMessage(isUser = true, text = cleanQuestion, isOnlineAi = useOnlineAi)
        }
        _singleFamilyChatMessages.value = updatedWithUser
        _singleFamilyChatError.value = null

        if (!useOnlineAi) {
            val offlineReply = aiRepository.answerSingleFamilyFollowUpOffline(cleanQuestion, comparison)
            _singleFamilyChatMessages.value = updatedWithUser + AiFollowUpChatMessage(
                isUser = false,
                text = offlineReply,
                isOnlineAi = false
            )
            return
        }

        val contextSnapshot = aiRepository.buildSingleFamilyChatContext(comparison)
        singleFamilyChatJob?.cancel()
        singleFamilyChatJob = viewModelScope.launch {
            _singleFamilyChatLoading.value = true
            try {
                val result = aiRepository.askComparisonFollowUpOnline(
                    question = cleanQuestion,
                    comparisonContext = contextSnapshot,
                    history = previousHistory
                )
                result.onSuccess { reply ->
                    _singleFamilyChatMessages.value = _singleFamilyChatMessages.value + AiFollowUpChatMessage(
                        isUser = false,
                        text = reply,
                        isOnlineAi = true
                    )
                }.onFailure { err ->
                    _singleFamilyChatError.value = err.localizedMessage ?: "Follow-up AI chat failed."
                }
            } finally {
                _singleFamilyChatLoading.value = false
            }
        }
    }

    fun clearSingleFamilyChat() {
        singleFamilyChatJob?.cancel()
        _singleFamilyChatMessages.value = emptyList()
        _singleFamilyChatLoading.value = false
        _singleFamilyChatError.value = null
    }

    fun toggleFamilyForComparison(familyDocId: String) {
        val current = _selectedCompareFamilyIds.value
        _selectedCompareFamilyIds.value = if (familyDocId in current) {
            current - familyDocId
        } else {
            current + familyDocId
        }
    }

    fun selectTopFamiliesForComparison(limit: Int = 3) {
        val data = (dashboardState.value as? UiState.Success)?.data ?: return
        val topIds = data.families
            .sortedByDescending { fam ->
                data.activities.count { FamilyIdentityMatcher.activityBelongsToFamily(it, fam) }
            }
            .take(limit)
            .map { it.id }
            .toSet()
        _selectedCompareFamilyIds.value = topIds
    }

    fun runAiBalanceComparison(familyIdsOverride: Set<String>? = null) {
        val data = (dashboardState.value as? UiState.Success)?.data
        if (data == null) {
            _aiComparisonState.value = UiState.Error("Your offline ledger data is still loading. Please try again.")
            return
        }
        val targetIds = familyIdsOverride ?: _selectedCompareFamilyIds.value
        if (familyIdsOverride != null) {
            _selectedCompareFamilyIds.value = familyIdsOverride
        }
        val selected = data.families.filter { it.id in targetIds }
        if (selected.size < 2) {
            _aiComparisonState.value = UiState.Error("Please select at least 2 families to compare In and Out balances.")
            return
        }
        _multiFamilyAiError.value = null
        _multiFamilyAiLoading.value = false
        _multiFamilyChatMessages.value = emptyList()
        _multiFamilyChatError.value = null
        val result = aiRepository.compareFamilyBalances(
            selectedFamilies = selected,
            activities = data.activities,
            events = data.events
        )
        _aiComparisonState.value = result.fold(
            onSuccess = { UiState.Success(it) },
            onFailure = { UiState.Error(it.localizedMessage ?: "Balance comparison failed.") }
        )
    }

    fun runMultiFamilyOnlineAiAnalysis() {
        val data = (dashboardState.value as? UiState.Success)?.data
        if (data == null) {
            _multiFamilyAiError.value = "Your offline ledger data is still loading. Please try again."
            return
        }
        val selected = data.families.filter { it.id in _selectedCompareFamilyIds.value }
        if (selected.size < 2) {
            _multiFamilyAiError.value = "Please select at least 2 families to compare In and Out balances."
            return
        }
        if (_aiComparisonState.value !is UiState.Success) {
            val local = aiRepository.compareFamilyBalances(selected, data.activities, data.events)
            local.onSuccess { _aiComparisonState.value = UiState.Success(it) }
        }
        multiFamilyAiJob?.cancel()
        multiFamilyAiJob = viewModelScope.launch {
            _multiFamilyAiLoading.value = true
            _multiFamilyAiError.value = null
            try {
                val result = aiRepository.analyzeMultiFamilyOnline(
                    selectedFamilies = selected,
                    activities = data.activities,
                    events = data.events
                )
                result.onSuccess { aiComp ->
                    _aiComparisonState.value = UiState.Success(aiComp)
                }.onFailure { err ->
                    _multiFamilyAiError.value = err.localizedMessage ?: "Online AI comparison failed."
                }
            } finally {
                _multiFamilyAiLoading.value = false
            }
        }
    }

    fun clearAiComparison() {
        multiFamilyAiJob?.cancel()
        multiFamilyChatJob?.cancel()
        _aiComparisonState.value = null
        _multiFamilyAiLoading.value = false
        _multiFamilyAiError.value = null
        _multiFamilyChatMessages.value = emptyList()
        _multiFamilyChatLoading.value = false
        _multiFamilyChatError.value = null
    }

    fun sendMultiFamilyChatQuestion(question: String, useOnlineAi: Boolean = true) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return
        val comparison = (_aiComparisonState.value as? UiState.Success)?.data ?: return
        val activities = (dashboardState.value as? UiState.Success)?.data?.activities ?: emptyList()

        val previousHistory = _multiFamilyChatMessages.value
        val alreadyRecordedUser = previousHistory.lastOrNull()?.let {
            it.isUser && it.text == cleanQuestion
        } == true

        val updatedWithUser = if (alreadyRecordedUser) {
            previousHistory
        } else {
            previousHistory + AiFollowUpChatMessage(isUser = true, text = cleanQuestion, isOnlineAi = useOnlineAi)
        }
        _multiFamilyChatMessages.value = updatedWithUser
        _multiFamilyChatError.value = null

        if (!useOnlineAi) {
            val offlineReply = aiRepository.answerMultiFamilyFollowUpOffline(cleanQuestion, comparison)
            _multiFamilyChatMessages.value = updatedWithUser + AiFollowUpChatMessage(
                isUser = false,
                text = offlineReply,
                isOnlineAi = false
            )
            return
        }

        val contextSnapshot = aiRepository.buildMultiFamilyChatContext(comparison, activities)
        multiFamilyChatJob?.cancel()
        multiFamilyChatJob = viewModelScope.launch {
            _multiFamilyChatLoading.value = true
            try {
                val result = aiRepository.askComparisonFollowUpOnline(
                    question = cleanQuestion,
                    comparisonContext = contextSnapshot,
                    history = previousHistory
                )
                result.onSuccess { reply ->
                    _multiFamilyChatMessages.value = _multiFamilyChatMessages.value + AiFollowUpChatMessage(
                        isUser = false,
                        text = reply,
                        isOnlineAi = true
                    )
                }.onFailure { err ->
                    _multiFamilyChatError.value = err.localizedMessage ?: "Follow-up AI chat failed."
                }
            } finally {
                _multiFamilyChatLoading.value = false
            }
        }
    }

    fun clearMultiFamilyChat() {
        multiFamilyChatJob?.cancel()
        _multiFamilyChatMessages.value = emptyList()
        _multiFamilyChatLoading.value = false
        _multiFamilyChatError.value = null
    }

    // --- Offline Local File Backup & Restore ---

    fun exportOfflineBackupToUri(context: Context, uri: Uri) {
        val currentData = (dashboardState.value as? UiState.Success)?.data ?: return
        val duesSnapshot = DuesStorage.getCurrentSnapshot(context.applicationContext)
        val notesSnapshot = NotesStorage.getCurrentSnapshot(context.applicationContext)
        viewModelScope.launch {
            _localBackupStatus.value = _localBackupStatus.value.copy(isBusy = true, statusMessage = null)
            val result = LocalBackupManager.exportBackupToUri(
                context = context,
                uri = uri,
                categories = currentData.categories,
                families = currentData.families,
                activities = currentData.activities,
                events = currentData.events,
                dueAccounts = duesSnapshot.accounts,
                dueTransactions = duesSnapshot.transactions,
                notes = notesSnapshot.notes
            )
            result.onSuccess { exportedAt ->
                _localBackupStatus.value = _localBackupStatus.value.copy(
                    isBusy = false,
                    lastBackupMillis = exportedAt,
                    lastFileName = LocalBackupManager.DEFAULT_BACKUP_FILE_NAME,
                    statusMessage = _appLanguage.value.pick(
                        en = "Excel backup (.xlsx) saved to device",
                        ur = "ایکسل بیک اپ (.xlsx) موبائل میں محفوظ ہو گیا",
                        hi = "एक्सेल बैकअप (.xlsx) डिवाइस में सेव हो गया"
                    )
                )
                _actionMessage.value = _appLanguage.value.pick(
                    en = "Excel backup saved successfully to your device.",
                    ur = "ایکسل بیک اپ کامیابی سے محفوظ ہو گیا",
                    hi = "एक्सेल बैकअप सफलतापूर्वक डिवाइस में सेव हो गया।"
                )
            }.onFailure { err ->
                _localBackupStatus.value = _localBackupStatus.value.copy(
                    isBusy = false,
                    statusMessage = err.localizedMessage ?: "Failed to export Excel backup"
                )
                _actionMessage.value = err.localizedMessage ?: "Failed to save Excel backup file."
            }
        }
    }

    fun importOfflineBackupFromUri(context: Context, uri: Uri) {
        val currentData = (dashboardState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _localBackupStatus.value = _localBackupStatus.value.copy(isBusy = true, statusMessage = null)
            val readRes = LocalBackupManager.importBackupFromUri(context, uri)
            readRes.onSuccess { payload ->
                val restoreRes = repository.restoreFromLocalBackup(
                    payload = payload,
                    existingCategories = currentData.categories,
                    existingFamilies = currentData.families,
                    existingActivities = currentData.activities,
                    existingEvents = currentData.events
                )
                restoreRes.onSuccess { ledgerCount ->
                    var duesAddedCount = 0
                    if (payload.dueAccounts.isNotEmpty() || payload.dueTransactions.isNotEmpty()) {
                        val before = DuesStorage.getCurrentSnapshot(context.applicationContext)
                        DuesStorage.mergeCloudRecords(
                            context = context.applicationContext,
                            cloudAccounts = payload.dueAccounts,
                            cloudTransactions = payload.dueTransactions,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                        val after = DuesStorage.getCurrentSnapshot(context.applicationContext)
                        duesAddedCount = ((after.accounts.size - before.accounts.size) +
                            (after.transactions.size - before.transactions.size)).coerceAtLeast(0)
                    }
                    var notesAddedCount = 0
                    if (payload.notes.isNotEmpty()) {
                        val noteIds = payload.notes.flatMap { listOf(it.id, CloudSyncMappers.toFirestoreDocId(it.id)) }
                        NotesStorage.clearPendingCloudDeletions(noteIds)
                        notesAddedCount = NotesStorage.mergeCloudRecords(
                            context = context.applicationContext,
                            cloudNotes = payload.notes,
                            idNormalizer = CloudSyncMappers::toFirestoreDocId
                        )
                    }
                    if ((duesAddedCount > 0 || notesAddedCount > 0 || ledgerCount > 0) && shouldAutoSyncToCloud()) {
                        syncNow(context.applicationContext)
                    }
                    val totalRestored = ledgerCount + duesAddedCount + notesAddedCount
                    _localBackupStatus.value = _localBackupStatus.value.copy(
                        isBusy = false,
                        statusMessage = _appLanguage.value.pick(
                            en = "$totalRestored offline records restored",
                            ur = "$totalRestored ریکارڈز بحال ہو گئے",
                            hi = "$totalRestored ऑफ़लाइन रिकॉर्ड रीस्टोर हुए"
                        )
                    )
                    _actionMessage.value = if (totalRestored > 0) {
                        _appLanguage.value.pick(
                            en = "$totalRestored records imported into your offline database.",
                            ur = "$totalRestored ریکارڈز آپ کے آف لائن ڈیٹا بیس میں شامل ہو گئے",
                            hi = "$totalRestored रिकॉर्ड आपके ऑफ़लाइन डेटाबेस में जुड़ गए।"
                        )
                    } else {
                        _appLanguage.value.pick(
                            en = "All records from this backup are already stored on your device.",
                            ur = "اس بیک اپ کے تمام ریکارڈز پہلے سے محفوظ ہیں",
                            hi = "इस बैकअप के सभी रिकॉर्ड पहले से आपके डिवाइस में मौजूद हैं।"
                        )
                    }
                }.onFailure { err ->
                    _localBackupStatus.value = _localBackupStatus.value.copy(isBusy = false)
                    _actionMessage.value = err.localizedMessage ?: "Failed to restore backup records."
                }
            }.onFailure { err ->
                _localBackupStatus.value = _localBackupStatus.value.copy(isBusy = false)
                _actionMessage.value = err.localizedMessage ?: "Invalid backup file."
            }
        }
    }

    // --- Categories, Activities, Quick Neondra & Families ---

    fun seedDefaultCategoriesIfEmpty() {
        val currentCats = (dashboardState.value as? UiState.Success)?.data?.categories ?: return
        viewModelScope.launch {
            repository.seedDefaultCategoriesIfEmpty(currentCats)
        }
    }

    fun saveCategory(
        @Suppress("UNUSED_PARAMETER") context: Context,
        category: ActivityCategory,
        previousName: String?,
        onSaved: (ActivityCategory) -> Unit = {}
    ) {
        val currentActivities = (dashboardState.value as? UiState.Success)?.data?.activities ?: emptyList()
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveCategoryAndSyncActivities(
                category = category,
                previousName = previousName,
                existingActivities = currentActivities
            )
            _isSaving.value = false
            result.onSuccess { saved ->
                launchAutoSyncBlock { it.upsertCategory(saved) }
                _actionMessage.value = "Event type saved offline."
                onSaved(saved)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save event type."
            }
        }
    }

    fun deleteCategory(@Suppress("UNUSED_PARAMETER") context: Context, categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
                .onSuccess {
                    launchAutoSyncBlock { it.deleteCategory(categoryId) }
                    _actionMessage.value = "Event type deleted."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete event type."
                }
        }
    }

    fun saveQuickNeondra(
        @Suppress("UNUSED_PARAMETER") context: Context,
        name: String,
        fatherName: String,
        address: String,
        eventType: String,
        eventDetail: String,
        amount: Long,
        direction: ActivityDirection,
        eventDateMillis: Long = System.currentTimeMillis(),
        onSaved: (ActivityRecord) -> Unit = {}
    ) {
        val currentData = (dashboardState.value as? UiState.Success)?.data
        val existingFamilies = currentData?.families ?: emptyList()
        val existingActivities = currentData?.activities ?: emptyList()
        val matchedBeforeSave = FamilyIdentityMatcher.findMatchingFamily(
            families = existingFamilies,
            name = name,
            fatherName = fatherName,
            address = address
        )

        val record = ActivityRecord(
            name = name.trim(),
            fatherName = fatherName.trim(),
            address = address.trim(),
            eventType = eventType.trim().ifEmpty { "شادی" },
            eventDetail = eventDetail.trim(),
            eventDateMillis = eventDateMillis,
            direction = direction.wireValue,
            neondraAmount = amount
        )

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveActivityAndSyncFamily(
                record = record,
                existingFamilies = existingFamilies,
                existingActivities = existingActivities
            )
            _isSaving.value = false
            result.onSuccess { saved ->
                launchAutoSyncBlock { repo ->
                    repo.upsertActivity(saved)
                    val linkedFamily = (dashboardState.value as? UiState.Success)?.data?.families
                        ?.firstOrNull { it.id == saved.familyDocId }
                    if (linkedFamily != null) {
                        repo.upsertFamily(linkedFamily)
                    }
                }
                _actionMessage.value = if (matchedBeforeSave != null) {
                    _appLanguage.value.pick(
                        en = "Neondra saved & linked to Family FN ${saved.familyId}.",
                        ur = "نیوندرا محفوظ ہو گیا اور فیملی FN ${saved.familyId} سے منسلک ہو گیا۔",
                        hi = "न्योंद्रा सेव हुआ और परिवार FN ${saved.familyId} से जुड़ गया।"
                    )
                } else {
                    _appLanguage.value.pick(
                        en = "Neondra saved & created new Family FN ${saved.familyId}.",
                        ur = "نیوندرا محفوظ ہو گیا اور نئی فیملی FN ${saved.familyId} بن گئی۔",
                        hi = "न्योंद्रा सेव हुआ और नया परिवार FN ${saved.familyId} बन गया।"
                    )
                }
                onSaved(saved)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: _appLanguage.value.pick(
                    en = "Failed to save Neondra entry.",
                    ur = "نیوندرا اینٹری محفوظ نہیں ہو سکی۔",
                    hi = "न्योंद्रा एंट्री सेव नहीं हो सकी।"
                )
            }
        }
    }

    fun saveActivity(
        context: Context,
        record: ActivityRecord,
        onSaved: (ActivityRecord) -> Unit = {}
    ) {
        val currentData = (dashboardState.value as? UiState.Success)?.data
        val existingFamilies = currentData?.families ?: emptyList()
        val existingActivities = currentData?.activities ?: emptyList()

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveActivityAndSyncFamily(
                record = record,
                existingFamilies = existingFamilies,
                existingActivities = existingActivities
            )
            _isSaving.value = false
            result.onSuccess { saved ->
                if (saved.reminderEnabled) {
                    ReminderScheduler.scheduleReminder(context.applicationContext, saved)
                } else {
                    ReminderScheduler.cancelReminder(context.applicationContext, saved.id)
                }
                launchAutoSyncBlock { repo ->
                    repo.upsertActivity(saved)
                    val linkedFamily = (dashboardState.value as? UiState.Success)?.data?.families
                        ?.firstOrNull { it.id == saved.familyDocId }
                    if (linkedFamily != null) {
                        repo.upsertFamily(linkedFamily)
                    }
                }
                _actionMessage.value = "Entry saved offline to Family FN ${saved.familyId}."
                onSaved(saved)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save entry."
            }
        }
    }

    fun saveFamily(
        @Suppress("UNUSED_PARAMETER") context: Context,
        profile: FamilyProfile,
        onSaved: () -> Unit = {}
    ) {
        val currentData = (dashboardState.value as? UiState.Success)?.data
        val existingFamilies = currentData?.families ?: emptyList()
        val existingActivities = currentData?.activities ?: emptyList()

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveFamilyAndSyncActivities(
                profile = profile,
                existingFamilies = existingFamilies,
                existingActivities = existingActivities
            )
            _isSaving.value = false
            result.onSuccess { saved ->
                launchAutoSyncBlock { it.upsertFamily(saved) }
                _actionMessage.value = "Family FN ${saved.familyId} and linked entries updated offline."
                onSaved()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save family."
            }
        }
    }

    fun toggleReminder(
        context: Context,
        record: ActivityRecord,
        enabled: Boolean,
        minutesBefore: Long = record.reminderMinutesBefore.takeIf { it > 0 } ?: 1440L
    ) {
        val computedReminderAt = if (enabled) {
            val offsetMillis = minutesBefore * 60_000L
            (record.eventDateMillis - offsetMillis).coerceAtLeast(System.currentTimeMillis() + 60_000L)
        } else {
            0L
        }
        viewModelScope.launch {
            val result = repository.toggleReminder(
                activityId = record.id,
                enabled = enabled,
                reminderAtMillis = computedReminderAt,
                minutesBefore = if (enabled) minutesBefore else 0L
            )
            result.onSuccess {
                val updated = record.copy(
                    reminderEnabled = enabled,
                    reminderAtMillis = computedReminderAt,
                    reminderMinutesBefore = if (enabled) minutesBefore else 0L,
                    updatedAtMillis = System.currentTimeMillis()
                )
                launchAutoSyncBlock { it.upsertActivity(updated) }
                if (enabled) {
                    ReminderScheduler.scheduleReminder(context.applicationContext, updated)
                    _actionMessage.value = "Reminder enabled."
                } else {
                    ReminderScheduler.cancelReminder(context.applicationContext, record.id)
                    _actionMessage.value = "Reminder turned off."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update reminder."
            }
        }
    }

    fun markCalendarSynced(@Suppress("UNUSED_PARAMETER") context: Context, recordId: String) {
        viewModelScope.launch {
            repository.markCalendarSynced(recordId, true)
                .onSuccess {
                    val updated = (dashboardState.value as? UiState.Success)?.data?.activities
                        ?.firstOrNull { it.id == recordId }
                        ?.copy(calendarSynced = true, updatedAtMillis = System.currentTimeMillis())
                    if (updated != null) {
                        launchAutoSyncBlock { it.upsertActivity(updated) }
                    }
                    _actionMessage.value = "Entry synced with device calendar."
                }
        }
    }

    fun deleteActivity(context: Context, activityId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val targetAct = (dashboardState.value as? UiState.Success)?.data?.activities
                ?.firstOrNull { it.id == activityId }
            _isSaving.value = true
            val result = repository.deleteActivity(activityId)
            _isSaving.value = false
            result.onSuccess {
                if (targetAct != null) {
                    val trashed = TrashedItem(
                        itemType = TrashedItemType.ACTIVITY,
                        title = "${targetAct.name} • ${targetAct.eventType}",
                        subtitle = "${targetAct.eventDetail.ifBlank { targetAct.address }} • ${targetAct.totalAmount}",
                        activities = listOf(targetAct)
                    )
                    _trashItems.value = TrashStorage.addItem(context, trashed)
                    _lastUndoTrashId.value = trashed.trashId
                }
                ReminderScheduler.cancelReminder(context.applicationContext, activityId)
                launchAutoSyncBlock { it.deleteActivity(activityId) }
                _actionMessage.value = "Entry moved to Trash."
                onDeleted()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to delete entry."
            }
        }
    }

    fun deleteFamily(context: Context, familyDocId: String) {
        viewModelScope.launch {
            val targetFam = (dashboardState.value as? UiState.Success)?.data?.families
                ?.firstOrNull { it.id == familyDocId }
            repository.deleteFamily(familyDocId)
                .onSuccess {
                    if (targetFam != null) {
                        val trashed = TrashedItem(
                            itemType = TrashedItemType.FAMILY,
                            title = "FN ${targetFam.familyId} • ${targetFam.name}",
                            subtitle = listOf(targetFam.fatherName, targetFam.address)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            families = listOf(targetFam)
                        )
                        _trashItems.value = TrashStorage.addItem(context, trashed)
                        _lastUndoTrashId.value = trashed.trashId
                    }
                    launchAutoSyncBlock { it.deleteFamily(familyDocId) }
                    _actionMessage.value = "Family moved to Trash."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete family."
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        authObserveJob?.cancel()
        stopCloudAutoSyncListener()
    }

    private companion object {
        const val TAG = "LedgerViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
