package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NoteColorTag
import com.example.data.model.NoteMemo
import com.example.data.model.UiState
import com.example.ui.theme.NoteAmberDark
import com.example.ui.theme.NoteAmberLight
import com.example.ui.theme.NoteCoralDark
import com.example.ui.theme.NoteCoralLight
import com.example.ui.theme.NoteSageDark
import com.example.ui.theme.NoteSageLight
import com.example.ui.theme.NoteSandDark
import com.example.ui.theme.NoteSandLight
import com.example.ui.theme.NoteTealDark
import com.example.ui.theme.NoteTealLight

@Composable
fun NotesScreen(
  notesState: UiState<List<NoteMemo>>,
  onAddNote: (String, String, NoteColorTag, Boolean) -> Unit,
  onUpdateNote: (String, String, String, NoteColorTag, Boolean) -> Unit,
  onTogglePin: (NoteMemo) -> Unit,
  onDeleteNote: (String) -> Unit,
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var editingNote by remember { mutableStateOf<NoteMemo?>(null) }
  var showNoteSheet by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    when (notesState) {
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
              text = notesState.message,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      }
      is UiState.Success -> {
        val notes = notesState.data
        val filtered =
          remember(notes, searchQuery) {
            if (searchQuery.isBlank()) notes
            else {
              val q = searchQuery.trim()
              notes.filter {
                it.title.contains(q, ignoreCase = true) ||
                  it.content.contains(q, ignoreCase = true)
              }
            }
          }

        LazyColumn(
          modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("ابحث في المفكرة...") },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth().testTag("notes_search_input"),
            )
          }

          if (filtered.isEmpty()) {
            item {
              EmptyNotesCard(
                isSearch = searchQuery.isNotBlank(),
                onCreateClick = {
                  editingNote = null
                  showNoteSheet = true
                },
              )
            }
          } else {
            items(filtered, key = { it.id }) { note ->
              NoteItemCard(
                note = note,
                onEdit = {
                  editingNote = note
                  showNoteSheet = true
                },
                onTogglePin = { onTogglePin(note) },
                onDelete = { onDeleteNote(note.id) },
                onNotify = onNotify,
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingNote = null
        showNoteSheet = true
      },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("add_note_fab"),
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
      Icon(imageVector = Icons.Rounded.Add, contentDescription = "إضافة ملاحظة جديدة")
    }
  }

  if (showNoteSheet) {
    NoteEditorSheet(
      initialNote = editingNote,
      onDismiss = { showNoteSheet = false },
      onSave = { title, content, colorTag, pinned ->
        val current = editingNote
        if (current == null) {
          onAddNote(title, content, colorTag, pinned)
        } else {
          onUpdateNote(current.id, title, content, colorTag, pinned)
        }
        showNoteSheet = false
      },
    )
  }
}

@Composable
private fun noteColorFor(tag: NoteColorTag, darkTheme: Boolean): Color =
  when (tag) {
    NoteColorTag.SAND -> if (darkTheme) NoteSandDark else NoteSandLight
    NoteColorTag.TEAL -> if (darkTheme) NoteTealDark else NoteTealLight
    NoteColorTag.AMBER -> if (darkTheme) NoteAmberDark else NoteAmberLight
    NoteColorTag.SAGE -> if (darkTheme) NoteSageDark else NoteSageLight
    NoteColorTag.CORAL -> if (darkTheme) NoteCoralDark else NoteCoralLight
  }

@Composable
private fun NoteItemCard(
  note: NoteMemo,
  onEdit: () -> Unit,
  onTogglePin: () -> Unit,
  onDelete: () -> Unit,
  onNotify: (String) -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val bg = noteColorFor(note.colorTagEnum, isSystemInDarkTheme())

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = bg),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit)
      .testTag("note_card_${note.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = note.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onTogglePin, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            imageVector = Icons.Rounded.PushPin,
            contentDescription = if (note.pinned) "إلغاء التثبيت" else "تثبيت الملاحظة",
            tint =
              if (note.pinned) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp),
          )
        }
      }

      if (note.content.isNotBlank()) {
        Text(
          text = note.content,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 5,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            clipboard.setText(AnnotatedString("${note.title}\n${note.content}".trim()))
            onNotify("تم نسخ الملاحظة")
          },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "نسخ الملاحظة",
            modifier = Modifier.size(19.dp),
          )
        }
        IconButton(
          onClick = {
            val intent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, note.title)
                putExtra(Intent.EXTRA_TEXT, "${note.title}\n\n${note.content}".trim())
              }
            context.startActivity(Intent.createChooser(intent, "مشاركة الملاحظة"))
          },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = "مشاركة الملاحظة",
            modifier = Modifier.size(19.dp),
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "حذف الملاحظة",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyNotesCard(
  isSearch: Boolean,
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
        imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = if (isSearch) "لا توجد نتائج مطابقة" else "مفكرتك فارغة",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = "سجّل أفكارك وملاحظاتك اليومية ورتبها بالألوان والتثبيت السريع.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!isSearch) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onCreateClick, modifier = Modifier.testTag("empty_add_note_button")) {
          Text("كتابة أول ملاحظة")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorSheet(
  initialNote: NoteMemo?,
  onDismiss: () -> Unit,
  onSave: (String, String, NoteColorTag, Boolean) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember { mutableStateOf(initialNote?.title ?: "") }
  var content by remember { mutableStateOf(initialNote?.content ?: "") }
  var colorTag by remember { mutableStateOf(initialNote?.colorTagEnum ?: NoteColorTag.SAND) }
  var pinned by remember { mutableStateOf(initialNote?.pinned ?: false) }
  val dark = isSystemInDarkTheme()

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
        text = if (initialNote == null) "ملاحظة جديدة" else "تعديل الملاحظة",
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = title,
        onValueChange = { if (it.length <= 120) title = it },
        label = { Text("العنوان") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("note_title_input"),
      )

      OutlinedTextField(
        value = content,
        onValueChange = { if (it.length <= 5000) content = it },
        label = { Text("محتوى الملاحظة") },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth().testTag("note_content_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          NoteColorTag.entries.forEach { tag ->
            val swatch = noteColorFor(tag, dark)
            val selected = colorTag == tag
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                  shape = CircleShape,
                )
                .clickable { colorTag = tag }
            )
          }
        }

        FilterChip(
          selected = pinned,
          onClick = { pinned = !pinned },
          label = { Text("تثبيت") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.PushPin,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(onClick = onDismiss) { Text("إلغاء") }
        Button(
          onClick = { onSave(title, content, colorTag, pinned) },
          enabled = title.trim().isNotEmpty(),
          modifier = Modifier.testTag("save_note_button"),
        ) {
          Text(if (initialNote == null) "حفظ الملاحظة" else "تحديث")
        }
      }
    }
  }
}
