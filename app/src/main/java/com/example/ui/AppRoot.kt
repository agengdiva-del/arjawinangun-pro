package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.ConstructionRepository
import com.example.model.ProgressLog
import com.example.model.Project
import com.example.model.WorkSchedule
import com.example.model.Worker
import com.example.ui.components.ProgressLogDialog
import com.example.ui.components.ProjectFormDialog
import com.example.ui.components.ScheduleFormDialog
import com.example.ui.components.WorkerFormDialog
import com.example.ui.components.todayIsoDate
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SchedulesScreen
import com.example.ui.screens.WorkersScreen
import com.example.viewmodel.ConstructionViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

private val APP_TABS =
  listOf(
    NavTab("Pantauan", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_overview"),
    NavTab("Proyek", Icons.Rounded.Apartment, Icons.Outlined.Apartment, "nav_projects"),
    NavTab("Jadwal", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_schedules"),
    NavTab("Tukang", Icons.Rounded.Engineering, Icons.Outlined.Engineering, "nav_workers"),
  )

@Composable
fun AppRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var isCheckingAutoSignIn by remember { mutableStateOf(currentUser == null) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
      if (auth.currentUser != null) {
        isCheckingAutoSignIn = false
      }
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {
          currentUser = Firebase.auth.currentUser
          isCheckingAutoSignIn = false
        },
        onUnauthenticated = { isCheckingAutoSignIn = false },
        scope = scope,
      )
    } else {
      isCheckingAutoSignIn = false
    }
  }

  val signedInUser = currentUser
  if (signedInUser == null) {
    if (isCheckingAutoSignIn) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator()
          Text("Memuat sesi Arjawinangun Pro...", style = MaterialTheme.typography.bodyMedium)
        }
      }
    } else {
      AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    }
  } else {
    val uid = signedInUser.uid
    key(uid) {
      MainWorkspace(
        user = signedInUser,
        onSignOut = {
          signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { currentUser = null },
          )
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspace(
  user: FirebaseUser,
  onSignOut: () -> Unit,
) {
  val uid = user.uid
  val viewModel: ConstructionViewModel =
    viewModel(
      key = uid,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            ConstructionViewModel(ConstructionRepository(db), uid)
          }
        },
    )

  val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
  val workersState by viewModel.workersState.collectAsStateWithLifecycle()
  val schedulesState by viewModel.schedulesState.collectAsStateWithLifecycle()
  val logsState by viewModel.progressLogsState.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
  val feedback by viewModel.feedback.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedback) {
    val msg = feedback
    if (msg != null) {
      snackbarHostState.showSnackbar(msg.text)
      viewModel.clearFeedback()
    }
  }

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }

  var showProjectDialog by remember { mutableStateOf(false) }
  var editingProject by remember { mutableStateOf<Project?>(null) }

  var showWorkerDialog by remember { mutableStateOf(false) }
  var editingWorker by remember { mutableStateOf<Worker?>(null) }

  var showScheduleDialog by remember { mutableStateOf(false) }
  var scheduleDefaultDate by remember { mutableStateOf(todayIsoDate()) }

  var loggingProject by remember { mutableStateOf<Project?>(null) }
  var showAccountMenu by remember { mutableStateOf(false) }
  var showSignOutConfirm by remember { mutableStateOf(false) }

  val projects = (projectsState as? UiState.Success)?.data ?: emptyList()
  val workers = (workersState as? UiState.Success)?.data ?: emptyList()
  val schedules = (schedulesState as? UiState.Success)?.data ?: emptyList()
  val progressLogs = (logsState as? UiState.Success)?.data ?: emptyList()

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showAccountMenu = false; showSignOutConfirm = false },
      title = { Text("Keluar Akun?") },
      text = { Text("Anda akan keluar dari sesi ${user.email ?: "Google"} di Arjawinangun Pro.") },
      confirmButton = {
        Button(onClick = {
          showSignOutConfirm = false
          onSignOut()
        }) {
          Text("Keluar")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) { Text("Batal") }
      },
    )
  }

  if (showProjectDialog) {
    ProjectFormDialog(
      initialProject = editingProject,
      isSubmitting = isSubmitting,
      onDismiss = {
        showProjectDialog = false
        editingProject = null
      },
      onSave = { name, location, clientName, status, progress, targetDate, notes ->
        val existing = editingProject
        if (existing == null) {
          viewModel.createProject(name, location, clientName, status, progress, targetDate, notes) {
            showProjectDialog = false
          }
        } else {
          viewModel.updateProject(
            existing.id,
            name,
            location,
            clientName,
            status,
            progress,
            targetDate,
            notes,
          ) {
            showProjectDialog = false
            editingProject = null
          }
        }
      },
    )
  }

  if (showWorkerDialog) {
    WorkerFormDialog(
      initialWorker = editingWorker,
      projects = projects,
      isSubmitting = isSubmitting,
      onDismiss = {
        showWorkerDialog = false
        editingWorker = null
      },
      onSave = { name, specialty, phone, dailyWage, workerStatus, assignedProject ->
        val existing = editingWorker
        if (existing == null) {
          viewModel.createWorker(name, specialty, phone, dailyWage, workerStatus, assignedProject) {
            showWorkerDialog = false
          }
        } else {
          viewModel.updateWorker(
            existing.id,
            name,
            specialty,
            phone,
            dailyWage,
            workerStatus,
            assignedProject,
          ) {
            showWorkerDialog = false
            editingWorker = null
          }
        }
      },
    )
  }

  if (showScheduleDialog) {
    ScheduleFormDialog(
      projects = projects,
      workers = workers,
      defaultDate = scheduleDefaultDate,
      isSubmitting = isSubmitting,
      onDismiss = { showScheduleDialog = false },
      onSave = { project, worker, workDate, shiftLabel, taskTitle ->
        viewModel.createSchedule(project, worker, workDate, shiftLabel, taskTitle) {
          showScheduleDialog = false
        }
      },
    )
  }

  if (loggingProject != null) {
    val targetProj = loggingProject!!
    val assignedCount = workers.count { it.assignedProjectId == targetProj.id }
    ProgressLogDialog(
      project = targetProj,
      defaultAuthorName = user.displayName ?: "Mandor",
      defaultWorkerCount = assignedCount.coerceAtLeast(1),
      isSubmitting = isSubmitting,
      onDismiss = { loggingProject = null },
      onSave = { title, desc, author, progressAfter, workerCount, tag, markDone ->
        viewModel.logProjectProgress(
          project = targetProj,
          title = title,
          description = desc,
          authorName = author,
          progressAfter = progressAfter,
          workerCount = workerCount,
          milestoneTag = tag,
          markCompletedIf100 = markDone,
        ) {
          loggingProject = null
        }
      },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "Arjawinangun Pro",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = APP_TABS[selectedTab].label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
          actions = {
            Box {
              IconButton(
                onClick = { showAccountMenu = true },
                modifier = Modifier.testTag("account_menu_button"),
              ) {
                Surface(
                  shape = MaterialTheme.shapes.small,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                  Text(
                    text = (user.displayName ?: user.email ?: "M").take(1).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                  )
                }
              }
              DropdownMenu(
                expanded = showAccountMenu,
                onDismissRequest = { showAccountMenu = false },
              ) {
                DropdownMenuItem(
                  text = {
                    Column {
                      Text(
                        text = user.displayName ?: "Mandor",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = user.email ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  },
                  onClick = {},
                  enabled = false,
                )
                DropdownMenuItem(
                  leadingIcon = {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                  },
                  text = { Text("Keluar") },
                  onClick = {
                    showAccountMenu = false
                    showSignOutConfirm = true
                  },
                )
              }
            }
          },
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(
            windowInsets = WindowInsets.navigationBars,
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            APP_TABS.forEachIndexed { index, tab ->
              val selected = selectedTab == index
              NavigationBarItem(
                selected = selected,
                onClick = {
                  selectedTab = index
                  if (index != 1) selectedProjectId = null
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tab.tag),
              )
            }
          }
        }
      },
      floatingActionButton = {
        FloatingActionButton(
          onClick = {
            when (selectedTab) {
              1 -> {
                editingProject = null
                showProjectDialog = true
              }
              2 -> {
                scheduleDefaultDate = todayIsoDate()
                showScheduleDialog = true
              }
              3 -> {
                editingWorker = null
                showWorkerDialog = true
              }
              else -> {
                if (projects.isNotEmpty() && workers.isNotEmpty()) {
                  scheduleDefaultDate = todayIsoDate()
                  showScheduleDialog = true
                } else {
                  editingProject = null
                  showProjectDialog = true
                }
              }
            }
          },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("main_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Tambah")
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Spacer(modifier = Modifier.height(12.dp))
            APP_TABS.forEachIndexed { index, tab ->
              val selected = selectedTab == index
              NavigationRailItem(
                selected = selected,
                onClick = {
                  selectedTab = index
                  if (index != 1) selectedProjectId = null
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(tab.tag),
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          val contentModifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
          val firstError =
            listOf(projectsState, workersState, schedulesState, logsState)
              .filterIsInstance<UiState.Error>()
              .firstOrNull()
          val isInitialLoading =
            projectsState is UiState.Loading &&
              workersState is UiState.Loading &&
              schedulesState is UiState.Loading

          when {
            isInitialLoading -> {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  CircularProgressIndicator()
                  Text(
                    text = "Menyinkronkan data real-time...",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
            firstError != null && projects.isEmpty() && workers.isEmpty() -> {
              Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Surface(
                  shape = MaterialTheme.shapes.large,
                  color = MaterialTheme.colorScheme.errorContainer,
                  contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                  Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text("Gagal Memuat Data", style = MaterialTheme.typography.titleMedium)
                    Text(firstError.message, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
            else -> {
              when (selectedTab) {
                0 ->
                  OverviewScreen(
                    userDisplayName = user.displayName ?: "Mandor",
                    projects = projects,
                    workers = workers,
                    schedules = schedules,
                    progressLogs = progressLogs,
                    onOpenProject = { proj ->
                      selectedProjectId = proj.id
                      selectedTab = 1
                    },
                    onAddProject = {
                      editingProject = null
                      showProjectDialog = true
                    },
                    onAddSchedule = {
                      scheduleDefaultDate = todayIsoDate()
                      showScheduleDialog = true
                    },
                    onLogProgress = { proj -> loggingProject = proj },
                    onMarkScheduleAttendance = { sched, status ->
                      viewModel.updateScheduleAttendance(sched, status)
                    },
                    onNavigateTab = { tabIndex -> selectedTab = tabIndex },
                    modifier = contentModifier,
                  )
                1 ->
                  ProjectsScreen(
                    projects = projects,
                    workers = workers,
                    schedules = schedules,
                    progressLogs = progressLogs,
                    selectedProjectId = selectedProjectId,
                    onSelectProject = { selectedProjectId = it },
                    onAddProject = {
                      editingProject = null
                      showProjectDialog = true
                    },
                    onEditProject = { proj ->
                      editingProject = proj
                      showProjectDialog = true
                    },
                    onDeleteProject = { proj -> viewModel.deleteProject(proj) },
                    onLogProgress = { proj -> loggingProject = proj },
                    onDeleteProgressLog = { log: ProgressLog -> viewModel.deleteProgressLog(log) },
                    modifier = contentModifier,
                  )
                2 ->
                  SchedulesScreen(
                    schedules = schedules,
                    projects = projects,
                    onAddSchedule = { defaultDate ->
                      scheduleDefaultDate = defaultDate
                      showScheduleDialog = true
                    },
                    onUpdateAttendance = { sched, status ->
                      viewModel.updateScheduleAttendance(sched, status)
                    },
                    onDeleteSchedule = { sched -> viewModel.deleteSchedule(sched) },
                    modifier = contentModifier,
                  )
                3 ->
                  WorkersScreen(
                    workers = workers,
                    onAddWorker = {
                      editingWorker = null
                      showWorkerDialog = true
                    },
                    onEditWorker = { worker ->
                      editingWorker = worker
                      showWorkerDialog = true
                    },
                    onQuickStatusChange = { worker, status ->
                      viewModel.updateWorkerQuickStatus(worker, status)
                    },
                    onDeleteWorker = { worker -> viewModel.deleteWorker(worker) },
                    modifier = contentModifier,
                  )
              }
            }
          }
        }
      }
    }
  }
}
