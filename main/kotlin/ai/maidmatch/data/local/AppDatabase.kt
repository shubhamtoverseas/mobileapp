package ai.maidmatch.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's Room database — the local store introduced for offline support (AN-15).
 *
 * Currently holds a single generic [ApiCacheEntity] cache table; new offline-backed screens add
 * their own entities/DAOs here. Destructive migration is acceptable: every table is a rebuildable
 * cache of server data, never a source of truth, so dropping it on a schema change only forces a
 * re-fetch.
 */
@Database(entities = [ApiCacheEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun apiCacheDao(): ApiCacheDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "maidmatch.db"
                ).fallbackToDestructiveMigration(true).build().also { instance = it }
            }
    }
}
