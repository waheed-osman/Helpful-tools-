package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.BarcodeScan
import com.example.data.model.DailyTask
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteMemo
import com.example.data.model.ScanKind
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DailyMateRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

  private fun <T> observeCollection(
    userId: String,
    collectionName: String,
    clazz: Class<T>,
    sorter: (List<T>) -> List<T>,
  ): Flow<List<T>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user changed; refusing cross-user query." }
    val path = "users/$uid/$collectionName"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection(collectionName)
        .snapshots()
        .map { snapshot ->
          val items =
            snapshot.toObjects(
              clazz,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          sorter(items)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeTasks(userId: String): Flow<List<DailyTask>> =
    observeCollection(userId, "tasks", DailyTask::class.java) { list ->
      list.sortedWith(
        compareBy<DailyTask> { it.completed }
          .thenBy { priorityRank(it.priorityEnum) }
          .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
      )
    }

  fun observeNotes(userId: String): Flow<List<NoteMemo>> =
    observeCollection(userId, "notes", NoteMemo::class.java) { list ->
      list.sortedWith(
        compareByDescending<NoteMemo> { it.pinned }
          .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
      )
    }

  fun observeScans(userId: String): Flow<List<BarcodeScan>> =
    observeCollection(userId, "scans", BarcodeScan::class.java) { list ->
      list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

  suspend fun addTask(
    title: String,
    details: String,
    priority: TaskPriority,
    category: TaskCategory,
    dueLabel: String,
  ): Result<Unit> {
    val cleanTitle = title.trim().take(120)
    val cleanDetails = details.trim().take(500)
    val cleanDue = dueLabel.trim().take(40)
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
    return try {
      require(cleanTitle.isNotEmpty()) { "عنوان المهمة مطلوب" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("tasks").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "title" to cleanTitle,
          "details" to cleanDetails,
          "priority" to priority.name,
          "category" to category.name,
          "completed" to false,
          "dueLabel" to cleanDue,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateTask(
    taskId: String,
    title: String,
    details: String,
    priority: TaskPriority,
    category: TaskCategory,
    completed: Boolean,
    dueLabel: String,
  ): Result<Unit> {
    val cleanTitle = title.trim().take(120)
    val cleanDetails = details.trim().take(500)
    val cleanDue = dueLabel.trim().take(40)
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
    return try {
      require(taskId.isNotBlank()) { "معرف المهمة غير صالح" }
      require(cleanTitle.isNotEmpty()) { "عنوان المهمة مطلوب" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "title" to cleanTitle,
            "details" to cleanDetails,
            "priority" to priority.name,
            "category" to category.name,
            "completed" to completed,
            "dueLabel" to cleanDue,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
    return try {
      require(taskId.isNotBlank()) { "معرف المهمة غير صالح" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "completed" to completed,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteTask(taskId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
    return try {
      require(taskId.isNotBlank()) { "معرف المهمة غير صالح" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addNote(
    title: String,
    content: String,
    colorTag: NoteColorTag,
    pinned: Boolean,
  ): Result<Unit> {
    val cleanTitle = title.trim().take(120)
    val cleanContent = content.trim().take(5000)
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
    return try {
      require(cleanTitle.isNotEmpty()) { "عنوان الملاحظة مطلوب" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("notes").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "title" to cleanTitle,
          "content" to cleanContent,
          "colorTag" to colorTag.name,
          "pinned" to pinned,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateNote(
    noteId: String,
    title: String,
    content: String,
    colorTag: NoteColorTag,
    pinned: Boolean,
  ): Result<Unit> {
    val cleanTitle = title.trim().take(120)
    val cleanContent = content.trim().take(5000)
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
    return try {
      require(noteId.isNotBlank()) { "معرف الملاحظة غير صالح" }
      require(cleanTitle.isNotEmpty()) { "عنوان الملاحظة مطلوب" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "title" to cleanTitle,
            "content" to cleanContent,
            "colorTag" to colorTag.name,
            "pinned" to pinned,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleNotePinned(noteId: String, pinned: Boolean): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
    return try {
      require(noteId.isNotBlank()) { "معرف الملاحظة غير صالح" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "pinned" to pinned,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteNote(noteId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
    return try {
      require(noteId.isNotBlank()) { "معرف الملاحظة غير صالح" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addScan(
    rawValue: String,
    formatLabel: String,
    kind: ScanKind,
  ): Result<Unit> {
    val cleanRaw = rawValue.trim().take(2000)
    val cleanFormat = formatLabel.trim().ifEmpty { "QR_CODE" }.take(40)
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans"
    return try {
      require(cleanRaw.isNotEmpty()) { "محتوى الباركود فارغ" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("scans").document()
      docPath = docRef.path
      val payload =
        mapOf(
          "userId" to uid,
          "rawValue" to cleanRaw,
          "formatLabel" to cleanFormat,
          "kind" to kind.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteScan(scanId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans/$scanId"
    return try {
      require(scanId.isNotBlank()) { "معرف السجل غير صالح" }
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("scans").document(scanId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private fun priorityRank(priority: TaskPriority): Int =
    when (priority) {
      TaskPriority.HIGH -> 0
      TaskPriority.MEDIUM -> 1
      TaskPriority.LOW -> 2
    }
}
