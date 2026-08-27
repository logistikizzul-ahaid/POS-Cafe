package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CafeSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM cafe_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<CafeSettings?>

    @Query("SELECT * FROM cafe_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): CafeSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(settings: CafeSettings)

    @Update
    suspend fun update(settings: CafeSettings)
}
