package com.firstcure.app.sync

import android.net.Uri
import com.firstcure.app.utils.HistoryEntry
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed class SyncResult {
    data class Success(val caseId: String) : SyncResult()
    data class Failure(val message: String) : SyncResult()
}

class SyncManager {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    /**
     * Uploads a local scan result to the cloud so a doctor can review it.
     * This is the ONLY function in the app that sends a photo off-device.
     * Call it only from an explicit user action (e.g. "Share with Doctor" button).
     */
    suspend fun shareWithDoctor(entry: HistoryEntry, localImageUri: Uri): SyncResult {
        val userId = auth.currentUser?.uid
            ?: return SyncResult.Failure("You must be logged in to share results with a doctor.")

        return try {
            // 1. Upload image to Firebase Storage under this user's folder
            val caseId = UUID.randomUUID().toString()
            val storageRef = storage.reference.child("cases/$userId/$caseId.jpg")
            storageRef.putFile(localImageUri).await()
            val imageUrl = storageRef.downloadUrl.await().toString()

            // 2. Write the case document to Firestore
            val caseData = hashMapOf(
                "caseId" to caseId,
                "userId" to userId,
                "imageUrl" to imageUrl,
                "createdAt" to com.google.firebase.Timestamp.now(),
                "prediction" to mapOf(
                    "label" to entry.label,
                    "confidence" to entry.confidence,
                    "isCancerous" to entry.isCancerous
                ),
                "status" to "pending_review",       // doctor hasn't looked yet
                "confirmedLabel" to null,            // filled in ONLY by doctor later
                "confirmedByDoctorId" to null,
                "confirmedAt" to null,
                "symptoms" to entry.symptoms?.answers // Map<String, String>
            )

            firestore.collection("cases")
                .document(caseId)
                .set(caseData)
                .await()

            SyncResult.Success(caseId)
        } catch (e: Exception) {
            SyncResult.Failure(e.message ?: "Sync failed. Please check your connection and try again.")
        }
    }

    /**
     * Checks whether a doctor has reviewed/confirmed a previously shared case.
     * Call this when the user opens a history entry that has syncStatus == "pending_review",
     * so they can see if a doctor has weighed in since they last checked.
     */
    suspend fun checkCaseStatus(caseId: String): Map<String, Any?>? {
        return try {
            val doc = firestore.collection("cases").document(caseId).get().await()
            if (doc.exists()) doc.data else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateSymptoms(caseId: String, symptoms: Map<String, String>): Boolean {
        return try {
            firestore.collection("cases").document(caseId)
                .update("symptoms", symptoms)
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }
}
