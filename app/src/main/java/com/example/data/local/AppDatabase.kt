package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PortfolioDao {
    @Query("SELECT * FROM portfolio")
    fun getAllPortfolio(): Flow<List<PortfolioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: PortfolioEntity)

    @Query("DELETE FROM portfolio WHERE id = :id")
    suspend fun deleteAsset(id: Long)
}

@Dao
interface PriceAlertDao {
    @Query("SELECT * FROM price_alerts")
    fun getAllAlerts(): Flow<List<PriceAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: PriceAlertEntity)

    @Query("DELETE FROM price_alerts WHERE id = :id")
    suspend fun deleteAlert(id: Long)

    @Query("UPDATE price_alerts SET isActive = :isActive WHERE id = :id")
    suspend fun updateAlertStatus(id: Long, isActive: Boolean)
}

@Dao
interface AiAnalysisDao {
    @Query("SELECT * FROM ai_analyses ORDER BY createdAtMillis DESC")
    fun getAllAnalyses(): Flow<List<AiAnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(analysis: AiAnalysisEntity)

    @Query("DELETE FROM ai_analyses WHERE id = :id")
    suspend fun deleteAnalysis(id: Long)
}

@Database(
    entities = [PortfolioEntity::class, PriceAlertEntity::class, AiAnalysisEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun portfolioDao(): PortfolioDao
    abstract fun priceAlertDao(): PriceAlertDao
    abstract fun aiAnalysisDao(): AiAnalysisDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_analyses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ticker` TEXT NOT NULL,
                        `companyName` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `currentPrice` REAL NOT NULL,
                        `volatility` REAL NOT NULL,
                        `relevantFactsSummary` TEXT NOT NULL,
                        `strategiesJson` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ibovsmart_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
