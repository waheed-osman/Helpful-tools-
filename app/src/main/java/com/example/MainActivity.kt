package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.DailyMateRepository
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.DailyMateTheme
import com.example.ui.viewmodel.DailyMateViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  TASKS("tasks", "المهام", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
  NOTES("notes", "المفكرة", Icons.AutoMirrored.Rounded.StickyNote2, Icons.AutoMirrored.Outlined.StickyNote2),
  SCANNER("scanner", "الباركود", Icons.Rounded.QrCodeScanner, Icons.Outlined.QrCodeScanner),
  TOOLS("tools", "الأدوات", Icons.Rounded.Build, Icons.Outlined.Build),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      DailyMateTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          AppNavigation()
        }
      }
    }
  }
}

@Composable
fun AppNavigation() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    key(user.uid) {
      MainAppShell(
        currentUserId = user.uid,
        userDisplayName = user.displayName ?: "مستخدم مهامي",
        userEmail = user.email ?: "",
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppShell(
  currentUserId: String,
  userDisplayName: String,
  userEmail: String,
) {
  val viewModel: DailyMateViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            DailyMateViewModel(DailyMateRepository(db), currentUserId)
          }
        },
    )

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.TASKS.route

  val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
  val notesState by viewModel.notesState.collectAsStateWithLifecycle()
  val scansState by viewModel.scansState.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  var showAccountDialog by remember { mutableStateOf(false) }

  LaunchedEffect(viewModel) {
    viewModel.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  val activeDestination =
    AppDestination.entries.firstOrNull { it.route == currentRoute } ?: AppDestination.TASKS

  val navigateToTab: (AppDestination) -> Unit = { dest ->
    navController.navigate(dest.route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = activeDestination.label,
              style = MaterialTheme.typography.titleLarge,
            )
          },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
          actions = {
            IconButton(
              onClick = { showAccountDialog = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("account_button"),
            ) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Person,
                  contentDescription = "حساب المستخدم",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(6.dp),
                )
              }
            }
          },
        )
      },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            AppDestination.entries.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(dest) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("nav_${dest.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding)
      ) {
        if (useNavRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            AppDestination.entries.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(dest) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("rail_${dest.route}"),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = AppDestination.TASKS.route,
          modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
          composable(AppDestination.TASKS.route) {
            TasksScreen(
              tasksState = tasksState,
              onAddTask = viewModel::addTask,
              onUpdateTask = viewModel::updateTask,
              onToggleTask = viewModel::toggleTaskCompleted,
              onDeleteTask = viewModel::deleteTask,
            )
          }
          composable(AppDestination.NOTES.route) {
            NotesScreen(
              notesState = notesState,
              onAddNote = viewModel::addNote,
              onUpdateNote = viewModel::updateNote,
              onTogglePin = viewModel::toggleNotePinned,
              onDeleteNote = viewModel::deleteNote,
              onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
          composable(AppDestination.SCANNER.route) {
            ScannerScreen(
              scansState = scansState,
              onSaveScan = viewModel::saveScan,
              onDeleteScan = viewModel::deleteScan,
              onCreateTaskFromScan = { raw ->
                viewModel.addTask(
                  title = raw.take(100),
                  details = "تمت الإضافة من ماسح الباركود",
                  priority = TaskPriority.MEDIUM,
                  category = TaskCategory.PERSONAL,
                  dueLabel = "اليوم",
                )
              },
              onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            )
          }
          composable(AppDestination.TOOLS.route) {
            ToolsScreen(
              onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
            )
          }
        }
      }
    }
  }

  if (showAccountDialog) {
    AlertDialog(
      onDismissRequest = { showAccountDialog = false },
      title = { Text("الحساب والمزامنة") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(text = userDisplayName, style = MaterialTheme.typography.titleMedium)
          if (userEmail.isNotBlank()) {
            Text(
              text = userEmail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = "جميع مهامك وملاحظاتك وسجل الباركود محفوظة ومزامنة بأمان.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 6.dp),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            showAccountDialog = false
            signOut(credentialManager, scope)
          },
          modifier = Modifier.testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Text(" تسجيل الخروج")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAccountDialog = false }) { Text("إغلاق") }
      },
    )
  }
}
