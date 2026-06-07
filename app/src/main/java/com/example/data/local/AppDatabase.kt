package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "roadmaps")
data class RoadmapEntity(
    @PrimaryKey val id: String,
    val goal: String,
    val durationMonths: Int,
    val notificationInterval: String,
    val createdAt: Long,
    val progressPercent: Float,
    val goalSummary: String,
    val estimatedDurationWeeks: Int,
    val difficultyLevel: String,
    val expectedOutcomesJson: String // Serialized List<String>
)

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = RoadmapEntity::class,
            parentColumns = ["id"],
            childColumns = ["roadmapId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["roadmapId"])]
)
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val roadmapId: String,
    val title: String,
    val description: String,
    val estimatedWeekOffset: Int,
    val status: String, // "Not Started" | "In Progress" | "Completed"
    val resourcesJson: String, // Serialized List<ResourceItem>
    val deliverablesJson: String, // Serialized List<String>
    val completedAt: Long?
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = RoadmapEntity::class,
            parentColumns = ["id"],
            childColumns = ["roadmapId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["roadmapId"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val roadmapId: String,
    val sender: String, // "USER" | "MENTOR"
    val content: String,
    val timestamp: Long
)

// Define relation for full roadmap with milestones
data class RoadmapWithMilestones(
    @Embedded val roadmap: RoadmapEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "roadmapId"
    )
    val milestones: List<MilestoneEntity>
)

@Dao
interface RoadmapDao {
    @Transaction
    @Query("SELECT * FROM roadmaps ORDER BY createdAt DESC")
    fun getAllRoadmapsWithMilestones(): Flow<List<RoadmapWithMilestones>>

    @Transaction
    @Query("SELECT * FROM roadmaps WHERE id = :id")
    fun getRoadmapWithMilestonesById(id: String): Flow<RoadmapWithMilestones?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoadmap(roadmap: RoadmapEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestones(milestones: List<MilestoneEntity>)

    @Query("UPDATE roadmaps SET progressPercent = :progress WHERE id = :id")
    suspend fun updateRoadmapProgress(id: String, progress: Float)

    @Query("UPDATE milestones SET status = :status, completedAt = :completedAt WHERE id = :id")
    suspend fun updateMilestoneStatus(id: String, status: String, completedAt: Long?)

    @Query("UPDATE roadmaps SET notificationInterval = :interval WHERE id = :id")
    suspend fun updateRoadmapNotificationInterval(id: String, interval: String)

    @Query("UPDATE roadmaps SET goal = :goal, durationMonths = :duration WHERE id = :id")
    suspend fun updateRoadmapGoalAndDuration(id: String, goal: String, duration: Int)

    @Query("DELETE FROM milestones WHERE roadmapId = :roadmapId")
    suspend fun deleteMilestonesForRoadmap(roadmapId: String)

    @Query("DELETE FROM roadmaps WHERE id = :id")
    suspend fun deleteRoadmapById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: MilestoneEntity)

    @Query("DELETE FROM milestones WHERE id = :milestoneId")
    suspend fun deleteMilestoneById(milestoneId: String)

    // Chat messages
    @Query("SELECT * FROM chat_messages WHERE roadmapId = :roadmapId ORDER BY timestamp ASC")
    fun getChatMessagesForRoadmap(roadmapId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)
}

@Database(
    entities = [RoadmapEntity::class, MilestoneEntity::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun roadmapDao(): RoadmapDao
}
