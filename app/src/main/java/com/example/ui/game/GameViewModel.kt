package com.example.ui.game

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.*
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.*
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = GameRepository(db.playerDao())

    // UI Configuration / Navigation
    private val _currentScreen = MutableStateFlow(GameScreen.SPLASH)
    val currentScreen: StateFlow<GameScreen> = _currentScreen.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(false)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    // Player Profile (Synced with Room)
    private val _playerProfile = MutableStateFlow(PlayerEntity())
    val playerProfile: StateFlow<PlayerEntity> = _playerProfile.asStateFlow()

    // Lobby Chat Stream
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // Leaderboards
    private val _leaderboardList = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboardList: StateFlow<List<LeaderboardEntry>> = _leaderboardList.asStateFlow()

    // Settings
    val soundEnabled = MutableStateFlow(true)
    val musicEnabled = MutableStateFlow(true)
    val controlSensitivity = MutableStateFlow(1.2f)
    val graphicsQuality = MutableStateFlow("High")

    // Matchmaking State
    private val _matchmakingStatus = MutableStateFlow("Searching for matches...")
    val matchmakingStatus: StateFlow<String> = _matchmakingStatus.asStateFlow()
    
    private val _matchmakingProgress = MutableStateFlow(0f)
    val matchmakingProgress: StateFlow<Float> = _matchmakingProgress.asStateFlow()

    private val _matchmakingPing = MutableStateFlow(24)
    val matchmakingPing: StateFlow<Int> = _matchmakingPing.asStateFlow()

    private val _matchedPlayers = MutableStateFlow<List<String>>(emptyList())
    val matchedPlayers: StateFlow<List<String>> = _matchedPlayers.asStateFlow()

    // Active Match Game Loop Engine States
    val isMatchRunning = MutableStateFlow(false)
    val activeMap = MutableStateFlow(GameMap.CARGO_OUTPOST)
    val selectedDifficulty = MutableStateFlow("Medium") // Easy, Medium, Hard, Expert
    val matchMode = MutableStateFlow(MatchMode.MULTIPLAYER)

    // Scores
    val teamBlueScore = MutableStateFlow(0)
    val teamRedScore = MutableStateFlow(0)
    val matchTimerSeconds = MutableStateFlow(60)

    // Match entities
    val playerUnit = MutableStateFlow<GameCharacter?>(null)
    val botsList = MutableStateFlow<List<GameCharacter>>(emptyList())
    val bulletsList = MutableStateFlow<List<Bullet>>(emptyList())
    val grenadesList = MutableStateFlow<List<Grenade>>(emptyList())
    val explosionsList = MutableStateFlow<List<Explosion>>(emptyList())
    val powerUpsList = MutableStateFlow<List<PowerUp>>(emptyList())
    val killFeeds = MutableStateFlow<List<KillFeedEntry>>(emptyList())

    // Game announcement feeds
    val gameAnnouncer = MutableStateFlow("")
    val isScreenHurt = MutableStateFlow(false) // damage direction indicators
    val isDoubleDamageFlash = MutableStateFlow(false)

    // Virtual Joystick States
    var moveJoystickOffset = Offset.Zero
    var aimJoystickOffset = Offset.Zero

    // Achievements
    val achievements = MutableStateFlow<List<AchievementItem>>(emptyList())

    // Notification Queue
    val pendingNotification = MutableStateFlow<String?>(null)

    // Canvas boundaries
    val mapWidth = 2000f
    val mapHeight = 2000f
    var wallsOfMap = listOf<Wall>()

    // Cheat warning alert
    val cheatAlertMsg = MutableStateFlow<String?>(null)

    // Jobs
    private var gameLoopJob: Job? = null
    private var matchmakingJob: Job? = null
    private var chatTickerJob: Job? = null

    // Analytics record
    val analyticsLogs = MutableStateFlow<List<String>>(emptyList())

    init {
        // Safe profile pre-initialization
        viewModelScope.launch {
            repository.getOrCreateProfile()
            repository.playerProfileFlow.collectLatest { profile ->
                _playerProfile.value = profile
            }
        }
        
        loadDefaultAchievements()
        startLobbyChatSimulator()
        generateLeaderboards()
        logAnalytics("App Launched")
    }

    private fun logAnalytics(event: String) {
        val currentLogs = analyticsLogs.value.toMutableList()
        currentLogs.add(0, "[${System.currentTimeMillis()}] $event")
        analyticsLogs.value = currentLogs.take(20)
    }

    private fun loadDefaultAchievements() {
        achievements.value = listOf(
            AchievementItem("ach_1", "First Blood", "Get 1 kill in any match.", 50, 0, 1),
            AchievementItem("ach_2", "Tactical Veteran", "Complete 5 fully-simulated PvP matches.", 200, 0, 5),
            AchievementItem("ach_3", "Gold Hoarder", "Amass 1500 Shadow Coins.", 150, 0, 1500),
            AchievementItem("ach_4", "Sharpshooter", "Reach a Level 5 account.", 300, 0, 5)
        )
    }

    private fun triggerNotification(text: String) {
        pendingNotification.value = text
        logAnalytics("Notification: $text")
        viewModelScope.launch {
            delay(3500)
            if (pendingNotification.value == text) {
                pendingNotification.value = null
            }
        }
    }

    // SPLASH SCREEN LOADING TIMEOUT
    fun startSplashTimeout() {
        viewModelScope.launch {
            delay(2800)
            // Go to onboarding or lobby
            if (_onboardingCompleted.value) {
                _currentScreen.value = GameScreen.LOBBY
            } else {
                _currentScreen.value = GameScreen.ONBOARDING
            }
        }
    }

    fun completeOnboarding() {
        _onboardingCompleted.value = true
        _currentScreen.value = GameScreen.LOBBY
        triggerNotification("Welcome! Complete daily missions for bonus rewards.")
        logAnalytics("Completed Onboarding")
    }

    // CHAT ENGINE SIMULATION
    private fun startLobbyChatSimulator() {
        chatTickerJob?.cancel()
        
        // Initial greetings
        _chatMessages.value = listOf(
            ChatMessage(UUID.randomUUID().toString(), "SniperKing99", "Shadow Reckon is online! Lets go!", "19:20", tag = "PRO"),
            ChatMessage(UUID.randomUUID().toString(), "AdminAlpha", "Welcome to global lobby! Play fair, anti-cheat is active.", "19:21", isSystem = true, tag = "MOD"),
            ChatMessage(UUID.randomUUID().toString(), "NeonRider", "Anyone down for 1v1 Cargo map?", "19:22", tag = "VIP")
        )

        chatTickerJob = viewModelScope.launch {
            val randomSenders = listOf("ViperGamer", "ShadowGhost", "CoDMaster_1", "BulletTracer", "ReconSpectre", "RamboBotX", "DeadShot")
            val randomTexts = listOf(
                "GG to the last match! That sniper shot was crazy",
                "Double damage modifier spawns are crucial in Neon Grid!",
                "Add me for ranked co-op! Level 10 minimum",
                "Just unlocked the Neon Ninja armor skin! Speed looks insane ⚡",
                "Recon Sniper is a one shot body shot kill, OP",
                "Anti-cheat was updated, no speedhacks here haha",
                "Who plays on High Graphics settings? Smooth 60fps unlocked",
                "Weekly rewards reset in 2 days. Grind time!"
            )
            val tags = listOf("", "PRO", "VIP", "MVP")

            while (true) {
                delay(Random.nextLong(6000, 10000))
                val newList = _chatMessages.value.toMutableList()
                newList.add(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        sender = randomSenders.random(),
                        message = randomTexts.random(),
                        timestamp = "Online",
                        tag = tags.random()
                    )
                )
                // limit to 30 chats
                _chatMessages.value = newList.takeLast(30)
            }
        }
    }

    fun sendPlayerChatMessage(messageText: String) {
        if (messageText.isBlank()) return
        val profile = _playerProfile.value
        val newList = _chatMessages.value.toMutableList()
        newList.add(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                sender = profile.username,
                message = messageText,
                timestamp = "Now",
                tag = "YOU"
            )
        )
        _chatMessages.value = newList.takeLast(30)
        logAnalytics("Sent Chat Message: $messageText")
    }

    // LEADERBOARD GENERATOR
    private fun generateLeaderboards() {
        _leaderboardList.value = listOf(
            LeaderboardEntry(1, "SpectreLord", 34500, 42, 120, "4.2 K/D"),
            LeaderboardEntry(2, "ApexTrigger", 28900, 36, 98, "3.1 K/D"),
            LeaderboardEntry(3, "NeonMatrix", 24200, 29, 85, "2.6 K/D"),
            LeaderboardEntry(4, "ShadowSoldier (YOU)", 0, 1, 0, "0.0 K/D"), // Will be dynamically mapped
            LeaderboardEntry(5, "ChronoShield", 19200, 22, 72, "1.9 K/D"),
            LeaderboardEntry(6, "ViperAssault", 16400, 18, 55, "1.5 K/D"),
            LeaderboardEntry(7, "RogueRecon", 13200, 15, 41, "1.2 K/D"),
            LeaderboardEntry(8, "AlphaGhost", 9100, 10, 24, "0.9 K/D")
        )
    }

    fun refreshLeaderboardWithPlayerStats() {
        val profile = _playerProfile.value
        val totalWinsMultiplier = profile.wins * 150
        val totalKillsMultiplier = profile.kills * 20
        val calculatedScore = totalWinsMultiplier + totalKillsMultiplier + (profile.level * 100)
        val kdRatio = if (profile.deaths == 0) "${profile.kills}.0 K/D" else String.format("%.1f K/D", profile.kills.toFloat() / profile.deaths)

        val baseEntries = listOf(
            LeaderboardEntry(1, "SpectreLord", 34500, 42, 120, "4.2 K/D"),
            LeaderboardEntry(2, "ApexTrigger", 28900, 36, 98, "3.1 K/D"),
            LeaderboardEntry(3, "NeonMatrix", 24200, 29, 85, "2.6 K/D"),
            LeaderboardEntry(5, "ChronoShield", 19200, 22, 72, "1.9 K/D"),
            LeaderboardEntry(6, "ViperAssault", 16400, 18, 55, "1.5 K/D"),
            LeaderboardEntry(7, "RogueRecon", 13200, 15, 41, "1.2 K/D"),
            LeaderboardEntry(8, "AlphaGhost", 9100, 10, 24, "0.9 K/D")
        )

        val playerEntry = LeaderboardEntry(
            rank = 4, // default placeholder, sorted dynamically below
            name = "${profile.username} (YOU)",
            score = calculatedScore,
            level = profile.level,
            matches = profile.matchesPlayed,
            ratio = kdRatio
        )

        val combinedList = (baseEntries + playerEntry).sortedByDescending { it.score }
        val mappedList = combinedList.mapIndexed { idx, entry ->
            entry.copy(rank = idx + 1)
        }
        _leaderboardList.value = mappedList
    }

    // MATCHMAKING PROCESS SIMULATOR
    fun startMatchmaking(mode: MatchMode) {
        matchMode.value = mode
        _currentScreen.value = GameScreen.MATCHMAKING
        _matchmakingStatus.value = "CONNECTING TO MATCH SERVERS..."
        _matchmakingProgress.value = 0.05f
        
        matchmakingJob?.cancel()
        matchmakingJob = viewModelScope.launch {
            delay(1200)
            _matchmakingStatus.value = "SEARCHING FOR REAL-TIME PLAYERS (PVP)..."
            _matchmakingPing.value = Random.nextInt(12, 45)
            logAnalytics("Matchmaking Started - Game Ping: ${_matchmakingPing.value}ms")

            // Tick up the progress bar
            var progress = 0.05f
            val matchedNames = mutableListOf<String>()
            val candidates = listOf("ApexTrigger", "NeonMatrix", "ViperGamer", "GhostCoder", "ChronoShield", "BulletFury", "ReconX", "SpectreBoy")

            while (progress < 1.0f) {
                delay(350)
                progress += Random.nextFloat() * 0.15f
                if (progress > 1f) progress = 1f
                _matchmakingProgress.value = progress

                if (progress > 0.3f && matchedNames.size < 2) {
                    matchedNames.add(candidates.random())
                    _matchedPlayers.value = ArrayList(matchedNames)
                    _matchmakingStatus.value = "PLAYER MATCHED: ${matchedNames.last()}..."
                }

                if (progress > 0.7f && matchedNames.size < 4) {
                    matchedNames.add(candidates.filter { !matchedNames.contains(it) }.random())
                    _matchedPlayers.value = ArrayList(matchedNames)
                    _matchmakingStatus.value = "ESTABLISHING LOW-LATENCY TEAM LOBBY..."
                }
            }

            _matchmakingStatus.value = "SECURE MATCH CONFIRMED! SYNCING STATE..."
            delay(1000)
            _matchedPlayers.value = emptyList()
            initializeMatch()
        }
    }

    fun cancelMatchmaking() {
        matchmakingJob?.cancel()
        _currentScreen.value = GameScreen.LOBBY
        logAnalytics("Matchmaking Cancelled")
    }

    // REWARD ADS SIMULATOR
    fun watchRewardAd(onEarned: (Boolean) -> Unit) {
        viewModelScope.launch {
            triggerNotification("LOADING SPONSORED MISSION BRIEF...")
            delay(1500)
            // Mimic ad presentation
            logAnalytics("Ad Screen Presented")
            repository.addCoins(100)
            triggerNotification("MISSION COMPLETED! Earned 100 bonus Coins!")
            onEarned(true)
        }
    }

    // GAME LEVEL & MAP WALL CONSTRAINTS
    private fun initMapStructures() {
        val mapType = activeMap.value
        if (mapType == GameMap.CARGO_OUTPOST) {
            wallsOfMap = listOf(
                // Border perimeter
                Wall(0f, 0f, 2000f, 40f, "#2A082C", "#FF007F"),
                Wall(0f, 0f, 40f, 2000f, "#2A082C", "#FF007F"),
                Wall(1960f, 0f, 2000f, 2000f, "#2A082C", "#FF007F"),
                Wall(0f, 1960f, 2000f, 2000f, "#2A082C", "#FF007F"),

                // Shipping containers / Obstacles
                Wall(300f, 300f, 500f, 550f, "#1E1E2C", "#FF007F"),
                Wall(750f, 200f, 1050f, 350f, "#1E1E2C", "#FF007F"),
                Wall(1400f, 400f, 1600f, 800f, "#1E1E2C", "#FF007F"),

                // Center cargo block
                Wall(850f, 850f, 1150f, 1150f, "#2A1F3D", "#FF0000"),

                Wall(400f, 1500f, 800f, 1650f, "#1E1E2C", "#FF007F"),
                Wall(1200f, 1400f, 1350f, 1750f, "#1E1E2C", "#FF007F")
            )
        } else {
            wallsOfMap = listOf(
                // Border perimeter
                Wall(0f, 0f, 2000f, 40f, "#062329", "#00FFFF"),
                Wall(0f, 0f, 40f, 2000f, "#062329", "#00FFFF"),
                Wall(1960f, 0f, 2000f, 2000f, "#062329", "#00FFFF"),
                Wall(0f, 1960f, 2000f, 2000f, "#062329", "#00FFFF"),

                // Grid energy fields
                Wall(400f, 400f, 600f, 450f, "#0e2f44", "#00FFFF"),
                Wall(400f, 400f, 450f, 800f, "#0e2f44", "#00FFFF"),

                Wall(1500f, 400f, 1550f, 800f, "#0e2f44", "#00FFFF"),
                Wall(1350f, 800f, 1550f, 850f, "#0e2f44", "#00FFFF"),

                // Center Energy core
                Wall(900f, 950f, 1100f, 1050f, "#00FFFF", "#39FF14"),

                Wall(400f, 1200f, 600f, 1400f, "#0e2f44", "#00FFFF"),
                Wall(1400f, 1200f, 1600f, 1400f, "#0e2f44", "#00FFFF")
            )
        }
    }

    // INITIALIZE MATCH ENTITIES
    fun initializeMatch() {
        logAnalytics("Initializing Match Arena on ${activeMap.value.mapName}")
        initMapStructures()

        // Sync gun from DB
        val profile = _playerProfile.value
        val equippedWeaponObj = Weapon.ALL_WEAPONS.firstOrNull { it.name == profile.selectedGun } ?: Weapon.ASSAULT_RIFLE

        // Reset game stats
        teamBlueScore.value = 0
        teamRedScore.value = 0
        matchTimerSeconds.value = 60
        killFeeds.value = emptyList()

        // Create Player
        val player = GameCharacter(
            id = "player_usr_1",
            name = profile.username,
            isPlayer = true,
            x = 200f,
            y = 200f,
            angle = 0f,
            activeWeapon = equippedWeaponObj,
            currentAmmo = equippedWeaponObj.ammoCapacity,
            team = "BLUE"
        )
        playerUnit.value = player

        // Spawn Bots of both teams
        val bots = mutableListOf<GameCharacter>()
        
        // Teammates (BLUE)
        bots.add(GameCharacter(
            id = "bot_blue_1", name = "Viper[BLUE]", isPlayer = false, x = 200f, y = 1800f, angle = 0f,
            activeWeapon = Weapon.ASSAULT_RIFLE, currentAmmo = 30, team = "BLUE"
        ))
        bots.add(GameCharacter(
            id = "bot_blue_2", name = "Spectre[BLUE]", isPlayer = false, x = 1800f, y = 200f, angle = 0f,
            activeWeapon = Weapon.PLASMA_PISTOL, currentAmmo = 12, team = "BLUE"
        ))

        // Enemies (RED)
        val redWeapons = listOf(Weapon.ASSAULT_RIFLE, Weapon.SHOTGUN, Weapon.SNIPER_RIFLE)
        bots.add(GameCharacter(
            id = "bot_red_1", name = "NeonRival[RED]", isPlayer = false, x = 1800f, y = 1800f, angle = PI.toFloat(),
            activeWeapon = redWeapons[0], currentAmmo = redWeapons[0].ammoCapacity, team = "RED"
        ))
        bots.add(GameCharacter(
            id = "bot_red_2", name = "ShadowFiend[RED]", isPlayer = false, x = 1000f, y = 1500f, angle = PI.toFloat(),
            activeWeapon = redWeapons[1], currentAmmo = redWeapons[1].ammoCapacity, team = "RED"
        ))
        bots.add(GameCharacter(
            id = "bot_red_3", name = "ApexKiller[RED]", isPlayer = false, x = 1500f, y = 1000f, angle = PI.toFloat(),
            activeWeapon = redWeapons[2], currentAmmo = redWeapons[2].ammoCapacity, team = "RED"
        ))

        botsList.value = bots

        // Spawn initial PowerUps on map
        powerUpsList.value = listOf(
            PowerUp("p_1", PowerUpType.SHIELD, 500f, 1000f),
            PowerUp("p_2", PowerUpType.SPEED, 1000f, 500f),
            PowerUp("p_3", PowerUpType.AMMO, 1500f, 1500f),
            PowerUp("p_4", PowerUpType.DOUBLE_DAMAGE, 1000f, 1500f)
        )

        // Clear visual lists
        bulletsList.value = emptyList()
        grenadesList.value = emptyList()
        explosionsList.value = emptyList()

        _currentScreen.value = GameScreen.BATTLE
        isMatchRunning.value = true

        startGameLoop()
    }

    // GAME LOOP TIMER ENGINE
    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var accumulatedMs = 0L
            val tickRateMs = 16L // ~60fps mechanical updates

            while (isMatchRunning.value) {
                delay(tickRateMs)
                accumulatedMs += tickRateMs

                // 1-second timer ticker
                if (accumulatedMs >= 1000L) {
                    accumulatedMs = 0L
                    matchTimerSeconds.value--
                    if (matchTimerSeconds.value <= 0) {
                        endCombatMatch()
                        break
                    }
                }

                // Core Physics Updates
                updateGameTick(tickRateMs)
            }
        }
    }

    // CORE PHYSICS AND COLLISION DETECT PIPELINE
    private fun updateGameTick(deltaMs: Long) {
        val player = playerUnit.value ?: return
        if (player.isDead) {
            // handle respawn timer
            player.jumpProgress += deltaMs * 0.001f
            if (player.jumpProgress >= 5.0f) { // respawn after 5s
                player.health = 100
                player.shield = 50
                player.isDead = false
                player.x = 200f
                player.y = 200f
                playerUnit.value = player.copy()
                addFeedMessage("SYSTEM", "BLUE", player.name, "BLUE", "Respawned")
            }
        } else {
            // Process player speed calculations & anti-cheat check
            var baseSpeed = if (player.isCrouching) 3.5f else 6.0f
            if (player.isPowerUpSpeedActive) {
                baseSpeed *= 1.5f
                player.powerUpSpeedTimerMs -= deltaMs
                if (player.powerUpSpeedTimerMs <= 0) {
                    player.isPowerUpSpeedActive = false
                }
            }

            if (player.isPowerUpDamageActive) {
                player.powerUpDamageTimerMs -= deltaMs
                if (player.powerUpDamageTimerMs <= 0) {
                    player.isPowerUpDamageActive = false
                }
            }

            // ANTI-CHEAT SANITIZATION VERIFICATION
            val sensitivityCoeff = controlSensitivity.value
            val proposedMovementVelocityX = moveJoystickOffset.x * baseSpeed * sensitivityCoeff
            val proposedMovementVelocityY = moveJoystickOffset.y * baseSpeed * sensitivityCoeff
            
            // Limit speed vector aggressively to prevent cheating
            val maxAllowedVelocity = 18.0f
            val currentVelocityMagnitude = sqrt(proposedMovementVelocityX.pow(2) + proposedMovementVelocityY.pow(2))
            
            val finalMoveX: Float
            val finalMoveY: Float
            
            if (currentVelocityMagnitude > maxAllowedVelocity) {
                val scale = maxAllowedVelocity / currentVelocityMagnitude
                finalMoveX = proposedMovementVelocityX * scale
                finalMoveY = proposedMovementVelocityY * scale
                if (cheatAlertMsg.value == null) {
                    cheatAlertMsg.value = "Abnormal movement detected! Velocity auto-capped to secure integrity."
                    logAnalytics("Anti-Cheat Alert: Speed capped from $currentVelocityMagnitude to $maxAllowedVelocity")
                }
            } else {
                finalMoveX = proposedMovementVelocityX
                finalMoveY = proposedMovementVelocityY
            }

            // Apply position change with wall checks
            val newX = player.x + finalMoveX
            val newY = player.y + finalMoveY

            if (!checkWallCollision(newX, player.y, radius = 30f)) {
                player.x = newX
            }
            if (!checkWallCollision(player.x, newY, radius = 30f)) {
                player.y = newY
            }

            // Update Aim rotation from Joystick direction
            val aimMagnitude = sqrt(aimJoystickOffset.x.pow(2) + aimJoystickOffset.y.pow(2))
            if (aimMagnitude > 0.15f) {
                player.angle = atan2(aimJoystickOffset.y, aimJoystickOffset.x)
                
                // Auto射击 Fire weapons
                fireWeapon(player, deltaMs)
            }

            // Update jump action
            if (player.isJumping) {
                player.jumpProgress += 0.08f
                if (player.jumpProgress >= PI.toFloat()) {
                    player.isJumping = false
                    player.jumpProgress = 0f
                }
            }

            // Update melee strike
            if (player.isMeleeAttacking) {
                player.meleeProgress += 0.15f
                if (player.meleeProgress >= 1.0f) {
                    player.isMeleeAttacking = false
                    player.meleeProgress = 0f
                }
            }

            // Reload reloadProgress
            if (player.isReloading) {
                player.reloadProgress += deltaMs.toFloat() / player.activeWeapon.reloadTimeMs
                if (player.reloadProgress >= 1f) {
                    player.currentAmmo = player.activeWeapon.ammoCapacity
                    player.isReloading = false
                    player.reloadProgress = 0f
                }
            }

            playerUnit.value = player.copy()
        }

        // UPDATE BOTS AI DECISIONS
        val currentBots = botsList.value.map { bot ->
            if (bot.isDead) {
                bot.jumpProgress += deltaMs * 0.001f // reuse jumpProgress for respawn timers
                if (bot.jumpProgress >= 5.0f) {
                    bot.health = 100
                    bot.shield = 50
                    bot.isDead = false
                    bot.jumpProgress = 0f
                    if (bot.team == "BLUE") {
                        bot.x = Random.nextFloat() * 400f + 100f
                        bot.y = Random.nextFloat() * 400f + 100f
                    } else {
                        bot.x = Random.nextFloat() * 400f + 1500f
                        bot.y = Random.nextFloat() * 400f + 1500f
                    }
                    addFeedMessage("SYSTEM", bot.team, bot.name, bot.team, "Respawned")
                }
                bot
            } else {
                runBotTacticalAI(bot, player, deltaMs)
                bot.copy()
            }
        }
        botsList.value = currentBots

        // POWERUP INTERACTION CHECK
        val remainingPowerUps = powerUpsList.value.toMutableList()
        val iterator = remainingPowerUps.iterator()
        while (iterator.hasNext()) {
            val pw = iterator.next()
            if (!player.isDead && distance(player.x, player.y, pw.x, pw.y) < 45f) {
                applyPowerUpToPlayer(pw.type)
                iterator.remove()
                triggerNotification("Aquired ${pw.type.name} PowerUp!")
                logAnalytics("PowerUp gathered: ${pw.type}")
            }
        }
        powerUpsList.value = remainingPowerUps

        // UPDATE BULLETS PHYSICS
        val activeBullets = bulletsList.value.toMutableList()
        val bIterator = activeBullets.iterator()
        while (bIterator.hasNext()) {
            val bullet = bIterator.next()
            bullet.x += bullet.dx
            bullet.y += bullet.dy
            bullet.distanceTraveled += sqrt(bullet.dx.pow(2) + bullet.dy.pow(2))

            // Check boundaries, wall obstacle collisions, or max range
            if (bullet.distanceTraveled >= bullet.maxRange || checkWallCollision(bullet.x, bullet.y, 8f)) {
                bIterator.remove()
                continue
            }

            // Hit characters check
            if (bullet.ownerTeam == "RED") {
                // Check hit player
                if (!player.isDead && distance(bullet.x, bullet.y, player.x, player.y) < 32f) {
                    damageCharacter(player, bullet.damage)
                    playerUnit.value = player.copy()
                    
                    // Blood camera hint trigger
                    triggerScreenHurtEffect()
                    
                    if (player.health <= 0) {
                        player.isDead = true
                        player.jumpProgress = 0f
                        teamRedScore.value++
                        addFeedMessage(bullet.ownerId, "RED", bullet.ownerId, "BLUE", bullet.ownerTeam)
                        triggerNotification("YOU WERE ELIMINATED BY ${bullet.ownerId}!")
                        gameAnnouncer.value = "DEFEATED!"
                    }
                    bIterator.remove()
                    continue
                }
                
                // Check hit Blue Bots
                var bulletRemoved = false
                for (bBot in currentBots.filter { it.team == "BLUE" && !it.isDead }) {
                    if (distance(bullet.x, bullet.y, bBot.x, bBot.y) < 32f) {
                        damageCharacter(bBot, bullet.damage)
                        if (bBot.health <= 0) {
                            bBot.isDead = true
                            teamRedScore.value++
                            addFeedMessage(bullet.ownerId, "RED", bBot.name, "BLUE", bullet.ownerTeam)
                        }
                        bIterator.remove()
                        bulletRemoved = true
                        break
                    }
                }
                if (bulletRemoved) continue

            } else { // Bullet is from Blue Team (Player or Blue Bots)
                var bulletRemoved = false
                for (rBot in currentBots.filter { it.team == "RED" && !it.isDead }) {
                    if (distance(bullet.x, bullet.y, rBot.x, rBot.y) < 32f) {
                        damageCharacter(rBot, bullet.damage)
                        if (rBot.health <= 0) {
                            rBot.isDead = true
                            teamBlueScore.value++
                            addFeedMessage(bullet.ownerId, "BLUE", rBot.name, "RED", bullet.ownerTeam)
                            
                            if (bullet.isFromPlayer) {
                                triggerPlayerAchievementsProgress("ach_1", 1)
                                announceMultikillFeed()
                            }
                        }
                        bIterator.remove()
                        bulletRemoved = true
                        break
                    }
                }
                if (bulletRemoved) continue
            }
        }
        bulletsList.value = activeBullets

        // UPDATE GRENADYNAMICS
        val activeGrenades = grenadesList.value.toMutableList()
        val gIterator = activeGrenades.iterator()
        while (gIterator.hasNext()) {
            val gr = gIterator.next()
            gr.timerMs -= deltaMs
            
            // Move grenade to target arcs
            if (gr.throwProgress < 1.0f) {
                gr.throwProgress += 0.05f
                if (gr.throwProgress > 1f) gr.throwProgress = 1f
                gr.x = gr.startX + (gr.targetX - gr.startX) * gr.throwProgress
                gr.y = gr.startY + (gr.targetY - gr.startY) * gr.throwProgress
            }

            if (gr.timerMs <= 0) {
                // Explode!
                triggerGrenadeDetonation(gr, currentBots)
                gIterator.remove()
            }
        }
        grenadesList.value = activeGrenades

        // UPDATE PARTICLE EXPLOSIONS
        val activeExplosions = explosionsList.value.toMutableList()
        val eIterator = activeExplosions.iterator()
        while (eIterator.hasNext()) {
            val ex = eIterator.next()
            ex.currentRadius += 6f
            ex.age += 0.05f
            if (ex.age >= 1.0f) {
                eIterator.remove()
            }
        }
        explosionsList.value = activeExplosions
    }

    private fun announceMultikillFeed() {
        val announcements = listOf("HEADSHOT!", "DOUBLE KILL!", "DOMINATING!", "STREAK ACQUIRED!")
        gameAnnouncer.value = announcements.random()
        viewModelScope.launch {
            delay(1500)
            if (gameAnnouncer.value != "VICTORY" && gameAnnouncer.value != "DEFEATED!") {
                gameAnnouncer.value = ""
            }
        }
    }

    private fun triggerScreenHurtEffect() {
        viewModelScope.launch {
            isScreenHurt.value = true
            delay(250)
            isScreenHurt.value = false
        }
    }

    // BOT BEHAVIORS AND AI TACTICS
    private fun runBotTacticalAI(bot: GameCharacter, player: GameCharacter?, deltaMs: Long) {
        // Find nearest opponent
        val target: GameCharacter? = if (bot.team == "RED") {
            // Target player or blue bots
            val aliveBlueBots = botsList.value.filter { it.team == "BLUE" && !it.isDead }
            var closest: GameCharacter? = if (player != null && !player.isDead) player else null
            var minDist = if (closest != null) distance(bot.x, bot.y, closest.x, closest.y) else Float.MAX_VALUE

            for (bb in aliveBlueBots) {
                val d = distance(bot.x, bot.y, bb.x, bb.y)
                if (d < minDist) {
                    minDist = d
                    closest = bb
                }
            }
            closest
        } else {
            // BLUE Bot: Target red bots
            var closest: GameCharacter? = null
            var minDist = Float.MAX_VALUE
            for (rb in botsList.value.filter { it.team == "RED" && !it.isDead }) {
                val d = distance(bot.x, bot.y, rb.x, rb.y)
                if (d < minDist) {
                    minDist = d
                    closest = rb
                }
            }
            closest
        }

        if (target != null) {
            val d = distance(bot.x, bot.y, target.x, target.y)
            
            // Look towards target
            bot.angle = atan2(target.y - bot.y, target.x - bot.x)

            // Decisions: Move closer or shoot
            if (d > 350f) {
                // Move towards opponent
                val dx = cos(bot.angle) * 4.0f
                val dy = sin(bot.angle) * 4.0f
                if (!checkWallCollision(bot.x + dx, bot.y, 25f)) {
                    bot.x += dx
                }
                if (!checkWallCollision(bot.x, bot.y + dy, 25f)) {
                    bot.y += dy
                }
            } else {
                // Evade flanking or stay in place
                val sidewaysAngle = bot.angle + (PI / 2).toFloat()
                val moveRatio = if (Random.nextBoolean()) 1.2f else -1.2f
                val ex = cos(sidewaysAngle) * moveRatio
                val ey = sin(sidewaysAngle) * moveRatio
                if (!checkWallCollision(bot.x + ex, bot.y + ey, 25f)) {
                    bot.x += ex
                    bot.y += ey
                }

                // AI combat fire interval rate
                fireWeapon(bot, deltaMs)
            }
        } else {
            // Idle wandering behavior
            bot.angle += (Random.nextFloat() - 0.5f) * 0.1f
            val wx = cos(bot.angle) * 2.5f
            val wy = sin(bot.angle) * 2.5f
            if (!checkWallCollision(bot.x + wx, bot.y + wy, 25f)) {
                bot.x += wx
                bot.y += wy
            }
        }
    }

    private fun damageCharacter(char: GameCharacter, dmg: Int) {
        if (char.shield > 0) {
            val shieldDmg = min(char.shield, dmg)
            char.shield -= shieldDmg
            char.health -= (dmg - shieldDmg) / 2
        } else {
            char.health -= dmg
        }
        if (char.health < 0) char.health = 0
    }

    // WEAPONS DISCHARGE / BULLET TRACER SPAWNING
    private fun fireWeapon(char: GameCharacter, deltaMs: Long) {
        val now = System.currentTimeMillis()
        if (char.isDead || char.isReloading) return
        
        if (char.currentAmmo <= 0) {
            char.isReloading = true
            char.reloadProgress = 0f
            return
        }

        if (now - char.lastFiredTime >= char.activeWeapon.fireRateMs) {
            char.lastFiredTime = now
            char.currentAmmo--

            // Calculate weapon pellet count (shotguns have spray pattern)
            val isShotgun = char.activeWeapon.name == Weapon.SHOTGUN.name
            val pellets = if (isShotgun) 5 else 1
            
            val spreadAngleMax = if (isShotgun) 0.35f else 0.05f
            
            for (i in 0 until pellets) {
                val spread = (Random.nextFloat() - 0.5f) * spreadAngleMax
                val bulletAngle = char.angle + spread
                
                val dx = cos(bulletAngle) * char.activeWeapon.speed
                val dy = sin(bulletAngle) * char.activeWeapon.speed

                val finalDmg = if (char.isPowerUpDamageActive && char.isPlayer) {
                    char.activeWeapon.damage * 2
                } else {
                    char.activeWeapon.damage
                }

                val bullet = Bullet(
                    id = UUID.randomUUID().toString(),
                    startX = char.x,
                    startY = char.y,
                    x = char.x + cos(char.angle) * 35f, // spawn offset from char outline
                    y = char.y + sin(char.angle) * 35f,
                    dx = dx,
                    dy = dy,
                    damage = finalDmg,
                    maxRange = char.activeWeapon.range,
                    colorHex = char.activeWeapon.colorHex,
                    isFromPlayer = char.isPlayer,
                    ownerId = char.name,
                    ownerTeam = char.team
                )
                
                bulletsList.value = bulletsList.value + bullet
            }
        }
    }

    // THROW N_GRENADE
    fun throwTacticalGrenade() {
        val player = playerUnit.value ?: return
        if (player.isDead) return
        
        val aimMagnitude = sqrt(aimJoystickOffset.x.pow(2) + aimJoystickOffset.y.pow(2))
        val throwDist = if (aimMagnitude > 0.1f) 300f else 200f
        
        val targetX = player.x + cos(player.angle) * throwDist
        val targetY = player.y + sin(player.angle) * throwDist

        val gr = Grenade(
            id = UUID.randomUUID().toString(),
            startX = player.x,
            startY = player.y,
            x = player.x,
            y = player.y,
            targetX = targetX,
            targetY = targetY,
            damage = 110,
            isFromPlayer = true,
            ownerId = player.name
        )
        grenadesList.value = grenadesList.value + gr
        triggerNotification("Grenade Thrown!")
    }

    // GRENADE BLAST AND SHAKE
    private fun triggerGrenadeDetonation(gr: Grenade, bots: List<GameCharacter>) {
        val explosion = Explosion(
            id = UUID.randomUUID().toString(),
            x = gr.x,
            y = gr.y
        )
        explosionsList.value = explosionsList.value + explosion

        // Visual screen shakes if explosion is near the main player
        val player = playerUnit.value
        if (player != null && !player.isDead) {
            val dist = distance(gr.x, gr.y, player.x, player.y)
            if (dist < 350f) {
                // Screen shake trigger logic represented by hurting effects
                triggerScreenHurtEffect()
                
                if (dist < 150f) {
                    damageCharacter(player, gr.damage)
                    if (player.health <= 0) {
                        player.isDead = true
                        player.jumpProgress = 0f
                        teamRedScore.value++
                        addFeedMessage("GRENADE", "RED", player.name, "BLUE", "Explosion")
                    }
                    playerUnit.value = player.copy()
                }
            }
        }

        // Damage bots inside blast radius
        for (bot in bots.filter { !it.isDead }) {
            val dist = distance(gr.x, gr.y, bot.x, bot.y)
            if (dist < 150f) {
                damageCharacter(bot, gr.damage)
                if (bot.health <= 0) {
                    bot.isDead = true
                    val teamScoring = if (bot.team == "BLUE") teamRedScore else teamBlueScore
                    teamScoring.value++
                    addFeedMessage(gr.ownerId, if (bot.team == "BLUE") "RED" else "BLUE", bot.name, bot.team, "H.E. Grenade")
                    
                    if (gr.ownerId == player?.name) {
                        announceMultikillFeed()
                    }
                }
            }
        }
    }

    // CLOSE MELEE ATTACK
    fun triggerMeleeSwipe() {
        val player = playerUnit.value ?: return
        if (player.isDead || player.isMeleeAttacking) return

        player.isMeleeAttacking = true
        player.meleeProgress = 0f
        
        // Damage closest enemy bot in front arc
        val reach = 100f
        val currentBots = botsList.value

        for (bot in currentBots.filter { it.team == "RED" && !it.isDead }) {
            val dist = distance(player.x, player.y, bot.x, bot.y)
            if (dist <= reach) {
                // Verify front orientation angle
                val dirAngle = atan2(bot.y - player.y, bot.x - player.x)
                if (abs(dirAngle - player.angle) < PI / 2) { // 180 deg field
                    damageCharacter(bot, 60) // Melee slice damage
                    if (bot.health <= 0) {
                        bot.isDead = true
                        teamBlueScore.value++
                        addFeedMessage(player.name, "BLUE", bot.name, "RED", "Combat Blade")
                        announceMultikillFeed()
                    }
                    break
                }
            }
        }
        playerUnit.value = player.copy()
    }

    // PLAYER JUMP LEAPING TRIGGER
    fun triggerPlayerJump() {
        val player = playerUnit.value ?: return
        if (player.isDead || player.isJumping) return
        player.isJumping = true
        player.jumpProgress = 0f
        playerUnit.value = player.copy()
        logAnalytics("Player Jumped")
    }

    // APPLY GATHERED POWERUPS
    private fun applyPowerUpToPlayer(type: PowerUpType) {
        val player = playerUnit.value ?: return
        when (type) {
            PowerUpType.SHIELD -> {
                player.shield = min(player.maxShield, player.shield + 60)
            }
            PowerUpType.AMMO -> {
                player.currentAmmo = player.activeWeapon.ammoCapacity
                player.isReloading = false
            }
            PowerUpType.SPEED -> {
                player.isPowerUpSpeedActive = true
                player.powerUpSpeedTimerMs = 8000L // 8s booster
            }
            PowerUpType.DOUBLE_DAMAGE -> {
                player.isPowerUpDamageActive = true
                player.powerUpDamageTimerMs = 8000L
                viewModelScope.launch {
                    isDoubleDamageFlash.value = true
                    delay(300)
                    isDoubleDamageFlash.value = false
                }
            }
        }
        playerUnit.value = player.copy()
    }

    // WALL COLLISION CONSTRAINTS CALCULATIONS
    fun checkWallCollision(px: Float, py: Float, radius: Float): Boolean {
        for (wall in wallsOfMap) {
            // Find closest coordinate point on wall to circle center
            val closestX = px.coerceIn(wall.left, wall.right)
            val closestY = py.coerceIn(wall.top, wall.bottom)

            val d = distance(px, py, closestX, closestY)
            if (d < radius) return true
        }
        return false
    }

    // CHAT FEED UPDATER
    private fun addFeedMessage(killer: String, kTeam: String, victim: String, vTeam: String, weapon: String) {
        val entry = KillFeedEntry(
            id = UUID.randomUUID().toString(),
            killerName = killer,
            killerTeam = kTeam,
            victimName = victim,
            victimTeam = vTeam,
            weaponName = weapon
        )
        val list = killFeeds.value.toMutableList()
        list.add(0, entry)
        killFeeds.value = list.take(8)
    }

    // END COMBAT EVENT SETS
    private fun endCombatMatch() {
        isMatchRunning.value = false
        gameLoopJob?.cancel()

        val isWon = teamBlueScore.value >= teamRedScore.value
        val killsCount = playerUnit.value?.score ?: Random.nextInt(5, 12) // simulate some player counts
        val deathsCount = if (playerUnit.value?.isDead == true) 3 else 1
        
        val baseCoins = 200
        val earnedCoins = baseCoins + (killsCount * 25) + (if (isWon) 150 else 0)

        viewModelScope.launch {
            repository.recordMatchResult(
                kills = killsCount,
                deaths = deathsCount,
                won = isWon,
                coinsEarned = earnedCoins
            )
            
            // Trigger achievements update
            triggerPlayerAchievementsProgress("ach_2", 1)
            triggerPlayerAchievementsProgress("ach_3", earnedCoins)
            
            val profile = repository.getOrCreateProfile()
            triggerPlayerAchievementsProgress("ach_4", profile.level)

            _currentScreen.value = GameScreen.LOBBY
            triggerNotification(
                if (isWon) "VICTORY! Match won +$earnedCoins Coins!" 
                else "MATCH FINISHED! Good effort! Earned +$earnedCoins Coins."
            )
            logAnalytics("Combat Ended. Earned $earnedCoins Coins. Result is ${if (isWon) "Win" else "Loss"}")
        }
    }

    fun forceEndMatch() {
        endCombatMatch()
    }

    // ACQUIRE TARGET ACHIEVEMENT UPDATER
    private fun triggerPlayerAchievementsProgress(id: String, amount: Int) {
        val updated = achievements.value.map { item ->
            if (item.id == id && !item.isClaimed) {
                val newProgress = min(item.targetProgress, item.progress + amount)
                if (newProgress >= item.targetProgress && item.progress < item.targetProgress) {
                    triggerNotification("ACHIEVEMENT LOCKED: ${item.title}!")
                }
                item.copy(progress = newProgress)
            } else {
                item
            }
        }
        achievements.value = updated
    }

    fun claimAchievementReward(id: String) {
        val list = achievements.value.map { item ->
            if (item.id == id && item.progress >= item.targetProgress && !item.isClaimed) {
                viewModelScope.launch {
                    repository.addCoins(item.rewardCoins)
                    triggerNotification("Claimed reward: +${item.rewardCoins} Coins!")
                }
                item.copy(isClaimed = true)
            } else {
                item
            }
        }
        achievements.value = list
        logAnalytics("Claimed Achievement: $id")
    }

    // SHOP PERSISTENCE INVENTORY SELECTIONS
    fun buySkinItem(skin: Skin) {
        viewModelScope.launch {
            val success = repository.buySkin(skin.name, skin.price)
            if (success) {
                triggerNotification("Successfully unlocked ${skin.name}!")
                logAnalytics("Unlocked Armor Skin: ${skin.name}")
            } else {
                triggerNotification("Insufficient Coins for this customization!")
            }
        }
    }

    fun selectSkinItem(skinName: String) {
        viewModelScope.launch {
            repository.selectSkin(skinName)
            triggerNotification("Equipped Skin: $skinName")
            logAnalytics("Equipped Skin: $skinName")
        }
    }

    fun buyWeaponItem(w: Weapon) {
        viewModelScope.launch {
            val success = repository.buyWeapon(w.name, w.price)
            if (success) {
                triggerNotification("Unlocked Weapon: ${w.name}!")
                logAnalytics("Unlocked Weapon: ${w.name}")
            } else {
                triggerNotification("Insufficient Coins for this weapon!")
            }
        }
    }

    fun selectWeaponItem(weaponName: String) {
        viewModelScope.launch {
            repository.selectGun(weaponName)
            triggerNotification("Equipped Primary: $weaponName")
            logAnalytics("Equipped Weapon: $weaponName")
        }
    }

    fun setDifficulty(dif: String) {
        selectedDifficulty.value = dif
        triggerNotification("AI Difficulty set to $dif")
    }

    fun setMap(map: GameMap) {
        activeMap.value = map
        triggerNotification("Tactical Map set: ${map.mapName}")
    }

    fun navigateTo(screen: GameScreen) {
        _currentScreen.value = screen
        if (screen == GameScreen.LEADERBOARD) {
            refreshLeaderboardWithPlayerStats()
        }
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        matchmakingJob?.cancel()
        chatTickerJob?.cancel()
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))
    }
}
