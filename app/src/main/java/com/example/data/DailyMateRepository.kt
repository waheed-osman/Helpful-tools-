package com.example.data

import com.example.data.local.DailyMateDao
import com.example.data.model.BarcodeScan
import com.example.data.model.DailyTask
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteMemo
import com.example.data.model.ScanKind
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DailyMateRepository(private val dao: DailyMateDao) {

  fun observeTasks(): Flow<List<DailyTask>> =
    dao.observeTasks().map { list ->
      list.sortedWith(
        compareBy<DailyTask> { it.completed }
          .thenBy { priorityRank(it.priorityEnum) }
          .thenByDescending { it.createdAtMillis }
      )
    }

  fun observeNotes(): Flow<List<NoteMemo>> = dao.observeNotes()

  fun observeScans(): Flow<List<BarcodeScan>> = dao.observeScans()

  suspend fun addTask(
    title: String,
    details: String,
    priority: TaskPriority,
    category: TaskCategory,
    dueLabel: String,
  ): Result<Unit> =
    runSafe {
      val cleanTitle = title.trim().take(120)
      require(cleanTitle.isNotEmpty()) { "عنوان المهمة مطلوب" }
      val now = System.currentTimeMillis()
      dao.upsertTask(
        DailyTask(
          id = UUID.randomUUID().toString(),
          title = cleanTitle,
          details = details.trim().take(500),
          priority = priority.name,
          category = category.name,
          completed = false,
          dueLabel = dueLabel.trim().take(40),
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      )
    }

  suspend fun updateTask(
    taskId: String,
    title: String,
    details: String,
    priority: TaskPriority,
    category: TaskCategory,
    completed: Boolean,
    dueLabel: String,
  ): Result<Unit> =
    runSafe {
      val cleanTitle = title.trim().take(120)
      require(taskId.isNotBlank() && cleanTitle.isNotEmpty()) { "بيانات المهمة غير صالحة" }
      dao.updateTaskFields(
        taskId = taskId,
        title = cleanTitle,
        details = details.trim().take(500),
        priority = priority.name,
        category = category.name,
        completed = completed,
        dueLabel = dueLabel.trim().take(40),
        updatedAt = System.currentTimeMillis(),
      )
    }

  suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> =
    runSafe {
      dao.setTaskCompleted(taskId, completed, System.currentTimeMillis())
    }

  suspend fun deleteTask(taskId: String): Result<Unit> =
    runSafe {
      dao.deleteTask(taskId)
    }

  suspend fun addNote(
    title: String,
    content: String,
    colorTag: NoteColorTag,
    pinned: Boolean,
  ): Result<Unit> =
    runSafe {
      val cleanTitle = title.trim().take(120)
      require(cleanTitle.isNotEmpty()) { "عنوان الملاحظة مطلوب" }
      val now = System.currentTimeMillis()
      dao.upsertNote(
        NoteMemo(
          id = UUID.randomUUID().toString(),
          title = cleanTitle,
          content = content.trim().take(5000),
          colorTag = colorTag.name,
          pinned = pinned,
          createdAtMillis = now,
          updatedAtMillis = now,
        )
      )
    }

  suspend fun updateNote(
    noteId: String,
    title: String,
    content: String,
    colorTag: NoteColorTag,
    pinned: Boolean,
  ): Result<Unit> =
    runSafe {
      val cleanTitle = title.trim().take(120)
      require(noteId.isNotBlank() && cleanTitle.isNotEmpty()) { "بيانات الملاحظة غير صالحة" }
      dao.updateNoteFields(
        noteId = noteId,
        title = cleanTitle,
        content = content.trim().take(5000),
        colorTag = colorTag.name,
        pinned = pinned,
        updatedAt = System.currentTimeMillis(),
      )
    }

  suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> =
    runSafe {
      dao.setNotePinned(noteId, pinned, System.currentTimeMillis())
    }

  suspend fun deleteNote(noteId: String): Result<Unit> =
    runSafe {
      dao.deleteNote(noteId)
    }

  suspend fun addScan(rawValue: String, formatLabel: String, kind: ScanKind): Result<Unit> =
    runSafe {
      val cleanRaw = rawValue.trim().take(2000)
      require(cleanRaw.isNotEmpty()) { "محتوى الباركود فارغ" }
      dao.insertScan(
        BarcodeScan(
          id = UUID.randomUUID().toString(),
          rawValue = cleanRaw,
          formatLabel = formatLabel.trim().ifEmpty { "QR_CODE" }.take(40),
          kind = kind.name,
          createdAtMillis = System.currentTimeMillis(),
        )
      )
    }

  suspend fun deleteScan(scanId: String): Result<Unit> =
    runSafe {
      dao.deleteScan(scanId)
    }

  private suspend inline fun runSafe(crossinline block: suspend () -> Unit): Result<Unit> =
    try {
      block()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }

  private fun priorityRank(priority: TaskPriority): Int =
    when (priority) {
      TaskPriority.HIGH -> 0
      TaskPriority.MEDIUM -> 1
      TaskPriority.LOW -> 2
    }
}
