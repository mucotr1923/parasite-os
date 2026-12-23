package io.github.mucotr1923.parasiteos.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Local-only aggregate storage. These tables hold counts and durations
 * computed on the device. They never hold screen content, message text,
 * notification text or keystrokes, because nothing here can store them.
 */

@Entity(tableName = "daily_summary")
data class DailySummaryEntity(
    @androidx.room.PrimaryKey val date: String,
    val screenOnMs: Long = 0,
    val nightScreenOnMs: Long = 0,
    val unlocks: Int = 0,
    val wakes: Int = 0,
    val lastActiveAt: Long = 0
)

@Entity(tableName = "package_usage", primaryKeys = ["date", "packageName"])
data class PackageUsageEntity(
    val date: String,
    val packageName: String,
    val foregroundMs: Long = 0,
    val launches: Int = 0,
    val nightMs: Long = 0
)

@Dao
interface DailySummaryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: DailySummaryEntity)

    @Query("SELECT * FROM daily_summary WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): DailySummaryEntity?

    @Query("SELECT * FROM daily_summary WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<DailySummaryEntity?>

    @Query("SELECT * FROM daily_summary WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC")
    suspend fun getBetween(startDate: String, endDate: String): List<DailySummaryEntity>

    @Query("SELECT MAX(lastActiveAt) FROM daily_summary")
    suspend fun lastActiveAt(): Long?

    @Query("DELETE FROM daily_summary WHERE date < :cutoffDate")
    suspend fun deleteOlderThan(cutoffDate: String)

    @Query("DELETE FROM daily_summary")
    suspend fun clearAll()
}

@Dao
interface PackageUsageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(usage: PackageUsageEntity)

    @Query("SELECT * FROM package_usage WHERE date = :date AND packageName = :packageName LIMIT 1")
    suspend fun getByPackage(date: String, packageName: String): PackageUsageEntity?

    @Query("SELECT * FROM package_usage WHERE date >= :startDate AND date <= :endDate")
    suspend fun getBetween(startDate: String, endDate: String): List<PackageUsageEntity>

    @Query("DELETE FROM package_usage WHERE date < :cutoffDate")
    suspend fun deleteOlderThan(cutoffDate: String)

    @Query("DELETE FROM package_usage")
    suspend fun clearAll()
}

@Database(
    entities = [
        DailySummaryEntity::class,
        PackageUsageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ParasiteDatabase : RoomDatabase() {

    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun packageUsageDao(): PackageUsageDao

    companion object {
        @Volatile
        private var instance: ParasiteDatabase? = null

        fun getInstance(context: Context): ParasiteDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParasiteDatabase::class.java,
                    "parasiteos.db"
                ).build().also { instance = it }
            }
    }
}
