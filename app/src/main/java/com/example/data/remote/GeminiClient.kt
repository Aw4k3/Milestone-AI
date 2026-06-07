package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
    
    // As per Supported Models rules: Task Default for Complex reasoning / Coding is "gemini-3.1-pro-preview" or "gemini-3.5-flash"
    private const val MODEL_GENERATE = "gemini-3.5-flash"
    private const val MODEL_CHAT = "gemini-3.5-flash"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun getApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is set to the default placeholder! Please insert your key in the Secrets Panel in Google AI Studio.")
        }
        return key
    }

    /**
     * Enforces the JSON schema defined in the Master Prompt using standard text contents with JSON mode response configuration.
     */
    suspend fun generateRoadmap(goal: String, durationMonths: Int, notificationInterval: String): String = withContext(Dispatchers.IO) {
        val backendUrl = try { BuildConfig.BACKEND_API_URL } catch (e: Exception) { "" }
        if (!backendUrl.isNullOrBlank() && backendUrl != "USE_CLIENT_DIRECT") {
            val endpoint = if (backendUrl.endsWith("/")) "${backendUrl}roadmap/generate" else "$backendUrl/roadmap/generate"
            val payload = JSONObject().apply {
                put("goal", goal)
                put("durationMonths", durationMonths)
                put("notificationInterval", notificationInterval)
            }
            val requestBody = payload.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(endpoint)
                .post(requestBody)
                .build()
            
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorMsg = response.body?.string() ?: ""
                        throw Exception("Backend API call failed: ${response.code} - $errorMsg")
                    }
                    val bodyString = response.body?.string() ?: throw Exception("Empty response from backend")
                    Log.d(TAG, "Response from secure backend generate: $bodyString")
                    
                    // Since backend returns direct JSON of the roadmap object, return it directly
                    return@withContext bodyString
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error generating roadmap via backend, falling back: ${e.message}", e)
            }
        }

        val apiKey = getApiKey()
        val url = "$BASE_URL$MODEL_GENERATE:generateContent?key=$apiKey"

        val systemPrompt = """
            You are an expert AI Learning Strategist and Roadmap Architect.
            Your task is to analyze user goals and generate structured, actionable, and time-bound learning/achievement roadmaps.
            ALWAYS respond in valid JSON matching the exact schema provided.
            Never add markdown formatting, explanations, or extra text outside the JSON.
            If a field is unknown, use null or reasonable defaults.
            Adapt tone to be encouraging, professional, and precise.
            
            JSON schema:
            {
              "overview": {
                "ai_title": "string (a short, punchy, elegant title summarizing this learning roadmap, max 4 words)",
                "goal_summary": "string",
                "estimated_duration_weeks": int,
                "difficulty_level": "Beginner|Intermediate|Advanced",
                "expected_outcomes": ["string"]
              },
              "milestones": [
                {
                  "id": "string",
                  "title": "string",
                  "description": "string",
                  "resources": [
                    {"type": "Course|Book|Video|Docs|Project", "title": "string", "url": "string"}
                  ],
                  "deliverables": ["string"],
                  "estimated_week_offset": int,
                  "status": "Not Started"
                }
              ]
            }
        """.trimIndent()

        val milestoneCount = when (notificationInterval) {
            "Every day" -> durationMonths * 30
            "Every 3 days" -> durationMonths * 10
            "Weekly" -> durationMonths * 4
            "Every 2 weeks" -> durationMonths * 2
            "Monthly" -> durationMonths * 1
            else -> durationMonths * 4
        }

        val userPrompt = """
            User Goal: "$goal"
            Target Duration (Months): $durationMonths
            Notification Schedule: $notificationInterval
            Calculated Milestone Count to Generate: $milestoneCount
            
            You MUST generate EXACTLY $milestoneCount milestones in the "milestones" list corresponding to the schedule steps, from step 1 to $milestoneCount.
            For each milestone, set "estimated_week_offset" to its 1-based sequential index (1, 2, 3... up to $milestoneCount) which represents the scheduled step sequence.
            Generate roadmap following the exact JSON schema.
        """.trimIndent()

        // Build request payload manually to avoid any serialization issues with complex parameters
        val jsonPayload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", userPrompt)
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemPrompt)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.3)
                put("responseMimeType", "application/json")
            })
            put("safetySettings", JSONArray().apply {
                put(JSONObject().apply {
                    put("category", "HARM_CATEGORY_DANGEROUS_CONTENT")
                    put("threshold", "BLOCK_ONLY_HIGH")
                })
            })
        }

        val requestBody = jsonPayload.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    val errorMsg = response.body?.string() ?: ""
                    Log.e(TAG, "Failed call to Gemini. Code: $code, Error: $errorMsg")
                    throw Exception("API call failed: $code - $errorMsg")
                }
                val bodyString = response.body?.string() ?: throw Exception("Empty response body")
                Log.d(TAG, "Response from Gemini: $bodyString")
                
                // Extract response text using JSONObject
                val responseJson = JSONObject(bodyString)
                val text = responseJson
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                text
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during generateRoadmap: ${e.message}", e)
            throw e
        }
    }

    /**
     * Recommends a realistic duration in months based on the goal.
     */
    suspend fun recommendDuration(goal: String): String = withContext(Dispatchers.IO) {
        val backendUrl = try { BuildConfig.BACKEND_API_URL } catch (e: Exception) { "" }
        if (!backendUrl.isNullOrBlank() && backendUrl != "USE_CLIENT_DIRECT") {
            val endpoint = if (backendUrl.endsWith("/")) "${backendUrl}roadmap/recommend" else "$backendUrl/roadmap/recommend"
            val payload = JSONObject().apply {
                put("goal", goal)
            }
            val requestBody = payload.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(endpoint)
                .post(requestBody)
                .build()
            
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorMsg = response.body?.string() ?: ""
                        throw Exception("Backend API call failed: ${response.code} - $errorMsg")
                    }
                    val bodyString = response.body?.string() ?: throw Exception("Empty response from backend")
                    Log.d(TAG, "Response from secure backend recommend: $bodyString")
                    return@withContext bodyString
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error recommending duration via backend, falling back: ${e.message}", e)
            }
        }

        val apiKey = getApiKey()
        val url = "$BASE_URL$MODEL_GENERATE:generateContent?key=$apiKey"

        val systemPrompt = """
            Analyze user goal. Estimate realistic duration in months.
            ALWAYS respond in valid JSON matching the exact schema provided.
            Never wrap output in markdown tags. Return raw JSON.
            
            JSON schema:
            {"recommended_months": int, "reasoning": "string"}
        """.trimIndent()

        val jsonPayload = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "Goal: \"$goal\"")
                        })
                    })
                })
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemPrompt)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("responseMimeType", "application/json")
            })
        }

        val requestBody = jsonPayload.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("API call failed: ${response.code}")
                }
                val bodyString = response.body?.string() ?: throw Exception("Empty response body")
                val responseJson = JSONObject(bodyString)
                val text = responseJson
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                text
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in recommendDuration: ${e.message}", e)
            throw e
        }
    }

    /**
     * Stream Gemini content for the AI Mentor Chat
     */
    fun streamChatResponse(
        goal: String,
        currentMilestoneTitle: String,
        progress: Float,
        history: List<Pair<String, String>>, // sender (USER or MENTOR) to text
        latestMessage: String
    ): Flow<String> = flow {
        val backendUrl = try { BuildConfig.BACKEND_API_URL } catch (e: Exception) { "" }
        if (!backendUrl.isNullOrBlank() && backendUrl != "USE_CLIENT_DIRECT") {
            val endpoint = if (backendUrl.endsWith("/")) "${backendUrl}mentor/chat" else "$backendUrl/mentor/chat"
            
            val historyJson = JSONArray()
            history.forEach { (sender, text) ->
                historyJson.put(JSONArray().apply {
                    put(sender)
                    put(text)
                })
            }

            val payload = JSONObject().apply {
                put("goal", goal)
                put("currentMilestoneTitle", currentMilestoneTitle)
                put("progress", progress.toDouble())
                put("history", historyJson)
                put("latestMessage", latestMessage)
            }

            val requestBody = payload.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(endpoint)
                .post(requestBody)
                .build()

            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        throw Exception("Backend chat failed: ${response.code} - $body")
                    }
                    val bodyString = response.body?.string() ?: throw Exception("Empty response from backend chat")
                    val responseJson = JSONObject(bodyString)
                    val reply = responseJson.optString("response", "")
                    if (reply.isNotEmpty()) {
                        emit(reply)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in backend streamChatResponse: ${e.message}", e)
            }
            return@flow
        }

        val apiKey = getApiKey()
        // we use streamGenerateContent
        val url = "$BASE_URL$MODEL_CHAT:streamGenerateContent?key=$apiKey"

        val contextPrompt = """
            You are a supportive, insightful personal AI Mentor. The user is pursuing the goal: "$goal".
            They are currently focused on the milestone: "$currentMilestoneTitle".
            Their overall roadmap completion progress is ${"%.1f".format(progress * 100)}%.
            Provide helpful, concise mentorship context. Guide them to succeed. Recommend exact resources and clear action steps if asked.
            Keep explanations precise, highly encouraging, and strictly below 150 words.
        """.trimIndent()

        // Construct history array
        val contentsArray = JSONArray()
        
        // Add historic messages
        history.forEach { (sender, text) ->
            contentsArray.put(JSONObject().apply {
                put("role", if (sender == "USER") "user" else "model")
                put("parts", JSONArray().apply {
                    put(JSONObject().apply { put("text", text) })
                })
            })
        }

        // Add the new message
        contentsArray.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().apply {
                put(JSONObject().apply { put("text", latestMessage) })
            })
        })

        val jsonPayload = JSONObject().apply {
            put("contents", contentsArray)
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", contextPrompt)
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.7)
            })
        }

        val requestBody = jsonPayload.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string() ?: ""
                    throw Exception("Stream failed: ${response.code} - $err")
                }
                val input = response.body?.byteStream() ?: throw Exception("Empty stream body")
                BufferedReader(InputStreamReader(input, "UTF-8")).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val cleanLine = line?.trim() ?: continue
                        if (cleanLine.isEmpty()) continue
                        
                        // SSE or chunk processing
                        // The stream endpoint returns an array or JSON segments containing chunks.
                        // For streamGenerateContent, it typically outputs a JSON block with candidates at root (or array).
                        // Let's inspect typical chunks. They start with [ and are separated by comma, or are raw lines.
                        // Let's parse each line safely if it contains JSON.
                        try {
                            var jsonStr = cleanLine
                            if (jsonStr.startsWith(",")) jsonStr = jsonStr.substring(1).trim()
                            if (jsonStr.startsWith("[")) jsonStr = jsonStr.substring(1).trim()
                            if (jsonStr.endsWith("]")) jsonStr = jsonStr.substring(0, jsonStr.length - 1).trim()
                            
                            if (jsonStr.startsWith("{")) {
                                val chunk = JSONObject(jsonStr)
                                val text = chunk
                                    .getJSONArray("candidates")
                                    .getJSONObject(0)
                                    .getJSONObject("content")
                                    .getJSONArray("parts")
                                    .getJSONObject(0)
                                    .getString("text")
                                if (text.isNotEmpty()) {
                                    emit(text)
                                }
                            }
                        } catch (e: Exception) {
                            // Ignored: parsing chunks can sometimes fail on bracket lines
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Stream error: ${e.message}", e)
            throw e
        }
    }.flowOn(Dispatchers.IO)

}
