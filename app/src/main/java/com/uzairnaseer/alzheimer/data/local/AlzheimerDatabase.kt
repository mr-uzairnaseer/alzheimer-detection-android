package com.uzairnaseer.alzheimer.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    val password: String
)

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE username = :username AND password = :password")
    suspend fun login(username: String, password: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun register(user: UserEntity)
}

@Entity(tableName = "predictions")
data class PredictionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val predictedClass: String,
    val confidence: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val classProbabilities: String? = null
)

@Dao
interface PredictionDao {
    @Query("SELECT * FROM predictions ORDER BY timestamp DESC")
    fun getAllPredictions(): Flow<List<PredictionEntity>>

    @Insert
    suspend fun insertPrediction(prediction: PredictionEntity): Long

    @Query("SELECT * FROM predictions WHERE id = :id")
    suspend fun getPredictionById(id: Int): PredictionEntity?
}

@Database(entities = [PredictionEntity::class, UserEntity::class], version = 3)
abstract class AlzheimerDatabase : RoomDatabase() {
    abstract fun predictionDao(): PredictionDao
    abstract fun userDao(): UserDao
}
