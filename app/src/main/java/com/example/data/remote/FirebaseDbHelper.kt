package com.example.data.remote

import android.util.Log
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

object FirebaseDbHelper {
    private const val TAG = "FirebaseDbHelper"

    private fun getDatabase(): FirebaseDatabase? {
        return try {
            FirebaseDatabase.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Realtime Database is not available or initialized yet", e)
            null
        }
    }

    // Helper to sanitize emails for Firebase keys (Firebase doesn't allow dots, #, $, [, or ] in keys)
    fun sanitizeEmail(email: String): String {
        return email.replace(".", "_")
            .replace("@", "_at_")
            .replace("#", "_")
            .replace("$", "_")
            .replace("[", "_")
            .replace("]", "_")
    }

    // Sync whole roadmap json structure or individual keys
    suspend fun saveRoadmap(email: String, roadmapId: String, roadmapJson: String) {
        val database = getDatabase() ?: return
        val sanitized = sanitizeEmail(email)
        try {
            database.getReference("users")
                .child(sanitized)
                .child("roadmaps")
                .child(roadmapId)
                .setValue(roadmapJson)
                .await()
            Log.d(TAG, "Successfully backed up roadmap $roadmapId to Firebase under $sanitized.")
        } catch (e: Exception) {
            Log.w(TAG, "Failed backing up roadmap to Firebase: ${e.message}")
        }
    }

    suspend fun deleteRoadmap(email: String, roadmapId: String) {
        val database = getDatabase() ?: return
        val sanitized = sanitizeEmail(email)
        try {
            database.getReference("users")
                .child(sanitized)
                .child("roadmaps")
                .child(roadmapId)
                .removeValue()
                .await()
            Log.d(TAG, "Successfully deleted roadmap $roadmapId from Firebase.")
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting roadmap from Firebase: ${e.message}")
        }
    }

    suspend fun saveChatMessage(email: String, roadmapId: String, msgId: String, sender: String, content: String, timestamp: Long) {
        val database = getDatabase() ?: return
        val sanitized = sanitizeEmail(email)
        val msgMap = mapOf(
            "id" to msgId,
            "sender" to sender,
            "content" to content,
            "timestamp" to timestamp
        )
        try {
            database.getReference("users")
                .child(sanitized)
                .child("chats")
                .child(roadmapId)
                .child(msgId)
                .setValue(msgMap)
                .await()
            Log.d(TAG, "Successfully backed up chat message to Firebase under $sanitized.")
        } catch (e: Exception) {
            Log.w(TAG, "Failed backing up chat message: ${e.message}")
        }
    }

    suspend fun getRemoteRoadmaps(email: String): Map<String, String> {
        val database = getDatabase() ?: return emptyMap()
        val sanitized = sanitizeEmail(email)
        return try {
            val snapshot = database.getReference("users")
                .child(sanitized)
                .child("roadmaps")
                .get()
                .await()
            val result = mutableMapOf<String, String>()
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    val key = child.key ?: continue
                    val valStr = child.value as? String ?: continue
                    result[key] = valStr
                }
            }
            result
        } catch (e: Exception) {
            Log.w(TAG, "Failed fetching remote roadmaps: ${e.message}")
            emptyMap()
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun getRemoteChats(email: String, roadmapId: String): List<Map<String, Any>> {
        val database = getDatabase() ?: return emptyList()
        val sanitized = sanitizeEmail(email)
        return try {
            val snapshot = database.getReference("users")
                .child(sanitized)
                .child("chats")
                .child(roadmapId)
                .get()
                .await()
            val result = mutableListOf<Map<String, Any>>()
            if (snapshot.exists()) {
                for (child in snapshot.children) {
                    val map = child.value as? Map<String, Any> ?: continue
                    result.add(map)
                }
            }
            result.sortedBy { (it["timestamp"] as? Long) ?: 0L }
        } catch (e: Exception) {
            Log.w(TAG, "Failed fetching remote chats: ${e.message}")
            emptyList()
        }
    }
}
