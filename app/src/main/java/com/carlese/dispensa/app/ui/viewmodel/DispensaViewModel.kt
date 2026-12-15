package com.carlese.dispensa.app.ui.viewmodel

import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carlese.dispensa.app.data.AppearanceRepository
import com.carlese.dispensa.app.data.backup.RecoveryBackupManager
import com.carlese.dispensa.app.data.backup.RecoverySyncOutcome
import com.carlese.dispensa.app.data.model.ExpirationStatus
import com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion
import com.carlese.dispensa.app.data.model.House
import com.carlese.dispensa.app.data.model.HouseMember
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.PlannedMeal
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.data.model.ShoppingList
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.data.model.UserProfile
import com.carlese.dispensa.app.data.notifications.MemberNotifications
import com.carlese.dispensa.app.data.recipeimport.ImportedRecipe
import com.carlese.dispensa.app.data.recipeimport.RecipeImportException
import com.carlese.dispensa.app.data.recipeimport.RecipeUrlImporter
import com.carlese.dispensa.app.data.remote.OpenFoodFactsClient
import com.carlese.dispensa.app.data.remote.ScannedProductLookup
import com.carlese.dispensa.app.data.repository.DispensaRepository
import com.carlese.dispensa.app.data.repository.FrequentProductsStore
import com.carlese.dispensa.app.data.repository.RecipeAiRepository
import com.carlese.dispensa.app.util.DateUtils
import com.carlese.dispensa.app.util.IngredientMatcher
import com.carlese.dispensa.app.util.Units
import com.carlese.dispensa.app.util.withCapitalInitial
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import com.carlese.dispensa.app.R
import com.carlese.dispensa.app.data.security.HouseKeyUnavailableException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiRecipesUiState {
    data object Idle : AiRecipesUiState
    data object Loading : AiRecipesUiState
    data class Success(val recipes: List<GeneratedRecipeSuggestion>) : AiRecipesUiState
    data class Error(val message: String) : AiRecipesUiState
}

sealed interface BarcodeLookupUiState {
    data object Idle : BarcodeLookupUiState
    data object Loading : BarcodeLookupUiState
    data class Ready(val lookup: ScannedProductLookup) : BarcodeLookupUiState
}

sealed interface RecipeImportUiState {
    data object Idle : RecipeImportUiState
    data class Loading(val url: String) : RecipeImportUiState
    data class Ready(val recipe: ImportedRecipe) : RecipeImportUiState
    data class Error(val message: String) : RecipeImportUiState
}

data class SmartShoppingSuggestion(
    val sourceItemId: String,
    val name: String,
    val unit: String,
    val category: String,
    val spaceId: String,
    val reasonLabel: String,
    val reasonCode: String
)

sealed interface PendingUndo {
    data class Pantry(val house: House, val item: PantryItem) : PendingUndo
    data class Shopping(val house: House, val item: ShoppingItem) : PendingUndo
    data class Recipe(
        val house: House,
        val recipe: SavedRecipe,
        val shoppingItemIds: List<String> = emptyList()
    ) : PendingUndo
    data class Space(
        val house: House,
        val space: StorageSpace,
        val targetSpaceId: String?,
        val itemIds: List<String>
    ) : PendingUndo
}

data class PendingDeleteEvent(val id: Long, val pending: PendingUndo)

data class HouseDashboardData(
    val houses: List<House>,
    val activeHouse: House?,
    val spaces: List<StorageSpace>,
    val items: List<PantryItem>,
    val shoppingItems: List<ShoppingItem>,
    val shoppingLists: List<ShoppingList> = emptyList(),
    val members: List<HouseMember>,
    val savedRecipes: List<SavedRecipe>,
    val plannedMeals: List<PlannedMeal> = emptyList(),
    val smartSuggestions: List<SmartShoppingSuggestion>
)

private data class HouseCoreData(
    val spaces: List<StorageSpace>,
    val items: List<PantryItem>,
    val shoppingItems: List<ShoppingItem>,
    val members: List<HouseMember>,
    val recipes: List<SavedRecipe>
)

@OptIn(ExperimentalCoroutinesApi::class)
class DispensaViewModel(
    private val repository: DispensaRepository,
    private val aiRepository: RecipeAiRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val appContext: android.content.Context? = null,
    private val recoveryBackup: RecoveryBackupManager? = null
) : ViewModel() {

    private val _selectedHouseIdOverride = MutableStateFlow<String?>(null)
    val selectedHouseIdOverride: StateFlow<String?> = _selectedHouseIdOverride.asStateFlow()
    private val _retryTrigger = MutableStateFlow(0)
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val recipeUrlImporter = RecipeUrlImporter()
    private val _recipeImportState = MutableStateFlow<RecipeImportUiState>(RecipeImportUiState.Idle)
    val recipeImportState: StateFlow<RecipeImportUiState> = _recipeImportState.asStateFlow()

    fun resetRecipeImport() {
        _recipeImportState.value = RecipeImportUiState.Idle
    }

    fun importRecipeFromUrl(url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            _recipeImportState.value = RecipeImportUiState.Error("Inserisci un link.")
            return
        }
        if (_recipeImportState.value is RecipeImportUiState.Loading) return
        _recipeImportState.value = RecipeImportUiState.Loading(cleanUrl)
        viewModelScope.launch {
            try {
                val language = appContext?.let {
                    AppearanceRepository.getInstance(it).settings.value.language
                } ?: com.carlese.dispensa.app.data.AppLanguage.IT
                var imported = recipeUrlImporter.importRecipe(cleanUrl, language)
                if (
                    imported.sourceLanguage.isNotBlank() &&
                    imported.sourceLanguage != language.code &&
                    imported.ingredients.isNotEmpty()
                ) {
                    val translation = aiRepository.translateImportedRecipe(
                        title = imported.title,
                        description = imported.description,
                        ingredients = imported.ingredients,
                        steps = imported.steps,
                        targetLanguage = language
                    )
                    if (translation != null) {
                        imported = imported.copy(
                            title = translation.title,
                            description = translation.description,
                            ingredients = translation.ingredients,
                            steps = translation.steps,
                            originalTitle = imported.title,
                            originalDescription = imported.description,
                            originalIngredients = imported.ingredients,
                            originalSteps = imported.steps
                        )
                    }
                }
                _recipeImportState.value = RecipeImportUiState.Ready(imported)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecipeImportException) {
                _recipeImportState.value = RecipeImportUiState.Error(
                    e.localizedMessage ?: "Impossibile leggere la ricetta."
                )
            } catch (e: Exception) {
                _recipeImportState.value = RecipeImportUiState.Error(
                    e.localizedMessage ?: "Impossibile importare la ricetta."
                )
            }
        }
    }

    private var deleteEventSequence = 0L
    private val _pendingUndo = MutableStateFlow<PendingDeleteEvent?>(null)
    val pendingUndo: StateFlow<PendingDeleteEvent?> = _pendingUndo.asStateFlow()

    private val _hiddenItemIds = MutableStateFlow<Set<String>>(emptySet())
    private val _hiddenRecipeIds = MutableStateFlow<Set<String>>(emptySet())
    private val _hiddenSpaceIds = MutableStateFlow<Set<String>>(emptySet())

    private fun msg(id: Int, vararg args: Any): String =
        appContext?.getString(id, *args).orEmpty()

    private fun deleteErrorMessage(error: Throwable, fallback: Int): String {
        val permissionDenied = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .any { it.code == FirebaseFirestoreException.Code.PERMISSION_DENIED }
        return if (permissionDenied) {
            msg(R.string.msg_permission_denied)
        } else {
            error.localizedMessage ?: msg(fallback)
        }
    }

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _keyUnavailableHouse = MutableStateFlow<House?>(null)
    val keyUnavailableHouse: StateFlow<House?> = _keyUnavailableHouse.asStateFlow()

    private val _driveConsentIntent = MutableStateFlow<PendingIntent?>(null)
    val driveConsentIntent: StateFlow<PendingIntent?> = _driveConsentIntent.asStateFlow()

    private var lastBackupSignature: String? = null
    private var driveConsentPrompted = false
    private var driveConsentDenied = false
    private var recoveryBootstrapRunning = false

    private val _aiRecipesState = MutableStateFlow<AiRecipesUiState>(AiRecipesUiState.Idle)
    val aiRecipesState: StateFlow<AiRecipesUiState> = _aiRecipesState.asStateFlow()

    private val _replacingRecipeIndex = MutableStateFlow<Int?>(null)
    val replacingRecipeIndex: StateFlow<Int?> = _replacingRecipeIndex.asStateFlow()

    private val _barcodeLookupState = MutableStateFlow<BarcodeLookupUiState>(BarcodeLookupUiState.Idle)
    val barcodeLookupState: StateFlow<BarcodeLookupUiState> = _barcodeLookupState.asStateFlow()

    private var lastSyncedKey: String? = null
    private var latestSavedRecipes: List<SavedRecipe> = emptyList()
    private var latestItems: List<PantryItem> = emptyList()
    private var latestShopping: List<ShoppingItem> = emptyList()
    private var latestHouses: List<House> = emptyList()
    private val _activeHouse = MutableStateFlow<House?>(null)
    private val _homeNavigationEvent = MutableStateFlow(0)
    val homeNavigationEvent: StateFlow<Int> = _homeNavigationEvent.asStateFlow()
    private var knownMemberHouseId: String? = null
    private var knownMemberUids: Set<String> = emptySet()

    private val userProfileFlow: Flow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapOrThrow(error)
            emit(null)
        }

    private val housesFlow: Flow<List<House>> = repository.observeHouses(currentUserId)

    private val activeHousePairFlow: Flow<Pair<List<House>, House?>> =
        combine(
            housesFlow,
            userProfileFlow,
            _selectedHouseIdOverride
        ) { houses, profile, overrideId ->
            val targetId = overrideId ?: profile?.activeHouseId
            val active = houses.firstOrNull { it.id == targetId } ?: houses.firstOrNull()
            houses to active
        }

    private var currentActiveHouse: House? = null

    private val dashboardFlow: Flow<UiState<HouseDashboardData>> =
        activeHousePairFlow.flatMapLatest { (houses, activeHouse) ->
            currentActiveHouse = activeHouse
            if (activeHouse == null) {
                flowOf<UiState<HouseDashboardData>>(
                    UiState.Success(
                        HouseDashboardData(
                            houses = houses,
                            activeHouse = null,
                            spaces = emptyList(),
                            items = emptyList(),
                            shoppingItems = emptyList(),
                            members = emptyList(),
                            savedRecipes = emptyList(),
                            smartSuggestions = emptyList()
                        )
                    )
                )
            } else {
                val hId = activeHouse.id
                val coreFlow = combine(
                    repository.observeSpaces(hId, currentUserId),
                    repository.observeItems(hId, currentUserId),
                    repository.observeShoppingItems(hId, currentUserId),
                    repository.observeMembers(hId, currentUserId),
                    repository.observeSavedRecipes(hId, currentUserId)
                ) { spaces, items, shopping, members, recipes ->
                    HouseCoreData(spaces, items, shopping, members, recipes)
                }
                val extrasFlow = combine(
                    repository.observePlannedMeals(hId, currentUserId),
                    repository.observeShoppingLists(hId, currentUserId)
                ) { plannedMeals, shoppingLists -> plannedMeals to shoppingLists }
                combine(
                    coreFlow,
                    extrasFlow,
                    _hiddenItemIds,
                    _hiddenRecipeIds,
                    _hiddenSpaceIds
                ) { core, extras, hiddenIds, hiddenRecipeIds, hiddenSpaceIds ->
                    val (plannedMeals, remoteLists) = extras
                    val visibleSpaces = core.spaces.filterNot { it.id in hiddenSpaceIds }
                    val visibleItems = core.items.filterNot {
                        it.id in hiddenIds || it.spaceId in hiddenSpaceIds
                    }
                    val visibleShopping = core.shoppingItems.filterNot { it.id in hiddenIds }
                    val visibleRecipes = core.recipes.filterNot { it.id in hiddenRecipeIds }
                    val suggestions = computeSmartSuggestions(visibleItems, visibleShopping)
                    val lists = buildList {
                        addAll(remoteLists)
                        val hasDefaultItems = visibleShopping.any {
                            it.listId.ifBlank { "default" } == "default"
                        }
                        if (remoteLists.none { it.id == "default" } && (hasDefaultItems || remoteLists.isEmpty())) {
                            add(
                                ShoppingList(
                                    id = "default",
                                    houseId = hId,
                                    name = msg(R.string.shopping_default_list),
                                    sortOrder = (remoteLists.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                                    memberUids = activeHouse.memberUids
                                )
                            )
                        }
                    }.sortedWith(
                        compareBy<ShoppingList> { it.sortOrder }.thenBy { it.name.lowercase() }
                    )
                    UiState.Success(
                        HouseDashboardData(
                            houses = houses,
                            activeHouse = activeHouse,
                            spaces = visibleSpaces,
                            items = visibleItems,
                            shoppingItems = visibleShopping,
                            shoppingLists = lists,
                            members = core.members,
                            savedRecipes = visibleRecipes,
                            plannedMeals = plannedMeals,
                            smartSuggestions = suggestions
                        )
                    ) as UiState<HouseDashboardData>
                }
            }
        }.catch { error ->
            val keyError = generateSequence(error) { it.cause }
                .filterIsInstance<HouseKeyUnavailableException>()
                .firstOrNull()
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && keyError == null && error is CancellationException) throw error
            if (keyError != null) {
                _keyUnavailableHouse.value = currentActiveHouse
            }
            val rootError = firestoreError ?: keyError ?: error
            Log.w(TAG, "Error observing house dashboard", rootError)
            emit(
                UiState.Error(
                    if (keyError != null) {
                        msg(R.string.msg_house_key_unavailable)
                    } else {
                        rootError.localizedMessage ?: "Errore nel caricamento dei dati."
                    }
                )
            )
        }

    val dashboardState: StateFlow<UiState<HouseDashboardData>> =
        _retryTrigger
            .flatMapLatest { dashboardFlow }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserAndDefaultHouse(userDisplayName)
                .onFailure { e ->
                    _feedbackMessage.value = e.localizedMessage ?: msg(R.string.msg_error_house_init)
                }
        }

        // Automatically keep house subcollection memberUids synced when new members join
        viewModelScope.launch {
            housesFlow.collect { houses ->
                repository.prefetchHouseKeys(houses)
            }
        }

        viewModelScope.launch {
            activeHousePairFlow
                .map { it.second }
                .distinctUntilChanged { old, new ->
                    old?.id == new?.id && old?.memberUids?.toSet() == new?.memberUids?.toSet()
                }
                .collect { house ->
                    if (house != null && house.memberUids.size > 1) {
                        val key = "${house.id}:${house.memberUids.sorted().joinToString(",")}"
                        if (lastSyncedKey != key) {
                            lastSyncedKey = key
                            repository.syncHouseMemberUids(house)
                        }
                    }
                }
        }

        // Publish this device key and wrap the house key for every member device.
        viewModelScope.launch {
            activeHousePairFlow
                .map { it.second }
                .distinctUntilChanged { old, new ->
                    old?.id == new?.id && old?.memberUids?.toSet() == new?.memberUids?.toSet()
                }
                .collect { house ->
                    _activeHouse.value = house
                    if (house != null) {
                        repository.ensureHouseSecurity(house)
                    }
                }
        }

        // Periodically re-check device keys so a newly added device gets the house key
        // even when no member list change occurs.
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                _activeHouse.value?.let { repository.ensureHouseSecurity(it) }
            }
        }

        // Restore house keys from the private Google Drive backup (survives reinstalls),
        // then keep the backup updated whenever the accessible house set changes.
        viewModelScope.launch { bootstrapRecovery() }
        viewModelScope.launch {
            dashboardState.collect { state ->
                if (state !is UiState.Success) return@collect
                latestSavedRecipes = state.data.savedRecipes
                latestItems = state.data.items
                latestShopping = state.data.shoppingItems
                latestHouses = state.data.houses
                detectJoinedMembers(state.data)
                val houses = state.data.houses
                if (houses.isEmpty()) return@collect
                val signature = houses.joinToString(",") { it.id }
                if (signature == lastBackupSignature) return@collect
                lastBackupSignature = signature
                when (val outcome = recoveryBackup?.backup(houses)) {
                    is RecoverySyncOutcome.NeedsConsent -> promptDriveConsent(outcome.pendingIntent)
                    is RecoverySyncOutcome.Failed ->
                        Log.w(TAG, "Recovery backup failed: ${outcome.message}")
                    else -> Unit
                }
            }
        }
    }

    private fun detectJoinedMembers(data: HouseDashboardData) {
        val house = data.activeHouse ?: return
        val currentUids = data.members
            .map { it.userId }
            .filter { it.isNotBlank() }
            .toSet()

        // The first complete snapshot of a house is the baseline: existing
        // members must not generate notifications when the app starts.
        if (knownMemberHouseId != house.id) {
            if (currentUids.isEmpty() || currentUserId !in currentUids) return
            knownMemberHouseId = house.id
            knownMemberUids = currentUids
            return
        }
        if (currentUids.isEmpty() || currentUserId !in currentUids) {
            knownMemberUids = currentUids
            return
        }

        val joined = data.members.filter {
            it.userId in (currentUids - knownMemberUids) && it.userId != currentUserId
        }
        knownMemberUids = currentUids
        if (joined.isEmpty()) return

        val names = joined.map { it.displayName.ifBlank { msg(R.string.member_generic) } }
        names.forEach { name ->
            appContext?.let { MemberNotifications.notify(it, name, house.name) }
        }
        _feedbackMessage.value = msg(R.string.msg_member_joined, names.joinToString(", "))
        _homeNavigationEvent.value += 1
    }

    private suspend fun bootstrapRecovery() {
        val manager = recoveryBackup ?: return
        if (recoveryBootstrapRunning) return
        recoveryBootstrapRunning = true
        try {
            when (val outcome = manager.restore()) {
                is RecoverySyncOutcome.Success -> if (outcome.houses > 0) {
                    markSyncedNow()
                    lastBackupSignature = null
                    _retryTrigger.value += 1
                }
                is RecoverySyncOutcome.NeedsConsent -> promptDriveConsent(outcome.pendingIntent)
                is RecoverySyncOutcome.Failed ->
                    Log.w(TAG, "Drive recovery failed: ${outcome.message}")
                RecoverySyncOutcome.NoData -> Unit
            }
        } finally {
            recoveryBootstrapRunning = false
        }
    }

    private fun promptDriveConsent(pendingIntent: PendingIntent) {
        if (driveConsentPrompted || driveConsentDenied) return
        driveConsentPrompted = true
        _driveConsentIntent.value = pendingIntent
    }

    fun completeDriveConsent(data: Intent?) {
        val manager = recoveryBackup ?: return
        viewModelScope.launch {
            val ok = manager.completeConsent(data)
            driveConsentPrompted = true
            if (!ok) {
                driveConsentDenied = true
                return@launch
            }
            lastBackupSignature = null
            bootstrapRecovery()
            _retryTrigger.value += 1
        }
    }

    fun onDriveConsentCancelled() {
        driveConsentDenied = true
        driveConsentPrompted = true
        _driveConsentIntent.value = null
    }

    fun consumeDriveConsent() {
        _driveConsentIntent.value = null
    }

    private fun computeSmartSuggestions(
        items: List<PantryItem>,
        shopping: List<ShoppingItem>
    ): List<SmartShoppingSuggestion> {
        val existingNames = shopping.map { it.name.trim().lowercase() }.toSet()
        val today = DateUtils.todayEpochDay()
        return items.mapNotNull { item ->
            if (item.name.trim().lowercase() in existingNames) return@mapNotNull null
            val status = DateUtils.expirationStatus(item.expirationEpochDay, today)
            val isLowStock = item.minQuantity > 0.0 && item.quantity <= item.minQuantity
            when {
                status == ExpirationStatus.EXPIRED -> SmartShoppingSuggestion(
                    sourceItemId = item.id,
                    name = item.name,
                    unit = item.unit,
                    category = item.category,
                    spaceId = item.spaceId,
                    reasonLabel = "Scaduto",
                    reasonCode = "EXPIRING"
                )
                status == ExpirationStatus.EXPIRING_SOON -> SmartShoppingSuggestion(
                    sourceItemId = item.id,
                    name = item.name,
                    unit = item.unit,
                    category = item.category,
                    spaceId = item.spaceId,
                    reasonLabel = "In scadenza",
                    reasonCode = "EXPIRING"
                )
                isLowStock -> SmartShoppingSuggestion(
                    sourceItemId = item.id,
                    name = item.name,
                    unit = item.unit,
                    category = item.category,
                    spaceId = item.spaceId,
                    reasonLabel = "Scorta bassa",
                    reasonCode = "LOW_STOCK"
                )
                else -> null
            }
        }.take(8)
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun retryDashboard() {
        _retryTrigger.value += 1
    }

    fun retryRestore() {
        viewModelScope.launch {
            bootstrapRecovery()
            _retryTrigger.value += 1
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _isActionBusy.value = true
            var success = true
            val house = _activeHouse.value
            if (house != null) {
                success = runCatching { repository.ensureHouseSecurity(house) }.isSuccess
                val membersSynced = repository.syncHouseMemberUids(house)
                success = success && membersSynced.isSuccess
            }
            recoveryBackup?.let { manager ->
                val housesToBackup = latestHouses.ifEmpty { listOfNotNull(house) }
                if (housesToBackup.isNotEmpty()) {
                    when (val outcome = manager.backup(housesToBackup)) {
                        is RecoverySyncOutcome.NeedsConsent -> promptDriveConsent(outcome.pendingIntent)
                        is RecoverySyncOutcome.Failed ->
                            Log.w(TAG, "Drive sync failed: ${outcome.message}")
                        else -> Unit
                    }
                }
            }
            _retryTrigger.value += 1
            if (success) markSyncedNow()
            _feedbackMessage.value = msg(
                if (success) R.string.msg_synced else R.string.msg_error_sync
            )
            _isActionBusy.value = false
        }
    }

    /** Keeps the same "Last sync" indicator shown by Simple Proxy. */
    private fun markSyncedNow() {
        val context = appContext ?: return
        val now = java.text.SimpleDateFormat(
            "HH:mm",
            java.util.Locale.getDefault()
        ).format(java.util.Date())
        com.carlese.dispensa.app.data.AppearanceRepository.getInstance(context)
            .update { it.copy(lastSyncTime = now) }
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    // --- HOUSE & SHARING ACTIONS ---

    fun selectHouse(houseId: String) {
        _selectedHouseIdOverride.value = houseId
        viewModelScope.launch {
            repository.setActiveHouse(houseId)
        }
    }

    fun renameMember(house: House, member: HouseMember, newName: String) {
        viewModelScope.launch {
            repository.updateMemberDisplayName(
                house.id,
                member.userId,
                newName.trim().withCapitalInitial()
            )
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_member_name_updated) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_member_edit) }
        }
    }

    fun removeMember(house: House, member: HouseMember) {
        viewModelScope.launch {
            repository.removeMemberFromHouse(house.id, member.userId)
                .onSuccess {
                    if (member.userId == currentUserId) {
                        _selectedHouseIdOverride.value = null
                        _retryTrigger.value += 1
                        _feedbackMessage.value = msg(R.string.msg_left_house)
                    } else {
                        _feedbackMessage.value = msg(R.string.msg_member_removed, member.displayName)
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_member_remove) }
        }
    }

    fun createHouse(name: String) {
        val cleanName = name.trim().withCapitalInitial()
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.createNewHouse(cleanName, userDisplayName)
                .onSuccess { newId ->
                    _selectedHouseIdOverride.value = newId
                    _feedbackMessage.value = msg(R.string.msg_house_created, cleanName)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_house_create) }
            _isActionBusy.value = false
        }
    }

    fun renameHouse(house: House, newName: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.renameHouse(
                house.id,
                house.inviteCode,
                newName.trim().withCapitalInitial()
            )
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_house_name_updated) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_rename) }
            _isActionBusy.value = false
        }
    }

    fun deleteHouse(house: House) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.deleteHouse(house.id)
                .onSuccess {
                    _selectedHouseIdOverride.value = null
                    _retryTrigger.value += 1
                    _feedbackMessage.value = msg(R.string.msg_house_deleted, house.name)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_house_delete) }
            _isActionBusy.value = false
        }
    }

    fun joinHouse(inviteCode: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.joinHouseByInviteCode(inviteCode, userDisplayName)
                .onSuccess { joinedId ->
                    _selectedHouseIdOverride.value = joinedId
                    _feedbackMessage.value = msg(R.string.msg_joined_house)
                    _homeNavigationEvent.value += 1
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_invalid_invite)
                }
            _isActionBusy.value = false
        }
    }

    // --- STORAGE SPACES ACTIONS ---

    fun addSpace(house: House, name: String, description: String, iconKey: String, sortOrder: Int) {
        val cleanName = name.trim().withCapitalInitial()
        val cleanDescription = description.trim().withCapitalInitial()
        viewModelScope.launch {
            repository.addStorageSpace(
                house.id,
                house.memberUids,
                cleanName,
                cleanDescription,
                iconKey,
                sortOrder
            )
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_space_added, cleanName) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_space_add) }
        }
    }

    fun updateSpace(house: House, space: StorageSpace, name: String, description: String, iconKey: String) {
        viewModelScope.launch {
            repository.updateStorageSpace(
                house.id,
                space.id,
                name.trim().withCapitalInitial(),
                description.trim().withCapitalInitial(),
                iconKey
            )
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_space_updated) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_space_edit) }
        }
    }

    /** Persists the order produced by drag-and-drop in the spaces card. */
    fun reorderSpaces(house: House, ordered: List<StorageSpace>) {
        if (ordered.isEmpty()) return
        viewModelScope.launch {
            repository.reorderStorageSpaces(house.id, ordered.map { it.id })
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_space_edit)
                }
        }
    }

    fun deleteSpace(house: House, space: StorageSpace, targetSpaceId: String?) {
        val itemIds = latestItems.filter { it.spaceId == space.id }.map { it.id }
        _hiddenSpaceIds.update { it + space.id }
        _hiddenItemIds.update { it + itemIds }
        _pendingUndo.value = PendingDeleteEvent(
            id = ++deleteEventSequence,
            pending = PendingUndo.Space(house, space, targetSpaceId, itemIds)
        )
    }

    // --- PANTRY ITEMS & BARCODE ACTIONS ---

    fun lookupBarcode(barcode: String) {
        viewModelScope.launch {
            _barcodeLookupState.value = BarcodeLookupUiState.Loading
            val lookup = OpenFoodFactsClient.lookupBarcode(barcode)
            _barcodeLookupState.value = BarcodeLookupUiState.Ready(lookup)
        }
    }

    fun resetBarcodeLookup() {
        _barcodeLookupState.value = BarcodeLookupUiState.Idle
    }

    fun savePantryItem(house: House, item: PantryItem) {
        viewModelScope.launch {
            _isActionBusy.value = true
            repository.upsertPantryItem(house.id, house.memberUids, item)
                .onSuccess {
                    FrequentProductsStore.record(
                        appContext, item.name, item.quantity, item.unit, item.packageSize
                    )
                    _feedbackMessage.value = if (item.id.isBlank()) {
                        msg(R.string.msg_product_added, item.name)
                    } else {
                        msg(R.string.msg_product_updated, item.name)
                    }
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_product_save)
                }
            _isActionBusy.value = false
        }
    }

    fun updateItemQuantity(house: House, item: PantryItem, delta: Double) {
        viewModelScope.launch {
            val nextQty = (item.quantity + delta).let { Math.round(it * 10.0) / 10.0 }
            repository.updateItemQuantity(house.id, item.id, nextQty)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_update) }
        }
    }

    /**
     * Deletion is deferred until the undo snackbar expires: the item is only
     * hidden locally, so an undo simply makes it visible again without any
     * restore/encryption round trip.
     */
    fun deletePantryItem(house: House, item: PantryItem) {
        _hiddenItemIds.update { it + item.id }
        _pendingUndo.value = PendingDeleteEvent(
            id = ++deleteEventSequence,
            pending = PendingUndo.Pantry(house, item)
        )
    }

    fun moveItemToSpace(house: House, item: PantryItem, targetSpaceId: String) {
        viewModelScope.launch {
            repository.movePantryItemToSpace(house.id, item.id, targetSpaceId)
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_product_moved, item.name) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_move) }
        }
    }

    fun updateItemExpiryAlertDays(house: House, item: PantryItem, days: Int) {
        viewModelScope.launch {
            repository.updateItemExpiryAlertDays(house.id, item.id, days)
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_expiry_alert_updated) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_expiry_alert) }
        }
    }

    fun moveItemToShoppingList(
        house: House,
        item: PantryItem,
        removeFromPantry: Boolean,
        listId: String = "default"
    ) {
        viewModelScope.launch {
            repository.addShoppingItem(
                houseId = house.id,
                memberUids = house.memberUids,
                name = item.name,
                quantity = item.quantity * item.packageSize,
                unit = item.unit,
                category = item.category,
                suggestedSpaceId = item.spaceId,
                sourceReason = "RESTOCK",
                listId = listId
            ).onSuccess {
                if (removeFromPantry) {
                    repository.deletePantryItem(house.id, item.id)
                }
                _feedbackMessage.value = msg(R.string.msg_added_to_shopping, item.name)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_add_shopping)
            }
        }
    }

    // --- SHOPPING LIST ACTIONS ---

    fun addShoppingItem(
        house: House,
        name: String,
        quantity: Double = 1.0,
        unit: String = "pz",
        packageSize: Double = 1.0,
        category: String = "Dispensa",
        suggestedSpaceId: String = "",
        sourceReason: String = "MANUAL",
        listId: String = "default"
    ) {
        viewModelScope.launch {
            repository.addShoppingItem(
                houseId = house.id,
                memberUids = house.memberUids,
                name = name,
                quantity = quantity,
                unit = unit,
                packageSize = packageSize,
                category = category,
                suggestedSpaceId = suggestedSpaceId,
                sourceReason = sourceReason,
                listId = listId
            ).onSuccess {
                FrequentProductsStore.record(appContext, name, quantity, unit, packageSize)
                _feedbackMessage.value = msg(R.string.msg_shopping_item_added, name)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_add_shopping)
            }
        }
    }

    fun createShoppingList(house: House, name: String, sortOrder: Int) {
        viewModelScope.launch {
            repository.createShoppingList(
                house.id,
                house.memberUids,
                name.trim().withCapitalInitial(),
                sortOrder = sortOrder
            )
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_save) }
        }
    }

    fun renameShoppingList(house: House, list: ShoppingList, name: String) {
        viewModelScope.launch {
            repository.renameShoppingList(
                house.id,
                list.id,
                name.trim().withCapitalInitial(),
                list.sortOrder
            )
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_save) }
        }
    }

    fun reorderShoppingLists(house: House, ordered: List<ShoppingList>) {
        if (ordered.size < 2) return
        viewModelScope.launch {
            repository.reorderShoppingLists(house.id, ordered)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_save) }
        }
    }

    fun deleteShoppingList(
        house: House,
        list: ShoppingList,
        moveTo: ShoppingList?,
        items: List<ShoppingItem>,
        deleteItems: Boolean
    ) {
        viewModelScope.launch {
            val itemIds = items.map { it.id }.toSet()
            if (moveTo != null && itemIds.isNotEmpty()) {
                val moved = repository.moveShoppingItems(house.id, itemIds, moveTo.id)
                if (moved.isFailure) {
                    _feedbackMessage.value = moved.exceptionOrNull()?.localizedMessage
                        ?: msg(R.string.msg_error_move)
                    return@launch
                }
            } else if (deleteItems && itemIds.isNotEmpty()) {
                val deleted = repository.deleteShoppingItems(house.id, itemIds.toList())
                if (deleted.isFailure) {
                    _feedbackMessage.value = deleted.exceptionOrNull()?.localizedMessage
                        ?: msg(R.string.msg_error_delete)
                    return@launch
                }
            }
            repository.deleteShoppingList(house.id, list.id)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_delete) }
        }
    }

    fun moveShoppingItems(house: House, items: List<ShoppingItem>, targetListId: String) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.moveShoppingItems(house.id, items.map { it.id }.toSet(), targetListId)
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_shopping_item_updated, items.first().name) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_move) }
        }
    }

    fun reorderShoppingItems(house: House, ordered: List<ShoppingItem>) {
        if (ordered.size < 2) return
        viewModelScope.launch {
            repository.reorderShoppingItems(house.id, ordered)
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_update)
                }
        }
    }

    fun toggleShoppingChecked(house: House, item: ShoppingItem) {
        viewModelScope.launch {
            repository.toggleShoppingItemChecked(house.id, item.id, !item.checked)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_update) }
        }
    }

    fun updateShoppingItem(house: House, item: ShoppingItem) {
        viewModelScope.launch {
            repository.updateShoppingItem(
                houseId = house.id,
                itemId = item.id,
                name = item.name,
                quantity = item.quantity,
                unit = item.unit,
                packageSize = item.packageSize,
                category = item.category,
                suggestedSpaceId = item.suggestedSpaceId
            ).onSuccess {
                _feedbackMessage.value = msg(R.string.msg_shopping_item_updated, item.name)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_shopping_update)
            }
        }
    }

    fun deleteShoppingItem(house: House, item: ShoppingItem) {
        _hiddenItemIds.update { it + item.id }
        _pendingUndo.value = PendingDeleteEvent(
            id = ++deleteEventSequence,
            pending = PendingUndo.Shopping(house, item)
        )
    }

    fun deleteShoppingItems(house: House, items: List<ShoppingItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.deleteShoppingItems(house.id, items.map { it.id })
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_delete)
                }
        }
    }

    fun cancelPendingDelete(pending: PendingUndo) {
        when (pending) {
            is PendingUndo.Pantry -> _hiddenItemIds.update { it - pending.item.id }
            is PendingUndo.Shopping -> _hiddenItemIds.update { it - pending.item.id }
            is PendingUndo.Recipe -> {
                _hiddenRecipeIds.update { it - pending.recipe.id }
                _hiddenItemIds.update { it - pending.shoppingItemIds.toSet() }
            }
            is PendingUndo.Space -> {
                _hiddenSpaceIds.update { it - pending.space.id }
                _hiddenItemIds.update { it - pending.itemIds.toSet() }
            }
        }
    }

    fun commitPendingDelete(pending: PendingUndo) {
        viewModelScope.launch {
            val result = when (pending) {
                is PendingUndo.Pantry ->
                    repository.deletePantryItem(pending.house.id, pending.item.id)
                is PendingUndo.Shopping ->
                    repository.deleteShoppingItem(pending.house.id, pending.item.id)
                is PendingUndo.Recipe -> {
                    val recipeResult = repository.deleteSavedRecipe(
                        pending.house.id,
                        pending.recipe.id
                    )
                    if (recipeResult.isSuccess) {
                        val remainingLinkedIds = latestShopping
                            .filter {
                                pending.recipe.id in it.sourceRecipeIds &&
                                    it.id !in pending.shoppingItemIds
                            }
                            .map { it.id }
                        val unlinkResult = repository.unlinkRecipeFromShoppingItems(
                            pending.house.id,
                            pending.recipe.id,
                            remainingLinkedIds
                        )
                        if (pending.shoppingItemIds.isNotEmpty()) {
                            val deleteItemsResult = repository.deleteShoppingItems(
                                pending.house.id,
                                pending.shoppingItemIds
                            )
                            if (deleteItemsResult.isFailure) deleteItemsResult else unlinkResult
                        } else {
                            unlinkResult
                        }
                    } else {
                        recipeResult
                    }
                }
                is PendingUndo.Space ->
                    repository.reassignSpaceAndDelete(
                        pending.house.id,
                        pending.space.id,
                        pending.targetSpaceId.orEmpty()
                    )
            }
            result.onFailure {
                _feedbackMessage.value = deleteErrorMessage(it, R.string.msg_error_delete)
            }
            // The local hidden flag is no longer needed after the repository
            // acknowledged (or rejected) the deletion.
            when (pending) {
                is PendingUndo.Pantry -> _hiddenItemIds.update { it - pending.item.id }
                is PendingUndo.Shopping -> _hiddenItemIds.update { it - pending.item.id }
                is PendingUndo.Recipe -> {
                    _hiddenRecipeIds.update { it - pending.recipe.id }
                    _hiddenItemIds.update { it - pending.shoppingItemIds.toSet() }
                }
                is PendingUndo.Space -> {
                    _hiddenSpaceIds.update { it - pending.space.id }
                    _hiddenItemIds.update { it - pending.itemIds.toSet() }
                }
            }
        }
    }

    fun removeCompletedShopping(house: House, items: List<ShoppingItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.deleteShoppingItems(house.id, items.map { it.id })
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_delete) }
        }
    }

    fun moveCheckedShoppingToPantry(
        house: House,
        checkedItems: List<ShoppingItem>,
        fallbackSpaceId: String
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val defaultExp = DateUtils.todayEpochDay() + 14L
            repository.moveCheckedShoppingToPantry(
                houseId = house.id,
                memberUids = house.memberUids,
                checkedItems = checkedItems,
                fallbackSpaceId = fallbackSpaceId,
                defaultExpirationEpochDay = defaultExp
            ).onSuccess { moved ->
                _feedbackMessage.value = msg(R.string.msg_moved_products, moved)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_move)
            }
            _isActionBusy.value = false
        }
    }

    // --- AI CHEF ACTIONS ---

    fun generateAiRecipes(
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        mealFilter: String,
        antiWasteOnly: Boolean,
        customPreference: String
    ) {
        if (userEmail.isNullOrBlank()) {
            _aiRecipesState.value = AiRecipesUiState.Error(
                "La generazione AI richiede l'accesso con Google. Accedi per usare Gemini."
            )
            return
        }
        viewModelScope.launch {
            _aiRecipesState.value = AiRecipesUiState.Loading
            aiRepository.generateRecipesFromPantry(
                items = items,
                spaces = spaces,
                mealFilter = mealFilter,
                antiWasteOnly = antiWasteOnly,
                customPreference = customPreference
            ).onSuccess { recipes ->
                _aiRecipesState.value = AiRecipesUiState.Success(recipes)
            }.onFailure { error ->
                val message = when {
                    error is com.google.firebase.ai.type.APINotConfiguredException ->
                        "Ricette AI non ancora configurate: abilita Firebase AI Logic e il provider Gemini nel progetto Firebase."
                    error is com.google.firebase.ai.type.ServerException &&
                        error.localizedMessage?.contains("billing", ignoreCase = true) == true ->
                        "La generazione AI richiede l'attivazione del piano Blaze (billing) sul progetto Firebase. Abilita la fatturazione e riprova."
                    else -> error.localizedMessage ?: "Impossibile generare ricette al momento."
                }
                _aiRecipesState.value = AiRecipesUiState.Error(message)
            }
        }
    }

    fun addMissingIngredientsToShopping(
        house: House,
        ingredients: List<String>,
        defaultSpaceId: String,
        sourceReason: String = "AI_RECIPE",
        listId: String = "default",
        recipeId: String? = null
    ) {
        viewModelScope.launch {
            repository.addIngredientsToShoppingList(
                houseId = house.id,
                memberUids = house.memberUids,
                ingredients = ingredients,
                defaultSpaceId = defaultSpaceId,
                sourceReason = sourceReason,
                listId = listId,
                sourceRecipeIds = listOfNotNull(recipeId)
            ).onSuccess { count ->
                _feedbackMessage.value = if (count == 1) msg(R.string.msg_ingredient_added_singular) else msg(R.string.msg_ingredients_added, count)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_add_ingredients)
            }
        }
    }

    fun updateRecipeShopping(
        house: House,
        recipeId: String,
        baseMissingIngredients: List<String>,
        scaledMissingIngredients: List<String>
    ) {
        viewModelScope.launch {
            syncRecipeShoppingTo(house, recipeId, baseMissingIngredients, scaledMissingIngredients)
            _feedbackMessage.value = msg(R.string.msg_shopping_list_updated)
        }
    }

    fun saveAiRecipe(
        house: House,
        recipe: GeneratedRecipeSuggestion
    ) {
        val normalizedTitle = recipe.title.trim().lowercase()
        if (latestSavedRecipes.any { it.title.trim().lowercase() == normalizedTitle }) {
            _feedbackMessage.value = msg(R.string.msg_recipe_duplicate, recipe.title)
            return
        }
        if (
            recipe.sourceUrl.isNotBlank() &&
            latestSavedRecipes.any { it.sourceUrl == recipe.sourceUrl }
        ) {
            _feedbackMessage.value = msg(R.string.msg_recipe_duplicate, recipe.title)
            return
        }
        viewModelScope.launch {
            repository.saveRecipe(
                house.id,
                house.memberUids,
                recipe,
                dishType = recipe.dishType,
                manual = false
            )
                .onSuccess {
                    _feedbackMessage.value = msg(R.string.msg_recipe_saved, recipe.title)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_save) }
        }
    }

    fun createManualRecipe(
        house: House,
        title: String,
        availableIngredients: List<String>,
        missingIngredients: List<String>,
        prepTimeMinutes: Int,
        servings: Int,
        difficulty: String,
        dishType: String
    ) {
        val cleanTitle = title.trim().withCapitalInitial()
        if (cleanTitle.isBlank()) return
        if (latestSavedRecipes.any { it.title.trim().lowercase() == cleanTitle.lowercase() }) {
            _feedbackMessage.value = msg(R.string.msg_recipe_duplicate, cleanTitle)
            return
        }
        viewModelScope.launch {
            repository.saveRecipe(
                houseId = house.id,
                memberUids = house.memberUids,
                recipe = GeneratedRecipeSuggestion(
                    title = cleanTitle,
                    description = "",
                    prepTimeMinutes = prepTimeMinutes,
                    servings = servings,
                    difficulty = difficulty,
                    availableIngredients = availableIngredients.take(40),
                    missingIngredients = missingIngredients.take(40),
                    steps = emptyList(),
                    dishType = dishType
                ),
                dishType = dishType,
                manual = true
            ).onSuccess {
                _feedbackMessage.value = msg(R.string.msg_recipe_saved, cleanTitle)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_save)
            }
        }
    }

    fun updateRecipeDetails(
        house: House,
        recipe: SavedRecipe,
        title: String,
        availableIngredients: List<String>,
        missingIngredients: List<String>,
        prepTimeMinutes: Int,
        servings: Int,
        difficulty: String,
        dishType: String
    ) {
        val cleanTitle = title.trim().withCapitalInitial()
        viewModelScope.launch {
            val result = repository.updateRecipeDetails(
                house.id, recipe, cleanTitle, availableIngredients, missingIngredients,
                prepTimeMinutes, servings, difficulty, dishType
            )
            if (result.isSuccess) {
                syncRecipeShopping(house, recipe, missingIngredients, servings)
                _feedbackMessage.value = msg(R.string.msg_recipe_updated, cleanTitle)
            } else {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: msg(R.string.msg_error_save)
            }
        }
    }

    /**
     * Keeps shopping items that came from this recipe aligned with its new
     * ingredient amounts. Items are matched by canonical ingredient name and
     * only recipe-sourced, unchecked items are touched.
     */
    private suspend fun syncRecipeShopping(
        house: House,
        oldRecipe: SavedRecipe,
        newMissingIngredients: List<String>,
        newServings: Int
    ) {
        val oldParsed = IngredientMatcher.mergeForShopping(oldRecipe.missingIngredients)
        if (oldParsed.isEmpty()) return
        val newParsed = IngredientMatcher.mergeForShopping(newMissingIngredients)

        fun key(name: String, unit: String): String =
            IngredientMatcher.canonicalName(name).lowercase() + "|" + Units.canonical(unit)

        val oldByKey = oldParsed.associateBy { key(it.name, it.unit) }
        val newByKey = newParsed.associateBy { key(it.name, it.unit) }
        val unchanged = oldByKey.size == newByKey.size && oldByKey.all { (k, old) ->
            val new = newByKey[k] ?: return@all false
            abs(new.quantity - old.quantity) < 0.001
        }
        if (unchanged) return

        val oldNames = oldParsed.map { IngredientMatcher.canonicalName(it.name) }.toSet()
        val oldByName = oldParsed.associateBy { IngredientMatcher.canonicalName(it.name) }
        val newByName = newParsed.associateBy { IngredientMatcher.canonicalName(it.name) }
        val servingsChanged = newServings != oldRecipe.servings
        val associated = latestShopping.filter { item ->
            item.sourceReason == "AI_RECIPE" &&
                IngredientMatcher.canonicalName(item.name) in oldNames &&
                (item.sourceRecipeIds.isEmpty() || oldRecipe.id in item.sourceRecipeIds)
        }
        if (associated.isEmpty()) return

        repository.linkShoppingItemsToRecipe(
            house.id,
            associated.map { it.id },
            oldRecipe.id
        ).onFailure {
            Log.w(TAG, "Recipe shopping sync: link failed", it)
        }

        val associatedByList = associated.groupBy { it.listId }

        for (item in associated) {
            if (item.checked) continue
            val new = newByName[IngredientMatcher.canonicalName(item.name)]
            if (new == null) {
                val result = repository.deleteShoppingItems(house.id, listOf(item.id))
                if (result.isFailure) {
                    Log.w(TAG, "Recipe shopping sync: delete failed", result.exceptionOrNull())
                }
            } else {
                val old = oldByName[IngredientMatcher.canonicalName(item.name)]
                val ratio = if (!servingsChanged &&
                    old != null &&
                    old.quantity > 0.0 &&
                    Units.canonical(item.unit) == Units.canonical(old.unit)
                ) {
                    (item.quantity / old.quantity).coerceIn(0.1, 10.0)
                } else {
                    1.0
                }
                val quantity = (new.quantity * ratio).coerceIn(0.1, 10000.0)
                if (abs(item.quantity - quantity) > 0.001 ||
                    Units.canonical(item.unit) != Units.canonical(new.unit)
                ) {
                    val result = repository.updateShoppingItem(
                        houseId = house.id,
                        itemId = item.id,
                        name = new.name,
                        quantity = quantity,
                        unit = new.unit,
                        packageSize = item.packageSize.coerceIn(0.1, 10000.0),
                        category = item.category,
                        suggestedSpaceId = item.suggestedSpaceId
                    )
                    if (result.isFailure) {
                        Log.w(TAG, "Recipe shopping sync: update failed", result.exceptionOrNull())
                    }
                }
            }
        }

        val newOnly = newParsed.filter {
            IngredientMatcher.canonicalName(it.name) !in oldNames
        }
        if (newOnly.isEmpty()) return
        for ((listId, listItems) in associatedByList) {
            val additionsRatio = if (servingsChanged) {
                1.0
            } else {
                val ratios = listItems.mapNotNull { item ->
                    val old = oldByName[IngredientMatcher.canonicalName(item.name)]
                        ?: return@mapNotNull null
                    if (old.quantity > 0.0 &&
                        Units.canonical(item.unit) == Units.canonical(old.unit)
                    ) {
                        (item.quantity / old.quantity).takeIf { it.isFinite() && it > 0.0 }
                    } else {
                        null
                    }
                }.sorted()
                if (ratios.isEmpty()) 1.0 else ratios[ratios.size / 2]
            }
            val lines = newOnly.map {
                "${(it.quantity * additionsRatio).coerceIn(0.1, 10000.0)} ${it.unit} ${it.name}"
            }
            val defaultSpaceId = listItems.firstOrNull { it.suggestedSpaceId.isNotBlank() }
                ?.suggestedSpaceId.orEmpty()
            val result = repository.addIngredientsToShoppingList(
                houseId = house.id,
                memberUids = house.memberUids,
                ingredients = lines,
                defaultSpaceId = defaultSpaceId,
                sourceReason = "AI_RECIPE",
                listId = listId,
                sourceRecipeIds = listOf(oldRecipe.id)
            )
            if (result.isFailure) {
                Log.w(TAG, "Recipe shopping sync: add failed", result.exceptionOrNull())
            }
        }
    }

    private suspend fun syncRecipeShoppingTo(
        house: House,
        recipeId: String,
        baseMissingIngredients: List<String>,
        targetMissingIngredients: List<String>
    ) {
        val baseNames = IngredientMatcher.mergeForShopping(baseMissingIngredients)
            .map { IngredientMatcher.canonicalName(it.name) }
            .filter { it.isNotBlank() }
            .toSet()
        if (baseNames.isEmpty()) return
        val targetParsed = IngredientMatcher.mergeForShopping(targetMissingIngredients)
        val targetByName = targetParsed.associateBy { IngredientMatcher.canonicalName(it.name) }
        val associated = latestShopping.filter { item ->
            item.sourceReason == "AI_RECIPE" &&
                IngredientMatcher.canonicalName(item.name) in baseNames &&
                (item.sourceRecipeIds.isEmpty() || recipeId in item.sourceRecipeIds)
        }
        if (associated.isEmpty()) return

        repository.linkShoppingItemsToRecipe(
            house.id,
            associated.map { it.id },
            recipeId
        ).onFailure {
            Log.w(TAG, "Recipe shopping update: link failed", it)
        }

        val associatedByList = associated.groupBy { it.listId }

        for (item in associated) {
            if (item.checked) continue
            val target = targetByName[IngredientMatcher.canonicalName(item.name)]
            if (target == null) {
                val result = repository.deleteShoppingItems(house.id, listOf(item.id))
                if (result.isFailure) {
                    Log.w(TAG, "Recipe shopping update: delete failed", result.exceptionOrNull())
                }
            } else {
                val quantity = target.quantity.coerceIn(0.1, 10000.0)
                if (abs(item.quantity - quantity) > 0.001 ||
                    Units.canonical(item.unit) != Units.canonical(target.unit)
                ) {
                    val result = repository.updateShoppingItem(
                        houseId = house.id,
                        itemId = item.id,
                        name = target.name,
                        quantity = quantity,
                        unit = target.unit,
                        packageSize = item.packageSize.coerceIn(0.1, 10000.0),
                        category = item.category,
                        suggestedSpaceId = item.suggestedSpaceId
                    )
                    if (result.isFailure) {
                        Log.w(TAG, "Recipe shopping update: update failed", result.exceptionOrNull())
                    }
                }
            }
        }

        val targetOnly = targetParsed.filter {
            IngredientMatcher.canonicalName(it.name) !in baseNames
        }
        if (targetOnly.isEmpty()) return
        for ((listId, listItems) in associatedByList) {
            val lines = targetOnly.map { "${it.quantity} ${it.unit} ${it.name}" }
            val defaultSpaceId = listItems.firstOrNull { it.suggestedSpaceId.isNotBlank() }
                ?.suggestedSpaceId.orEmpty()
            val result = repository.addIngredientsToShoppingList(
                houseId = house.id,
                memberUids = house.memberUids,
                ingredients = lines,
                defaultSpaceId = defaultSpaceId,
                sourceReason = "AI_RECIPE",
                listId = listId,
                sourceRecipeIds = listOf(recipeId)
            )
            if (result.isFailure) {
                Log.w(TAG, "Recipe shopping update: add failed", result.exceptionOrNull())
            }
        }
    }

    fun addRecipeToPlanning(
        house: House,
        recipe: GeneratedRecipeSuggestion,
        recipeId: String?,
        dateEpochDay: Long,
        mealType: String
    ) {
        viewModelScope.launch {
            repository.savePlannedMeal(
                house.id,
                house.memberUids,
                plannedMealFrom(house.id, recipe, recipeId, dateEpochDay, mealType)
            ).onSuccess {
                _feedbackMessage.value = msg(R.string.msg_recipe_planned, recipe.title)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_add_planning)
            }
        }
    }

    fun addSavedRecipeToPlanning(
        house: House,
        recipe: SavedRecipe,
        dateEpochDay: Long,
        mealType: String
    ) {
        addRecipeToPlanning(
            house = house,
            recipe = GeneratedRecipeSuggestion(
                title = recipe.title,
                description = recipe.description,
                prepTimeMinutes = recipe.prepTimeMinutes,
                servings = recipe.servings,
                difficulty = recipe.difficulty,
                availableIngredients = recipe.availableIngredients,
                missingIngredients = recipe.missingIngredients,
                steps = recipe.steps
            ),
            recipeId = recipe.id,
            dateEpochDay = dateEpochDay,
            mealType = mealType
        )
    }

    fun addFreeMealToPlanning(
        house: House,
        title: String,
        availableIngredients: List<String>,
        missingIngredients: List<String>,
        dateEpochDay: Long,
        mealType: String,
        dishType: String = "",
        prepTimeMinutes: Int = 20,
        servings: Int = 2,
        difficulty: String = "Facile"
    ) {
        val clean = title.trim().take(120).withCapitalInitial()
        val ingredients = availableIngredients
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(40)
        if (clean.isBlank() && ingredients.isEmpty()) return
        val mealTitle = clean.ifBlank { msg(R.string.planning_untitled_meal) }
        viewModelScope.launch {
            repository.savePlannedMeal(
                house.id,
                house.memberUids,
                PlannedMeal(
                    houseId = house.id,
                    dateEpochDay = dateEpochDay,
                    mealType = mealType,
                    title = mealTitle,
                    description = "",
                    prepTimeMinutes = prepTimeMinutes,
                    servings = servings,
                    difficulty = difficulty,
                    manual = true,
                    dishType = dishType,
                    availableIngredients = ingredients,
                    missingIngredients = missingIngredients.take(40)
                )
            ).onSuccess {
                _feedbackMessage.value = msg(R.string.msg_dish_planned, mealTitle)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_add_planning)
            }

            // Only a named dish becomes a personal recipe. Ingredients-only
            // entries stay in Planning without creating a duplicate recipe.
            if (clean.isNotBlank()) {
                val alreadySaved = latestSavedRecipes.any {
                    it.title.trim().equals(clean, ignoreCase = true)
                }
                if (!alreadySaved) {
                    repository.saveRecipe(
                        house.id,
                        house.memberUids,
                        GeneratedRecipeSuggestion(
                            title = clean,
                            description = "",
                            prepTimeMinutes = prepTimeMinutes,
                            servings = servings,
                            difficulty = difficulty,
                            availableIngredients = ingredients,
                            missingIngredients = missingIngredients.take(40),
                            steps = emptyList(),
                            dishType = dishType
                        ),
                        dishType = dishType,
                        manual = true
                    )
                }
            }
        }
    }

    fun updatePlannedMealPosition(
        house: House,
        meal: PlannedMeal,
        dateEpochDay: Long,
        mealType: String
    ) {
        viewModelScope.launch {
            repository.updatePlannedMealPosition(
                houseId = house.id,
                mealId = meal.id,
                dateEpochDay = dateEpochDay,
                mealType = mealType
            ).onSuccess {
                _feedbackMessage.value = msg(R.string.msg_meal_updated)
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_save)
            }
        }
    }

    fun deletePlannedMeal(house: House, mealId: String) {
        viewModelScope.launch {
            repository.deletePlannedMeal(house.id, mealId)
                .onSuccess { _feedbackMessage.value = msg(R.string.msg_dish_removed) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: msg(R.string.msg_error_remove_planning) }
        }
    }

    fun removeGeneratedRecipe(index: Int) {
        val current = (_aiRecipesState.value as? AiRecipesUiState.Success)?.recipes ?: return
        if (index !in current.indices) return
        val updated = current.filterIndexed { i, _ -> i != index }
        _aiRecipesState.value = if (updated.isEmpty()) AiRecipesUiState.Idle
        else AiRecipesUiState.Success(updated)
    }

    fun replaceAiRecipe(
        index: Int,
        items: List<PantryItem>,
        spaces: List<StorageSpace>,
        mealFilter: String,
        antiWasteOnly: Boolean,
        customPreference: String
    ) {
        val current = (_aiRecipesState.value as? AiRecipesUiState.Success)?.recipes ?: return
        if (index !in current.indices) return
        if (userEmail.isNullOrBlank()) {
            _feedbackMessage.value = msg(R.string.msg_ai_requires_google)
            return
        }
        viewModelScope.launch {
            _replacingRecipeIndex.value = index
            aiRepository.generateRecipesFromPantry(
                items = items,
                spaces = spaces,
                mealFilter = mealFilter,
                antiWasteOnly = antiWasteOnly,
                customPreference = customPreference,
                recipeCount = 1,
                excludeTitles = current.map { it.title }
            ).onSuccess { replacement ->
                val updated = current.toMutableList()
                if (index in updated.indices && replacement.isNotEmpty()) {
                    updated[index] = replacement.first()
                    _aiRecipesState.value = AiRecipesUiState.Success(updated)
                    _feedbackMessage.value = msg(R.string.msg_recipe_replaced)
                }
            }.onFailure { error ->
                _feedbackMessage.value = error.localizedMessage ?: msg(R.string.msg_error_replace_recipe)
            }
            _replacingRecipeIndex.value = null
        }
    }

    private fun plannedMealFrom(
        houseId: String,
        recipe: GeneratedRecipeSuggestion,
        recipeId: String?,
        dateEpochDay: Long,
        mealType: String
    ) = PlannedMeal(
        houseId = houseId,
        dateEpochDay = dateEpochDay,
        mealType = mealType,
        recipeId = recipeId,
        title = recipe.title,
        description = recipe.description,
        prepTimeMinutes = recipe.prepTimeMinutes,
        servings = recipe.servings,
        difficulty = recipe.difficulty,
        availableIngredients = recipe.availableIngredients,
        missingIngredients = recipe.missingIngredients,
        steps = recipe.steps
    )

    fun deleteSavedRecipe(
        house: House,
        recipeId: String,
        shoppingItemIds: List<String> = emptyList()
    ) {
        val recipe = latestSavedRecipes.firstOrNull { it.id == recipeId } ?: return
        _hiddenRecipeIds.update { it + recipeId }
        if (shoppingItemIds.isNotEmpty()) {
            _hiddenItemIds.update { it + shoppingItemIds }
        }
        _pendingUndo.value = PendingDeleteEvent(
            id = ++deleteEventSequence,
            pending = PendingUndo.Recipe(house, recipe, shoppingItemIds)
        )
    }

    private fun unwrapOrThrow(error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
    }

    private companion object {
        const val TAG = "DispensaVM"
    }
}
