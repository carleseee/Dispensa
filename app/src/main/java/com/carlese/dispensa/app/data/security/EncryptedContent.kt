package com.carlese.dispensa.app.data.security

import com.carlese.dispensa.app.data.model.House
import com.carlese.dispensa.app.data.model.HouseMember
import com.carlese.dispensa.app.data.model.PantryItem
import com.carlese.dispensa.app.data.model.PlannedMeal
import com.carlese.dispensa.app.data.model.SavedRecipe
import com.carlese.dispensa.app.data.model.ShoppingItem
import com.carlese.dispensa.app.data.model.StorageSpace
import com.carlese.dispensa.app.util.IngredientLineParser
import com.carlese.dispensa.app.util.Units

fun House.decryptName(key: ByteArray, payload: String, iv: String): House {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(name = fields.contentString("name", name))
}

fun HouseMember.decryptName(key: ByteArray, payload: String, iv: String): HouseMember {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        displayName = fields.contentString("displayName", displayName),
        photoUrl = fields.contentString("photoUrl")
    )
}

fun StorageSpace.decryptContent(key: ByteArray, payload: String, iv: String): StorageSpace {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        name = fields.contentString("name", name),
        description = fields.contentString("description", description)
    )
}

fun PantryItem.decryptContent(key: ByteArray, payload: String, iv: String): PantryItem {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        name = IngredientLineParser.capitalizeName(fields.contentString("name", name)),
        brand = fields.contentString("brand"),
        barcode = fields.contentString("barcode"),
        category = fields.contentString("category", category),
        quantity = fields.contentDouble("quantity", quantity),
        unit = Units.canonical(fields.contentString("unit", unit)),
        packageSize = fields.contentDouble("packageSize", packageSize),
        minQuantity = fields.contentDouble("minQuantity", minQuantity),
        expirationEpochDay = fields.contentLong("expirationEpochDay", expirationEpochDay),
        expiryAlertDays = fields.contentInt("expiryAlertDays", expiryAlertDays),
        notes = fields.contentString("notes"),
        imageUrl = fields.contentString("imageUrl")
    )
}

fun ShoppingItem.decryptContent(key: ByteArray, payload: String, iv: String): ShoppingItem {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        name = IngredientLineParser.capitalizeName(fields.contentString("name", name)),
        quantity = fields.contentDouble("quantity", quantity),
        unit = Units.canonical(fields.contentString("unit", unit)),
        packageSize = fields.contentDouble("packageSize", packageSize),
        category = fields.contentString("category", category),
        suggestedSpaceId = fields.contentString("suggestedSpaceId", suggestedSpaceId),
        sourceReason = fields.contentString("sourceReason", sourceReason),
        sortIndex = fields.contentInt("sortIndex", sortIndex),
        position = (fields["position"] as? Number)?.toInt()
    )
}

fun SavedRecipe.decryptContent(key: ByteArray, payload: String, iv: String): SavedRecipe {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        title = fields.contentString("title", title),
        description = fields.contentString("description", description),
        prepTimeMinutes = fields.contentInt("prepTimeMinutes", prepTimeMinutes),
        servings = fields.contentInt("servings", servings),
        difficulty = fields.contentString("difficulty", difficulty),
        availableIngredients = fields.contentStringList("availableIngredients"),
        missingIngredients = fields.contentStringList("missingIngredients"),
        steps = fields.contentStringList("steps"),
        dishType = fields.contentString("dishType", dishType),
        manual = fields.contentInt("manual", if (manual) 1 else 0) == 1,
        sourceUrl = fields.contentString("sourceUrl", sourceUrl),
        sourceName = fields.contentString("sourceName", sourceName),
        sourceLanguage = fields.contentString("sourceLanguage", sourceLanguage),
        imageUrl = fields.contentString("imageUrl", imageUrl),
        originalTitle = fields.contentString("originalTitle", originalTitle),
        originalDescription = fields.contentString("originalDescription", originalDescription),
        originalIngredients = fields.contentStringList("originalIngredients"),
        originalSteps = fields.contentStringList("originalSteps")
    )
}

fun PlannedMeal.decryptContent(key: ByteArray, payload: String, iv: String): PlannedMeal {
    val fields = ContentCrypto.decrypt(key, payload, iv)
    return copy(
        title = fields.contentString("title", title),
        description = fields.contentString("description", description),
        prepTimeMinutes = fields.contentInt("prepTimeMinutes", prepTimeMinutes),
        servings = fields.contentInt("servings", servings),
        difficulty = fields.contentString("difficulty", difficulty),
        dishType = fields.contentString("dishType", dishType),
        availableIngredients = fields.contentStringList("availableIngredients"),
        missingIngredients = fields.contentStringList("missingIngredients"),
        steps = fields.contentStringList("steps")
    )
}
