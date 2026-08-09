package com.bukojo.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

enum class BulletType { TASK, EVENT, NOTE }

enum class BulletState { OPEN, DONE, MIGRATED, SCHEDULED, STRUCK }

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val type: BulletType,
    val state: BulletState = BulletState.OPEN,
    val date: Long, // LocalDate.toEpochDay()
    val collection: String? = null, // null = the journal; otherwise the collection's name
)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries WHERE date = :epochDay AND collection IS NULL ORDER BY id")
    fun forDate(epochDay: Long): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE date BETWEEN :from AND :to AND collection IS NULL ORDER BY date, id")
    fun forRange(from: Long, to: Long): Flow<List<Entry>>

    @Query("SELECT DISTINCT collection FROM entries WHERE collection IS NOT NULL ORDER BY collection")
    fun collections(): Flow<List<String>>

    @Query("SELECT * FROM entries WHERE collection = :name ORDER BY id")
    fun forCollection(name: String): Flow<List<Entry>>

    @Query("UPDATE entries SET collection = :toName WHERE collection = :fromName")
    suspend fun renameCollection(fromName: String, toName: String)

    @Insert suspend fun insert(entry: Entry)
    @Update suspend fun update(entry: Entry)
    @Delete suspend fun delete(entry: Entry)
}

@Database(entities = [Entry::class], version = 2)
abstract class BukojoDb : RoomDatabase() {
    abstract fun entries(): EntryDao

    companion object {
        @Volatile private var instance: BukojoDb? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN collection TEXT")
            }
        }

        fun get(context: Context): BukojoDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, BukojoDb::class.java, "bukojo.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
