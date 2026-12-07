package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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

@Keep
@IgnoreExtraProperties
data class DailyTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val details: String = "",
  val priority: String = TaskPriority.MEDIUM.name,
  val category: String = TaskCategory.PERSONAL.name,
  val completed: Boolean = false,
  val dueLabel: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val priorityEnum: TaskPriority
    get() = TaskPriority.safeValueOf(priority)

  val categoryEnum: TaskCategory
    get() = TaskCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class NoteMemo(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val content: String = "",
  val colorTag: String = NoteColorTag.SAND.name,
  val pinned: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val colorTagEnum: NoteColorTag
    get() = NoteColorTag.safeValueOf(colorTag)
}

@Keep
@IgnoreExtraProperties
data class BarcodeScan(
  @DocumentId val id: String = "",
  val userId: String = "",
  val rawValue: String = "",
  val formatLabel: String = "QR_CODE",
  val kind: String = ScanKind.TEXT.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val kindEnum: ScanKind
    get() = ScanKind.safeValueOf(kind)
}
