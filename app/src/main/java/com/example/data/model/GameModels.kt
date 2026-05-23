package com.example.data.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

enum class GameScreen {
    SPLASH, ONBOARDING, LOBBY, MATCHMAKING, BATTLE, STORE, INVENTORY, SETTINGS, PROFILE, LEADERBOARD
}

enum class MatchMode {
    SINGLE_PLAYER, MULTIPLAYER
}

enum class GameMap(
    val mapName: String,
    val description: String,
    val primaryColorHex: String,
    val neonColorHex: String
) {
    NEON_GRID("Neon Grid Matrix", "A digital neon network arena with light paths and tactical shields.", "#12121F", "#00FFFF"),
    CARGO_OUTPOST("Cargo Depot", "Dark military logistics facility outlined with vibrant neon lines.", "#0C0C14", "#FF007F")
}

data class Weapon(
    val name: String,
    val damage: Int,
    val ammoCapacity: Int,
    val fireRateMs: Long,
    val reloadTimeMs: Long,
    val range: Float, // distance in canvas units
    val speed: Float, // bullet travel speed
    val description: String,
    val price: Int,
    val colorHex: String
) {
    companion object {
        val ASSAULT_RIFLE = Weapon(
            name = "Assault Rifle",
            damage = 25,
            ammoCapacity = 30,
            fireRateMs = 150L,
            reloadTimeMs = 1500L,
            range = 800f,
            speed = 18f,
            description = "Balanced high rate of fire automatic rifle.",
            price = 0,
            colorHex = "#39FF14" // Neon Lime
        )
        val SHOTGUN = Weapon(
            name = "Plasma Shotgun",
            damage = 80, // High close up damage (multiple pellets)
            ammoCapacity = 6,
            fireRateMs = 800L,
            reloadTimeMs = 2500L,
            range = 250f,
            speed = 14f,
            description = "Devastating close-quarters plasma scatter gun.",
            price = 400,
            colorHex = "#FF007F" // Neon Magenta
        )
        val SNIPER_RIFLE = Weapon(
            name = "Recon Sniper",
            damage = 100, // One shot kill potential
            ammoCapacity = 5,
            fireRateMs = 1500L,
            reloadTimeMs = 3000L,
            range = 1500f,
            speed = 30f,
            description = "Ultra long range modern electromagnetic rifle.",
            price = 800,
            colorHex = "#00FFFF" // Neon Cyan
        )
        val PLASMA_PISTOL = Weapon(
            name = "Plasma Pistol",
            damage = 15,
            ammoCapacity = 12,
            fireRateMs = 300L,
            reloadTimeMs = 1000L,
            range = 500f,
            speed = 15f,
            description = "Reliable auxiliary backup pistol.",
            price = 0,
            colorHex = "#FFFF00" // Neon Yellow
        )

        val ALL_WEAPONS = listOf(ASSAULT_RIFLE, SHOTGUN, SNIPER_RIFLE, PLASMA_PISTOL)
    }
}

data class Skin(
    val name: String,
    val price: Int,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val description: String,
    val isDefault: Boolean = false
) {
    companion object {
        val ALL_SKINS = listOf(
            Skin("Cyber Commando", 0, "#39FF14", "#FFFFFF", "Standard modern assault armor suit.", true),
            Skin("Stealth Spectre", 350, "#00FFFF", "#12121A", "Chameleon combat gear with electric blue accent.", false),
            Skin("Viper Elite", 600, "#39FF14", "#FF007F", "Acid lime combat wear with glowing pink visors.", false),
            Skin("Neon Ninja", 1200, "#FF007F", "#FFFF00", "Top secret special operations stealth neon matrix dress.", false)
        )
    }
}

data class GameCharacter(
    val id: String,
    val name: String,
    val isPlayer: Boolean,
    var x: Float,
    var y: Float,
    var angle: Float, // Direction facing, in radians
    var health: Int = 100,
    var maxHealth: Int = 100,
    var shield: Int = 50,
    var maxShield: Int = 100,
    var currentAmmo: Int = 30,
    var isReloading: Boolean = false,
    var reloadProgress: Float = 0f, // 0..1
    var isCrouching: Boolean = false,
    var isJumping: Boolean = false,
    var jumpProgress: Float = 0f, // sine curve vertical scale
    var isMeleeAttacking: Boolean = false,
    var meleeProgress: Float = 0f, // slice arc
    var activeWeapon: Weapon = Weapon.ASSAULT_RIFLE,
    var lastFiredTime: Long = 0,
    var isDead: Boolean = false,
    var score: Int = 0,
    val team: String, // "BLUE" (player's team) or "RED" (opponents)
    var isPowerUpSpeedActive: Boolean = false,
    var powerUpSpeedTimerMs: Long = 0,
    var isPowerUpDamageActive: Boolean = false,
    var powerUpDamageTimerMs: Long = 0,
    var speedMultiplier: Float = 1.0f
)

data class Bullet(
    val id: String,
    val startX: Float,
    val startY: Float,
    var x: Float,
    var y: Float,
    val dx: Float,
    val dy: Float,
    val damage: Int,
    val maxRange: Float,
    val colorHex: String,
    val isFromPlayer: Boolean,
    val ownerId: String,
    val ownerTeam: String,
    var distanceTraveled: Float = 0f
)

data class Grenade(
    val id: String,
    val startX: Float,
    val startY: Float,
    var x: Float,
    var y: Float,
    val targetX: Float,
    val targetY: Float,
    val damage: Int,
    var throwProgress: Float = 0f, // 0..1
    var timerMs: Long = 2000L, // Explodes after 2s
    val isFromPlayer: Boolean,
    val ownerId: String
)

data class Explosion(
    val id: String,
    val x: Float,
    val y: Float,
    val maxRadius: Float = 120f,
    var currentRadius: Float = 0f,
    var age: Float = 0f, // 0..1 alpha fade
    val isDrawn: Boolean = true
)

data class PowerUp(
    val id: String,
    val type: PowerUpType,
    val x: Float,
    val y: Float,
    val pulseScale: Float = 1.0f
)

enum class PowerUpType {
    SHIELD, AMMO, SPEED, DOUBLE_DAMAGE
}

data class Wall(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val colorHex: String = "#1E1E2C",
    val glowColorHex: String = "#00FFFF"
)

data class ChatMessage(
    val id: String,
    val sender: String,
    val message: String,
    val timestamp: String,
    val isSystem: Boolean = false,
    val tag: String = "" // "VIP", "PRO", "MOD", etc.
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val score: Int,
    val level: Int,
    val matches: Int,
    val ratio: String
)

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    var progress: Int,
    val targetProgress: Int,
    var isClaimed: Boolean = false
)

data class KillFeedEntry(
    val id: String,
    val killerName: String,
    val killerTeam: String,
    val victimName: String,
    val victimTeam: String,
    val weaponName: String
)
