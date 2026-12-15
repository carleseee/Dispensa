package com.carlese.dispensa.app.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val activeHouseId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class House(
    @DocumentId val id: String = "",
    val name: String = "",
    val ownerId: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HouseInvite(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val houseId: String = "",
    val houseName: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HouseMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = "MEMBER",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StorageSpace(
    @DocumentId val id: String = "",
    val houseId: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "pantry",
    val sortOrder: Int = 0,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PantryItem(
    @DocumentId val id: String = "",
    val houseId: String = "",
    val spaceId: String = "",
    val addedByUid: String = "",
    val name: String = "",
    val brand: String? = null,
    val barcode: String? = null,
    val category: String = "Altro",
    val quantity: Double = 1.0,
    val unit: String = "pz",
    val packageSize: Double = 1.0,
    val minQuantity: Double = 0.0,
    val expirationEpochDay: Long = -1L,
    val expiryAlertDays: Int = -1,
    val notes: String? = null,
    val imageUrl: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShoppingList(
    @DocumentId val id: String = "",
    val houseId: String = "",
    val name: String = "",
    val sortOrder: Int = 0,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val houseId: String = "",
    val name: String = "",
    val quantity: Double = 1.0,
    val unit: String = "pz",
    val packageSize: Double = 1.0,
    val category: String = "Altro",
    val suggestedSpaceId: String = "",
    val checked: Boolean = false,
    val sourceReason: String = "MANUAL",
    val sourceRecipeIds: List<String> = emptyList(),
    /** Order inside a batch (encrypted), so items added together keep their sequence. */
    val sortIndex: Int = 0,
    /** Manual drag-and-drop position inside the list (encrypted); null means not reordered. */
    val position: Int? = null,
    val listId: String = "default",
    val addedByUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedRecipe(
    @DocumentId val id: String = "",
    val houseId: String = "",
    val title: String = "",
    val description: String = "",
    val prepTimeMinutes: Int = 20,
    val servings: Int = 2,
    val difficulty: String = "Facile",
    val availableIngredients: List<String> = emptyList(),
    val missingIngredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val dishType: String = "",
    val manual: Boolean = false,
    val sourceUrl: String = "",
    val sourceName: String = "",
    val sourceLanguage: String = "",
    val imageUrl: String = "",
    val originalTitle: String = "",
    val originalDescription: String = "",
    val originalIngredients: List<String> = emptyList(),
    val originalSteps: List<String> = emptyList(),
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun SavedRecipe.toSuggestion(): GeneratedRecipeSuggestion = GeneratedRecipeSuggestion(
    title = title,
    description = description,
    prepTimeMinutes = prepTimeMinutes,
    servings = servings,
    difficulty = difficulty,
    availableIngredients = availableIngredients,
    missingIngredients = missingIngredients,
    steps = steps,
    dishType = dishType,
    sourceUrl = sourceUrl,
    sourceName = sourceName,
    sourceLanguage = sourceLanguage,
    imageUrl = imageUrl,
    originalTitle = originalTitle,
    originalDescription = originalDescription,
    originalIngredients = originalIngredients,
    originalSteps = originalSteps
)

@Keep
@IgnoreExtraProperties
data class PlannedMeal(
    @DocumentId val id: String = "",
    val houseId: String = "",
    val dateEpochDay: Long = 0L,
    val mealType: String = "DINNER",
    val recipeId: String? = null,
    val title: String = "",
    val description: String = "",
    val prepTimeMinutes: Int = 20,
    val servings: Int = 2,
    val difficulty: String = "Facile",
    val manual: Boolean = false,
    val dishType: String = "",
    val availableIngredients: List<String> = emptyList(),
    val missingIngredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val addedByUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)


data class GeneratedRecipeSuggestion(
    val title: String,
    val description: String,
    val prepTimeMinutes: Int,
    val servings: Int,
    val difficulty: String,
    val availableIngredients: List<String>,
    val missingIngredients: List<String>,
    val steps: List<String>,
    val dishType: String = "",
    val sourceUrl: String = "",
    val sourceName: String = "",
    val sourceLanguage: String = "",
    val imageUrl: String = "",
    val originalTitle: String = "",
    val originalDescription: String = "",
    val originalIngredients: List<String> = emptyList(),
    val originalSteps: List<String> = emptyList()
)

enum class ExpirationStatus {
    EXPIRED,
    EXPIRING_SOON,
    FRESH,
    NO_DATE
}
