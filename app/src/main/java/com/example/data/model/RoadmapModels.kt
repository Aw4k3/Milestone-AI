package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ResourceItem(
    val type: String, // Course|Book|Video|Docs|Project
    val title: String,
    val url: String
)

@JsonClass(generateAdapter = true)
data class Milestone(
    val id: String,
    val title: String,
    val description: String,
    val resources: List<ResourceItem> = emptyList(),
    val deliverables: List<String> = emptyList(),
    @Json(name = "estimated_week_offset") val estimatedWeekOffset: Int,
    val status: String = "Not Started"
)

@JsonClass(generateAdapter = true)
data class RoadmapOverview(
    @Json(name = "goal_summary") val goalSummary: String,
    @Json(name = "estimated_duration_weeks") val estimatedDurationWeeks: Int,
    @Json(name = "difficulty_level") val difficultyLevel: String, // Beginner|Intermediate|Advanced
    @Json(name = "expected_outcomes") val expectedOutcomes: List<String> = emptyList(),
    @Json(name = "ai_title") val aiTitle: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRoadmap(
    val overview: RoadmapOverview,
    val milestones: List<Milestone>
)

@JsonClass(generateAdapter = true)
data class RecommendedDurationResponse(
    @Json(name = "recommended_months") val recommendedMonths: Int,
    val reasoning: String
)

// Represents a unified domain model of the user's roadmap combining UI state, tracking variables
@JsonClass(generateAdapter = true)
data class UserRoadmap(
    val id: String,
    val goal: String,
    val durationMonths: Int,
    val notificationInterval: String,
    val createdAt: Long,
    val progressPercent: Float,
    val overview: RoadmapOverview,
    val milestones: List<Milestone>
)

// A single chat message in the AI Mentor Screen
data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageSender {
    USER,
    MENTOR
}
