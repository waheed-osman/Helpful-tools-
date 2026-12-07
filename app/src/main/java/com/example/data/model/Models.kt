package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

enum class TaskPriority(val labelAr: String) {
  HIGH("عاجل"),
  MEDIUM("متوسط"),
  LOW("عادي");

  companion object {
    fun safeValueOf(raw: String): TaskPriority =
      entries.firstOrNull { it.name == raw } ?: MEDIUM
  }
}

enum class TaskCategory(val labelAr: String) {
  WORK("عمل"),
  PERSONAL("شخصي"),
  SHOPPING("تسوق"),
  HEALTH("صحة");

  companion object {
    fun safeValueOf(raw: String): TaskCategory =
      entries.firstOrNull { it.name == raw } ?: PERSONAL
  }
}

enum class NoteColorTag(val labelAr: String) {
  SAND("رملي"),
  TEAL("فيروزي"),
  AMBER("عنبر"),
  SAGE("أخضر"),
  CORAL("مرجاني");

  companion object {
    fun safeValueOf(raw: String): NoteColorTag =
      entries.firstOrNull { it.name == raw } ?: SAND
  }
}

enum class ScanKind(val labelAr: String) {
  URL("رابط"),
  TEXT("نص"),
  WIFI("واي فاي"),
  PRODUCT("منتج"),
  PHONE("هاتف");

  companion object {
    fun safeValueOf(raw: String): ScanKind =
      entries.firstOrNull { it.name == raw } ?: TEXT
  }
}

@Entity(tableName = "daily_tasks")
data class DailyTask(
  @PrimaryKey val id: String = "",
  val title: String = "",
  val details: String = "",
  val priority: String = TaskPriority.MEDIUM.name,
  val category: String = TaskCategory.PERSONAL.name,
  val completed: Boolean = false,
  val dueLabel: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val priorityEnum: TaskPriority
    get() = TaskPriority.safeValueOf(priority)

  val categoryEnum: TaskCategory
    get() = TaskCategory.safeValueOf(category)
}

@Entity(tableName = "note_memos")
data class NoteMemo(
  @PrimaryKey val id: String = "",
  val title: String = "",
  val content: String = "",
  val colorTag: String = NoteColorTag.SAND.name,
  val pinned: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val colorTagEnum: NoteColorTag
    get() = NoteColorTag.safeValueOf(colorTag)
}

@Entity(tableName = "barcode_scans")
data class BarcodeScan(
  @PrimaryKey val id: String = "",
  val rawValue: String = "",
  val formatLabel: String = "QR_CODE",
  val kind: String = ScanKind.TEXT.name,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val kindEnum: ScanKind
    get() = ScanKind.safeValueOf(kind)
}
