package com.example.data.repository

import com.example.data.database.PlayerDao
import com.example.data.model.PlayerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class GameRepository(private val playerDao: PlayerDao) {

    val playerProfileFlow: Flow<PlayerEntity> = playerDao.getPlayerProfileFlow().map { entity ->
        entity ?: PlayerEntity()
    }

    suspend fun getOrCreateProfile(): PlayerEntity {
        val existing = playerDao.getPlayerProfile()
        if (existing != null) return existing
        
        val newProfile = PlayerEntity()
        playerDao.insertOrUpdateProfile(newProfile)
        return newProfile
    }

    suspend fun updateProfile(profile: PlayerEntity) {
        playerDao.insertOrUpdateProfile(profile)
    }

    suspend fun addCoins(amount: Int) {
        val profile = getOrCreateProfile()
        playerDao.updateCoins(profile.coins + amount)
    }

    suspend fun buySkin(skinName: String, price: Int): Boolean {
        val profile = getOrCreateProfile()
        if (profile.coins >= price) {
            val skins = profile.unlockedSkins.split(",").toMutableSet()
            if (skins.add(skinName)) {
                val updated = profile.copy(
                    coins = profile.coins - price,
                    unlockedSkins = skins.joinToString(",")
                )
                playerDao.insertOrUpdateProfile(updated)
                return true
            }
        }
        return false
    }

    suspend fun buyWeapon(weaponName: String, price: Int): Boolean {
        val profile = getOrCreateProfile()
        if (profile.coins >= price) {
            val weapons = profile.unlockedGuns.split(",").toMutableSet()
            if (weapons.add(weaponName)) {
                val updated = profile.copy(
                    coins = profile.coins - price,
                    unlockedGuns = weapons.joinToString(",")
                )
                playerDao.insertOrUpdateProfile(updated)
                return true
            }
        }
        return false
    }

    suspend fun selectSkin(skinName: String) {
        playerDao.selectSkin(skinName)
    }

    suspend fun selectGun(gunName: String) {
        playerDao.selectGun(gunName)
    }

    suspend fun recordMatchResult(kills: Int, deaths: Int, won: Boolean, coinsEarned: Int) {
        val profile = getOrCreateProfile()
        val totalKills = profile.kills + kills
        val totalDeaths = profile.deaths + deaths
        val totalWins = profile.wins + if (won) 1 else 0
        val totalMatches = profile.matchesPlayed + 1
        val earnedXp = kills * 100 + (if (won) 300 else 100)
        
        // Dynamic level formula
        var newXp = profile.xp + earnedXp
        var newLevel = profile.level
        var xpRequired = newLevel * 1000
        while (newXp >= xpRequired) {
            newXp -= xpRequired
            newLevel++
            xpRequired = newLevel * 1000
        }

        val updated = profile.copy(
            coins = profile.coins + coinsEarned,
            kills = totalKills,
            deaths = totalDeaths,
            wins = totalWins,
            matchesPlayed = totalMatches,
            xp = newXp,
            level = newLevel
        )
        playerDao.insertOrUpdateProfile(updated)
    }
}
