package com.example

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.presentation.ui.AIChatScreen
import com.example.presentation.ui.DashboardScreen
import com.example.presentation.ui.OnboardingScreen
import com.example.presentation.ui.RoadmapDetailScreen
import com.example.presentation.viewmodel.RoadmapViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val notificationRoadmapId = MutableStateFlow<String?>(null)
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        enableEdgeToEdge()

        val app = application as RoadmapApplication
        val viewModelFactory = RoadmapViewModel.Factory(app.repository, app.dataStoreManager)

        setContent {
            val viewModel: RoadmapViewModel by viewModels { viewModelFactory }
            
            MyApplicationTheme(themeMode = "Midnight Cyber") {
                val navController = rememberNavController()
                
                val onboardingDone by viewModel.isOnboardingCompleted.collectAsState(initial = false)
                // Evaluate dynamic starting point
                val startDest = if (onboardingDone) "dashboard" else "onboarding"

                val deepLinkRoadmapId by notificationRoadmapId.collectAsState()

                LaunchedEffect(deepLinkRoadmapId) {
                    deepLinkRoadmapId?.let { id ->
                        viewModel.selectRoadmap(id)
                        navController.navigate("detail") {
                            launchSingleTop = true
                        }
                        notificationRoadmapId.value = null
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDest,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = { fadeIn(animationSpec = tween(400)) + slideInHorizontally(animationSpec = tween(400)) { it / 3 } },
                    exitTransition = { fadeOut(animationSpec = tween(400)) + slideOutHorizontally(animationSpec = tween(400)) { -it / 3 } },
                    popEnterTransition = { fadeIn(animationSpec = tween(400)) + slideInHorizontally(animationSpec = tween(400)) { -it / 3 } },
                    popExitTransition = { fadeOut(animationSpec = tween(400)) + slideOutHorizontally(animationSpec = tween(400)) { it / 3 } }
                ) {
                    composable("onboarding") {
                        OnboardingScreen(
                            viewModel = viewModel,
                            navController = navController,
                            onNavigateToDashboard = {
                                navController.navigate("dashboard") {
                                    popUpTo("onboarding") { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = viewModel,
                            navController = navController,
                            onNavigateToCreate = {
                                navController.navigate("onboarding")
                            },
                            onNavigateToDetail = { roadmapId ->
                                navController.navigate("detail")
                            }
                        )
                    }
                    
                    composable("detail") {
                        RoadmapDetailScreen(
                            viewModel = viewModel,
                            navController = navController,
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                            onNavigateToChat = {
                                navController.navigate("chat")
                            }
                        )
                    }
                    
                    composable("chat") {
                        AIChatScreen(
                            viewModel = viewModel,
                            navController = navController,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val roadmapId = intent?.getStringExtra("roadmap_id")
        if (roadmapId != null) {
            notificationRoadmapId.value = roadmapId
        }
    }
}
