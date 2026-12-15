package com.carlese.dispensa.app.data.repository

import android.content.Context
import com.carlese.dispensa.app.data.model.House
import com.carlese.dispensa.app.data.model.HouseMember
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.PlannedMeal
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.data.model.ShoppingList
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.data.model.UserProfile
import com.carlese.dispensa.app.util.IngredientLineParser
import com.carlese.dispensa.app.util.IngredientMatcher
import com.carlese.dispensa.app.util.Units
import com.carlese.dispensa.app.R
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-only guest data. Nothing here is ever sent to Firebase.
 *
 * State is kept in memory as StateFlows and persisted as a small JSON document in
 * SharedPreferences so the guest keeps the pantry, shopping list and saved recipes
 * across app restarts.
 */
object GuestStore {
    const val UID = "local_guest"
    const val HOUSE_ID = "localguest_house"

    private const val PREFS = "dispensa_guest_data"
    private const val KEY_DATA = "data"
    private const val VERSION = 1

    private var initialized = false
    private var appContext: Context? = null

    private val _houses = MutableStateFlow<List<House>>(emptyList())
    val houses: StateFlow<List<House>> = _houses.asStateFlow()

    private val _profile = MutableStateFlow(UserProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _spaces = MutableStateFlow<List<StorageSpace>>(emptyList())
    val spaces: StateFlow<List<StorageSpace>> = _spaces.asStateFlow()

    private val _items = MutableStateFlow<List<PantryItem>>(emptyList())
    val items: StateFlow<List<PantryItem>> = _items.asStateFlow()

    private val _shopping = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val shopping: StateFlow<List<ShoppingItem>> = _shopping.asStateFlow()

    private val _shoppingLists = MutableStateFlow<List<ShoppingList>>(emptyList())
    val shoppingLists: StateFlow<List<ShoppingList>> = _shoppingLists.asStateFlow()

    private val _recipes = MutableStateFlow<List<SavedRecipe>>(emptyList())
    val recipes: StateFlow<List<SavedRecipe>> = _recipes.asStateFlow()

    private val _plannedMeals = MutableStateFlow<List<PlannedMeal>>(emptyList())
    val plannedMeals: StateFlow<List<PlannedMeal>> = _plannedMeals.asStateFlow()

    private val _members = MutableStateFlow<List<HouseMember>>(emptyList())
    val members: StateFlow<List<HouseMember>> = _members.asStateFlow()

    fun initialize(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
        val saved = prefs().getString(KEY_DATA, null)
        if (saved.isNullOrBlank() || !load(saved)) {
            seed()
        }
    }

    private fun prefs() = requireNotNull(appContext)
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun seed() {
        val uid = UID
        val houseId = HOUSE_ID
        val context = requireNotNull(appContext)
        val guestName = context.getString(R.string.guest_badge)
        val homeName = context.getString(R.string.house_my_home)
        val fridgeName = context.getString(R.string.space_default_fridge_name)
        val pantryName = context.getString(R.string.space_default_pantry_name)
        val cellarName = context.getString(R.string.space_default_cellar_name)
        val freezerName = context.getString(R.string.space_default_freezer_name)
        val fridgeDescription = context.getString(R.string.space_desc_fridge)
        val pantryDescription = context.getString(R.string.space_desc_pantry)
        val cellarDescription = context.getString(R.string.space_desc_cellar)
        val freezerDescription = context.getString(R.string.space_desc_freezer)

        _profile.value = UserProfile(
            id = uid,
            userId = uid,
            displayName = guestName,
            email = null,
            activeHouseId = houseId
        )
        _houses.value = listOf(
            House(
                id = houseId,
                name = homeName,
                ownerId = uid,
                inviteCode = "LOCAL",
                memberUids = listOf(uid)
            )
        )
        _members.value = listOf(
            HouseMember(
                id = uid,
                userId = uid,
                displayName = guestName,
                role = "OWNER",
                memberUids = listOf(uid)
            )
        )
        _spaces.value = listOf(
            StorageSpace(
                id = UUID.randomUUID().toString(),
                houseId = houseId,
                name = fridgeName,
                description = fridgeDescription,
                iconKey = "fridge",
                sortOrder = 0,
                memberUids = listOf(uid)
            ),
            StorageSpace(
                id = UUID.randomUUID().toString(),
                houseId = houseId,
                name = pantryName,
                description = pantryDescription,
                iconKey = "pantry",
                sortOrder = 1,
                memberUids = listOf(uid)
            ),
            StorageSpace(
                id = UUID.randomUUID().toString(),
                houseId = houseId,
                name = cellarName,
                description = cellarDescription,
                iconKey = "cellar",
                sortOrder = 2,
                memberUids = listOf(uid)
            ),
            StorageSpace(
                id = UUID.randomUUID().toString(),
                houseId = houseId,
                name = freezerName,
                description = freezerDescription,
                iconKey = "freezer",
                sortOrder = 3,
                memberUids = listOf(uid)
            )
        )
        _items.value = emptyList()
        _shopping.value = emptyList()
        _shoppingLists.value = listOf(
            ShoppingList(
                id = "default",
                houseId = houseId,
                name = context.getString(R.string.shopping_default_list),
                sortOrder = 0,
                memberUids = listOf(uid)
            )
        )
        _recipes.value = emptyList()
        _plannedMeals.value = emptyList()
        persist()
    }

    // --- SPACES ---

    fun addSpace(name: String, description: String, iconKey: String, sortOrder: Int) {
        val space = StorageSpace(
            id = UUID.randomUUID().toString(),
            houseId = HOUSE_ID,
            name = name.trim().take(40),
            description = description.trim().take(60),
            iconKey = iconKey,
            sortOrder = sortOrder,
            memberUids = listOf(UID)
        )
        _spaces.value = _spaces.value + space
        persist()
    }

    fun updateSpace(spaceId: String, name: String, description: String, iconKey: String) {
        _spaces.value = _spaces.value.map { space ->
            if (space.id == spaceId) {
                space.copy(
                    name = name.trim().take(40),
                    description = description.trim().take(60),
                    iconKey = iconKey
                )
            } else space
        }
        persist()
    }

    fun reorderSpaces(orderedIds: List<String>) {
        val positions = orderedIds.withIndex().associate { it.value to it.index }
        _spaces.value = _spaces.value
            .map { space -> positions[space.id]?.let { space.copy(sortOrder = it) } ?: space }
            .sortedBy { it.sortOrder }
        persist()
    }

    fun reassignAndDeleteSpace(spaceId: String, targetSpaceId: String) {
        _items.value = _items.value.map { item ->
            if (item.spaceId == spaceId) item.copy(spaceId = targetSpaceId) else item
        }
        _spaces.value = _spaces.value.filterNot { it.id == spaceId }
        persist()
    }

    fun renameMember(displayName: String) {
        val clean = displayName.trim().take(80).ifBlank {
            appContext?.getString(R.string.guest_badge) ?: "Guest"
        }
        _profile.value = _profile.value.copy(displayName = clean)
        _members.value = _members.value.map { member ->
            if (member.userId == UID) member.copy(displayName = clean) else member
        }
        persist()
    }

    fun renameHouse(name: String) {
        _houses.value = _houses.value.map { house ->
            if (house.id == HOUSE_ID) house.copy(name = name.trim().take(60)) else house
        }
        persist()
    }

    // --- PANTRY ---

    fun upsertItem(item: PantryItem) {
        val now = item.copy(
            id = item.id.ifBlank { UUID.randomUUID().toString() },
            houseId = HOUSE_ID,
            addedByUid = UID,
            memberUids = listOf(UID),
            name = IngredientLineParser.capitalizeName(item.name).take(80),
            quantity = item.quantity.coerceIn(0.1, 10000.0),
            packageSize = item.packageSize.coerceIn(0.1, 10000.0),
            minQuantity = item.minQuantity.coerceIn(0.0, 10000.0),
            unit = Units.canonical(item.unit).take(16),
            category = item.category.trim().ifBlank { "Dispensa" }.take(40),
            expirationEpochDay = item.expirationEpochDay.coerceIn(-1L, 100000L),
            expiryAlertDays = item.expiryAlertDays.coerceIn(-1, 365)
        )
        val exists = _items.value.any { it.id == now.id }
        _items.value = if (exists) {
            _items.value.map { if (it.id == now.id) now else it }
        } else {
            _items.value + now
        }
        persist()
    }

    fun updateQuantity(itemId: String, quantity: Double) {
        if (quantity <= 0.0) {
            deleteItem(itemId)
            return
        }
        _items.value = _items.value.map { item ->
            if (item.id == itemId) item.copy(quantity = quantity.coerceIn(0.1, 10000.0)) else item
        }
        persist()
    }

    fun deleteItem(itemId: String) {
        _items.value = _items.value.filterNot { it.id == itemId }
        persist()
    }

    fun moveItem(itemId: String, spaceId: String) {
        _items.value = _items.value.map { item ->
            if (item.id == itemId) item.copy(spaceId = spaceId) else item
        }
        persist()
    }

    fun updateExpiryAlert(itemId: String, days: Int) {
        _items.value = _items.value.map { item ->
            if (item.id == itemId) item.copy(expiryAlertDays = days.coerceIn(-1, 365)) else item
        }
        persist()
    }

    // --- SHOPPING ---

    fun addShopping(
        name: String,
        quantity: Double,
        unit: String,
        packageSize: Double,
        category: String,
        suggestedSpaceId: String,
        sourceReason: String,
        listId: String = "default",
        sourceRecipeIds: List<String> = emptyList()
    ) {
        val item = ShoppingItem(
            id = UUID.randomUUID().toString(),
            houseId = HOUSE_ID,
            name = IngredientLineParser.capitalizeName(name).take(80),
            quantity = quantity.coerceIn(0.1, 10000.0),
            unit = Units.canonical(unit).take(16),
            packageSize = packageSize.coerceIn(0.1, 10000.0),
            category = category.trim().ifBlank { "Dispensa" }.take(40),
            suggestedSpaceId = suggestedSpaceId.take(128),
            checked = false,
            sourceReason = sourceReason.take(60),
            sourceRecipeIds = sourceRecipeIds.map { it.take(128) }.distinct().take(10),
            listId = listId.take(128).ifBlank { "default" },
            addedByUid = UID,
            memberUids = listOf(UID)
        )
        _shopping.value = _shopping.value + item
        persist()
    }

    fun addIngredients(
        ingredients: List<String>,
        defaultSpaceId: String,
        sourceReason: String = "AI_RECIPE",
        listId: String = "default",
        sourceRecipeIds: List<String> = emptyList()
    ): Int {
        var count = 0
        val cleanRecipeIds = sourceRecipeIds.map { it.take(128) }.distinct().take(10)
        val newItems = IngredientMatcher.mergeForShopping(ingredients).mapNotNull { parsed ->
            val name = parsed.name.take(80)
            if (name.isEmpty()) return@mapNotNull null
            val orderIndex = count
            count++
            ShoppingItem(
                id = UUID.randomUUID().toString(),
                houseId = HOUSE_ID,
                name = name,
                quantity = parsed.quantity.coerceIn(0.1, 10000.0),
                unit = parsed.unit.take(16),
                category = if (sourceReason == "PLANNING") "Planning" else "Ricetta AI",
                suggestedSpaceId = defaultSpaceId,
                checked = false,
                sourceReason = sourceReason.take(60),
                sourceRecipeIds = cleanRecipeIds,
                sortIndex = orderIndex,
                listId = listId.take(128).ifBlank { "default" },
                addedByUid = UID,
                memberUids = listOf(UID)
            )
        }
        _shopping.value = _shopping.value + newItems
        persist()
        return count
    }

    fun createShoppingList(name: String, id: String? = null, sortOrder: Int? = null) {
        val clean = name.trim().take(40).ifBlank { "Spesa" }
        val listId = id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val list = ShoppingList(
            id = listId,
            houseId = HOUSE_ID,
            name = clean,
            sortOrder = (sortOrder ?: ((_shoppingLists.value.maxOfOrNull { it.sortOrder } ?: -1) + 1))
                .coerceIn(0, 100),
            memberUids = listOf(UID)
        )
        _shoppingLists.value = _shoppingLists.value.filterNot { it.id == listId } + list
        persist()
    }

    fun renameShoppingList(listId: String, name: String) {
        val clean = name.trim().take(40).ifBlank { "Spesa" }
        val existing = _shoppingLists.value.firstOrNull { it.id == listId }
        _shoppingLists.value = if (existing == null) {
            _shoppingLists.value + ShoppingList(
                id = listId,
                houseId = HOUSE_ID,
                name = clean,
                sortOrder = (_shoppingLists.value.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                memberUids = listOf(UID)
            )
        } else {
            _shoppingLists.value.map { if (it.id == listId) it.copy(name = clean) else it }
        }
        persist()
    }

    fun reorderShoppingLists(ordered: List<ShoppingList>) {
        if (ordered.isEmpty()) return
        val existingById = _shoppingLists.value.associateBy { it.id }
        val orderedIds = ordered.map { it.id }.toSet()
        val reordered = ordered.mapIndexed { index, list ->
            val existing = existingById[list.id]
            if (existing != null) {
                existing.copy(sortOrder = index)
            } else {
                // The default list can be virtual until the first edit.
                ShoppingList(
                    id = list.id,
                    houseId = HOUSE_ID,
                    name = list.name.trim().take(40).ifBlank { "Spesa" },
                    sortOrder = index,
                    memberUids = listOf(UID)
                )
            }
        }
        val remaining = _shoppingLists.value.filterNot { it.id in orderedIds }
        _shoppingLists.value = reordered + remaining
        persist()
    }

    fun deleteShoppingList(listId: String) {
        _shoppingLists.value = _shoppingLists.value.filterNot { it.id == listId }
        persist()
    }

    fun moveShoppingItems(itemIds: Set<String>, targetListId: String) {
        if (itemIds.isEmpty()) return
        val target = targetListId.take(128).ifBlank { "default" }
        val moved = mutableListOf<ShoppingItem>()
        val remaining = mutableListOf<ShoppingItem>()
        _shopping.value.forEach { item ->
            if (item.id in itemIds) {
                moved += item.copy(listId = target, position = null)
            } else {
                remaining += item
            }
        }
        _shopping.value = remaining + moved
        persist()
    }

    fun reorderShopping(orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        val byId = _shopping.value.associateBy { it.id }
        val ordered = orderedIds.mapNotNull { byId[it] }
        val orderedSet = orderedIds.toSet()
        var inserted = false
        val result = mutableListOf<ShoppingItem>()
        _shopping.value.forEach { item ->
            if (item.id in orderedSet) {
                if (!inserted) {
                    result += ordered
                    inserted = true
                }
            } else {
                result += item
            }
        }
        _shopping.value = result
        persist()
    }

    fun updateShopping(item: ShoppingItem) {
        _shopping.value = _shopping.value.map { current ->
            if (current.id == item.id) {
                item.copy(
                    name = IngredientLineParser.capitalizeName(item.name).take(80),
                    quantity = item.quantity.coerceIn(0.1, 10000.0),
                    unit = Units.canonical(item.unit).take(16),
                    category = item.category.trim().ifBlank { "Dispensa" }.take(40)
                )
            } else current
        }
        persist()
    }

    fun linkShoppingToRecipe(itemIds: Set<String>, recipeId: String) {
        val cleanId = recipeId.take(128)
        if (cleanId.isBlank() || itemIds.isEmpty()) return
        _shopping.value = _shopping.value.map { item ->
            if (item.id in itemIds) {
                item.copy(
                    sourceRecipeIds = (item.sourceRecipeIds + cleanId).distinct().take(10)
                )
            } else item
        }
        persist()
    }

    fun unlinkRecipeFromShopping(recipeId: String) {
        val cleanId = recipeId.take(128)
        if (cleanId.isBlank()) return
        _shopping.value = _shopping.value.map { item ->
            if (cleanId in item.sourceRecipeIds) {
                item.copy(sourceRecipeIds = item.sourceRecipeIds - cleanId)
            } else item
        }
        persist()
    }

    fun toggleShopping(itemId: String, checked: Boolean) {
        _shopping.value = _shopping.value.map { item ->
            if (item.id == itemId) item.copy(checked = checked) else item
        }
        persist()
    }

    fun deleteShopping(itemId: String) {
        _shopping.value = _shopping.value.filterNot { it.id == itemId }
        persist()
    }

    fun deleteShoppingItems(itemIds: List<String>) {
        val ids = itemIds.toSet()
        _shopping.value = _shopping.value.filterNot { it.id in ids }
        persist()
    }

    fun moveCheckedToPantry(items: List<ShoppingItem>, fallbackSpaceId: String, defaultExpiry: Long): Int {
        var moved = 0
        val newPantry = mutableListOf<PantryItem>()
        for (shop in items) {
            if (shop.id.isBlank()) continue
            val targetSpace = fallbackSpaceId.ifBlank { shop.suggestedSpaceId }
            if (targetSpace.isBlank()) continue
            val packaging = Units.pantryPackaging(shop.quantity, shop.packageSize, shop.unit)
            newPantry += PantryItem(
                id = UUID.randomUUID().toString(),
                houseId = HOUSE_ID,
                spaceId = targetSpace,
                addedByUid = UID,
                name = IngredientLineParser.capitalizeName(shop.name).take(80),
                category = shop.category.ifBlank { "Dispensa" }.take(40),
                quantity = packaging.first.coerceIn(0.1, 10000.0),
                unit = Units.canonical(shop.unit).take(16),
                packageSize = packaging.second.coerceIn(0.1, 10000.0),
                minQuantity = 0.0,
                expirationEpochDay = defaultExpiry,
                memberUids = listOf(UID)
            )
            moved++
        }
        if (newPantry.isNotEmpty()) {
            _items.value = _items.value + newPantry
            val movedIds = items.map { it.id }.toSet()
            _shopping.value = _shopping.value.filterNot { it.id in movedIds }
            persist()
        }
        return moved
    }

    // --- RECIPES ---

    fun saveRecipe(
        recipe: com.carlese.dispensa.app.data.model.GeneratedRecipeSuggestion,
        dishType: String = "",
        manual: Boolean = false
    ) {
        val saved = SavedRecipe(
            id = UUID.randomUUID().toString(),
            houseId = HOUSE_ID,
            title = recipe.title.trim().take(120),
            description = recipe.description.trim().take(400),
            prepTimeMinutes = recipe.prepTimeMinutes.coerceIn(1, 600),
            servings = recipe.servings.coerceIn(1, 30),
            difficulty = recipe.difficulty.trim().ifBlank { "Facile" }.take(30),
            availableIngredients = recipe.availableIngredients.take(40),
            missingIngredients = recipe.missingIngredients.take(40),
            steps = recipe.steps.take(60),
            dishType = dishType.take(24),
            manual = manual,
            sourceUrl = recipe.sourceUrl.take(2048),
            sourceName = recipe.sourceName.take(80),
            sourceLanguage = recipe.sourceLanguage.take(8),
            imageUrl = recipe.imageUrl.take(2048),
            originalTitle = recipe.originalTitle.take(120),
            originalDescription = recipe.originalDescription.take(400),
            originalIngredients = recipe.originalIngredients.take(40),
            originalSteps = recipe.originalSteps.take(60),
            createdByUid = UID,
            memberUids = listOf(UID)
        )
        _recipes.value = _recipes.value + saved
        persist()
    }

    fun updateRecipe(
        recipeId: String,
        title: String,
        availableIngredients: List<String>,
        missingIngredients: List<String>,
        prepTimeMinutes: Int,
        servings: Int,
        difficulty: String,
        dishType: String
    ) {
        _recipes.value = _recipes.value.map { recipe ->
            if (recipe.id == recipeId) recipe.copy(
                title = title.trim().take(120),
                availableIngredients = availableIngredients.take(40),
                missingIngredients = missingIngredients.take(40),
                prepTimeMinutes = prepTimeMinutes.coerceIn(1, 600),
                servings = servings.coerceIn(1, 30),
                difficulty = difficulty.trim().ifBlank { "Facile" }.take(30),
                dishType = dishType.take(24)
            ) else recipe
        }
        persist()
    }

    fun deleteRecipe(recipeId: String) {
        _recipes.value = _recipes.value.filterNot { it.id == recipeId }
        _plannedMeals.value = _plannedMeals.value.map { meal ->
            if (meal.recipeId == recipeId) meal.copy(recipeId = null) else meal
        }
        persist()
    }

    // --- PLANNING ---

    fun addPlannedMeal(meal: PlannedMeal) {
        val planned = meal.copy(
            id = meal.id.ifBlank { UUID.randomUUID().toString() },
            houseId = HOUSE_ID,
            dateEpochDay = meal.dateEpochDay.coerceIn(0L, 100000L),
            mealType = when (meal.mealType) {
                "BREAKFAST", "LUNCH", "DINNER" -> meal.mealType
                else -> "DINNER"
            },
            title = meal.title.trim().take(120),
            description = meal.description.trim().take(400),
            prepTimeMinutes = meal.prepTimeMinutes.coerceIn(1, 600),
            servings = meal.servings.coerceIn(1, 30),
            difficulty = meal.difficulty.trim().ifBlank { "Facile" }.take(30),
            availableIngredients = meal.availableIngredients.take(40),
            missingIngredients = meal.missingIngredients.take(40),
            steps = meal.steps.take(60),
            addedByUid = UID,
            memberUids = listOf(UID)
        )
        _plannedMeals.value = _plannedMeals.value + planned
        persist()
    }

    fun updatePlannedMealPosition(mealId: String, dateEpochDay: Long, mealType: String) {
        val slot = mealType.takeIf { it in setOf("BREAKFAST", "LUNCH", "DINNER") } ?: "DINNER"
        _plannedMeals.value = _plannedMeals.value.map { meal ->
            if (meal.id == mealId) {
                meal.copy(
                    dateEpochDay = dateEpochDay.coerceIn(0L, 100000L),
                    mealType = slot
                )
            } else {
                meal
            }
        }
        persist()
    }

    fun deletePlannedMeal(mealId: String) {
        _plannedMeals.value = _plannedMeals.value.filterNot { it.id == mealId }
        persist()
    }

    // --- PERSISTENCE ---

    private fun persist() {
        val context = appContext ?: return
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("profile", profileToJson(_profile.value))
        root.put("houses", JSONArray().apply { _houses.value.forEach { put(houseToJson(it)) } })
        root.put("members", JSONArray().apply { _members.value.forEach { put(memberToJson(it)) } })
        root.put("spaces", JSONArray().apply { _spaces.value.forEach { put(spaceToJson(it)) } })
        root.put("items", JSONArray().apply { _items.value.forEach { put(itemToJson(it)) } })
        root.put("shopping", JSONArray().apply { _shopping.value.forEach { put(shoppingToJson(it)) } })
        root.put("shoppingLists", JSONArray().apply { _shoppingLists.value.forEach { put(shoppingListToJson(it)) } })
        root.put("recipes", JSONArray().apply { _recipes.value.forEach { put(recipeToJson(it)) } })
        root.put("plannedMeals", JSONArray().apply { _plannedMeals.value.forEach { put(plannedMealToJson(it)) } })
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_DATA, root.toString()).apply()
    }

    private fun load(raw: String): Boolean {
        return runCatching {
            val root = JSONObject(raw)
            if (root.optInt("version", 0) != VERSION) return false
            _profile.value = profileFromJson(root.getJSONObject("profile"))
            _houses.value = root.getJSONArray("houses").mapObjects(::houseFromJson)
            _members.value = root.getJSONArray("members").mapObjects(::memberFromJson)
            _spaces.value = root.getJSONArray("spaces").mapObjects(::spaceFromJson)
            _items.value = root.getJSONArray("items").mapObjects(::itemFromJson)
            _shopping.value = root.getJSONArray("shopping").mapObjects(::shoppingFromJson)
            _shoppingLists.value = root.optJSONArray("shoppingLists")?.mapObjects(::shoppingListFromJson) ?: emptyList()
            _recipes.value = root.getJSONArray("recipes").mapObjects(::recipeFromJson)
            _plannedMeals.value = root.optJSONArray("plannedMeals")?.mapObjects(::plannedMealFromJson) ?: emptyList()
            _houses.value.isNotEmpty()
        }.getOrDefault(false)
    }

    private inline fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> {
        val result = mutableListOf<T>()
        for (i in 0 until length()) result += transform(getJSONObject(i))
        return result
    }

    private fun profileToJson(p: UserProfile) = JSONObject().apply {
        put("userId", p.userId); put("displayName", p.displayName)
        put("email", p.email ?: JSONObject.NULL); put("activeHouseId", p.activeHouseId ?: JSONObject.NULL)
    }
    private fun profileFromJson(o: JSONObject) = UserProfile(
        id = o.getString("userId"), userId = o.getString("userId"),
        displayName = o.optString("displayName", "Ospite"),
        email = o.stringOrNull("email"), activeHouseId = o.stringOrNull("activeHouseId")
    )

    private fun houseToJson(h: House) = JSONObject().apply {
        put("id", h.id); put("name", h.name); put("ownerId", h.ownerId)
        put("inviteCode", h.inviteCode); put("memberUids", h.memberUids.toJsonArray())
    }
    private fun houseFromJson(o: JSONObject) = House(
        id = o.getString("id"), name = o.optString("name", "La mia Casa"),
        ownerId = o.optString("ownerId", UID), inviteCode = o.optString("inviteCode", "LOCAL"),
        memberUids = o.optJSONArray("memberUids")?.stringList() ?: listOf(UID)
    )

    private fun memberToJson(m: HouseMember) = JSONObject().apply {
        put("id", m.id); put("userId", m.userId); put("displayName", m.displayName)
        put("role", m.role); put("memberUids", m.memberUids.toJsonArray())
    }
    private fun memberFromJson(o: JSONObject) = HouseMember(
        id = o.getString("id"), userId = o.optString("userId", UID),
        displayName = o.optString("displayName", "Ospite"), role = o.optString("role", "OWNER"),
        memberUids = o.optJSONArray("memberUids")?.stringList() ?: listOf(UID)
    )

    private fun spaceToJson(s: StorageSpace) = JSONObject().apply {
        put("id", s.id); put("houseId", HOUSE_ID); put("name", s.name)
        put("description", s.description); put("iconKey", s.iconKey)
        put("sortOrder", s.sortOrder); put("memberUids", s.memberUids.toJsonArray())
    }
    private fun spaceFromJson(o: JSONObject) = StorageSpace(
        id = o.getString("id"), houseId = HOUSE_ID, name = o.optString("name", "Spazio"),
        description = o.optString("description", ""), iconKey = o.optString("iconKey", "pantry"),
        sortOrder = o.optInt("sortOrder", 0),
        memberUids = o.optJSONArray("memberUids")?.stringList() ?: listOf(UID)
    )

    private fun itemToJson(i: PantryItem) = JSONObject().apply {
        put("id", i.id); put("houseId", HOUSE_ID); put("spaceId", i.spaceId)
        put("addedByUid", UID); put("name", i.name); put("brand", i.brand ?: JSONObject.NULL)
        put("barcode", i.barcode ?: JSONObject.NULL); put("category", i.category)
        put("quantity", i.quantity); put("unit", i.unit); put("packageSize", i.packageSize)
        put("minQuantity", i.minQuantity); put("expirationEpochDay", i.expirationEpochDay)
        put("expiryAlertDays", i.expiryAlertDays); put("notes", i.notes ?: JSONObject.NULL)
        put("imageUrl", i.imageUrl ?: JSONObject.NULL); put("memberUids", listOf(UID).toJsonArray())
    }
    private fun itemFromJson(o: JSONObject) = PantryItem(
        id = o.getString("id"), houseId = HOUSE_ID, spaceId = o.optString("spaceId", ""),
        addedByUid = UID, name = IngredientLineParser.capitalizeName(o.optString("name", "")),
        brand = o.stringOrNull("brand"),
        barcode = o.stringOrNull("barcode"), category = o.optString("category", "Dispensa"),
        quantity = o.optDouble("quantity", 1.0),
        unit = Units.canonical(o.optString("unit", "pz")),
        packageSize = o.optDouble("packageSize", 1.0), minQuantity = o.optDouble("minQuantity", 0.0),
        expirationEpochDay = o.optLong("expirationEpochDay", -1L),
        expiryAlertDays = o.optInt("expiryAlertDays", -1),
        notes = o.stringOrNull("notes"), imageUrl = o.stringOrNull("imageUrl"),
        memberUids = listOf(UID)
    )

    private fun shoppingListToJson(l: ShoppingList) = JSONObject().apply {
        put("id", l.id); put("houseId", HOUSE_ID); put("name", l.name)
        put("sortOrder", l.sortOrder); put("memberUids", listOf(UID).toJsonArray())
    }
    private fun shoppingListFromJson(o: JSONObject) = ShoppingList(
        id = o.optString("id", "default"),
        houseId = HOUSE_ID,
        name = o.optString("name", "Spesa"),
        sortOrder = o.optInt("sortOrder", 0),
        memberUids = o.optJSONArray("memberUids")?.stringList() ?: listOf(UID)
    )

    private fun shoppingToJson(s: ShoppingItem) = JSONObject().apply {
        put("packageSize", s.packageSize);
        put("id", s.id); put("houseId", HOUSE_ID); put("name", s.name)
        put("quantity", s.quantity); put("unit", s.unit); put("category", s.category)
        put("suggestedSpaceId", s.suggestedSpaceId); put("checked", s.checked)
        put("sourceReason", s.sourceReason); put("listId", s.listId); put("addedByUid", UID)
        put("sortIndex", s.sortIndex)
        put("sourceRecipeIds", s.sourceRecipeIds.toJsonArray())
        put("memberUids", listOf(UID).toJsonArray())
    }
    private fun shoppingFromJson(o: JSONObject) = ShoppingItem(
        id = o.getString("id"), houseId = HOUSE_ID,
        name = IngredientLineParser.capitalizeName(o.optString("name", "")),
        quantity = o.optDouble("quantity", 1.0),
        unit = Units.canonical(o.optString("unit", "pz")),
        packageSize = o.optDouble("packageSize", 1.0),
        category = o.optString("category", "Dispensa"),
        suggestedSpaceId = o.optString("suggestedSpaceId", ""),
        checked = o.optBoolean("checked", false),
        sourceReason = o.optString("sourceReason", "MANUAL"),
        sourceRecipeIds = o.optJSONArray("sourceRecipeIds")?.stringList() ?: emptyList(),
        sortIndex = o.optInt("sortIndex", 0),
        listId = o.optString("listId", "default").ifBlank { "default" },
        addedByUid = UID, memberUids = listOf(UID)
    )

    private fun recipeToJson(r: SavedRecipe) = JSONObject().apply {
        put("id", r.id); put("houseId", HOUSE_ID); put("title", r.title)
        put("description", r.description); put("prepTimeMinutes", r.prepTimeMinutes)
        put("servings", r.servings); put("difficulty", r.difficulty)
        put("availableIngredients", r.availableIngredients.toJsonArray())
        put("missingIngredients", r.missingIngredients.toJsonArray())
        put("steps", r.steps.toJsonArray())
        put("dishType", r.dishType); put("manual", r.manual)
        put("sourceUrl", r.sourceUrl); put("sourceName", r.sourceName)
        put("sourceLanguage", r.sourceLanguage); put("imageUrl", r.imageUrl)
        put("originalTitle", r.originalTitle); put("originalDescription", r.originalDescription)
        put("originalIngredients", r.originalIngredients.toJsonArray())
        put("originalSteps", r.originalSteps.toJsonArray())
        put("createdByUid", UID)
        put("memberUids", listOf(UID).toJsonArray())
    }
    private fun recipeFromJson(o: JSONObject) = SavedRecipe(
        id = o.getString("id"), houseId = HOUSE_ID, title = o.optString("title", ""),
        description = o.optString("description", ""), prepTimeMinutes = o.optInt("prepTimeMinutes", 20),
        servings = o.optInt("servings", 2), difficulty = o.optString("difficulty", "Facile"),
        availableIngredients = o.optJSONArray("availableIngredients")?.stringList() ?: emptyList(),
        missingIngredients = o.optJSONArray("missingIngredients")?.stringList() ?: emptyList(),
        steps = o.optJSONArray("steps")?.stringList() ?: emptyList(),
        dishType = o.optString("dishType", ""),
        manual = o.optBoolean("manual", false),
        sourceUrl = o.optString("sourceUrl", ""),
        sourceName = o.optString("sourceName", ""),
        sourceLanguage = o.optString("sourceLanguage", ""),
        imageUrl = o.optString("imageUrl", ""),
        originalTitle = o.optString("originalTitle", ""),
        originalDescription = o.optString("originalDescription", ""),
        originalIngredients = o.optJSONArray("originalIngredients")?.stringList() ?: emptyList(),
        originalSteps = o.optJSONArray("originalSteps")?.stringList() ?: emptyList(),
        createdByUid = UID, memberUids = listOf(UID)
    )

    private fun plannedMealToJson(m: PlannedMeal) = JSONObject().apply {
        put("id", m.id); put("houseId", HOUSE_ID); put("dateEpochDay", m.dateEpochDay)
        put("mealType", m.mealType); put("recipeId", m.recipeId ?: JSONObject.NULL)
        put("title", m.title); put("description", m.description)
        put("prepTimeMinutes", m.prepTimeMinutes); put("servings", m.servings)
        put("difficulty", m.difficulty); put("manual", m.manual)
        put("dishType", m.dishType)
        put("availableIngredients", m.availableIngredients.toJsonArray())
        put("missingIngredients", m.missingIngredients.toJsonArray())
        put("steps", m.steps.toJsonArray()); put("addedByUid", UID)
        put("memberUids", listOf(UID).toJsonArray())
    }
    private fun plannedMealFromJson(o: JSONObject) = PlannedMeal(
        id = o.getString("id"), houseId = HOUSE_ID,
        dateEpochDay = o.optLong("dateEpochDay", 0L),
        mealType = o.optString("mealType", "DINNER"),
        recipeId = o.stringOrNull("recipeId"),
        title = o.optString("title", ""), description = o.optString("description", ""),
        prepTimeMinutes = o.optInt("prepTimeMinutes", 20),
        servings = o.optInt("servings", 2),
        difficulty = o.optString("difficulty", "Facile"),
        manual = o.optBoolean("manual", false),
        dishType = o.optString("dishType", ""),
        availableIngredients = o.optJSONArray("availableIngredients")?.stringList() ?: emptyList(),
        missingIngredients = o.optJSONArray("missingIngredients")?.stringList() ?: emptyList(),
        steps = o.optJSONArray("steps")?.stringList() ?: emptyList(),
        addedByUid = UID, memberUids = listOf(UID)
    )

    private fun List<String>.toJsonArray() = JSONArray().apply { forEach { put(it) } }
    private fun JSONArray.stringList() = buildList {
        for (i in 0 until length()) add(optString(i))
    }
    private fun JSONObject.stringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key) else null
}
