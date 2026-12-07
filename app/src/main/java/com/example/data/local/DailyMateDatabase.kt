package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BarcodeScan
import com.example.data.model.DailyTask
import com.example.data.model.NoteMemo
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyMateDao {
  @Query("SELECT * FROM daily_tasks")
  fun observeTasks(): Flow<List<DailyTask>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTask(task: DailyTask)

  @Query(
    "UPDATE daily_tasks SET title = :title, details = :details, priority = :priority, category = :category, completed = :completed, dueLabel = :dueLabel, updatedAtMillis = :updatedAt WHERE id = :taskId"
  )
  suspend fun updateTaskFields(
    taskId: String,
    title: String,
    details: String,
    priority: String,
    category: String,
    completed: Boolean,
    dueLabel: String,
    updatedAt: Long,
  )

  @Query("UPDATE daily_tasks SET completed = :completed, updatedAtMillis = :updatedAt WHERE id = :taskId")
  suspend fun setTaskCompleted(taskId: String, completed: Boolean, updatedAt: Long)

  @Query("DELETE FROM daily_tasks WHERE id = :taskId")
  suspend fun deleteTask(taskId: String)

  @Query("SELECT * FROM note_memos ORDER BY pinned DESC, updatedAtMillis DESC")
  fun observeNotes(): Flow<List<NoteMemo>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(note: NoteMemo)

  @Query(
    "UPDATE note_memos SET title = :title, content = :content, colorTag = :colorTag, pinned = :pinned, updatedAtMillis = :updatedAt WHERE id = :noteId"
  )
  suspend fun updateNoteFields(
    noteId: String,
    title: String,
    content: String,
    colorTag: String,
    pinned: Boolean,
    updatedAt: Long,
  )

  @Query("UPDATE note_memos SET pinned = :pinned, updatedAtMillis = :updatedAt WHERE id = :noteId")
  suspend fun setNotePinned(noteId: String, pinned: Boolean, updatedAt: Long)

  @Query("DELETE FROM note_memos WHERE id = :noteId")
  suspend fun deleteNote(noteId: String)

  @Query("SELECT * FROM barcode_scans ORDER BY createdAtMillis DESC")
  fun observeScans(): Flow<List<BarcodeScan>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScan(scan: BarcodeScan)

  @Query("DELETE FROM barcode_scans WHERE id = :scanId")
  suspend fun deleteScan(scanId: String)
}

@Database(
  entities = [DailyTask::class, NoteMemo::class, BarcodeScan::class],
  version = 1,
  exportSchema = false,
)
abstract class DailyMateDatabase : RoomDatabase() {
  abstract fun dao(): DailyMateDao

  companion object {
    @Volatile
    private var INSTANCE: DailyMateDatabase? = null

    fun getInstance(context: Context): DailyMateDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                DailyMateDatabase::class.java,
                "daily_mate_local.db",
              )
              .build()
              .also { INSTANCE = it }
        }
  }
}
