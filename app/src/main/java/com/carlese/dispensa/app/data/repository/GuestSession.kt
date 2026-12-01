package com.carlese.dispensa.app.data.repository

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local-only guest profile.
 *
 * Guest data is kept in the Firestore SDK's on-device cache while the network is disabled,
 * so nothing is written to Firebase. The same Firestore repository code is reused, but all
 * reads/writes stay local to this installation.
 */
object GuestSession {
    private const val PREFS = "dispensa_guest_session"
    private const val KEY_ACTIVE = "active"
    private const val GUEST_UID = "local_guest"

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    fun initialize(context: Context) {
        val active = prefs(context).getBoolean(KEY_ACTIVE, false)
        _active.value = active
        if (active) {
            GuestStore.initialize(context)
            runCatching { Firebase.firestore.disableNetwork() }
        } else {
            runCatching { Firebase.firestore.enableNetwork() }
        }
    }

    fun isActive(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ACTIVE, false)

    fun uid(): String = GUEST_UID

    fun houseId(): String = GuestStore.HOUSE_ID

    fun uidOrNull(context: Context): String? =
        if (isActive(context)) GUEST_UID else null

    fun start(context: Context) {
        runCatching { Firebase.auth.signOut() }
        GuestStore.initialize(context)
        prefs(context).edit().putBoolean(KEY_ACTIVE, true).apply()
        _active.value = true
        applyNetworkMode(context)
    }

    fun stop(context: Context) {
        prefs(context).edit().putBoolean(KEY_ACTIVE, false).apply()
        _active.value = false
        // Restore Firebase networking for a possible Google session.
        runCatching { Firebase.firestore.enableNetwork() }
    }

    private fun applyNetworkMode(context: Context) {
        if (isActive(context)) {
            // Never send the guest's local data to Firebase.
            runCatching { Firebase.firestore.disableNetwork() }
        } else {
            runCatching { Firebase.firestore.enableNetwork() }
        }
    }

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
