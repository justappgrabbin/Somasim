package com.example.data

import android.content.Context
import com.example.R
import com.example.model.MotionStyle
import com.example.model.PhotoFilterStyle
import com.example.model.RpgActionType
import com.example.model.RpgStats
import com.example.model.SemanticTriple
import com.example.model.SimulationMode
import com.example.model.StochasticRule
import com.example.model.StoryLogEntry
import com.example.model.VisualBibleEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RpgFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCampaigns(userId: String): Flow<List<RpgCampaignDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user observe." }
        val path = "users/$uid/campaigns"
        emitAll(
            db.collection("users").document(uid).collection("campaigns")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RpgCampaignDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    fun observeShots(userId: String, campaignId: String): Flow<List<ProceduralShotDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user observe." }
        require(campaignId.isNotBlank()) { "Campaign ID required for shots stream." }
        val path = "users/$uid/campaigns/$campaignId/shots"
        emitAll(
            db.collection("users").document(uid)
                .collection("campaigns").document(campaignId)
                .collection("shots")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProceduralShotDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    suspend fun saveCampaign(
        campaignId: String,
        isExistingInCloud: Boolean,
        title: String,
        stats: RpgStats,
        selectedNodeId: String,
        triples: List<SemanticTriple>,
        rules: List<StochasticRule>,
        storyLog: List<StoryLogEntry>,
        visualBible: List<VisualBibleEntry>,
        simulationMode: SimulationMode,
        simulationStyle: MotionStyle,
        activeActionType: RpgActionType
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/campaigns/$campaignId"
        return try {
            val uid = requireUserId()
            require(campaignId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Invalid campaign ID format."
            }
            val docRef = db.collection("users").document(uid)
                .collection("campaigns").document(campaignId)
            docPath = docRef.path

            val payload = RpgFirestoreMapper.buildCampaignWriteMap(
                userId = uid,
                title = title,
                stats = stats,
                selectedNodeId = selectedNodeId,
                triples = triples,
                rules = rules,
                storyLog = storyLog,
                visualBible = visualBible,
                simulationMode = simulationMode,
                simulationStyle = simulationStyle,
                activeActionType = activeActionType,
                includeCreateFields = !isExistingInCloud
            )

            if (isExistingInCloud) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (isExistingInCloud) OperationType.UPDATE else OperationType.CREATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCampaign(campaignId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/campaigns/$campaignId"
        return try {
            val uid = requireUserId()
            require(campaignId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Invalid campaign ID format."
            }
            val docRef = db.collection("users").document(uid)
                .collection("campaigns").document(campaignId)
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

    suspend fun saveProceduralShot(
        campaignId: String,
        shotDocId: String,
        shotId: String,
        title: String,
        caption: String,
        tick: Int,
        filterStyle: PhotoFilterStyle,
        tripleTag: String,
        compiledPromptSpec: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/campaigns/$campaignId/shots/$shotDocId"
        return try {
            val uid = requireUserId()
            require(campaignId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Invalid campaign ID format."
            }
            require(shotDocId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Invalid shot ID format."
            }
            val docRef = db.collection("users").document(uid)
                .collection("campaigns").document(campaignId)
                .collection("shots").document(shotDocId)
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "shotId" to shotId.trim().take(40).ifEmpty { "SHOT_T01" },
                "title" to title.trim().take(100).ifEmpty { "Procedural Shot" },
                "caption" to caption.trim().take(160).ifEmpty { "SIMS Mesh Frame" },
                "tick" to tick.coerceIn(0, 100000).toLong(),
                "filterStyle" to filterStyle.name,
                "tripleTag" to tripleTag.trim().take(200).ifEmpty { "(hero, LOCATED_IN, study)" },
                "compiledPromptSpec" to compiledPromptSpec.trim().take(1000).ifEmpty { "SHOT_SPEC" },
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
}
