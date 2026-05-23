package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.data.model.GameScreen
import com.example.ui.game.GameBattleHUD
import com.example.ui.game.GameViewModel
import com.example.ui.game.LeaderboardView
import com.example.ui.game.LobbyDashboardView
import com.example.ui.game.MatchmakingView
import com.example.ui.game.OnboardingScreen
import com.example.ui.game.ProfileAndAchievementView
import com.example.ui.game.SettingsView
import com.example.ui.game.SplashScreenView
import com.example.ui.game.StoreView
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreenContent(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MainScreenContent(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsState()

    when (currentScreen) {
        GameScreen.SPLASH -> {
            SplashScreenView(viewModel = viewModel)
        }
        GameScreen.ONBOARDING -> {
            OnboardingScreen(viewModel = viewModel)
        }
        GameScreen.LOBBY -> {
            LobbyDashboardView(viewModel = viewModel)
        }
        GameScreen.MATCHMAKING -> {
            MatchmakingView(viewModel = viewModel)
        }
        GameScreen.BATTLE -> {
            GameBattleHUD(viewModel = viewModel)
        }
        GameScreen.STORE, GameScreen.INVENTORY -> {
            StoreView(viewModel = viewModel)
        }
        GameScreen.SETTINGS -> {
            SettingsView(viewModel = viewModel)
        }
        GameScreen.PROFILE -> {
            ProfileAndAchievementView(viewModel = viewModel)
        }
        GameScreen.LEADERBOARD -> {
            LeaderboardView(viewModel = viewModel)
        }
    }
}
