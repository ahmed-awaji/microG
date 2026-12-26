package com.example.data

import android.content.Context
import com.example.R
import com.example.model.QuickAppDefaults
import com.example.model.QuickAppTargetTab
import com.example.model.QuickLink
import com.example.model.QuickLinkType
import com.example.model.ScanSnapshot
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QuickAppRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeQuickLinks(): Flow<List<QuickLink>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/quickLinks"
        emitAll(
            db.collection("users").document(uid).collection("quickLinks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuickLink::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeScanHistory(): Flow<List<ScanSnapshot>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/scanHistory"
        emitAll(
            db.collection("users").document(uid).collection("scanHistory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ScanSnapshot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createQuickLink(
        title: String,
        targetUrl: String,
        linkType: QuickLinkType,
        targetTab: QuickAppTargetTab,
        description: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quickLinks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanUrl = targetUrl.trim()
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }

            require(cleanTitle.length in 1..60) { "Title must be 1 to 60 characters." }
            require(QuickAppDefaults.isValidTargetUrl(cleanUrl)) {
                "URL must start with https://, http://, awgxx://, or hap://"
            }
            require((cleanDesc?.length ?: 0) <= 160) { "Description must be 160 characters or fewer." }

            val docRef = db.collection("users").document(uid).collection("quickLinks").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "targetUrl" to cleanUrl,
                "linkType" to linkType.name,
                "targetTab" to targetTab.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanDesc != null) {
                payload["description"] = cleanDesc
            }
            docRef.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateQuickLink(
        linkId: String,
        title: String,
        targetUrl: String,
        linkType: QuickLinkType,
        targetTab: QuickAppTargetTab,
        description: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quickLinks/$linkId"
        return try {
            val uid = requireUserId()
            require(linkId.isNotBlank()) { "Link ID must not be blank." }
            val cleanTitle = title.trim()
            val cleanUrl = targetUrl.trim()
            val cleanDesc = description?.trim().orEmpty()

            require(cleanTitle.length in 1..60) { "Title must be 1 to 60 characters." }
            require(QuickAppDefaults.isValidTargetUrl(cleanUrl)) {
                "URL must start with https://, http://, awgxx://, or hap://"
            }
            require(cleanDesc.length <= 160) { "Description must be 160 characters or fewer." }

            val docRef = db.collection("users").document(uid).collection("quickLinks").document(linkId)
            docPath = docRef.path

            val updates = mapOf<String, Any>(
                "title" to cleanTitle,
                "targetUrl" to cleanUrl,
                "linkType" to linkType.name,
                "targetTab" to targetTab.name,
                "description" to cleanDesc,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuickLink(linkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quickLinks/$linkId"
        return try {
            val uid = requireUserId()
            require(linkId.isNotBlank()) { "Link ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("quickLinks").document(linkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveScanSnapshot(
        deviceModel: String,
        emuiVersion: String,
        completedPoints: Int,
        hwVariants: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scanHistory"
        return try {
            val uid = requireUserId()
            val cleanModel = deviceModel.trim().ifBlank { "Android Device" }.take(80)
            val cleanEmui = emuiVersion.trim().ifBlank { "Android" }.take(80)
            val safePoints = completedPoints.coerceIn(0, 4)
            val safeHw = hwVariants.coerceIn(0, 2)

            val docRef = db.collection("users").document(uid).collection("scanHistory").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "deviceModel" to cleanModel,
                "emuiVersion" to cleanEmui,
                "completedPoints" to safePoints,
                "hwVariants" to safeHw,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteScanSnapshot(scanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scanHistory/$scanId"
        return try {
            val uid = requireUserId()
            require(scanId.isNotBlank()) { "Scan ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("scanHistory").document(scanId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
