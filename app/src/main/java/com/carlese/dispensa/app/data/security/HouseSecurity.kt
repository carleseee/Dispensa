package com.carlese.dispensa.app.data.security

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Owns the E2EE lifecycle for a house:
 * - generates a random AES-256 key per house;
 * - wraps it with each member device's RSA public key;
 * - publishes this device's public key so other members can wrap the house key.
 *
 * Firestore never sees the plaintext house key or the plaintext content.
 */
class HouseSecurity(
    context: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val guestUid: String? = null
) {
    private val deviceKeys = DeviceKeyManager(context)
    private val keyStore = HouseKeyStore(context)
    private val keyMutex = Mutex()

    val deviceId: String get() = deviceKeys.deviceId

    private fun currentUid(): String? =
        auth.currentUser?.takeIf { !it.isAnonymous }?.uid ?: guestUid

    fun newHouseKey(): ByteArray = ContentCrypto.newHouseKey()

    fun cachedHouseKey(houseId: String): ByteArray? = keyStore.load(houseId)

    suspend fun saveHouseKey(houseId: String, key: ByteArray) = withContext(Dispatchers.IO) {
        keyStore.save(houseId, key)
    }

    suspend fun publishDeviceKey() {
        val uid = currentUid() ?: return
        deviceKeys.ensureKeyPair()
        val publicKey = deviceKeys.publicKeyBase64()
        val userRef = db.collection("userKeys").document(uid)
        userRef.set(
            mapOf(
                "userId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        userRef.collection("devices").document(deviceId).set(
            mapOf(
                "userId" to uid,
                "deviceId" to deviceId,
                "publicKey" to publicKey,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    /**
     * Returns the house key for this device, creating it when the house has no key yet.
     * Returns null when the key exists but has not been wrapped for this device yet.
     */
    suspend fun ensureHouseKey(houseId: String, memberUids: List<String>): ByteArray? {
        keyStore.load(houseId)?.let { return it }
        return keyMutex.withLock {
            keyStore.load(houseId)?.let { return@withLock it }
            val uid = currentUid() ?: return@withLock null

            val ownWrap = fetchOwnWrap(houseId, uid)
            if (ownWrap != null) {
                val key = runCatching { deviceKeys.unwrapKey(ownWrap) }.getOrNull()
                if (key != null) {
                    saveHouseKey(houseId, key)
                    return@withLock key
                }
            }

            // Brand-new or legacy house: no wrapped key exists yet, so create one.
            val hasNoWraps = runCatching {
                db.collection("houses").document(houseId)
                    .collection("keys")
                    .limit(1)
                    .get()
                    .await()
                    .isEmpty
            }.getOrNull()
            if (hasNoWraps == true) {
                val key = ContentCrypto.newHouseKey()
                saveHouseKey(houseId, key)
                runCatching {
                    publishDeviceKey()
                    writeWrap(houseId, uid, deviceId, key, deviceKeys.publicKeyBase64())
                    ensureKeyWraps(houseId, key, memberUids)
                }
                return@withLock key
            }
            null
        }
    }

    /**
     * Waits until an existing member has wrapped the house key for this device.
     */
    suspend fun awaitHouseKey(houseId: String, timeoutMs: Long = 120_000L): ByteArray {
        keyStore.load(houseId)?.let { return it }
        val houseSnap = runCatching {
            db.collection("houses").document(houseId).get().await()
        }.getOrNull()
        val members = (houseSnap?.get("memberUids") as? List<*>)
            ?.mapNotNull { it as? String }
            ?: emptyList()
        ensureHouseKey(houseId, members)?.let { return it }

        val uid = currentUid() ?: throw HouseKeyUnavailableException()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val wrapped = fetchOwnWrap(houseId, uid)
            if (wrapped != null) {
                val key = runCatching { deviceKeys.unwrapKey(wrapped) }.getOrNull()
                if (key != null) {
                    saveHouseKey(houseId, key)
                    return key
                }
            }
            delay(1000)
        }
        android.util.Log.w(
            "HouseSecurity",
            "House key unavailable for house $houseId (device=${deviceId.take(8)}…): " +
                "no wrapped key found within ${timeoutMs}ms"
        )
        throw HouseKeyUnavailableException()
    }

    /**
     * Wraps the house key for every published device of every member.
     * Any member can do this; a malicious member could only deny access, not read content.
     */
    suspend fun ensureKeyWraps(houseId: String, houseKey: ByteArray, memberUids: List<String>) {
        for (memberUid in memberUids.distinct()) {
            val devices = runCatching {
                db.collection("userKeys").document(memberUid)
                    .collection("devices")
                    .get()
                    .await()
            }.getOrNull() ?: continue
            for (device in devices.documents) {
                val memberDeviceId = device.getString("deviceId") ?: device.id
                val publicKey = device.getString("publicKey") ?: continue
                val wrapRef = wrapRef(houseId, memberUid, memberDeviceId)
                val exists = runCatching { wrapRef.get().await().exists() }.getOrDefault(false)
                if (!exists) {
                    runCatching {
                        writeWrap(houseId, memberUid, memberDeviceId, houseKey, publicKey)
                    }
                }
            }
        }

        val uid = currentUid() ?: return
        val ownRef = wrapRef(houseId, uid, deviceId)
        if (runCatching { !ownRef.get().await().exists() }.getOrDefault(false)) {
            runCatching {
                writeWrap(houseId, uid, deviceId, houseKey, deviceKeys.publicKeyBase64())
            }
        }
    }

    /**
     * Ensures this device is registered and, when possible, that every member device
     * has a wrapped copy of the house key.
     */
    suspend fun ensureHouseAccess(houseId: String, memberUids: List<String>) {
        runCatching { publishDeviceKey() }
        val key = cachedHouseKey(houseId)
            ?: ensureHouseKey(houseId, memberUids)
            ?: return
        runCatching { ensureKeyWraps(houseId, key, memberUids) }
    }

    /**
     * Generates a recovery phrase and stores the wrapped house key in the house document.
     * Returns the phrase to show to the owner exactly once.
     */
    suspend fun setupRecovery(houseId: String): String? {
        val key = keyStore.load(houseId) ?: ensureHouseKey(houseId, houseMembers(houseId)) ?: return null
        val phrase = RecoveryManager.generatePhrase()
        val wrapped = withContext(Dispatchers.IO) { RecoveryManager.wrap(key, phrase) }
        db.collection("houses").document(houseId).update(
            mapOf(
                "recoverySalt" to wrapped.salt,
                "recoveryIv" to wrapped.iv,
                "recoveryWrappedKey" to wrapped.wrappedKey,
                "recoveryVersion" to 1
            )
        ).await()
        return phrase
    }

    /**
     * Recovers the house key from a user-provided recovery phrase and re-wraps it for this device.
     */
    suspend fun recoverHouseKey(houseId: String, phrase: String): ByteArray? {
        val snapshot = runCatching {
            db.collection("houses").document(houseId).get().await()
        }.getOrNull() ?: return null
        val salt = snapshot.getString("recoverySalt") ?: return null
        val iv = snapshot.getString("recoveryIv") ?: return null
        val wrapped = snapshot.getString("recoveryWrappedKey") ?: return null
        val key = withContext(Dispatchers.IO) {
            runCatching { RecoveryManager.unwrap(phrase, salt, iv, wrapped) }.getOrNull()
        } ?: return null

        saveHouseKey(houseId, key)
        val uid = currentUid()
        if (uid != null) {
            runCatching { publishDeviceKey() }
            runCatching { writeWrap(houseId, uid, deviceId, key, deviceKeys.publicKeyBase64()) }
        }
        return key
    }

    private suspend fun houseMembers(houseId: String): List<String> =
        runCatching { db.collection("houses").document(houseId).get().await() }
            .getOrNull()
            ?.get("memberUids")
            ?.let { list -> (list as? List<*>)?.mapNotNull { it as? String } }
            ?: emptyList()

    private suspend fun fetchOwnWrap(houseId: String, uid: String): String? {
        val snapshot = runCatching {
            wrapRef(houseId, uid, deviceId).get().await()
        }.getOrNull() ?: return null
        if (!snapshot.exists()) return null
        return snapshot.getString("wrappedKey")
    }

    private suspend fun writeWrap(
        houseId: String,
        uid: String,
        memberDeviceId: String,
        houseKey: ByteArray,
        publicKeyBase64: String
    ) {
        wrapRef(houseId, uid, memberDeviceId).set(
            mapOf(
                "userId" to uid,
                "deviceId" to memberDeviceId,
                "wrappedKey" to deviceKeys.wrapKey(houseKey, publicKeyBase64),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun wrapRef(houseId: String, uid: String, memberDeviceId: String) =
        db.collection("houses").document(houseId)
            .collection("keys")
            .document("${uid}_$memberDeviceId")
}
