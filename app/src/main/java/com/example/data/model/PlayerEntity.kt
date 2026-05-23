package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerEntity(
    @PrimaryKey val id: Int = 1,
    val username: String = "ShadowSoldier",
    val coins: Int = 500,
    val level: Int = 1,
    val xp: Int = 0,
    val kills: Int = 0,
    val deaths: Int = 0,
    val wins: Int = 0,
    val matchesPlayed: Int = 0,
    val selectedSkin: String = "Cyber Commando",
    val selectedGun: String = "Assault Rifle",
    val unlockedSkins: String = "Cyber Commando",
    val unlockedGuns: String = "Assault Rifle,Plasma Pistol"
)
