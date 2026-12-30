package com.dropora.app.data

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Collections

/**
 * Callbacks invoked when Cloud Firestore pushes real-time updates to the local repository.
 */
data class FirebaseSyncCallbacks(
    val onProfile: (AppSettings) -> Unit,
    val onDrops: (List<DropItem>) -> Unit,
    val onHubs: (List<DropHub>) -> Unit,
    val onReliefRequests: (List<ReliefRequest>) -> Unit,
    val onReliefResources: (List<ReliefResource>) -> Unit,
    val onVolunteers: (List<VolunteerProfile>) -> Unit,
    val onAllocations: (List<MaterialAllocation>) -> Unit,
    val onRouteStops: (List<RouteStop>) -> Unit,
    val onPersonalContacts: (List<EmergencyContact>) -> Unit
)

/**
 * Safe runtime wrapper around Firebase Auth, Cloud Firestore, and Firebase Analytics.
 *
 * When `app/google-services.json` is not present, [isConfigured] is false and every call
 * gracefully falls back to offline/local mode without crashing.
 */
class FirebaseService(context: Context) {

    private val appContext = context.applicationContext

    val isConfigured: Boolean = runCatching {
        FirebaseApp.getApps(appContext).isNotEmpty() ||
            FirebaseApp.initializeApp(appContext) != null
    }.getOrDefault(false)

    private val auth: FirebaseAuth? = if (isConfigured) {
        runCatching { FirebaseAuth.getInstance() }.getOrNull()
    } else {
        null
    }

    private val firestore: FirebaseFirestore? = if (isConfigured) {
        runCatching {
            FirebaseFirestore.getInstance().apply {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
        }.getOrNull()
    } else {
        null
    }

    private val analytics: FirebaseAnalytics? = if (isConfigured) {
        runCatching { FirebaseAnalytics.getInstance(appContext) }.getOrNull()
    } else {
        null
    }

    private val listeners = mutableListOf<ListenerRegistration>()
    private val syncedCollections: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private val _syncState = MutableStateFlow(
        FirebaseSyncState(
            status = if (isConfigured) FirebaseSyncStatus.OFFLINE else FirebaseSyncStatus.NOT_CONFIGURED,
            isConfigured = isConfigured,
            isAuthenticated = auth?.currentUser != null,
            userId = auth?.currentUser?.uid
        )
    )
    val syncState: StateFlow<FirebaseSyncState> = _syncState.asStateFlow()

    fun currentUserId(): String? = auth?.currentUser?.uid

    // ------------------------------------------------------------------------
    // Firebase Authentication
    // ------------------------------------------------------------------------

    fun signInWithEmail(
        email: String,
        password: String,
        onResult: (Result<String>) -> Unit = {}
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onResult(Result.failure(IllegalStateException("Firebase is not configured")))
            return
        }
        firebaseAuth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid.orEmpty()
                _syncState.update {
                    it.copy(
                        isAuthenticated = true,
                        userId = uid.ifEmpty { null },
                        lastError = null
                    )
                }
                logEvent("login", mapOf("method" to "email"))
                onResult(Result.success(uid))
            }
            .addOnFailureListener { error ->
                _syncState.update { it.copy(lastError = error.localizedMessage) }
                onResult(Result.failure(error))
            }
    }

    fun signUpWithEmail(
        fullName: String,
        email: String,
        password: String,
        onResult: (Result<String>) -> Unit = {}
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onResult(Result.failure(IllegalStateException("Firebase is not configured")))
            return
        }
        firebaseAuth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user != null && fullName.isNotBlank()) {
                    val profile = UserProfileChangeRequest.Builder()
                        .setDisplayName(fullName.trim())
                        .build()
                    user.updateProfile(profile)
                }
                val uid = user?.uid.orEmpty()
                _syncState.update {
                    it.copy(
                        isAuthenticated = true,
                        userId = uid.ifEmpty { null },
                        lastError = null
                    )
                }
                logEvent("sign_up", mapOf("method" to "email"))
                onResult(Result.success(uid))
            }
            .addOnFailureListener { error ->
                _syncState.update { it.copy(lastError = error.localizedMessage) }
                onResult(Result.failure(error))
            }
    }

    fun signInAnonymously(onResult: (Result<String>) -> Unit = {}) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onResult(Result.failure(IllegalStateException("Firebase is not configured")))
            return
        }
        firebaseAuth.signInAnonymously()
            .addOnSuccessListener { result ->
                val uid = result.user?.uid.orEmpty()
                _syncState.update {
                    it.copy(
                        isAuthenticated = true,
                        userId = uid.ifEmpty { null },
                        lastError = null
                    )
                }
                logEvent("login", mapOf("method" to "anonymous"))
                onResult(Result.success(uid))
            }
            .addOnFailureListener { error ->
                _syncState.update { it.copy(lastError = error.localizedMessage) }
                onResult(Result.failure(error))
            }
    }

    fun sendPasswordResetEmail(
        email: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            onResult(Result.failure(IllegalStateException("Firebase is not configured")))
            return
        }
        firebaseAuth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener {
                logEvent("password_reset_requested")
                onResult(Result.success(Unit))
            }
            .addOnFailureListener { error ->
                onResult(Result.failure(error))
            }
    }

    fun signOut() {
        stopRealtimeListeners()
        auth?.signOut()
        syncedCollections.clear()
        _syncState.update {
            it.copy(
                status = if (isConfigured) FirebaseSyncStatus.OFFLINE else FirebaseSyncStatus.NOT_CONFIGURED,
                isAuthenticated = false,
                userId = null,
                syncedCollectionsCount = 0
            )
        }
        logEvent("logout")
    }

    // ------------------------------------------------------------------------
    // Cloud Firestore CRUD
    // ------------------------------------------------------------------------

    fun upsertDocument(collection: String, documentId: String, data: Map<String, Any?>) {
        val db = firestore ?: return
        db.collection(collection)
            .document(documentId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { markSynced(collection) }
            .addOnFailureListener { error -> markError(error) }
    }

    fun deleteDocument(collection: String, documentId: String) {
        val db = firestore ?: return
        db.collection(collection)
            .document(documentId)
            .delete()
            .addOnSuccessListener { markSynced(collection) }
            .addOnFailureListener { error -> markError(error) }
    }

    fun upsertUserSubDocument(subCollection: String, documentId: String, data: Map<String, Any?>) {
        val db = firestore ?: return
        val uid = currentUserId() ?: return
        db.collection(FirebaseCollections.USERS)
            .document(uid)
            .collection(subCollection)
            .document(documentId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { markSynced(subCollection) }
            .addOnFailureListener { error -> markError(error) }
    }

    fun deleteUserSubDocument(subCollection: String, documentId: String) {
        val db = firestore ?: return
        val uid = currentUserId() ?: return
        db.collection(FirebaseCollections.USERS)
            .document(uid)
            .collection(subCollection)
            .document(documentId)
            .delete()
            .addOnSuccessListener { markSynced(subCollection) }
            .addOnFailureListener { error -> markError(error) }
    }

    fun upsertProfile(settings: AppSettings) {
        val uid = currentUserId() ?: return
        upsertDocument(
            collection = FirebaseCollections.USERS,
            documentId = uid,
            data = FirebaseMapper.settingsToProfileMap(settings)
        )
    }

    fun logReportExport(format: String, recordCount: Int, userName: String) {
        val db = firestore ?: return
        val entry = mapOf(
            "format" to format,
            "recordCount" to recordCount,
            "exportedBy" to userName,
            "userId" to (currentUserId() ?: "local"),
            "timestampMillis" to System.currentTimeMillis()
        )
        db.collection(FirebaseCollections.REPORTS_LOGS)
            .add(entry)
        logEvent(
            "report_exported",
            mapOf("format" to format, "record_count" to recordCount.toString())
        )
    }

    // ------------------------------------------------------------------------
    // Real-time Listeners & Full Batch Sync
    // ------------------------------------------------------------------------

    fun startRealtimeListeners(
        fallbackSettings: () -> AppSettings,
        callbacks: FirebaseSyncCallbacks
    ) {
        val db = firestore ?: return
        val uid = currentUserId() ?: return
        stopRealtimeListeners()

        _syncState.update {
            it.copy(
                status = FirebaseSyncStatus.CONNECTING,
                isAuthenticated = true,
                userId = uid,
                lastError = null
            )
        }

        // 1. Profile & Settings
        listeners += db.collection(FirebaseCollections.USERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                val data = snapshot?.data
                if (data != null) {
                    callbacks.onProfile(FirebaseMapper.profileMapToSettings(data, fallbackSettings()))
                }
                markSynced(FirebaseCollections.USERS)
            }

        // 2. Drops
        listeners += db.collection(FirebaseCollections.DROPS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<DropItem>(it) } }
                        .sortedByDescending { it.createdAtMillis }
                    if (items.isNotEmpty()) callbacks.onDrops(items)
                }
                markSynced(FirebaseCollections.DROPS)
            }

        // 3. Smart Locker Hubs
        listeners += db.collection(FirebaseCollections.HUBS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<DropHub>(it) } }
                        .sortedBy { it.distanceKm }
                    if (items.isNotEmpty()) callbacks.onHubs(items)
                }
                markSynced(FirebaseCollections.HUBS)
            }

        // 4. Relief Requests
        listeners += db.collection(FirebaseCollections.RELIEF_REQUESTS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<ReliefRequest>(it) } }
                        .sortedByDescending { it.createdAtMillis }
                    if (items.isNotEmpty()) callbacks.onReliefRequests(items)
                }
                markSynced(FirebaseCollections.RELIEF_REQUESTS)
            }

        // 5. Relief Resources
        listeners += db.collection(FirebaseCollections.RELIEF_RESOURCES)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<ReliefResource>(it) } }
                        .sortedBy { it.sku }
                    if (items.isNotEmpty()) callbacks.onReliefResources(items)
                }
                markSynced(FirebaseCollections.RELIEF_RESOURCES)
            }

        // 6. Volunteers
        listeners += db.collection(FirebaseCollections.VOLUNTEERS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<VolunteerProfile>(it) } }
                        .sortedBy { it.name }
                    if (items.isNotEmpty()) callbacks.onVolunteers(items)
                }
                markSynced(FirebaseCollections.VOLUNTEERS)
            }

        // 7. Material Allocations
        listeners += db.collection(FirebaseCollections.ALLOCATIONS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<MaterialAllocation>(it) } }
                        .sortedByDescending { it.allocatedAtMillis }
                    if (items.isNotEmpty()) callbacks.onAllocations(items)
                }
                markSynced(FirebaseCollections.ALLOCATIONS)
            }

        // 8. Route Planner Stops
        listeners += db.collection(FirebaseCollections.ROUTE_STOPS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null && !snapshots.isEmpty) {
                    val items = snapshots.documents
                        .sortedBy { it.getLong("orderIndex") ?: Long.MAX_VALUE }
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<RouteStop>(it) } }
                    if (items.isNotEmpty()) callbacks.onRouteStops(items)
                }
                markSynced(FirebaseCollections.ROUTE_STOPS)
            }

        // 9. Personal Emergency Contacts
        listeners += db.collection(FirebaseCollections.USERS)
            .document(uid)
            .collection(FirebaseCollections.EMERGENCY_CONTACTS)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    markError(error)
                    return@addSnapshotListener
                }
                if (snapshots != null) {
                    val items = snapshots.documents
                        .mapNotNull { doc -> doc.data?.let { FirebaseMapper.fromMap<EmergencyContact>(it) } }
                    callbacks.onPersonalContacts(items)
                }
                markSynced(FirebaseCollections.EMERGENCY_CONTACTS)
            }
    }

    fun stopRealtimeListeners() {
        listeners.forEach { it.remove() }
        listeners.clear()
    }

    fun pushFullSnapshot(
        settings: AppSettings,
        drops: List<DropItem>,
        hubs: List<DropHub>,
        reliefRequests: List<ReliefRequest>,
        reliefResources: List<ReliefResource>,
        volunteers: List<VolunteerProfile>,
        allocations: List<MaterialAllocation>,
        routeStops: List<RouteStop>,
        personalContacts: List<EmergencyContact>,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val db = firestore
        val uid = currentUserId()
        if (db == null) {
            onResult(Result.failure(IllegalStateException("Add app/google-services.json to enable Firebase sync")))
            return
        }
        if (uid == null) {
            onResult(Result.failure(IllegalStateException("Sign in to sync your data to Firebase")))
            return
        }

        _syncState.update { it.copy(status = FirebaseSyncStatus.CONNECTING, lastError = null) }

        val batch = db.batch()
        batch.set(
            db.collection(FirebaseCollections.USERS).document(uid),
            FirebaseMapper.settingsToProfileMap(settings),
            SetOptions.merge()
        )
        drops.forEach {
            batch.set(db.collection(FirebaseCollections.DROPS).document(it.id), FirebaseMapper.toMap(it), SetOptions.merge())
        }
        hubs.forEach {
            batch.set(db.collection(FirebaseCollections.HUBS).document(it.id), FirebaseMapper.toMap(it), SetOptions.merge())
        }
        reliefRequests.forEach {
            batch.set(db.collection(FirebaseCollections.RELIEF_REQUESTS).document(it.id), FirebaseMapper.toMap(it), SetOptions.merge())
        }
        reliefResources.forEach {
            batch.set(db.collection(FirebaseCollections.RELIEF_RESOURCES).document(it.id), FirebaseMapper.toMap(it), SetOptions.merge())
        }
        volunteers.forEach {
            batch.set(db.collection(FirebaseCollections.VOLUNTEERS).document(it.id), FirebaseMapper.toMap(it), SetOptions.merge())
        }
        allocations.forEach {
            batch.set(db.collection(FirebaseCollections.ALLOCATIONS).document(it.id), FirebaseMapper.toMap(it), SetOptions.merge())
        }
        routeStops.forEachIndexed { index, stop ->
            batch.set(
                db.collection(FirebaseCollections.ROUTE_STOPS).document(stop.id),
                FirebaseMapper.toMap(stop) + ("orderIndex" to index),
                SetOptions.merge()
            )
        }
        personalContacts.forEach {
            batch.set(
                db.collection(FirebaseCollections.USERS)
                    .document(uid)
                    .collection(FirebaseCollections.EMERGENCY_CONTACTS)
                    .document(it.id),
                FirebaseMapper.toMap(it),
                SetOptions.merge()
            )
        }

        batch.commit()
            .addOnSuccessListener {
                syncedCollections.addAll(FirebaseCollections.ALL_PRIMARY)
                _syncState.update {
                    it.copy(
                        status = FirebaseSyncStatus.SYNCED,
                        lastSyncedAtMillis = System.currentTimeMillis(),
                        lastError = null,
                        syncedCollectionsCount = syncedCollections.size
                    )
                }
                logEvent("cloud_sync_complete")
                onResult(Result.success(Unit))
            }
            .addOnFailureListener { error ->
                markError(error)
                onResult(Result.failure(error))
            }
    }

    // ------------------------------------------------------------------------
    // Firebase Analytics
    // ------------------------------------------------------------------------

    fun logEvent(name: String, params: Map<String, String> = emptyMap()) {
        val fa = analytics ?: return
        runCatching {
            val bundle = Bundle().apply {
                params.forEach { (k, v) -> putString(k, v) }
            }
            fa.logEvent(name, bundle)
        }
    }

    private fun markSynced(collection: String) {
        syncedCollections.add(collection)
        _syncState.update {
            it.copy(
                status = FirebaseSyncStatus.SYNCED,
                lastSyncedAtMillis = System.currentTimeMillis(),
                lastError = null,
                syncedCollectionsCount = syncedCollections.size
            )
        }
    }

    private fun markError(error: Exception) {
        _syncState.update {
            it.copy(
                status = FirebaseSyncStatus.ERROR,
                lastError = error.localizedMessage ?: error.message ?: "Firebase sync failed"
            )
        }
    }
}
