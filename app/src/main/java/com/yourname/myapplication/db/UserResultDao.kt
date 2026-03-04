package com.yourname.myapplication.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.yourname.myapplication.model.UserResult
import kotlinx.coroutines.flow.Flow

@Dao
interface UserResultDao {
    @Insert
    suspend fun insertResult(result: UserResult)

    @Query("SELECT * FROM user_results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<UserResult>>

    @Query("SELECT * FROM user_results WHERE scenarioId = :scenarioId ORDER BY timestamp DESC")
    fun getResultsForScenario(scenarioId: String): Flow<List<UserResult>>

    @Delete
    suspend fun deleteResult(result: UserResult)

    @Query("DELETE FROM user_results")
    suspend fun deleteAllResults()
}
