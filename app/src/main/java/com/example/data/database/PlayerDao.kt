package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.PlayerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    fun getPlayerProfileFlow(): Flow<PlayerEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1 LIMIT 1")
    suspend fun getPlayerProfile(): PlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: PlayerEntity)

    @Query("UPDATE player_profile SET coins = :newCoins WHERE id = 1")
    suspend fun updateCoins(newCoins: Int)

    @Query("UPDATE player_profile SET selectedSkin = :skin WHERE id = 1")
    suspend fun selectSkin(skin: String)

    @Query("UPDATE player_profile SET selectedGun = :gun WHERE id = 1")
    suspend fun selectGun(gun: String)
}
