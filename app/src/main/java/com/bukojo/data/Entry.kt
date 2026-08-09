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
)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries WHERE date = :epochDay ORDER BY id")
    fun forDate(epochDay: Long): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE date BETWEEN :from AND :to ORDER BY date, id")
    fun forRange(from: Long, to: Long): Flow<List<Entry>>

    @Insert suspend fun insert(entry: Entry)
    @Update suspend fun update(entry: Entry)
    @Delete suspend fun delete(entry: Entry)
}

@Database(entities = [Entry::class], version = 1)
abstract class BukojoDb : RoomDatabase() {
    abstract fun entries(): EntryDao

    companion object {
        @Volatile private var instance: BukojoDb? = null

        fun get(context: Context): BukojoDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, BukojoDb::class.java, "bukojo.db"
            ).build().also { instance = it }
        }
    }
}
