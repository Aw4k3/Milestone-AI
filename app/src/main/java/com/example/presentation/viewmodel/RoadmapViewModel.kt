package com.example.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DataStoreManager
import com.example.data.model.ChatMessage
import com.example.data.model.UserRoadmap
import com.example.data.repository.RoadmapRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface RoadmapListState {
    object Loading : RoadmapListState
    data class Success(val roadmaps: List<UserRoadmap>) : RoadmapListState
    data class Error(val message: String) : RoadmapListState
}

sealed interface GenerationState {
    object Idle : GenerationState
    object Loading : GenerationState
    data class Recommended(val months: Int, val reasoning: String) : GenerationState
    data class Success(val roadmapId: String) : GenerationState
    data class Error(val message: String) : GenerationState
}

data class ChatState(
    val messages: List<ChatMessage> = emptyList(),
    val isMentorTyping: Boolean = false,
    val error: String? = null
)

class RoadmapViewModel(
    private val repository: RoadmapRepository,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val TAG = "RoadmapViewModel"

    // Roadmap lists state
    val roadmapsState: StateFlow<RoadmapListState> = repository.observeAllRoadmaps()
        .map { list -> RoadmapListState.Success(list) as RoadmapListState }
        .catch { e -> emit(RoadmapListState.Error(e.localizedMessage ?: "Unknown Error")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoadmapListState.Loading)

    // Current selected roadmap for detail screen
    private val _selectedRoadmapId = MutableStateFlow<String?>(null)
    val selectedRoadmapId: StateFlow<String?> = _selectedRoadmapId.asStateFlow()

    val selectedRoadmap: StateFlow<UserRoadmap?> = combine(
        _selectedRoadmapId,
        repository.observeAllRoadmaps()
    ) { activeId, list ->
        list.find { it.id == activeId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Generation State
    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // Flag to prompt going straight to key target outcome menu on successful compilation
    private val _showOutcomesOnDetail = MutableStateFlow(false)
    val showOutcomesOnDetail: StateFlow<Boolean> = _showOutcomesOnDetail.asStateFlow()

    fun setShowOutcomesOnDetail(show: Boolean) {
        _showOutcomesOnDetail.value = show
    }

    // Interactive Pre-check and estimate details
    private val _durationRecommendation = MutableStateFlow<Pair<Int, String>?>(null)
    val durationRecommendation = _durationRecommendation.asStateFlow()

    // Chat UI state
    private val _chatState = MutableStateFlow(ChatState())
    val chatState = _chatState.asStateFlow()

    // Persistent Theme Preferences
    val themeMode: StateFlow<String> = dataStoreManager.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Midnight Cyber")

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            dataStoreManager.setThemeMode(mode)
        }
    }

    // Persistent onboarding flag
    val isOnboardingCompleted = dataStoreManager.isOnboardingCompleted
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // Google Sign-In and account state
    val isLoggedIn: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    val userEmail: StateFlow<String?> = MutableStateFlow<String?>(null).asStateFlow()

    val userName: StateFlow<String?> = MutableStateFlow<String?>("Developer Enthusiast").asStateFlow()

    val hasShownFeatureFlyer: StateFlow<Boolean> = dataStoreManager.hasShownFeatureFlyer
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun loginWithGoogle(email: String, name: String) {
        viewModelScope.launch {
            dataStoreManager.setLoggedIn(true, email, name)
            syncDataFromFirebase(email)
        }
    }

    fun signInWithGoogleDirect(context: android.content.Context, serverClientId: String?, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = com.example.data.auth.FirebaseAuthHelper.signInWithGoogle(context, serverClientId)
            result.onSuccess { (email, displayName) ->
                dataStoreManager.setLoggedIn(true, email, displayName)
                syncDataFromFirebase(email)
                onResult(true, null)
            }.onFailure { exception ->
                onResult(false, exception.localizedMessage ?: "Unknown authentication error")
            }
        }
    }

    fun signUpWithEmail(email: String, password: String, displayName: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = com.example.data.auth.FirebaseAuthHelper.signUpWithEmail(email, password, displayName)
            result.onSuccess { (userEmail, name) ->
                dataStoreManager.setLoggedIn(true, userEmail, name)
                syncDataFromFirebase(userEmail)
                onResult(true, null)
            }.onFailure { exception ->
                onResult(false, exception.localizedMessage ?: "Sign up failed")
            }
        }
    }

    fun signInWithEmail(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = com.example.data.auth.FirebaseAuthHelper.signInWithEmail(email, password)
            result.onSuccess { (userEmail, name) ->
                dataStoreManager.setLoggedIn(true, userEmail, name)
                syncDataFromFirebase(userEmail)
                onResult(true, null)
            }.onFailure { exception ->
                onResult(false, exception.localizedMessage ?: "Sign in failed")
            }
        }
    }

    private fun syncDataFromFirebase(email: String) {
        viewModelScope.launch {
            repository.syncAllFromFirebase(email)
                .onSuccess { lastId ->
                    if (lastId != null) {
                        selectRoadmap(lastId)
                    }
                }
                .onFailure { ex ->
                    Log.w(TAG, "Failed during background sync from Firebase on login", ex)
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            com.example.data.auth.FirebaseAuthHelper.signOut()
            dataStoreManager.setLoggedIn(false)
            _selectedRoadmapId.value = null
            dataStoreManager.setActiveRoadmapId(null)
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            repository.clearAllData()
            dataStoreManager.clearAll()
            _selectedRoadmapId.value = null
        }
    }

    fun markFeatureFlyerShown() {
        viewModelScope.launch {
            dataStoreManager.setShownFeatureFlyer(true)
        }
    }

    init {
        // Automatically restore active roadmap ID from datastore launcher defaults
        viewModelScope.launch {
            dataStoreManager.activeRoadmapId.collect { id ->
                if (id != null && _selectedRoadmapId.value == null) {
                    _selectedRoadmapId.value = id
                }
            }
        }
    }

    fun selectRoadmap(roadmapId: String) {
        _selectedRoadmapId.value = roadmapId
        viewModelScope.launch {
            dataStoreManager.setActiveRoadmapId(roadmapId)
        }
        // Load respective chat flow
        loadChatHistory(roadmapId)
    }

    /**
     * Set onboarding state
     */
    fun skipOrCompleteOnboarding() {
        viewModelScope.launch {
            dataStoreManager.setOnboardingCompleted(true)
        }
    }

    /**
     * Live duration estimator pre-check call to Gemini
     */
    fun requestDurationRecommendation(goal: String) {
        if (goal.isBlank()) return
        
        viewModelScope.launch {
            _generationState.value = GenerationState.Loading
            repository.recommendDuration(goal)
                .onSuccess { r ->
                    _durationRecommendation.value = Pair(r.recommendedMonths, r.reasoning)
                    _generationState.value = GenerationState.Recommended(r.recommendedMonths, r.reasoning)
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed recommending estimates", error)
                    _generationState.value = GenerationState.Idle
                }
        }
    }

    fun clearRecommendation() {
        _durationRecommendation.value = null
        _generationState.value = GenerationState.Idle
    }

    /**
     * Trigger primary roadmap generator with JSON constraints
     */
    fun createRoadmap(goal: String, durationMonths: Int, notificationInterval: String) {
        if (goal.isBlank()) return

        viewModelScope.launch {
            _generationState.value = GenerationState.Loading
            repository.generateRoadmap(goal, durationMonths, notificationInterval, userEmail.value)
                .onSuccess { createdRoadmap ->
                    _showOutcomesOnDetail.value = true
                    _generationState.value = GenerationState.Success(createdRoadmap.id)
                    selectRoadmap(createdRoadmap.id)
                    skipOrCompleteOnboarding()
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed to generate roadmap", error)
                    _generationState.value = GenerationState.Error(error.localizedMessage ?: "Failed during intelligence compilation task.")
                }
        }
    }

    /**
     * Update milestone checkbox completion status
     */
    fun toggleMilestoneCompletion(roadmapId: String, milestoneId: String, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.updateMilestoneStatus(roadmapId, milestoneId, isCompleted, userEmail.value)
        }
    }

    /**
     * Delete entire visualizer structure
     */
    fun deleteRoadmap(roadmapId: String) {
        viewModelScope.launch {
            repository.deleteRoadmap(roadmapId, userEmail.value)
            if (_selectedRoadmapId.value == roadmapId) {
                _selectedRoadmapId.value = null
                dataStoreManager.setActiveRoadmapId(null)
            }
        }
    }

    /**
     * Rename active roadmap and adjust month goals local-only
     */
    fun editRoadmap(roadmapId: String, newGoal: String, newDuration: Int) {
        viewModelScope.launch {
            repository.updateRoadmapDetails(roadmapId, newGoal, newDuration)
        }
    }

    /**
     * Regenerates roadmap milestones using updated config details
     */
    fun regenerateRoadmap(roadmapId: String, goal: String, duration: Int, freq: String) {
        viewModelScope.launch {
            _generationState.value = GenerationState.Loading
            repository.regenerateRoadmapMilestones(roadmapId, goal, duration, freq, userEmail.value)
                .onSuccess {
                    _showOutcomesOnDetail.value = true
                    _generationState.value = GenerationState.Success(roadmapId)
                    selectRoadmap(roadmapId)
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed during milestones model regeneration", error)
                    _generationState.value = GenerationState.Error(error.localizedMessage ?: "Failed during intelligence re-compilation.")
                }
        }
    }

    /**
     * Update notifications frequency
     */
    fun updateNotificationSetting(roadmapId: String, setting: String) {
        viewModelScope.launch {
            repository.updateNotificationInterval(roadmapId, setting)
        }
    }

    // --- AI MENTOR INTEGRATION ---

    private var chatJobJob: kotlinx.coroutines.Job? = null

    private fun loadChatHistory(roadmapId: String) {
        chatJobJob?.cancel()
        chatJobJob = viewModelScope.launch {
            repository.observeChatMessages(roadmapId).collect { msgList ->
                _chatState.update { it.copy(messages = msgList, error = null) }
            }
        }
    }

    /**
     * Handles typing indicators and processes streaming replies from Gemini
     */
    fun sendChatMessage(message: String) {
        val activeRoadmap = selectedRoadmap.value ?: return
        if (message.isBlank()) return

        viewModelScope.launch {
            // Optimistic typing indicator setup
            _chatState.update { it.copy(isMentorTyping = true) }
            
            val activeMilestoneTitle = activeRoadmap.milestones
                .firstOrNull { it.status == "In Progress" }?.title
                ?: activeRoadmap.milestones.firstOrNull()?.title
                ?: "Overall Goal"

            // Temporary buffer to accumulate streamed replies in UI
            var localAccumulatedContent = ""
            repository.sendChatMessage(
                roadmap = activeRoadmap,
                currentMilestoneTitle = activeMilestoneTitle,
                messageContent = message,
                userEmail = userEmail.value
            )
            .catch { error ->
                Log.e(TAG, "Chat streaming failure", error)
                _chatState.update { 
                    it.copy(
                        isMentorTyping = false,
                        error = error.localizedMessage ?: "Oops! Connection dropped. Retry your message."
                    )
                }
            }
            .collect { chunk ->
                if (chunk.isEmpty() && localAccumulatedContent.isEmpty()) {
                    // Signal user reply inserted success
                    _chatState.update { it.copy(isMentorTyping = true) }
                } else {
                    localAccumulatedContent += chunk
                    // We can temporarily update message lists or typing text indicator
                    _chatState.update { it.copy(isMentorTyping = true) }
                }
            }

            // Finished stream
            _chatState.update { it.copy(isMentorTyping = false) }
        }
    }

    fun resetGenerationState() {
        _generationState.value = GenerationState.Idle
        _durationRecommendation.value = null
    }

    class Factory(
        private val repository: RoadmapRepository,
        private val dataStoreManager: DataStoreManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(RoadmapViewModel::class.java)) {
                return RoadmapViewModel(repository, dataStoreManager) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class context")
        }
    }
}
