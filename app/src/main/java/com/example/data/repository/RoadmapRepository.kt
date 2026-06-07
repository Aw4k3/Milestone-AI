package com.example.data.repository

import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.RoadmapEntity
import com.example.data.local.RoadmapWithMilestones
import com.example.data.model.ChatMessage
import com.example.data.model.GeminiRoadmap
import com.example.data.model.MessageSender
import com.example.data.model.Milestone
import com.example.data.model.RecommendedDurationResponse
import com.example.data.model.ResourceItem
import com.example.data.model.RoadmapOverview
import com.example.data.model.UserRoadmap
import com.example.data.remote.GeminiClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoadmapRepository(private val db: AppDatabase) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Moshi adapter creators for room persistence storage
    private val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )
    private val resourceListAdapter = moshi.adapter<List<ResourceItem>>(
        Types.newParameterizedType(List::class.java, ResourceItem::class.java)
    )
    private val geminiRoadmapAdapter = moshi.adapter(GeminiRoadmap::class.java)
    private val recommendDurationAdapter = moshi.adapter(RecommendedDurationResponse::class.java)
    private val userRoadmapAdapter = moshi.adapter(UserRoadmap::class.java)

    /**
     * Observe all roadmaps stored in database
     */
    fun observeAllRoadmaps(): Flow<List<UserRoadmap>> {
        return db.roadmapDao().getAllRoadmapsWithMilestones().map { entities ->
            entities.map { entity -> mapToDomain(entity) }
        }
    }

    /**
     * Observe a specific roadmap by ID
     */
    fun observeRoadmapById(id: String): Flow<UserRoadmap?> {
        return db.roadmapDao().getRoadmapWithMilestonesById(id).map { entity ->
            entity?.let { mapToDomain(it) }
        }
    }

    /**
     * Query Gemini, parse structured response, and write to SQLite database
     */
    suspend fun generateRoadmap(
        goal: String,
        durationMonths: Int,
        notificationInterval: String,
        userEmail: String? = null
    ): Result<UserRoadmap> = runCatching {
        val rawJson = GeminiClient.generateRoadmap(goal, durationMonths, notificationInterval)
        
        // Deserialize Gemini output
        val geminiOutput = geminiRoadmapAdapter.fromJson(rawJson) 
            ?: throw Exception("Failed to parse Gemini model output JSON")

        // Map and save to database
        val roadmapId = UUID.randomUUID().toString()
        val aiGeneratedTitle = geminiOutput.overview.aiTitle?.trim()?.ifEmpty { goal } ?: goal
        val roadmapEntity = RoadmapEntity(
            id = roadmapId,
            goal = aiGeneratedTitle,
            durationMonths = durationMonths,
            notificationInterval = notificationInterval,
            createdAt = System.currentTimeMillis(),
            progressPercent = 0.0f,
            goalSummary = geminiOutput.overview.goalSummary,
            estimatedDurationWeeks = geminiOutput.overview.estimatedDurationWeeks,
            difficultyLevel = geminiOutput.overview.difficultyLevel,
            expectedOutcomesJson = stringListAdapter.toJson(geminiOutput.overview.expectedOutcomes)
        )

        val milestoneEntities = geminiOutput.milestones.map { ms ->
            MilestoneEntity(
                id = "${roadmapId}_${ms.id}",
                roadmapId = roadmapId,
                title = ms.title,
                description = ms.description,
                estimatedWeekOffset = ms.estimatedWeekOffset,
                status = ms.status,
                resourcesJson = resourceListAdapter.toJson(ms.resources),
                deliverablesJson = stringListAdapter.toJson(ms.deliverables),
                completedAt = null
            )
        }

        // Insert database transaction
        db.roadmapDao().insertRoadmap(roadmapEntity)
        db.roadmapDao().insertMilestones(milestoneEntities)

        val domainRoadmap = UserRoadmap(
            id = roadmapId,
            goal = goal,
            durationMonths = durationMonths,
            notificationInterval = notificationInterval,
            createdAt = roadmapEntity.createdAt,
            progressPercent = 0.0f,
            overview = geminiOutput.overview,
            milestones = geminiOutput.milestones
        )

        if (userEmail != null) {
            try {
                val json = userRoadmapAdapter.toJson(domainRoadmap)
                com.example.data.remote.FirebaseDbHelper.saveRoadmap(userEmail, roadmapId, json)
            } catch (ex: Exception) {
                Log.w("RoadmapRepository", "Failed backing up new roadmap to Firebase database", ex)
            }
        }

        domainRoadmap
    }

    /**
     * Ask Gemini to recommend a duration for a specified goal
     */
    suspend fun recommendDuration(goal: String): Result<RecommendedDurationResponse> = runCatching {
        val rawJson = GeminiClient.recommendDuration(goal)
        recommendDurationAdapter.fromJson(rawJson) 
            ?: throw Exception("Failed to parse duration recommendation JSON schema")
    }

    /**
     * Update milestone status, recalculating overall progress of the roadmap as well
     */
    suspend fun updateMilestoneStatus(roadmapId: String, milestoneId: String, isCompleted: Boolean, userEmail: String? = null) {
        val newStatus = if (isCompleted) "Completed" else "Not Started"
        val completedAt = if (isCompleted) System.currentTimeMillis() else null
        
        // Update the database
        db.roadmapDao().updateMilestoneStatus(milestoneId, newStatus, completedAt)

        // Fetch current snapshot to recalculate progress and sync
        db.roadmapDao().getRoadmapWithMilestonesById(roadmapId).collect { relation ->
            if (relation != null) {
                val total = relation.milestones.size
                if (total > 0) {
                    val completedCount = relation.milestones.count { it.status == "Completed" }
                    val progress = completedCount.toFloat() / total.toFloat()
                    db.roadmapDao().updateRoadmapProgress(roadmapId, progress)

                    if (userEmail != null) {
                        try {
                            val updatedDomain = mapToDomain(relation.copy(
                                roadmap = relation.roadmap.copy(progressPercent = progress),
                                milestones = relation.milestones.map { 
                                    if (it.id == milestoneId) it.copy(status = newStatus, completedAt = completedAt) else it 
                                }
                            ))
                            val json = userRoadmapAdapter.toJson(updatedDomain)
                            com.example.data.remote.FirebaseDbHelper.saveRoadmap(userEmail, roadmapId, json)
                        } catch (firebaseEx: Exception) {
                            Log.w("RoadmapRepository", "Failed syncing milestone status update to Firebase", firebaseEx)
                        }
                    }
                }
            }
            // Emit once
            return@collect
        }
    }

    /**
     * Directly update notification preferences
     */
    suspend fun updateNotificationInterval(roadmapId: String, interval: String) {
        db.roadmapDao().updateRoadmapNotificationInterval(roadmapId, interval)
    }

    /**
     * Update a roadmap's goal and duration in local database
     */
    suspend fun updateRoadmapDetails(roadmapId: String, newGoal: String, newDurationMonths: Int) {
        db.roadmapDao().updateRoadmapGoalAndDuration(roadmapId, newGoal, newDurationMonths)
    }

    /**
     * Request a fresh set of milestones from Gemini for edited constraints, delete old ones, and save new ones
     */
    suspend fun regenerateRoadmapMilestones(
        roadmapId: String,
        goal: String,
        durationMonths: Int,
        notificationInterval: String,
        userEmail: String? = null
    ): Result<Unit> = runCatching {
        val rawJson = GeminiClient.generateRoadmap(goal, durationMonths, notificationInterval)
        val geminiOutput = geminiRoadmapAdapter.fromJson(rawJson)
            ?: throw Exception("Failed to parse Gemini model output JSON during regeneration")

        // 1. Delete old milestones
        db.roadmapDao().deleteMilestonesForRoadmap(roadmapId)

        // 2. Prepare new milestone entities
        val milestoneEntities = geminiOutput.milestones.map { ms ->
            MilestoneEntity(
                id = "${roadmapId}_${ms.id}",
                roadmapId = roadmapId,
                title = ms.title,
                description = ms.description,
                estimatedWeekOffset = ms.estimatedWeekOffset,
                status = ms.status,
                resourcesJson = resourceListAdapter.toJson(ms.resources),
                deliverablesJson = stringListAdapter.toJson(ms.deliverables),
                completedAt = null
            )
        }

        // 3. Save new milestones
        db.roadmapDao().insertMilestones(milestoneEntities)

        // 4. Update the Roadmap Entity details, summarization, progress, and key parameters
        val aiGeneratedTitle = geminiOutput.overview.aiTitle?.trim()?.ifEmpty { goal } ?: goal
        val roadmapEntity = RoadmapEntity(
            id = roadmapId,
            goal = aiGeneratedTitle,
            durationMonths = durationMonths,
            notificationInterval = notificationInterval,
            createdAt = System.currentTimeMillis(),
            progressPercent = 0.0f,
            goalSummary = geminiOutput.overview.goalSummary,
            estimatedDurationWeeks = geminiOutput.overview.estimatedDurationWeeks,
            difficultyLevel = geminiOutput.overview.difficultyLevel,
            expectedOutcomesJson = stringListAdapter.toJson(geminiOutput.overview.expectedOutcomes)
        )
        db.roadmapDao().insertRoadmap(roadmapEntity)

        if (userEmail != null) {
            try {
                val updatedDomain = mapToDomain(RoadmapWithMilestones(roadmapEntity, milestoneEntities))
                val json = userRoadmapAdapter.toJson(updatedDomain)
                com.example.data.remote.FirebaseDbHelper.saveRoadmap(userEmail, roadmapId, json)
            } catch (ex: Exception) {
                Log.w("RoadmapRepository", "Failed syncing regenerated milestones to Firebase", ex)
            }
        }
    }

    /**
     * Delete entire roadmap
     */
    suspend fun deleteRoadmap(roadmapId: String, userEmail: String? = null) {
        db.roadmapDao().deleteRoadmapById(roadmapId)
        if (userEmail != null) {
            com.example.data.remote.FirebaseDbHelper.deleteRoadmap(userEmail, roadmapId)
        }
    }

    /**
     * Clear all database data
     */
    suspend fun clearAllData() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        db.clearAllTables()
    }

    /**
     * Download and synchronize all data from Firebase to local database
     */
    suspend fun syncAllFromFirebase(userEmail: String): Result<String?> = runCatching {
        val remoteRoadmaps = com.example.data.remote.FirebaseDbHelper.getRemoteRoadmaps(userEmail)
        if (remoteRoadmaps.isEmpty()) {
            return@runCatching null
        }
        
        var latestRoadmapId: String? = null
        var maxCreatedAt = 0L

        for ((roadmapId, roadmapJson) in remoteRoadmaps) {
            val userRoadmap = userRoadmapAdapter.fromJson(roadmapJson) ?: continue
            
            if (userRoadmap.createdAt > maxCreatedAt) {
                maxCreatedAt = userRoadmap.createdAt
                latestRoadmapId = userRoadmap.id
            }

            // Map and save to local SQLite Room
            val outcomesJson = stringListAdapter.toJson(userRoadmap.overview.expectedOutcomes)
            val roadmapEntity = RoadmapEntity(
                id = userRoadmap.id,
                goal = userRoadmap.goal,
                durationMonths = userRoadmap.durationMonths,
                notificationInterval = userRoadmap.notificationInterval,
                createdAt = userRoadmap.createdAt,
                progressPercent = userRoadmap.progressPercent,
                goalSummary = userRoadmap.overview.goalSummary,
                estimatedDurationWeeks = userRoadmap.overview.estimatedDurationWeeks,
                difficultyLevel = userRoadmap.overview.difficultyLevel,
                expectedOutcomesJson = outcomesJson
            )

            val milestoneEntities = userRoadmap.milestones.map { ms ->
                MilestoneEntity(
                    id = "${userRoadmap.id}_${ms.id}",
                    roadmapId = userRoadmap.id,
                    title = ms.title,
                    description = ms.description,
                    estimatedWeekOffset = ms.estimatedWeekOffset,
                    status = ms.status,
                    resourcesJson = resourceListAdapter.toJson(ms.resources),
                    deliverablesJson = stringListAdapter.toJson(ms.deliverables),
                    completedAt = if (ms.status == "Completed") System.currentTimeMillis() else null
                )
            }

            db.roadmapDao().insertRoadmap(roadmapEntity)
            db.roadmapDao().insertMilestones(milestoneEntities)

            // Sync chats for this roadmap
            val chatsList = com.example.data.remote.FirebaseDbHelper.getRemoteChats(userEmail, userRoadmap.id)
            for (chatMap in chatsList) {
                val msgId = chatMap["id"] as? String ?: continue
                val senderStr = chatMap["sender"] as? String ?: "USER"
                val content = chatMap["content"] as? String ?: ""
                val timestamp = (chatMap["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()

                val chatEntity = ChatMessageEntity(
                    id = msgId,
                    roadmapId = userRoadmap.id,
                    sender = senderStr,
                    content = content,
                    timestamp = timestamp
                )
                db.roadmapDao().insertChatMessage(chatEntity)
            }
        }
        latestRoadmapId
    }

    // --- Chat implementation ---

    fun observeChatMessages(roadmapId: String): Flow<List<ChatMessage>> {
        return db.roadmapDao().getChatMessagesForRoadmap(roadmapId).map { messages ->
            messages.map { msg ->
                ChatMessage(
                    id = msg.id,
                    sender = if (msg.sender == "USER") MessageSender.USER else MessageSender.MENTOR,
                    content = msg.content,
                    timestamp = msg.timestamp
                )
            }
        }
    }

    /**
     * Sends user message, generates streaming response from Gemini, and records results in database.
     */
    fun sendChatMessage(
        roadmap: UserRoadmap,
        currentMilestoneTitle: String,
        messageContent: String,
        userEmail: String? = null
    ): Flow<String> = flow {
        val roadmapId = roadmap.id
        
        // Store USER message in local SQLite Database
        val userMsgId = UUID.randomUUID().toString()
        val userEntity = ChatMessageEntity(
            id = userMsgId,
            roadmapId = roadmapId,
            sender = "USER",
            content = messageContent,
            timestamp = System.currentTimeMillis()
        )
        db.roadmapDao().insertChatMessage(userEntity)

        if (userEmail != null) {
            try {
                com.example.data.remote.FirebaseDbHelper.saveChatMessage(
                    email = userEmail,
                    roadmapId = roadmapId,
                    msgId = userMsgId,
                    sender = "USER",
                    content = messageContent,
                    timestamp = userEntity.timestamp
                )
            } catch (ex: Exception) {
                Log.w("RoadmapRepository", "Failed backing up chat message to Firebase", ex)
            }
        }
        
        // Fetch last 5 messages from database for context
        var historySnapshot = emptyList<Pair<String, String>>()
        db.roadmapDao().getChatMessagesForRoadmap(roadmapId).collect { msgEntities ->
            historySnapshot = msgEntities.takeLast(6) // includes our newly inserted one
                .filter { it.id != userMsgId } // exclude most recent to avoid duplicates
                .map { it.sender to it.content }
            return@collect
        }

        emit("") // Signal that user message is persisted

        // Call streaming service
        var completeMentorReply = ""
        GeminiClient.streamChatResponse(
            goal = roadmap.goal,
            currentMilestoneTitle = currentMilestoneTitle,
            progress = roadmap.progressPercent,
            history = historySnapshot,
            latestMessage = messageContent
        ).collect { chunk ->
            completeMentorReply += chunk
            emit(chunk) // Stream to Compose screen
        }

        // Store full finished MENTOR reply in local database
        if (completeMentorReply.isNotEmpty()) {
            val mentorMsgId = UUID.randomUUID().toString()
            val mentorEntity = ChatMessageEntity(
                id = mentorMsgId,
                roadmapId = roadmapId,
                sender = "MENTOR",
                content = completeMentorReply,
                timestamp = System.currentTimeMillis()
            )
            db.roadmapDao().insertChatMessage(mentorEntity)

            if (userEmail != null) {
                try {
                    com.example.data.remote.FirebaseDbHelper.saveChatMessage(
                        email = userEmail,
                        roadmapId = roadmapId,
                        msgId = mentorMsgId,
                        sender = "MENTOR",
                        content = completeMentorReply,
                        timestamp = mentorEntity.timestamp
                    )
                } catch (ex: Exception) {
                    Log.w("RoadmapRepository", "Failed backing up mentor chat reply to Firebase", ex)
                }
            }
        }
    }

    // --- Helpers map relations ---

    private fun mapToDomain(relation: RoadmapWithMilestones): UserRoadmap {
        val rb = relation.roadmap
        val outcomes = stringListAdapter.fromJson(rb.expectedOutcomesJson) ?: emptyList()

        val milestoneList = relation.milestones.map { entity ->
            Milestone(
                id = entity.id.substringAfter("${rb.id}_"), // strip prefix
                title = entity.title,
                description = entity.description,
                resources = resourceListAdapter.fromJson(entity.resourcesJson) ?: emptyList(),
                deliverables = stringListAdapter.fromJson(entity.deliverablesJson) ?: emptyList(),
                estimatedWeekOffset = entity.estimatedWeekOffset,
                status = entity.status
            )
        }.sortedBy { it.estimatedWeekOffset }

        return UserRoadmap(
            id = rb.id,
            goal = rb.goal,
            durationMonths = rb.durationMonths,
            notificationInterval = rb.notificationInterval,
            createdAt = rb.createdAt,
            progressPercent = rb.progressPercent,
            overview = RoadmapOverview(
                goalSummary = rb.goalSummary,
                estimatedDurationWeeks = rb.estimatedDurationWeeks,
                difficultyLevel = rb.difficultyLevel,
                expectedOutcomes = outcomes
            ),
            milestones = milestoneList
        )
    }
}
