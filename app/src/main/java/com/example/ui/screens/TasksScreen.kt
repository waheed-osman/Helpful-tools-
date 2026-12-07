package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyTask
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.data.model.UiState

private enum class TaskFilter(val label: String) {
  ALL("الكل"),
  ACTIVE("قيد التنفيذ"),
  DONE("مكتملة"),
  URGENT("عاجل"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
  tasksState: UiState<List<DailyTask>>,
  onAddTask: (String, String, TaskPriority, TaskCategory, String) -> Unit,
  onUpdateTask: (String, String, String, TaskPriority, TaskCategory, Boolean, String) -> Unit,
  onToggleTask: (DailyTask) -> Unit,
  onDeleteTask: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
  var editingTask by remember { mutableStateOf<DailyTask?>(null) }
  var showTaskSheet by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    when (tasksState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
          ) {
            Text(
              text = tasksState.message,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      }
      is UiState.Success -> {
        val allTasks = tasksState.data
        val completedCount = allTasks.count { it.completed }
        val totalCount = allTasks.size
        val filteredTasks =
          remember(allTasks, selectedFilter) {
            when (selectedFilter) {
              TaskFilter.ALL -> allTasks
              TaskFilter.ACTIVE -> allTasks.filter { !it.completed }
              TaskFilter.DONE -> allTasks.filter { it.completed }
              TaskFilter.URGENT ->
                allTasks.filter { !it.completed && it.priorityEnum == TaskPriority.HIGH }
            }
          }

        LazyColumn(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            DailyProgressHeroCard(
              completed = completedCount,
              total = totalCount,
              urgentCount = allTasks.count { !it.completed && it.priorityEnum == TaskPriority.HIGH },
            )
          }

          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(TaskFilter.entries) { filter ->
                FilterChip(
                  selected = selectedFilter == filter,
                  onClick = { selectedFilter = filter },
                  label = { Text(filter.label) },
                  modifier = Modifier.testTag("task_filter_${filter.name.lowercase()}"),
                )
              }
            }
          }

          if (filteredTasks.isEmpty()) {
            item {
              EmptyTasksCard(
                isFiltered = allTasks.isNotEmpty(),
                onCreateClick = {
                  editingTask = null
                  showTaskSheet = true
                },
              )
            }
          } else {
            items(filteredTasks, key = { it.id }) { task ->
              TaskItemCard(
                task = task,
                onToggle = { onToggleTask(task) },
                onEdit = {
                  editingTask = task
                  showTaskSheet = true
                },
                onDelete = { onDeleteTask(task.id) },
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingTask = null
        showTaskSheet = true
      },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("add_task_fab"),
      containerColor = MaterialTheme.colorScheme.secondary,
      contentColor = MaterialTheme.colorScheme.onSecondary,
    ) {
      Icon(imageVector = Icons.Rounded.Add, contentDescription = "إضافة مهمة جديدة")
    }
  }

  if (showTaskSheet) {
    TaskEditorSheet(
      initialTask = editingTask,
      onDismiss = { showTaskSheet = false },
      onSave = { title, details, priority, category, dueLabel ->
        val current = editingTask
        if (current == null) {
          onAddTask(title, details, priority, category, dueLabel)
        } else {
          onUpdateTask(current.id, title, details, priority, category, current.completed, dueLabel)
        }
        showTaskSheet = false
      },
    )
  }
}

@Composable
private fun DailyProgressHeroCard(
  completed: Int,
  total: Int,
  urgentCount: Int,
) {
  val progress = if (total == 0) 0f else completed.toFloat() / total.toFloat()
  val percent = (progress * 100).toInt()

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              MaterialTheme.colorScheme.primary,
              MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            )
          )
        )
        .padding(20.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "إنجاز اليوم",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
              text =
                if (total == 0) "أضف مهامك الأولى لتبدأ يومك بتنظيم"
                else "أنجزت $completed من أصل $total مهام",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.secondary,
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(
              text = "$percent%",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }

        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape),
          color = MaterialTheme.colorScheme.secondary,
          trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
        )

        if (urgentCount > 0) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Flag,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "لديك $urgentCount مهام عاجلة تحتاج اهتمامك",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TaskItemCard(
  task: DailyTask,
  onToggle: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val cardContainer by
    animateColorAsState(
      targetValue =
        if (task.completed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
      label = "task_card_bg",
    )

  val priorityColor =
    when (task.priorityEnum) {
      TaskPriority.HIGH -> MaterialTheme.colorScheme.error
      TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondary
      TaskPriority.LOW -> MaterialTheme.colorScheme.tertiary
    }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cardContainer),
    elevation = CardDefaults.cardElevation(defaultElevation = if (task.completed) 0.dp else 1.5.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit)
      .testTag("task_card_${task.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(
        onClick = onToggle,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("task_toggle_${task.id}"),
      ) {
        Icon(
          imageVector =
            if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = if (task.completed) "إلغاء الإنجاز" else "تحديد كمكتملة",
          tint =
            if (task.completed) MaterialTheme.colorScheme.tertiary
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
      }

      Column(
        modifier = Modifier.weight(1f).padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.titleMedium,
          color =
            if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
          textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        AnimatedVisibility(visible = task.details.isNotBlank()) {
          Text(
            text = task.details,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = priorityColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = task.priorityEnum.labelAr,
              style = MaterialTheme.typography.labelSmall,
              color = priorityColor,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = task.categoryEnum.labelAr,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          if (task.dueLabel.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = task.dueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Column {
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "تعديل المهمة",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "حذف المهمة",
            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyTasksCard(
  isFiltered: Boolean,
  onCreateClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.TaskAlt,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = if (isFiltered) "لا توجد مهام ضمن هذا التصنيف" else "قائمة مهامك فارغة",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = "أضف مهمة يومية وحدد أولويتها وموعدها لمتابعة إنجازك بسهولة.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Button(onClick = onCreateClick, modifier = Modifier.testTag("empty_add_task_button")) {
        Text("إضافة مهمة الآن")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
  initialTask: DailyTask?,
  onDismiss: () -> Unit,
  onSave: (String, String, TaskPriority, TaskCategory, String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember { mutableStateOf(initialTask?.title ?: "") }
  var details by remember { mutableStateOf(initialTask?.details ?: "") }
  var priority by remember { mutableStateOf(initialTask?.priorityEnum ?: TaskPriority.MEDIUM) }
  var category by remember { mutableStateOf(initialTask?.categoryEnum ?: TaskCategory.PERSONAL) }
  var dueLabel by remember { mutableStateOf(initialTask?.dueLabel ?: "اليوم") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (initialTask == null) "مهمة يومية جديدة" else "تعديل المهمة",
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = title,
        onValueChange = { if (it.length <= 120) title = it },
        label = { Text("عنوان المهمة") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )

      OutlinedTextField(
        value = details,
        onValueChange = { if (it.length <= 500) details = it },
        label = { Text("تفاصيل إضافية (اختياري)") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("task_details_input"),
      )

      Text("الأولوية", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TaskPriority.entries.forEach { item ->
          FilterChip(
            selected = priority == item,
            onClick = { priority = item },
            label = { Text(item.labelAr) },
          )
        }
      }

      Text("التصنيف", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TaskCategory.entries) { item ->
          FilterChip(
            selected = category == item,
            onClick = { category = item },
            label = { Text(item.labelAr) },
          )
        }
      }

      Text("الموعد السريع", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listOf("اليوم", "مساءً", "غداً", "هذا الأسبوع")) { quick ->
          FilterChip(
            selected = dueLabel == quick,
            onClick = { dueLabel = quick },
            label = { Text(quick) },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(onClick = onDismiss) { Text("إلغاء") }
        Button(
          onClick = { onSave(title, details, priority, category, dueLabel) },
          enabled = title.trim().isNotEmpty(),
          modifier = Modifier.testTag("save_task_button"),
        ) {
          Text(if (initialTask == null) "حفظ المهمة" else "تحديث")
        }
      }
    }
  }
}
