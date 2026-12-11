package com.example.data.firestore

import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.DraftGrade
import com.example.data.model.DraftType
import com.example.data.model.LegalCase
import com.example.data.model.MessageRole
import com.example.data.model.StyleDoc
import com.example.data.model.UserSettingsDoc
import com.example.data.model.ZemeniModelOption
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

class ZemeniFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun casesColRef(uid: String) = userDocRef(uid).collection("cases")
    private fun styleDocsColRef(uid: String) = userDocRef(uid).collection("styleDocs")
    private fun messagesColRef(uid: String, caseId: String) =
        casesColRef(uid).document(caseId).collection("messages")

    fun observeUserSettings(userId: String): Flow<UserSettingsDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            userDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserSettingsDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCases(userId: String): Flow<List<LegalCase>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/cases"
        emitAll(
            casesColRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LegalCase::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStyleDocs(userId: String): Flow<List<StyleDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/styleDocs"
        emitAll(
            styleDocsColRef(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StyleDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMessages(userId: String, caseId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        require(caseId.isNotBlank()) { "Case ID must not be blank" }
        val path = "users/$uid/cases/$caseId/messages"
        emitAll(
            messagesColRef(uid, caseId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureBootstrap(
        userId: String,
        defaultLanguage: AppLanguage,
        defaultCaseTitle: String,
        defaultCaseCategory: String,
        welcomeBotText: String,
    ): Result<String?> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val settingsSnap = userDocRef(uid).get().await()
            if (!settingsSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "courtName" to "",
                    "preferredLanguage" to defaultLanguage.name,
                    "preferredModel" to ZemeniModelOption.HYDROGEN.modelId,
                    "styleGuide" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userDocRef(uid).set(payload).await()
            }

            path = "users/$uid/cases"
            val existingCases = casesColRef(uid).limit(1).get().await()
            if (existingCases.isEmpty) {
                val caseRef = casesColRef(uid).document()
                val casePayload = mapOf(
                    "userId" to uid,
                    "title" to defaultCaseTitle.take(200),
                    "category" to defaultCaseCategory.take(100),
                    "summary" to "",
                    "draft" to "",
                    "draftType" to DraftType.RULING.name,
                    "draftGrade" to DraftGrade.NONE.name,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                caseRef.set(casePayload).await()

                val msgRef = messagesColRef(uid, caseRef.id).document()
                val msgPayload = mapOf(
                    "userId" to uid,
                    "role" to MessageRole.BOT.name,
                    "text" to welcomeBotText.take(40000),
                    "attachmentCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                msgRef.set(msgPayload).await()
                Result.success(caseRef.id)
            } else {
                Result.success(existingCases.documents.firstOrNull()?.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertUserSettings(
        userId: String,
        courtName: String? = null,
        language: AppLanguage? = null,
        model: ZemeniModelOption? = null,
        styleGuide: String? = null,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val ref = userDocRef(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "courtName" to (courtName ?: "").take(120),
                    "preferredLanguage" to (language ?: AppLanguage.AMHARIC).name,
                    "preferredModel" to (model ?: ZemeniModelOption.HYDROGEN).modelId,
                    "styleGuide" to (styleGuide ?: "").take(40000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (courtName != null) updates["courtName"] = courtName.take(120)
                if (language != null) updates["preferredLanguage"] = language.name
                if (model != null) updates["preferredModel"] = model.modelId
                if (styleGuide != null) updates["styleGuide"] = styleGuide.take(40000)
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCase(
        userId: String,
        title: String,
        category: String,
        summary: String = "",
        draft: String = "",
        draftType: DraftType = DraftType.RULING,
        draftGrade: DraftGrade = DraftGrade.NONE,
        archived: Boolean = false,
    ): Result<String> {
        var path = "users/$userId/cases"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanTitle = title.trim().ifEmpty { "New Case" }.take(200)
            val cleanCategory = category.trim().ifEmpty { "General" }.take(100)
            val ref = casesColRef(uid).document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to cleanCategory,
                "summary" to summary.take(50000),
                "draft" to draft.take(80000),
                "draftType" to draftType.name,
                "draftGrade" to draftGrade.name,
                "archived" to archived,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaseFields(
        userId: String,
        caseId: String,
        title: String? = null,
        category: String? = null,
        summary: String? = null,
        draft: String? = null,
        draftType: DraftType? = null,
        draftGrade: DraftGrade? = null,
        archived: Boolean? = null,
    ): Result<Unit> {
        val path = "users/$userId/cases/$caseId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(caseId.isNotBlank()) { "Case ID must not be blank" }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (title != null) updates["title"] = title.trim().ifEmpty { "Case" }.take(200)
            if (category != null) updates["category"] = category.trim().ifEmpty { "General" }.take(100)
            if (summary != null) updates["summary"] = summary.take(50000)
            if (draft != null) updates["draft"] = draft.take(80000)
            if (draftType != null) updates["draftType"] = draftType.name
            if (draftGrade != null) updates["draftGrade"] = draftGrade.name
            if (archived != null) updates["archived"] = archived
            casesColRef(uid).document(caseId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCase(userId: String, caseId: String): Result<Unit> {
        val path = "users/$userId/cases/$caseId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(caseId.isNotBlank()) { "Case ID must not be blank" }
            // Delete child messages first in batches so no orphaned subcollections remain
            val msgSnapshots = messagesColRef(uid, caseId).get().await()
            if (!msgSnapshots.isEmpty) {
                val batch = db.batch()
                msgSnapshots.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            casesColRef(uid).document(caseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        userId: String,
        caseId: String,
        role: MessageRole,
        text: String,
        attachmentCount: Int = 0,
    ): Result<String> {
        var path = "users/$userId/cases/$caseId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(caseId.isNotBlank()) { "Case ID must not be blank" }
            val ref = messagesColRef(uid, caseId).document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "role" to role.name,
                "text" to text.take(40000),
                "attachmentCount" to attachmentCount.coerceIn(0, 20).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            // Touch parent case updatedAt
            casesColRef(uid).document(caseId).update(
                mapOf("updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStyleDoc(
        userId: String,
        name: String,
        content: String,
        caseType: String = "General",
        styleReference: Boolean = true,
        sourceKind: String = "UPLOAD",
    ): Result<String> {
        var path = "users/$userId/styleDocs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = name.trim().ifEmpty { "document.txt" }.take(160)
            val cleanContent = content.trim().take(30000)
            val cleanCaseType = caseType.trim().ifEmpty { "General" }.take(100)
            val validSourceKind = if (sourceKind in listOf("UPLOAD", "PASTE", "ARCHIVED_CASE")) {
                sourceKind
            } else {
                "UPLOAD"
            }
            require(cleanContent.isNotEmpty()) { "Document content cannot be empty" }
            val ref = styleDocsColRef(uid).document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "content" to cleanContent,
                "caseType" to cleanCaseType,
                "styleReference" to styleReference,
                "sourceKind" to validSourceKind,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStyleDoc(
        userId: String,
        docId: String,
        name: String? = null,
        content: String? = null,
        caseType: String? = null,
        styleReference: Boolean? = null,
    ): Result<Unit> {
        val path = "users/$userId/styleDocs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(docId.isNotBlank()) { "Doc ID must not be blank" }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (name != null) updates["name"] = name.trim().ifEmpty { "document.txt" }.take(160)
            if (content != null) {
                val cleanContent = content.trim().take(30000)
                require(cleanContent.isNotEmpty()) { "Document content cannot be empty" }
                updates["content"] = cleanContent
            }
            if (caseType != null) updates["caseType"] = caseType.trim().ifEmpty { "General" }.take(100)
            if (styleReference != null) updates["styleReference"] = styleReference
            styleDocsColRef(uid).document(docId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStyleDoc(userId: String, docId: String): Result<Unit> {
        val path = "users/$userId/styleDocs/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(docId.isNotBlank()) { "Doc ID must not be blank" }
            styleDocsColRef(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun getMessagesForCaseOnce(userId: String, caseId: String): List<ChatMessage> {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        return try {
            messagesColRef(uid, caseId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .await()
                .toObjects(
                    ChatMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid/cases/$caseId/messages")
            emptyList()
        }
    }
}
