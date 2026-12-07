package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyMateRepository
import com.example.data.model.BarcodeScan
import com.example.data.model.DailyTask
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteMemo
import com.example.data.model.ScanKind
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DailyMateViewModel(
  private val repository: DailyMateRepository,
  private val currentUserId: String,
) : ViewModel() {

  val tasksState: StateFlow<UiState<List<DailyTask>>> =
    repository
      .observeTasks(currentUserId)
      .toUiStateFlow("فشل تحميل المهام")

  val notesState: StateFlow<UiState<List<NoteMemo>>> =
    repository
      .observeNotes(currentUserId)
      .toUiStateFlow("فشل تحميل الملاحظات")

  val scansState: StateFlow<UiState<List<BarcodeScan>>> =
    repository
      .observeScans(currentUserId)
      .toUiStateFlow("فشل تحميل سجل الباركود")

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallbackError, rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  fun addTask(
    title: String,
    details: String,
    priority: TaskPriority,
    category: TaskCategory,
    dueLabel: String,
  ) {
    viewModelScope.launch {
      val result = repository.addTask(title, details, priority, category, dueLabel)
      if (result.isSuccess) {
        _messages.emit("تمت إضافة المهمة بنجاح")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ المهمة")
      }
    }
  }

  fun updateTask(
    taskId: String,
    title: String,
    details: String,
    priority: TaskPriority,
    category: TaskCategory,
    completed: Boolean,
    dueLabel: String,
  ) {
    viewModelScope.launch {
      val result =
        repository.updateTask(taskId, title, details, priority, category, completed, dueLabel)
      if (result.isSuccess) {
        _messages.emit("تم تحديث المهمة")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر تحديث المهمة")
      }
    }
  }

  fun toggleTaskCompleted(task: DailyTask) {
    viewModelScope.launch {
      val result = repository.toggleTaskCompleted(task.id, !task.completed)
      if (result.isFailure) {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر تحديث حالة المهمة")
      }
    }
  }

  fun deleteTask(taskId: String) {
    viewModelScope.launch {
      val result = repository.deleteTask(taskId)
      if (result.isSuccess) {
        _messages.emit("تم حذف المهمة")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر حذف المهمة")
      }
    }
  }

  fun addNote(title: String, content: String, colorTag: NoteColorTag, pinned: Boolean) {
    viewModelScope.launch {
      val result = repository.addNote(title, content, colorTag, pinned)
      if (result.isSuccess) {
        _messages.emit("تم حفظ الملاحظة في المفكرة")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ الملاحظة")
      }
    }
  }

  fun updateNote(
    noteId: String,
    title: String,
    content: String,
    colorTag: NoteColorTag,
    pinned: Boolean,
  ) {
    viewModelScope.launch {
      val result = repository.updateNote(noteId, title, content, colorTag, pinned)
      if (result.isSuccess) {
        _messages.emit("تم تحديث الملاحظة")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر تحديث الملاحظة")
      }
    }
  }

  fun toggleNotePinned(note: NoteMemo) {
    viewModelScope.launch {
      val result = repository.toggleNotePinned(note.id, !note.pinned)
      if (result.isFailure) {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر تثبيت الملاحظة")
      }
    }
  }

  fun deleteNote(noteId: String) {
    viewModelScope.launch {
      val result = repository.deleteNote(noteId)
      if (result.isSuccess) {
        _messages.emit("تم حذف الملاحظة")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر حذف الملاحظة")
      }
    }
  }

  fun saveScan(rawValue: String, formatLabel: String, kind: ScanKind) {
    viewModelScope.launch {
      val result = repository.addScan(rawValue, formatLabel, kind)
      if (result.isSuccess) {
        _messages.emit("تم حفظ المسح في السجل")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ نتيجة المسح")
      }
    }
  }

  fun deleteScan(scanId: String) {
    viewModelScope.launch {
      val result = repository.deleteScan(scanId)
      if (result.isSuccess) {
        _messages.emit("تم حذف السجل")
      } else {
        _messages.emit(result.exceptionOrNull()?.localizedMessage ?: "تعذر حذف السجل")
      }
    }
  }

  private companion object {
    const val TAG = "DailyMateVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
