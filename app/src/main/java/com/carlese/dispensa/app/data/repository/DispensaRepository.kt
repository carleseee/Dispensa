package com.carlese.dispensa.app.data.repository

import com.carlese.dispensa.app.data.firebase.OperationType
import com.carlese.dispensa.app.data.firebase.handleFirestoreError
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
import com.carlese.dispensa.app.data.security.ContentCrypto
import com.carlese.dispensa.app.data.security.HouseSecurity
import com.carlese.dispensa.app.data.security.decryptContent
import com.carlese.dispensa.app.data.security.decryptName
import com.carlese.dispensa.app.util.IngredientLineParser
import com.carlese.dispensa.app.util.Units
import com.carlese.dispensa.app.util.shoppingItemOrder
import com.carlese.dispensa.app.util.withCapitalInitial
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

data class ExpiryAlertSnapshot(
    val houseName: String,
    val items: List<PantryItem>
)

class DispensaRepository(
    private val db: FirebaseFirestore,
    private val security: HouseSecurity,
    private val auth: FirebaseAuth = Firebase.auth,
    private val guestUid: String? = null
) {

    private fun currentUid(): String? =
        auth.currentUser?.takeIf { !it.isAnonymous }?.uid ?: guestUid

    private fun currentPhotoUrl(): String = auth.currentUser?.photoUrl?.toString().orEmpty()

    private val lastMemberProfileSync = mutableMapOf<String, String>()

    private fun encryptedFields(
        key: ByteArray,
        fields: Map<String, Any?>
    ): Map<String, Any?> {
        val encrypted = ContentCrypto.encrypt(key, fields)
        return mapOf(
            "encPayload" to encrypted.payload,
            "encIv" to encrypted.iv,
            "encVersion" to 1
        )
    }

    /**
     * Returns the authenticated uid, waiting briefly for the persisted Firebase
     * session to finish restoring on cold start (avoids a false "sign in" error
     * and unauthenticated Firestore requests racing the auth restore).
     */
    private suspend fun requireUserId(): String {
        val uid = currentUid()
        if (!uid.isNullOrBlank()) return uid
        return withTimeoutOrNull(10_000L) {
            auth.authStateFlow().filterNotNull().first().uid
        } ?: throw IllegalStateException("Devi accedere con Google per usare Dispensa.")
    }

    /**
     * A Firestore listener can start right after sign-in, before the SDK has refreshed the
     * auth token. That transient PERMISSION_DENIED would otherwise terminate the dashboard
     * flow for good, leaving the app stuck on "permission denied" until a restart.
     */
    private fun <T> Flow<T>.retryTransientPermissionDenied(maxAttempts: Long = 5): Flow<T> =
        retryWhen { cause, attempt ->
            val denied = generateSequence(cause) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .any { it.code == FirebaseFirestoreException.Code.PERMISSION_DENIED }
            if (denied && attempt < maxAttempts && currentUid() != null) {
                delay(300L * (attempt + 1))
                true
            } else {
                false
            }
        }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    // --- USER PROFILE & INITIAL HOUSE PROVISIONING ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        if (guestUid != null) GuestStore.profile else flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeHouses(userId: String): Flow<List<House>> =
        if (guestUid != null) GuestStore.houses else flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "houses"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .flatMapLatest { snapshot ->
                    flow {
                        val docs = snapshot.documents
                        val keyed = docs.mapNotNull { doc ->
                            val house = doc.toObject(
                                House::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: return@mapNotNull null
                            val key = security.cachedHouseKey(house.id)
                                ?: runCatching { security.awaitHouseKey(house.id, timeoutMs = 4000L) }.getOrNull()
                            val payload = doc.getString("encPayload")
                            val iv = doc.getString("encIv")
                            when {
                                payload != null && iv != null && key != null ->
                                    runCatching { house.decryptName(key, payload, iv) }
                                        .getOrElse { house.copy(name = "Casa") }
                                payload != null && iv != null -> house.copy(name = "Casa")
                                else -> house
                            }
                        }
                        emit(keyed.sortedBy { it.name.lowercase() })
                    }
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserAndDefaultHouse(displayName: String): Result<String> {
        val uid = currentUid()
            ?: return Result.failure(IllegalStateException("Utente non autenticato."))
        if (guestUid != null) {
            return Result.success(GuestStore.HOUSE_ID)
        }
        val userPath = "users/$uid"
        return try {
            runCatching { security.publishDeviceKey() }
            val cleanName = displayName.trim().ifBlank { "Utente" }.take(80)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val houses = db.collection("houses")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .documents

            if (!userSnap.exists()) {
                val houseId: String
                if (houses.isEmpty()) {
                    val firstName = cleanName.substringBefore(" ").take(24)
                    val createdResult = createHouseInternal(
                        uid = uid,
                        displayName = cleanName,
                        houseName = "Casa di $firstName"
                    )
                    houseId = createdResult
                } else {
                    houseId = houses.first().id
                }
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "activeHouseId" to houseId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
                Result.success(houseId)
            } else {
                val currentActive = userSnap.getString("activeHouseId")
                val targetHouseId = if (!currentActive.isNullOrBlank() &&
                    houses.any { it.id == currentActive }
                ) {
                    currentActive
                } else if (houses.isNotEmpty()) {
                    val firstId = houses.first().id
                    userRef.update(
                        mapOf(
                            "activeHouseId" to firstId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    firstId
                } else {
                    val firstName = cleanName.substringBefore(" ").take(24)
                    val newId = createHouseInternal(uid, cleanName, "Casa di $firstName")
                    userRef.update(
                        mapOf(
                            "activeHouseId" to newId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    newId
                }
                runCatching {
                    val members = houses
                        .firstOrNull { it.id == targetHouseId }
                        ?.get("memberUids")
                        ?.let { list -> (list as? List<*>)?.mapNotNull { it as? String } }
                        ?: emptyList()
                    security.ensureHouseAccess(targetHouseId, members)
                }
                Result.success(targetHouseId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    private suspend fun createHouseInternal(
        uid: String,
        displayName: String,
        houseName: String,
        forcedHouseId: String? = null
    ): String {
        val houseRef = if (forcedHouseId != null) {
            db.collection("houses").document(forcedHouseId)
        } else {
            db.collection("houses").document()
        }
        val houseId = houseRef.id
        val inviteCode = generateInviteCode()
        val houseKey = security.newHouseKey()
        security.saveHouseKey(houseId, houseKey)
        val cleanHouseName = houseName.trim().ifBlank { "La mia Casa" }.take(60)
        val cleanDisplayName = displayName.trim().ifBlank { "Utente" }.take(80)

        val batch = db.batch()
        val encryptedHouseName = ContentCrypto.encrypt(houseKey, mapOf("name" to cleanHouseName))
        val encryptedDisplayName = ContentCrypto.encrypt(
            houseKey,
            mapOf(
                "displayName" to cleanDisplayName,
                "photoUrl" to currentPhotoUrl()
            )
        )
        batch.set(
            houseRef,
            mapOf(
                "ownerId" to uid,
                "inviteCode" to inviteCode,
                "memberUids" to listOf(uid),
                "encPayload" to encryptedHouseName.payload,
                "encIv" to encryptedHouseName.iv,
                "encVersion" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            houseRef.collection("members").document(uid),
            mapOf(
                "userId" to uid,
                "displayName" to "Membro",
                "role" to "OWNER",
                "memberUids" to listOf(uid),
                "encPayload" to encryptedDisplayName.payload,
                "encIv" to encryptedDisplayName.iv,
                "encVersion" to 1,
                "joinedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("houseInvites").document(inviteCode),
            mapOf(
                "inviteCode" to inviteCode,
                "houseId" to houseId,
                "encPayload" to encryptedHouseName.payload,
                "encIv" to encryptedHouseName.iv,
                "encVersion" to 1,
                "ownerId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )

        val defaultSpaces = listOf(
            DefaultSpace("Frigorifero", "Latticini, carne e verdure", "fridge", 0),
            DefaultSpace("Dispensa", "Pasta, conserve e scorte", "pantry", 1),
            DefaultSpace("Cantina", "Vini e prodotti stagionati", "cellar", 2),
            DefaultSpace("Freezer", "Surgelati e conserve", "freezer", 3)
        )
        for ((spaceName, spaceDescription, iconKey, sortOrder) in defaultSpaces) {
            val spaceRef = houseRef.collection("spaces").document()
            val encryptedSpaceName = ContentCrypto.encrypt(
                houseKey,
                mapOf("name" to spaceName, "description" to spaceDescription)
            )
            batch.set(
                spaceRef,
                mapOf(
                    "houseId" to houseId,
                    "iconKey" to iconKey,
                    "sortOrder" to sortOrder,
                    "memberUids" to listOf(uid),
                    "encPayload" to encryptedSpaceName.payload,
                    "encIv" to encryptedSpaceName.iv,
                    "encVersion" to 1,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        runCatching {
            security.publishDeviceKey()
            security.ensureKeyWraps(houseId, houseKey, listOf(uid))
        }
        return houseId
    }

    suspend fun createNewHouse(houseName: String, displayName: String): Result<String> {
        if (guestUid != null) {
            return Result.failure(IllegalStateException("Non disponibile in modalità ospite."))
        }
        return try {
            val uid = requireUserId()
            val newHouseId = createHouseInternal(uid, displayName, houseName)
            db.collection("users").document(uid).update(
                mapOf(
                    "activeHouseId" to newHouseId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newHouseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "houses")
            Result.failure(e)
        }
    }

    suspend fun setActiveHouse(houseId: String): Result<Unit> {
        if (guestUid != null) return Result.success(Unit)
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Non autenticato"))
        return try {
            require(houseId.isNotBlank())
            db.collection("users").document(uid).update(
                mapOf(
                    "activeHouseId" to houseId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun renameHouse(houseId: String, inviteCode: String, newName: String): Result<Unit> {
        if (guestUid != null) {
            GuestStore.renameHouse(newName)
            return Result.success(Unit)
        }
        return try {
            requireUserId()
            val cleanName = newName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Il nome della casa non può essere vuoto." }
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val encrypted = ContentCrypto.encrypt(key, mapOf("name" to cleanName))
            val batch = db.batch()
            batch.update(
                db.collection("houses").document(houseId),
                mapOf(
                    "encPayload" to encrypted.payload,
                    "encIv" to encrypted.iv,
                    "encVersion" to 1,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (inviteCode.isNotBlank()) {
                batch.update(
                    db.collection("houseInvites").document(inviteCode),
                    mapOf(
                        "encPayload" to encrypted.payload,
                        "encIv" to encrypted.iv,
                        "encVersion" to 1
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "houses/$houseId")
            Result.failure(e)
        }
    }

    suspend fun deleteHouse(houseId: String): Result<Unit> {
        if (guestUid != null) {
            return Result.failure(IllegalStateException("La casa locale non può essere eliminata."))
        }
        val path = "houses/$houseId"
        return try {
            val uid = requireUserId()
            val houseRef = db.collection("houses").document(houseId)

            // Remove subcollection documents first (owner is still a member), then the house.
            val subcollections = listOf("items", "shoppingItems", "spaces", "members", "recipes")
            for (collection in subcollections) {
                runCatching {
                    var snapshot = houseRef.collection(collection).limit(400).get().await()
                    while (snapshot.documents.isNotEmpty()) {
                        val batch = db.batch()
                        snapshot.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                        snapshot = houseRef.collection(collection).limit(400).get().await()
                    }
                }
            }

            houseRef.delete().await()
            runCatching {
                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "activeHouseId" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun joinHouseByInviteCode(rawCode: String, displayName: String): Result<String> {
        if (guestUid != null) {
            return Result.failure(
                IllegalStateException("La condivisione non è disponibile in modalità ospite.")
            )
        }
        val code = rawCode.trim().uppercase()
        return try {
            val uid = requireUserId()
            runCatching { security.publishDeviceKey() }
            require(code.length in 6..16 && code.all { it.isLetterOrDigit() }) {
                "Codice invito non valido."
            }
            val inviteSnap = db.collection("houseInvites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Nessuna casa trovata con il codice $code."))
            }
            val houseId = inviteSnap.getString("houseId")
                ?: return Result.failure(IllegalStateException("Codice invito corrotto."))

            val houseRef = db.collection("houses").document(houseId)
            // Check if already a member
            val existingHouse = try {
                houseRef.get().await()
            } catch (_: Exception) {
                null
            }
            if (existingHouse != null && existingHouse.exists()) {
                val existingMembers = (existingHouse.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>() ?: emptyList()
                if (uid in existingMembers) {
                    setActiveHouse(houseId)
                    return Result.success(houseId)
                }
            }

            val batch = db.batch()
            batch.update(
                houseRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                houseRef.collection("members").document(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to "Membro",
                    "role" to "MEMBER",
                    "memberUids" to listOf(uid),
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "activeHouseId" to houseId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(houseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "houseInvites/$code")
            Result.failure(e)
        }
    }

    suspend fun syncHouseMemberUids(house: House): Result<Unit> {
        if (guestUid != null) return Result.success(Unit)
        if (house.id.isBlank() || house.memberUids.isEmpty()) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            if (uid !in house.memberUids) return Result.success(Unit)
            val houseRef = db.collection("houses").document(house.id)
            val targetMembers = house.memberUids
            val targetSet = targetMembers.toSet()
            val batch = db.batch()
            var ops = 0

            val collectionsToSync = listOf("spaces", "items", "shoppingItems", "recipes")
            for (col in collectionsToSync) {
                val snap = houseRef.collection(col)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (doc in snap.documents) {
                    val docMembers = (doc.get("memberUids") as? List<*>)
                        ?.filterIsInstance<String>()?.toSet() ?: emptySet()
                    if (docMembers != targetSet) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to targetMembers,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        ops++
                    }
                }
            }

            // Also sync members subcollection docs
            val memberSnap = houseRef.collection("members")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (doc in memberSnap.documents) {
                val docMembers = (doc.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()?.toSet() ?: emptySet()
                if (docMembers != targetSet) {
                    batch.update(doc.reference, mapOf("memberUids" to targetMembers))
                    ops++
                }
            }

            if (ops > 0) {
                batch.commit().await()
            }
            val key = security.cachedHouseKey(house.id)
                ?: security.ensureHouseKey(house.id, targetMembers)
            if (key != null) {
                runCatching { security.ensureKeyWraps(house.id, key, targetMembers) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "houses/${house.id}")
            Result.failure(e)
        }
    }

    suspend fun ensureHouseSecurity(house: House) {
        if (guestUid != null) return
        runCatching { security.ensureHouseAccess(house.id, house.memberUids) }
        val key = security.cachedHouseKey(house.id)
            ?: security.ensureHouseKey(house.id, house.memberUids)
            ?: return
        runCatching { encryptOwnMemberName(house.id, key) }
    }

    /** Warms the local key cache for every house so switching is immediate. */
    suspend fun prefetchHouseKeys(houses: List<House>) {
        if (guestUid != null) return
        houses.forEach { house ->
            runCatching { security.ensureHouseKey(house.id, house.memberUids) }
        }
    }

    /**
     * One-shot read used by the expiry-alert worker: active house name + decrypted items.
     */
    suspend fun loadActiveHouseItemsForAlerts(): Result<ExpiryAlertSnapshot> {
        if (guestUid != null) {
            return Result.success(
                ExpiryAlertSnapshot(
                    houseName = GuestStore.houses.value.firstOrNull()?.name ?: "La mia Casa",
                    items = GuestStore.items.value
                )
            )
        }
        return try {
            val uid = requireUserId()
            val userSnap = db.collection("users").document(uid).get().await()
            val activeHouseId = userSnap.getString("activeHouseId")
            val houseId = activeHouseId ?: run {
                val houses = db.collection("houses")
                    .whereArrayContains("memberUids", uid)
                    .limit(1)
                    .get()
                    .await()
                houses.documents.firstOrNull()?.id
            } ?: return Result.success(ExpiryAlertSnapshot("", emptyList()))

            val houseSnap = db.collection("houses").document(houseId).get().await()
            if (!houseSnap.exists()) return Result.success(ExpiryAlertSnapshot("", emptyList()))
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)

            val houseName = runCatching {
                val payload = houseSnap.getString("encPayload")
                val iv = houseSnap.getString("encIv")
                if (payload != null && iv != null) {
                    ContentCrypto.decrypt(key, payload, iv)["name"] as? String
                } else {
                    null
                }
            }.getOrNull().orEmpty().ifBlank { "Dispensa" }

            val itemsSnap = db.collection("houses").document(houseId).collection("items")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val items = itemsSnap.documents.mapNotNull { doc ->
                val item = doc.toObject(PantryItem::class.java) ?: return@mapNotNull null
                val payload = doc.getString("encPayload")
                val iv = doc.getString("encIv")
                if (payload != null && iv != null) {
                    runCatching { item.decryptContent(key, payload, iv) }.getOrElse { item }
                } else {
                    item
                }
            }
            Result.success(ExpiryAlertSnapshot(houseName, items))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMemberDisplayName(
        houseId: String,
        memberUserId: String,
        displayName: String
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.renameMember(displayName)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/members/$memberUserId"
        return try {
            val uid = requireUserId()
            require(uid == memberUserId) { "Puoi modificare solo il tuo nome." }
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Inserisci un nome." }
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val photoUrl = currentPhotoUrl()
            db.collection("houses").document(houseId).collection("members").document(memberUserId)
                .update(
                    encryptedFields(
                        key,
                        mapOf(
                            "displayName" to cleanName,
                            "photoUrl" to photoUrl
                        )
                    )
                )
                .await()
            lastMemberProfileSync[houseId] = cleanName + "|" + photoUrl
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeMemberFromHouse(
        houseId: String,
        memberUserId: String
    ): Result<Unit> {
        if (guestUid != null) return Result.success(Unit)
        val path = "houses/$houseId/members/$memberUserId"
        return try {
            val uid = requireUserId()
            val houseRef = db.collection("houses").document(houseId)
            val batch = db.batch()
            batch.update(
                houseRef,
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(memberUserId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(houseRef.collection("members").document(memberUserId))
            batch.commit().await()
            if (uid == memberUserId) {
                runCatching {
                    db.collection("users").document(uid)
                        .update(
                            mapOf(
                                "activeHouseId" to FieldValue.delete(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun encryptOwnMemberName(houseId: String, key: ByteArray) {
        val uid = currentUid() ?: return
        val user = auth.currentUser
        val name = if (guestUid != null) {
            "Ospite"
        } else {
            user?.displayName?.trim()?.takeIf { it.isNotBlank() }?.take(80)
                ?: user?.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }?.take(80)
                ?: "Utente"
        }
        val photoUrl = currentPhotoUrl()
        val signature = name + "|" + photoUrl
        if (lastMemberProfileSync[houseId] == signature) return
        val ref = db.collection("houses").document(houseId).collection("members").document(uid)
        val snapshot = runCatching { ref.get().await() }.getOrNull() ?: return
        if (!snapshot.exists()) return
        val encrypted = ContentCrypto.encrypt(
            key,
            mapOf(
                "displayName" to name,
                "photoUrl" to photoUrl
            )
        )
        ref.update(
            mapOf(
                "encPayload" to encrypted.payload,
                "encIv" to encrypted.iv,
                "encVersion" to 1
            )
        ).await()
        lastMemberProfileSync[houseId] = signature
    }

    // --- HOUSE DATA STREAMS ---

    fun observeMembers(houseId: String, userId: String): Flow<List<HouseMember>> =
        if (guestUid != null) GuestStore.members else flow {
        val uid = requireUserId()
        check(uid == userId && houseId.isNotBlank())
        val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
        val path = "houses/$houseId/members"
        emitAll(
            db.collection("houses").document(houseId).collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val member = doc.toObject(
                            HouseMember::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val payload = doc.getString("encPayload")
                        val iv = doc.getString("encIv")
                        if (payload != null && iv != null) {
                            runCatching { member.decryptName(key, payload, iv) }.getOrElse { member }
                        } else {
                            member
                        }
                    }.sortedBy { if (it.role == "OWNER") 0 else 1 }
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSpaces(houseId: String, userId: String): Flow<List<StorageSpace>> =
        if (guestUid != null) GuestStore.spaces else flow {
        val uid = requireUserId()
        check(uid == userId && houseId.isNotBlank())
        val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
        val path = "houses/$houseId/spaces"
        emitAll(
            db.collection("houses").document(houseId).collection("spaces")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val space = doc.toObject(
                            StorageSpace::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val payload = doc.getString("encPayload")
                        val iv = doc.getString("encIv")
                        if (payload != null && iv != null) {
                            runCatching { space.decryptContent(key, payload, iv) }.getOrElse { space }
                        } else {
                            space
                        }
                    }.sortedBy { it.sortOrder }
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeItems(houseId: String, userId: String): Flow<List<PantryItem>> =
        if (guestUid != null) GuestStore.items else flow {
        val uid = requireUserId()
        check(uid == userId && houseId.isNotBlank())
        val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
        val path = "houses/$houseId/items"
        emitAll(
            db.collection("houses").document(houseId).collection("items")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            PantryItem::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val payload = doc.getString("encPayload")
                        val iv = doc.getString("encIv")
                        if (payload != null && iv != null) {
                            runCatching { item.decryptContent(key, payload, iv) }.getOrElse { item }
                        } else {
                            item
                        }
                    }.sortedWith(
                        compareBy<PantryItem> {
                            if (it.expirationEpochDay < 0L) Long.MAX_VALUE else it.expirationEpochDay
                        }.thenBy { it.name.lowercase() }
                    )
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeShoppingItems(houseId: String, userId: String): Flow<List<ShoppingItem>> =
        if (guestUid != null) GuestStore.shopping else flow {
        val uid = requireUserId()
        check(uid == userId && houseId.isNotBlank())
        val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
        val path = "houses/$houseId/shoppingItems"
        emitAll(
            db.collection("houses").document(houseId).collection("shoppingItems")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            ShoppingItem::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val payload = doc.getString("encPayload")
                        val iv = doc.getString("encIv")
                        if (payload != null && iv != null) {
                            runCatching { item.decryptContent(key, payload, iv) }.getOrElse { item }
                        } else {
                            item
                        }
                    }.sortedWith(shoppingItemOrder)
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeShoppingLists(houseId: String, userId: String): Flow<List<ShoppingList>> =
        if (guestUid != null) GuestStore.shoppingLists else flow {
            val uid = requireUserId()
            check(uid == userId && houseId.isNotBlank())
            emitAll(
                db.collection("houses").document(houseId).collection("shoppingLists")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            doc.toObject(
                                ShoppingList::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )?.copy(name = doc.getString("name")?.take(40).orEmpty().ifBlank { "Spesa" })
                        }.sortedWith(compareBy<ShoppingList> { it.sortOrder }.thenBy { it.name.lowercase() })
                    }
                    .retryTransientPermissionDenied()
            )
        }

    fun observeSavedRecipes(houseId: String, userId: String): Flow<List<SavedRecipe>> =
        if (guestUid != null) GuestStore.recipes else flow {
        val uid = requireUserId()
        check(uid == userId && houseId.isNotBlank())
        val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
        val path = "houses/$houseId/recipes"
        emitAll(
            db.collection("houses").document(houseId).collection("recipes")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val recipe = doc.toObject(
                            SavedRecipe::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val payload = doc.getString("encPayload")
                        val iv = doc.getString("encIv")
                        if (payload != null && iv != null) {
                            runCatching { recipe.decryptContent(key, payload, iv) }.getOrElse { recipe }
                        } else {
                            recipe
                        }
                    }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePlannedMeals(houseId: String, userId: String): Flow<List<PlannedMeal>> =
        if (guestUid != null) GuestStore.plannedMeals else flow {
        val uid = requireUserId()
        check(uid == userId && houseId.isNotBlank())
        val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
        val path = "houses/$houseId/plannedMeals"
        emitAll(
            db.collection("houses").document(houseId).collection("plannedMeals")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val meal = doc.toObject(
                            PlannedMeal::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val payload = doc.getString("encPayload")
                        val iv = doc.getString("encIv")
                        if (payload != null && iv != null) {
                            runCatching { meal.decryptContent(key, payload, iv) }.getOrElse { meal }
                        } else {
                            meal
                        }
                    }.sortedWith(
                        compareBy<PlannedMeal> { it.dateEpochDay }.thenBy { mealSlotOrder(it.mealType) }
                    )
                }
                .retryTransientPermissionDenied()
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun mealSlotOrder(value: String): Int = when (value) {
        "BREAKFAST" -> 0
        "LUNCH" -> 1
        else -> 2
    }

    // --- STORAGE SPACES CRUD ---

    suspend fun addStorageSpace(
        houseId: String,
        memberUids: List<String>,
        name: String,
        description: String,
        iconKey: String,
        sortOrder: Int
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.addSpace(name, description, iconKey, sortOrder)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/spaces"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(40)
            val cleanDescription = description.trim().take(60)
            require(cleanName.isNotEmpty()) { "Inserisci un nome per lo spazio." }
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val validMembers = (memberUids + uid).distinct().take(20)
            val docRef = db.collection("houses").document(houseId).collection("spaces").document()
            docRef.set(
                mapOf(
                    "houseId" to houseId,
                    "iconKey" to iconKey,
                    "sortOrder" to sortOrder.coerceIn(0, 100),
                    "memberUids" to validMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ) + encryptedFields(
                    key,
                    mapOf("name" to cleanName, "description" to cleanDescription)
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStorageSpace(houseId: String, spaceId: String): Result<Unit> {
        if (guestUid != null) {
            val fallback = GuestStore.spaces.value.firstOrNull { it.id != spaceId }?.id.orEmpty()
            GuestStore.reassignAndDeleteSpace(spaceId, fallback)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/spaces/$spaceId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("spaces").document(spaceId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStorageSpace(
        houseId: String,
        spaceId: String,
        name: String,
        description: String,
        iconKey: String
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.updateSpace(spaceId, name, description, iconKey)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/spaces/$spaceId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(40)
            val cleanDescription = description.trim().take(60)
            require(cleanName.isNotEmpty()) { "Inserisci un nome per lo spazio." }
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            db.collection("houses").document(houseId).collection("spaces").document(spaceId)
                .update(
                    mapOf(
                        "iconKey" to iconKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ) + encryptedFields(
                        key,
                        mapOf("name" to cleanName, "description" to cleanDescription)
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Persists the new household order for the given space ids. */
    suspend fun reorderStorageSpaces(houseId: String, orderedIds: List<String>): Result<Unit> {
        if (orderedIds.isEmpty()) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.reorderSpaces(orderedIds)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/spaces"
        return try {
            requireUserId()
            val batch = db.batch()
            orderedIds.take(100).forEachIndexed { index, spaceId ->
                batch.update(
                    db.collection("houses").document(houseId).collection("spaces").document(spaceId),
                    mapOf(
                        "sortOrder" to index,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Moves every item of a space to [targetSpaceId] and then deletes the space.
     * The spaceId is a plaintext field, so no content re-encryption is required.
     */
    suspend fun reassignSpaceAndDelete(
        houseId: String,
        sourceSpaceId: String,
        targetSpaceId: String
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.reassignAndDeleteSpace(sourceSpaceId, targetSpaceId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/spaces/$sourceSpaceId"
        return try {
            val uid = requireUserId()
            val itemsRef = db.collection("houses").document(houseId).collection("items")
            val snapshot = itemsRef
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val itemsToMove = snapshot.documents.filter {
                it.getString("spaceId") == sourceSpaceId
            }
            val batch = db.batch()
            if (itemsToMove.isNotEmpty()) {
                require(targetSpaceId.isNotBlank()) { "Non c'è uno spazio di destinazione." }
                itemsToMove.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "spaceId" to targetSpaceId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.delete(
                db.collection("houses").document(houseId).collection("spaces").document(sourceSpaceId)
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PANTRY ITEMS CRUD ---

    suspend fun upsertPantryItem(
        houseId: String,
        memberUids: List<String>,
        item: PantryItem
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.upsertItem(item)
            return Result.success(Unit)
        }
        val isCreate = item.id.isBlank()
        val path = "houses/$houseId/items"
        return try {
            val uid = requireUserId()
            val cleanName = IngredientLineParser.capitalizeName(item.name).take(80)
            require(cleanName.isNotEmpty()) { "Il nome del prodotto è obbligatorio." }
            val qty = item.quantity.coerceIn(0.1, 10000.0)
            val pkg = item.packageSize.coerceIn(0.1, 10000.0)
            val minQty = item.minQuantity.coerceIn(0.0, 10000.0)
            val validUnit = Units.canonical(item.unit).take(16)
            val validCat = item.category.trim().ifBlank { "Dispensa" }.take(40)
            val validMembers = (memberUids + uid).distinct().take(20)
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val content = mapOf(
                "name" to cleanName,
                "brand" to item.brand?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "barcode" to item.barcode?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                "category" to validCat,
                "quantity" to qty,
                "unit" to validUnit,
                "packageSize" to pkg,
                "minQuantity" to minQty,
                "expirationEpochDay" to item.expirationEpochDay.coerceIn(-1L, 100000L),
                "expiryAlertDays" to item.expiryAlertDays.coerceIn(-1, 365),
                "notes" to item.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "imageUrl" to item.imageUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            ).filterValues { it != null }
            val encrypted = encryptedFields(key, content)

            val colRef = db.collection("houses").document(houseId).collection("items")
            if (isCreate) {
                // A restore recreates the document with its previous id. The
                // previous presence cannot be checked with a read, because the
                // security rules deny reads on documents that no longer exist.
                val docRef = if (item.id.isBlank()) colRef.document() else colRef.document(item.id)
                docRef.set(
                    mapOf(
                        "houseId" to houseId,
                        "spaceId" to item.spaceId,
                        "addedByUid" to uid,
                        "memberUids" to validMembers,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ) + encrypted
                ).await()
            } else {
                colRef.document(item.id).update(
                    mapOf(
                        "spaceId" to item.spaceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ) + encrypted
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isCreate) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun updateItemQuantity(
        houseId: String,
        itemId: String,
        newQuantity: Double
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.updateQuantity(itemId, newQuantity)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/items/$itemId"
        return try {
            requireUserId()
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val docRef = db.collection("houses").document(houseId).collection("items").document(itemId)
            if (newQuantity <= 0.0) {
                docRef.delete().await()
            } else {
                val snapshot = docRef.get().await()
                val payload = snapshot.getString("encPayload")
                val iv = snapshot.getString("encIv")
                if (payload != null && iv != null) {
                    val fields = ContentCrypto.decrypt(key, payload, iv).toMutableMap()
                    fields["quantity"] = newQuantity.coerceIn(0.1, 10000.0)
                    docRef.update(
                        encryptedFields(key, fields) +
                            mapOf("updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                } else {
                    docRef.update(
                        mapOf(
                            "quantity" to newQuantity.coerceIn(0.1, 10000.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePantryItem(houseId: String, itemId: String): Result<Unit> {
        if (guestUid != null) {
            GuestStore.deleteItem(itemId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/items/$itemId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("items").document(itemId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun movePantryItemToSpace(
        houseId: String,
        itemId: String,
        targetSpaceId: String
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.moveItem(itemId, targetSpaceId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/items/$itemId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("items").document(itemId)
                .update(
                    mapOf(
                        "spaceId" to targetSpaceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateItemExpiryAlertDays(
        houseId: String,
        itemId: String,
        days: Int
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.updateExpiryAlert(itemId, days)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/items/$itemId"
        return try {
            requireUserId()
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val docRef = db.collection("houses").document(houseId).collection("items").document(itemId)
            val snapshot = docRef.get().await()
            val payload = snapshot.getString("encPayload")
            val iv = snapshot.getString("encIv")
            if (payload != null && iv != null) {
                val fields = ContentCrypto.decrypt(key, payload, iv).toMutableMap()
                fields["expiryAlertDays"] = days.coerceIn(-1, 365)
                docRef.update(
                    encryptedFields(key, fields) +
                        mapOf("updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SMART SHOPPING LIST CRUD ---

    suspend fun createShoppingList(
        houseId: String,
        memberUids: List<String>,
        name: String,
        id: String? = null,
        sortOrder: Int = 0
    ): Result<Unit> {
        val clean = name.trim().take(40).ifBlank { "Spesa" }
        if (guestUid != null) {
            GuestStore.createShoppingList(clean, id, sortOrder)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingLists"
        return try {
            val uid = requireUserId()
            val validMembers = (memberUids + uid).distinct().take(20)
            val docRef = id?.takeIf { it.isNotBlank() }
                ?.let { db.collection("houses").document(houseId).collection("shoppingLists").document(it) }
                ?: db.collection("houses").document(houseId).collection("shoppingLists").document()
            docRef.set(
                mapOf(
                    "houseId" to houseId,
                    "name" to clean,
                    "sortOrder" to sortOrder.coerceIn(0, 100),
                    "memberUids" to validMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameShoppingList(
        houseId: String,
        listId: String,
        name: String,
        sortOrder: Int = 0
    ): Result<Unit> {
        val clean = name.trim().take(40).ifBlank { "Spesa" }
        if (guestUid != null) {
            GuestStore.renameShoppingList(listId, clean)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingLists/$listId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("houses").document(houseId)
                .collection("shoppingLists").document(listId)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf("name" to clean, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                val house = db.collection("houses").document(houseId).get().await()
                val members = house.get("memberUids") as? List<*> ?: listOf(uid)
                docRef.set(
                    mapOf(
                        "houseId" to houseId,
                        "name" to clean,
                        "sortOrder" to sortOrder.coerceIn(0, 100),
                        "memberUids" to (members.filterIsInstance<String>() + uid).distinct().take(20),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Persists the chip order for the shopping lists. */
    suspend fun reorderShoppingLists(houseId: String, ordered: List<ShoppingList>): Result<Unit> {
        if (ordered.size < 2) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.reorderShoppingLists(ordered)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingLists"
        return try {
            requireUserId()
            val limited = ordered.take(100)
            val createDefault = limited.any { it.id == "default" && it.createdAt == null } &&
                !db.collection("houses").document(houseId).collection("shoppingLists")
                    .document("default").get().await().exists()
            val houseMembers = if (createDefault) {
                val house = db.collection("houses").document(houseId).get().await()
                (house.get("memberUids") as? List<*>).orEmpty().filterIsInstance<String>()
            } else {
                emptyList()
            }
            val batch = db.batch()
            limited.forEachIndexed { index, list ->
                val sortOrder = index.coerceIn(0, 100)
                val docRef = db.collection("houses").document(houseId)
                    .collection("shoppingLists").document(list.id)
                if (createDefault && list.id == "default" && list.createdAt == null) {
                    val members = (houseMembers + list.memberUids).distinct().take(20)
                    batch.set(
                        docRef,
                        mapOf(
                            "houseId" to houseId,
                            "name" to list.name.trim().take(40).ifBlank { "Spesa" },
                            "sortOrder" to sortOrder,
                            "memberUids" to members,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        docRef,
                        mapOf(
                            "sortOrder" to sortOrder,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingList(houseId: String, listId: String): Result<Unit> {
        if (guestUid != null) {
            GuestStore.deleteShoppingList(listId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingLists/$listId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("shoppingLists")
                .document(listId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun moveShoppingItems(
        houseId: String,
        itemIds: Set<String>,
        targetListId: String
    ): Result<Unit> {
        if (itemIds.isEmpty()) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.moveShoppingItems(itemIds, targetListId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            requireUserId()
            val batch = db.batch()
            val target = targetListId.take(128).ifBlank { "default" }
            val collection = db.collection("houses").document(houseId).collection("shoppingItems")
            val key = runCatching { security.awaitHouseKey(houseId, timeoutMs = 5_000L) }.getOrNull()
            itemIds.take(400).forEach { id ->
                val ref = collection.document(id)
                val update = mutableMapOf<String, Any?>(
                    "listId" to target,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (key != null) {
                    // A moved item must not keep the drag position it had in the old list.
                    val snapshot = runCatching { ref.get().await() }.getOrNull()
                    val payload = snapshot?.getString("encPayload")
                    val iv = snapshot?.getString("encIv")
                    if (payload != null && iv != null) {
                        val fields = runCatching {
                            ContentCrypto.decrypt(key, payload, iv).toMutableMap()
                        }.getOrNull()
                        if (fields != null && fields.containsKey("position")) {
                            fields.remove("position")
                            update.putAll(encryptedFields(key, fields))
                        }
                    }
                }
                batch.update(ref, update)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Persists the manual drag-and-drop order for the active items of a shopping list. */
    suspend fun reorderShoppingItems(
        houseId: String,
        ordered: List<ShoppingItem>
    ): Result<Unit> {
        if (ordered.isEmpty()) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.reorderShopping(ordered.map { it.id })
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            requireUserId()
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val batch = db.batch()
            val collection = db.collection("houses").document(houseId).collection("shoppingItems")
            ordered.take(400).forEachIndexed { index, item ->
                batch.update(
                    collection.document(item.id),
                    encryptedFields(
                        key,
                        mapOf(
                            "name" to IngredientLineParser.capitalizeName(item.name).take(80),
                            "quantity" to item.quantity.coerceIn(0.1, 10000.0),
                            "unit" to Units.canonical(item.unit).take(16),
                            "packageSize" to item.packageSize.coerceIn(0.1, 10000.0),
                            "category" to item.category.trim().ifBlank { "Dispensa" }.take(40),
                            "suggestedSpaceId" to item.suggestedSpaceId.take(128),
                            "sourceReason" to item.sourceReason.take(60),
                            "sortIndex" to item.sortIndex,
                            "position" to index
                        )
                    ) + mapOf("updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addShoppingItem(
        houseId: String,
        memberUids: List<String>,
        name: String,
        quantity: Double = 1.0,
        unit: String = "pz",
        packageSize: Double = 1.0,
        category: String = "Dispensa",
        suggestedSpaceId: String = "",
        sourceReason: String = "MANUAL",
        listId: String = "default",
        sourceRecipeIds: List<String> = emptyList()
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.addShopping(
                name, quantity, unit, packageSize, category,
                suggestedSpaceId, sourceReason, listId, sourceRecipeIds
            )
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            val uid = requireUserId()
            val cleanName = IngredientLineParser.capitalizeName(name).take(80)
            require(cleanName.isNotEmpty()) { "Inserisci il nome del prodotto da comprare." }
            val validMembers = (memberUids + uid).distinct().take(20)
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val docRef = db.collection("houses").document(houseId)
                .collection("shoppingItems").document()
            docRef.set(
                mapOf(
                    "houseId" to houseId,
                    "checked" to false,
                    "listId" to listId.take(128).ifBlank { "default" },
                    "sourceRecipeIds" to sourceRecipeIds
                        .map { it.take(128) }
                        .distinct()
                        .take(10),
                    "addedByUid" to uid,
                    "memberUids" to validMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ) + encryptedFields(
                    key,
                    mapOf(
                        "name" to cleanName,
                        "quantity" to quantity.coerceIn(0.1, 10000.0),
                        "unit" to Units.canonical(unit).take(16),
                        "packageSize" to packageSize.coerceIn(0.1, 10000.0),
                        "category" to category.trim().ifBlank { "Dispensa" }.take(40),
                        "suggestedSpaceId" to suggestedSpaceId.take(128),
                        "sourceReason" to sourceReason.take(60),
                        "sortIndex" to 0
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShoppingItem(
        houseId: String,
        itemId: String,
        name: String,
        quantity: Double,
        unit: String,
        packageSize: Double = 1.0,
        category: String,
        suggestedSpaceId: String
    ): Result<Unit> {
        if (guestUid != null) {
            val current = GuestStore.shopping.value.firstOrNull { it.id == itemId }
                ?: return Result.failure(IllegalStateException("Prodotto non trovato."))
            GuestStore.updateShopping(
                current.copy(
                    name = name,
                    quantity = quantity,
                    unit = unit,
                    packageSize = packageSize,
                    category = category,
                    suggestedSpaceId = suggestedSpaceId
                )
            )
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems/$itemId"
        return try {
            requireUserId()
            val cleanName = IngredientLineParser.capitalizeName(name).take(80)
            require(cleanName.isNotEmpty()) { "Inserisci il nome del prodotto." }
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val docRef = db.collection("houses").document(houseId)
                .collection("shoppingItems").document(itemId)
            val snapshot = docRef.get().await()
            val payload = snapshot.getString("encPayload")
            val iv = snapshot.getString("encIv")
            if (payload != null && iv != null) {
                val fields = ContentCrypto.decrypt(key, payload, iv).toMutableMap()
                fields["name"] = cleanName
                fields["quantity"] = quantity.coerceIn(0.1, 10000.0)
                fields["unit"] = Units.canonical(unit).take(16)
                fields["packageSize"] = packageSize.coerceIn(0.1, 10000.0)
                fields["category"] = category.trim().ifBlank { "Dispensa" }.take(40)
                fields["suggestedSpaceId"] = suggestedSpaceId.take(128)
                docRef.update(
                    encryptedFields(key, fields) +
                        mapOf("updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "quantity" to quantity.coerceIn(0.1, 10000.0),
                        "unit" to Units.canonical(unit).take(16),
                        "category" to category.trim().ifBlank { "Dispensa" }.take(40),
                        "suggestedSpaceId" to suggestedSpaceId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addIngredientsToShoppingList(
        houseId: String,
        memberUids: List<String>,
        ingredients: List<String>,
        defaultSpaceId: String,
        sourceReason: String = "AI_RECIPE",
        listId: String = "default",
        sourceRecipeIds: List<String> = emptyList()
    ): Result<Int> {
        val cleanRecipeIds = sourceRecipeIds.map { it.take(128) }.distinct().take(10)
        if (guestUid != null) {
            return Result.success(
                GuestStore.addIngredients(
                    ingredients, defaultSpaceId, sourceReason, listId, cleanRecipeIds
                )
            )
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            val uid = requireUserId()
            val validMembers = (memberUids + uid).distinct().take(20)
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val batch = db.batch()
            var count = 0
            val col = db.collection("houses").document(houseId).collection("shoppingItems")
            for (parsed in com.carlese.dispensa.app.util.IngredientMatcher.mergeForShopping(ingredients)) {
                val cleanName = parsed.name.take(80)
                if (cleanName.isNotEmpty()) {
                    val orderIndex = count
                    batch.set(
                        col.document(),
                        mapOf(
                            "houseId" to houseId,
                            "checked" to false,
                            "sourceRecipeIds" to cleanRecipeIds,
                            "addedByUid" to uid,
                            "memberUids" to validMembers,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ) + encryptedFields(
                            key,
                            mapOf(
                                "name" to cleanName,
                                "quantity" to parsed.quantity.coerceIn(0.1, 10000.0),
                                "unit" to parsed.unit.take(16),
                                "packageSize" to 1.0,
                                "category" to if (sourceReason == "PLANNING") "Planning" else "Ricetta AI",
                                "suggestedSpaceId" to defaultSpaceId.take(128),
                                "sourceReason" to sourceReason.take(60),
                                "listId" to listId.take(128).ifBlank { "default" },
                                "sortIndex" to orderIndex
                            )
                        )
                    )
                    count++
                }
            }
            if (count > 0) batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun linkShoppingItemsToRecipe(
        houseId: String,
        itemIds: List<String>,
        recipeId: String
    ): Result<Unit> {
        val cleanRecipeId = recipeId.take(128)
        if (cleanRecipeId.isBlank() || itemIds.isEmpty()) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.linkShoppingToRecipe(itemIds.toSet(), cleanRecipeId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            requireUserId()
            val batch = db.batch()
            val col = db.collection("houses").document(houseId).collection("shoppingItems")
            itemIds.distinct().take(200).forEach { itemId ->
                batch.update(
                    col.document(itemId),
                    "sourceRecipeIds",
                    FieldValue.arrayUnion(cleanRecipeId)
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlinkRecipeFromShoppingItems(
        houseId: String,
        recipeId: String,
        itemIds: List<String>
    ): Result<Unit> {
        val cleanRecipeId = recipeId.take(128)
        if (cleanRecipeId.isBlank()) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.unlinkRecipeFromShopping(cleanRecipeId)
            return Result.success(Unit)
        }
        if (itemIds.isEmpty()) return Result.success(Unit)
        val path = "houses/$houseId/shoppingItems"
        return try {
            requireUserId()
            val batch = db.batch()
            val col = db.collection("houses").document(houseId).collection("shoppingItems")
            itemIds.distinct().take(200).forEach { itemId ->
                batch.update(
                    col.document(itemId),
                    "sourceRecipeIds",
                    FieldValue.arrayRemove(cleanRecipeId)
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShoppingItemChecked(
        houseId: String,
        itemId: String,
        checked: Boolean
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.toggleShopping(itemId, checked)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems/$itemId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("shoppingItems")
                .document(itemId)
                .update(
                    mapOf(
                        "checked" to checked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(houseId: String, itemId: String): Result<Unit> {
        if (guestUid != null) {
            GuestStore.deleteShopping(itemId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems/$itemId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("shoppingItems")
                .document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItems(houseId: String, itemIds: List<String>): Result<Unit> {
        if (itemIds.isEmpty()) return Result.success(Unit)
        if (guestUid != null) {
            GuestStore.deleteShoppingItems(itemIds)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            requireUserId()
            val batch = db.batch()
            itemIds.distinct().take(400).forEach { itemId ->
                batch.delete(
                    db.collection("houses").document(houseId).collection("shoppingItems")
                        .document(itemId)
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun moveCheckedShoppingToPantry(
        houseId: String,
        memberUids: List<String>,
        checkedItems: List<ShoppingItem>,
        fallbackSpaceId: String,
        defaultExpirationEpochDay: Long
    ): Result<Int> {
        if (guestUid != null) {
            return Result.success(
                GuestStore.moveCheckedToPantry(
                    checkedItems,
                    fallbackSpaceId,
                    defaultExpirationEpochDay
                )
            )
        }
        val path = "houses/$houseId/shoppingItems"
        return try {
            val uid = requireUserId()
            val validMembers = (memberUids + uid).distinct().take(20)
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val houseRef = db.collection("houses").document(houseId)
            val batch = db.batch()
            var moved = 0
            for (shop in checkedItems) {
                if (shop.id.isBlank()) continue
                val targetSpace = fallbackSpaceId.ifBlank { shop.suggestedSpaceId }
                if (targetSpace.isBlank()) continue
                val packaging = Units.pantryPackaging(
                    shop.quantity,
                    shop.packageSize,
                    shop.unit
                )
                val newItemRef = houseRef.collection("items").document()
                batch.set(
                    newItemRef,
                    mapOf(
                        "houseId" to houseId,
                        "spaceId" to targetSpace,
                        "addedByUid" to uid,
                        "memberUids" to validMembers,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ) + encryptedFields(
                        key,
                        mapOf(
                            "name" to IngredientLineParser.capitalizeName(shop.name).take(80),
                            "category" to shop.category.ifBlank { "Dispensa" }.take(40),
                            "quantity" to packaging.first.coerceIn(0.1, 10000.0),
                            "unit" to Units.canonical(shop.unit).take(16),
                            "packageSize" to packaging.second.coerceIn(0.1, 10000.0),
                            "minQuantity" to 0.0,
                            "expirationEpochDay" to defaultExpirationEpochDay
                        )
                    )
                )
                batch.delete(houseRef.collection("shoppingItems").document(shop.id))
                moved++
            }
            if (moved > 0) batch.commit().await()
            Result.success(moved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SAVED AI RECIPES ---

    suspend fun saveRecipe(
        houseId: String,
        memberUids: List<String>,
        recipe: GeneratedRecipeSuggestion,
        dishType: String = "",
        manual: Boolean = false
    ): Result<Unit> {
        val cleanRecipe = recipe.copy(
            title = recipe.title.trim().take(120).withCapitalInitial()
        )
        if (guestUid != null) {
            GuestStore.saveRecipe(cleanRecipe, dishType, manual)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/recipes"
        return try {
            val uid = requireUserId()
            val validMembers = (memberUids + uid).distinct().take(20)
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val docRef = db.collection("houses").document(houseId).collection("recipes").document()
            docRef.set(
                mapOf(
                    "houseId" to houseId,
                    "createdByUid" to uid,
                    "memberUids" to validMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ) + encryptedFields(
                    key,
                    mapOf(
                        "title" to cleanRecipe.title,
                        "description" to recipe.description.trim().take(400),
                        "prepTimeMinutes" to recipe.prepTimeMinutes.coerceIn(1, 600),
                        "servings" to recipe.servings.coerceIn(1, 30),
                        "difficulty" to recipe.difficulty.trim().ifBlank { "Facile" }.take(30),
                        "availableIngredients" to recipe.availableIngredients.take(40),
                        "missingIngredients" to recipe.missingIngredients.take(40),
                        "steps" to recipe.steps.take(40),
                        "dishType" to dishType.take(24),
                        "manual" to if (manual) 1 else 0,
                        "sourceUrl" to recipe.sourceUrl.take(2048),
                        "sourceName" to recipe.sourceName.take(80),
                        "sourceLanguage" to recipe.sourceLanguage.take(8),
                        "imageUrl" to recipe.imageUrl.take(2048),
                        "originalTitle" to recipe.originalTitle.take(120),
                        "originalDescription" to recipe.originalDescription.take(400),
                        "originalIngredients" to recipe.originalIngredients.take(40),
                        "originalSteps" to recipe.originalSteps.take(60)
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Updates the editable recipe metadata (title, time, servings, difficulty, dish type). */
    suspend fun updateRecipeDetails(
        houseId: String,
        recipe: SavedRecipe,
        title: String,
        availableIngredients: List<String>,
        missingIngredients: List<String>,
        prepTimeMinutes: Int,
        servings: Int,
        difficulty: String,
        dishType: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120).withCapitalInitial()
        if (guestUid != null) {
            GuestStore.updateRecipe(
                recipe.id, cleanTitle, availableIngredients, missingIngredients,
                prepTimeMinutes, servings, difficulty, dishType
            )
            return Result.success(Unit)
        }
        val path = "houses/$houseId/recipes/${recipe.id}"
        return try {
            requireUserId()
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val encrypted = ContentCrypto.encrypt(
                key,
                mapOf(
                    "title" to cleanTitle,
                    "description" to recipe.description.trim().take(400),
                    "prepTimeMinutes" to prepTimeMinutes.coerceIn(1, 600),
                    "servings" to servings.coerceIn(1, 30),
                    "difficulty" to difficulty.trim().ifBlank { "Facile" }.take(30),
                    "availableIngredients" to availableIngredients.take(40),
                    "missingIngredients" to missingIngredients.take(40),
                    "steps" to recipe.steps.take(40),
                    "dishType" to dishType.take(24),
                    "manual" to if (recipe.manual) 1 else 0,
                    "sourceUrl" to recipe.sourceUrl.take(2048),
                    "sourceName" to recipe.sourceName.take(80),
                    "sourceLanguage" to recipe.sourceLanguage.take(8),
                    "imageUrl" to recipe.imageUrl.take(2048),
                    "originalTitle" to recipe.originalTitle.take(120),
                    "originalDescription" to recipe.originalDescription.take(400),
                    "originalIngredients" to recipe.originalIngredients.take(40),
                    "originalSteps" to recipe.originalSteps.take(60)
                )
            )
            db.collection("houses").document(houseId).collection("recipes")
                .document(recipe.id)
                .update(
                    mapOf(
                        "encPayload" to encrypted.payload,
                        "encIv" to encrypted.iv,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePlannedMeal(
        houseId: String,
        memberUids: List<String>,
        meal: PlannedMeal
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.addPlannedMeal(meal)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/plannedMeals"
        return try {
            val uid = requireUserId()
            val validMembers = (memberUids + uid).distinct().take(20)
            val key = security.awaitHouseKey(houseId, timeoutMs = 15_000L)
            val slot = meal.mealType.takeIf { it in setOf("BREAKFAST", "LUNCH", "DINNER") } ?: "DINNER"
            val docRef = db.collection("houses").document(houseId).collection("plannedMeals").document()
            docRef.set(
                mapOf(
                    "houseId" to houseId,
                    "dateEpochDay" to meal.dateEpochDay.coerceIn(0L, 100000L),
                    "mealType" to slot,
                    "recipeId" to (meal.recipeId ?: "").take(128),
                    "manual" to meal.manual,
                    "addedByUid" to uid,
                    "memberUids" to validMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ) + encryptedFields(
                    key,
                    mapOf(
                        "title" to meal.title.trim().take(120),
                        "description" to meal.description.trim().take(400),
                        "prepTimeMinutes" to meal.prepTimeMinutes.coerceIn(1, 600),
                        "servings" to meal.servings.coerceIn(1, 30),
                        "difficulty" to meal.difficulty.trim().ifBlank { "Facile" }.take(30),
                        "dishType" to meal.dishType.take(24),
                        "availableIngredients" to meal.availableIngredients.take(40),
                        "missingIngredients" to meal.missingIngredients.take(40),
                        "steps" to meal.steps.take(40)
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlannedMealPosition(
        houseId: String,
        mealId: String,
        dateEpochDay: Long,
        mealType: String
    ): Result<Unit> {
        if (guestUid != null) {
            GuestStore.updatePlannedMealPosition(mealId, dateEpochDay, mealType)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/plannedMeals/$mealId"
        return try {
            requireUserId()
            val slot = mealType.takeIf { it in setOf("BREAKFAST", "LUNCH", "DINNER") } ?: "DINNER"
            db.collection("houses").document(houseId).collection("plannedMeals").document(mealId)
                .update(
                    mapOf(
                        "dateEpochDay" to dateEpochDay.coerceIn(0L, 100000L),
                        "mealType" to slot,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlannedMeal(houseId: String, mealId: String): Result<Unit> {
        if (guestUid != null) {
            GuestStore.deletePlannedMeal(mealId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/plannedMeals/$mealId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("plannedMeals").document(mealId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedRecipe(houseId: String, recipeId: String): Result<Unit> {
        if (guestUid != null) {
            GuestStore.deleteRecipe(recipeId)
            return Result.success(Unit)
        }
        val path = "houses/$houseId/recipes/$recipeId"
        return try {
            requireUserId()
            db.collection("houses").document(houseId).collection("recipes").document(recipeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && currentUid() == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}

private data class DefaultSpace(
    val name: String,
    val description: String,
    val iconKey: String,
    val sortOrder: Int
)
