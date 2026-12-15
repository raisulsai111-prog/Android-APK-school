package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.AccessState
import com.example.data.model.UiState
import com.example.data.repository.AdmissionsRepository
import com.example.data.repository.AuthAccessRepository
import com.example.ui.auth.AccessCheckingScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.UnauthorizedScreen
import com.example.ui.auth.signOut
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.SchoolTopBar
import com.example.ui.screens.AccountAndBackupSheet
import com.example.ui.screens.AddEditStudentScreen
import com.example.ui.screens.AreaManagementScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.StudentListScreen
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SchoolTheme
import com.example.ui.viewmodel.AdmissionsViewModel
import androidx.compose.material3.TextButton
import com.example.ui.viewmodel.AppTab
import com.example.util.AdmissionNotificationHelper
import com.example.util.AppThemeMode
import com.example.util.NetworkMonitor
import com.example.util.NotificationPreferences
import com.example.util.NotificationPrefsState
import com.example.util.ThemePreferences
import com.example.worker.AdmissionSyncWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class NotificationNavTarget(
    val openStudentList: Boolean = false,
    val focusStudentId: String? = null
)

class MainActivity : ComponentActivity() {
    private val notificationTargetFlow = MutableStateFlow(NotificationNavTarget())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractNotificationTarget(intent)?.let { notificationTargetFlow.value = it }

        setContent {
            val context = LocalContext.current
            val themePrefs = remember(context.applicationContext) {
                ThemePreferences(context.applicationContext)
            }
            val themeMode by themePrefs.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = AppThemeMode.SYSTEM
            )
            val notificationTarget by notificationTargetFlow.collectAsStateWithLifecycle()
            val appScope = rememberCoroutineScope()
            val updateThemeMode: (AppThemeMode) -> Unit = remember(themePrefs, appScope) {
                { newMode ->
                    appScope.launch {
                        themePrefs.setThemeMode(newMode)
                    }
                }
            }
            SchoolTheme(themeMode = themeMode) {
                AppContent(
                    themeMode = themeMode,
                    onThemeModeChange = updateThemeMode,
                    notificationTarget = notificationTarget,
                    onConsumeNotificationTarget = {
                        notificationTargetFlow.value = NotificationNavTarget()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationTarget(intent)?.let { notificationTargetFlow.value = it }
    }

    private fun extractNotificationTarget(intent: Intent?): NotificationNavTarget? {
        if (intent == null) return null
        val openTab = intent.getStringExtra(AdmissionNotificationHelper.EXTRA_OPEN_TAB)
        val studentId = intent.getStringExtra(AdmissionNotificationHelper.EXTRA_STUDENT_ID)
        return if (openTab == AdmissionNotificationHelper.TAB_STUDENT_LIST || !studentId.isNullOrBlank()) {
            NotificationNavTarget(
                openStudentList = true,
                focusStudentId = studentId
            )
        } else {
            null
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDestination(
        tab = AppTab.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    NavDestination(
        tab = AppTab.ADD_STUDENT,
        labelRes = R.string.nav_add_student,
        selectedIcon = Icons.Filled.PersonAdd,
        unselectedIcon = Icons.Outlined.PersonAdd,
        testTag = "nav_add_student"
    ),
    NavDestination(
        tab = AppTab.STUDENT_LIST,
        labelRes = R.string.nav_student_list,
        selectedIcon = Icons.AutoMirrored.Filled.FormatListBulleted,
        unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
        testTag = "nav_student_list"
    ),
    NavDestination(
        tab = AppTab.AREAS,
        labelRes = R.string.nav_areas,
        selectedIcon = Icons.Filled.LocationCity,
        unselectedIcon = Icons.Outlined.LocationCity,
        testTag = "nav_areas"
    )
)

@Composable
fun AppContent(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    notificationTarget: NotificationNavTarget = NotificationNavTarget(),
    onConsumeNotificationTarget: () -> Unit = {}
) {
    val context = LocalContext.current
    val firebaseAuth = remember {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) Firebase.auth else null
        } catch (_: Exception) {
            null
        }
    }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    val networkMonitor = remember(context) { NetworkMonitor(context.applicationContext) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }

    val user = currentUser
    if (user == null) {
        val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
        AuthScreen(
            isOnline = isOnline,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onAuthSuccess = {
                currentUser = firebaseAuth?.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: AdmissionsViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val dbProvider = { FirebaseFirestore.getInstance(databaseId) }
                        AdmissionsViewModel(
                            admissionsRepository = AdmissionsRepository(dbProvider = dbProvider),
                            authAccessRepository = AuthAccessRepository(dbProvider = dbProvider),
                            networkMonitor = networkMonitor,
                            currentUserId = uid,
                            ownsNetworkMonitor = false,
                            appContext = app.applicationContext
                        )
                    }
                }
            )
            AuthenticatedAppShell(
                viewModel = viewModel,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                notificationTarget = notificationTarget,
                onConsumeNotificationTarget = onConsumeNotificationTarget
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    viewModel: AdmissionsViewModel,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    notificationTarget: NotificationNavTarget,
    onConsumeNotificationTarget: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { lazy { CredentialManager.create(context) } }
    val notificationPrefsRepo = remember(context.applicationContext) {
        NotificationPreferences(context.applicationContext)
    }
    val notificationPrefs by notificationPrefsRepo.stateFlow.collectAsStateWithLifecycle(
        initialValue = NotificationPrefsState()
    )

    val accessState by viewModel.accessState.collectAsStateWithLifecycle()

    val performLogout = remember(viewModel, credentialManager, scope, context.applicationContext) {
        {
            scope.launch(Dispatchers.IO) {
                AdmissionSyncWorker.cancel(context.applicationContext)
            }
            viewModel.stopListeners()
            signOut(credentialManager = credentialManager.value, scope = scope)
        }
    }

    when (val access = accessState) {
        is AccessState.Checking -> AccessCheckingScreen()
        is AccessState.Unauthorized -> UnauthorizedScreen(
            email = access.email,
            errorMessage = null,
            onRetry = { viewModel.verifyAccess() },
            onSignOut = performLogout
        )
        is AccessState.Error -> UnauthorizedScreen(
            email = Firebase.auth.currentUser?.email.orEmpty(),
            errorMessage = access.message,
            onRetry = { viewModel.verifyAccess() },
            onSignOut = performLogout
        )
        is AccessState.Authorized -> {
            val snackbarHostState = remember { SnackbarHostState() }
            var showAccountSheet by remember { mutableStateOf(false) }
            var pendingFocusStudentId by remember { mutableStateOf<String?>(null) }
            var showNotificationRationaleDialog by remember { mutableStateOf(false) }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.notifyMessage("নতুন শিক্ষার্থী ভর্তি নোটিফিকেশন চালু হয়েছে।")
                }
            }

            // One-time notification permission prompt on Android 13+ after authorization & prefs load
            LaunchedEffect(
                notificationPrefs.isLoaded,
                notificationPrefs.permissionPromptShown,
                notificationPrefs.notificationsEnabled
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    notificationPrefs.isLoaded &&
                    notificationPrefs.notificationsEnabled &&
                    !notificationPrefs.permissionPromptShown &&
                    !AdmissionNotificationHelper.hasPostNotificationsPermission(context)
                ) {
                    delay(350L)
                    showNotificationRationaleDialog = true
                }
            }

            // Deep-link to newly admitted student when user taps an admission notification
            LaunchedEffect(notificationTarget) {
                if (notificationTarget.openStudentList) {
                    viewModel.clearListFilters()
                    viewModel.selectTab(AppTab.STUDENT_LIST)
                    pendingFocusStudentId = notificationTarget.focusStudentId
                    onConsumeNotificationTarget()
                }
            }

            LaunchedEffect(viewModel) {
                viewModel.snackbarMessages.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            val isWideScreen = LocalConfiguration.current.screenWidthDp >= 720

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    TopStatusSection(
                        viewModel = viewModel,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onAccountClick = { showAccountSheet = true }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        BottomNavigationSection(viewModel = viewModel)
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        SideNavigationRailSection(viewModel = viewModel)
                    }

                    MainTabHost(
                        viewModel = viewModel,
                        focusStudentId = pendingFocusStudentId,
                        onConsumeFocusStudent = { pendingFocusStudentId = null },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    )
                }
            }

            if (showNotificationRationaleDialog) {
                AlertDialog(
                    onDismissRequest = {
                        showNotificationRationaleDialog = false
                        scope.launch { notificationPrefsRepo.setPermissionPromptShown(true) }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    title = {
                        Text("ভর্তি নোটিফিকেশন চালু করুন")
                    },
                    text = {
                        Text("অন্য কোনো ব্যবহারকারী নতুন শিক্ষার্থী ভর্তি করালে সাথে সাথে শিক্ষার্থীর নাম ও শ্রেণিসহ নোটিফিকেশন পেতে অনুগ্রহ করে নোটিফিকেশন অনুমতি দিন।")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showNotificationRationaleDialog = false
                                scope.launch { notificationPrefsRepo.setPermissionPromptShown(true) }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        ) {
                            Text("অনুমতি দিন")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showNotificationRationaleDialog = false
                                scope.launch { notificationPrefsRepo.setPermissionPromptShown(true) }
                            }
                        ) {
                            Text("পরে করব")
                        }
                    }
                )
            }

            if (showAccountSheet) {
                AccountSheetHost(
                    viewModel = viewModel,
                    access = access,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    notificationsEnabled = notificationPrefs.notificationsEnabled,
                    onNotificationsEnabledChange = { enabled ->
                        scope.launch(Dispatchers.IO) {
                            notificationPrefsRepo.setNotificationsEnabled(enabled)
                            if (enabled) {
                                AdmissionSyncWorker.schedule(context.applicationContext)
                            } else {
                                AdmissionSyncWorker.cancel(context.applicationContext)
                            }
                        }
                    },
                    onLogout = {
                        showAccountSheet = false
                        performLogout()
                    },
                    onDismiss = { showAccountSheet = false }
                )
            }
        }
    }
}

@Composable
private fun TopStatusSection(
    viewModel: AdmissionsViewModel,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onAccountClick: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    Column {
        SchoolTopBar(
            isOnline = isOnline,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onAccountClick = onAccountClick
        )
        OfflineStatusBanner(isOnline = isOnline)
    }
}

@Composable
private fun BottomNavigationSection(viewModel: AdmissionsViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        mainDestinations.forEach { dest ->
            val selected = currentTab == dest.tab
            NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(id = dest.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(id = dest.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag(dest.testTag)
            )
        }
    }
}

@Composable
private fun SideNavigationRailSection(viewModel: AdmissionsViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight()
    ) {
        mainDestinations.forEach { dest ->
            val selected = currentTab == dest.tab
            NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(id = dest.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(id = dest.labelRes),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag(dest.testTag)
            )
        }
    }
}

@Composable
private fun MainTabHost(
    viewModel: AdmissionsViewModel,
    focusStudentId: String?,
    onConsumeFocusStudent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    Box(modifier = modifier) {
        when (currentTab) {
            AppTab.DASHBOARD -> DashboardTabContent(viewModel)
            AppTab.ADD_STUDENT -> AddEditStudentTabContent(viewModel)
            AppTab.STUDENT_LIST -> StudentListTabContent(
                viewModel = viewModel,
                focusStudentId = focusStudentId,
                onConsumeFocusStudent = onConsumeFocusStudent
            )
            AppTab.AREAS -> AreaManagementTabContent(viewModel)
        }
    }
}

@Composable
private fun DashboardTabContent(viewModel: AdmissionsViewModel) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    DashboardScreen(
        studentsState = studentsState,
        summary = dashboardSummary,
        onAddStudentClick = { viewModel.selectTab(AppTab.ADD_STUDENT) },
        onViewStudentsClick = { viewModel.selectTab(AppTab.STUDENT_LIST) },
        onClassSelected = viewModel::openStudentListForClass,
        onRetry = { viewModel.verifyAccess() }
    )
}

@Composable
private fun AddEditStudentTabContent(viewModel: AdmissionsViewModel) {
    val editingStudent by viewModel.editingStudent.collectAsStateWithLifecycle()
    val areasState by viewModel.areasState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val areasList = remember(areasState) {
        (areasState as? UiState.Success)?.data.orEmpty()
    }
    AddEditStudentScreen(
        editingStudent = editingStudent,
        areas = areasList,
        isSubmitting = isSubmitting,
        onSaveStudent = { studentName, studentClass, fatherName, motherName, areaId, areaName, mobileNumber, chance, onSuccess ->
            val wasEditing = editingStudent != null
            viewModel.saveStudent(
                studentName = studentName,
                studentClass = studentClass,
                fatherName = fatherName,
                motherName = motherName,
                areaId = areaId,
                areaName = areaName,
                mobileNumber = mobileNumber,
                chance = chance
            ) {
                onSuccess()
                if (wasEditing) {
                    viewModel.selectTab(AppTab.STUDENT_LIST)
                }
            }
        },
        onQuickAddArea = { name, onAdded ->
            viewModel.addArea(name, onAdded)
        },
        onBack = {
            if (editingStudent != null) {
                viewModel.cancelEditStudent()
            } else {
                viewModel.selectTab(AppTab.DASHBOARD)
            }
        }
    )
}

@Composable
private fun StudentListTabContent(
    viewModel: AdmissionsViewModel,
    focusStudentId: String? = null,
    onConsumeFocusStudent: () -> Unit = {}
) {
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val filteredStudents by viewModel.filteredStudents.collectAsStateWithLifecycle()
    val areasState by viewModel.areasState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedAreaFilter by viewModel.selectedAreaFilter.collectAsStateWithLifecycle()
    val selectedClassFilter by viewModel.selectedClassFilter.collectAsStateWithLifecycle()
    val selectedChanceFilter by viewModel.selectedChanceFilter.collectAsStateWithLifecycle()
    val areasList = remember(areasState) {
        (areasState as? UiState.Success)?.data.orEmpty()
    }
    StudentListScreen(
        studentsState = studentsState,
        filteredStudents = filteredStudents,
        areas = areasList,
        searchQuery = searchQuery,
        selectedAreaFilter = selectedAreaFilter,
        selectedClassFilter = selectedClassFilter,
        selectedChanceFilter = selectedChanceFilter,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onAreaFilterChange = viewModel::updateAreaFilter,
        onClassFilterChange = viewModel::updateClassFilter,
        onChanceFilterChange = viewModel::updateChanceFilter,
        onClearFilters = viewModel::clearListFilters,
        onEditStudent = viewModel::startEditStudent,
        onDeleteStudent = viewModel::deleteStudent,
        onNotifyMessage = viewModel::notifyMessage,
        onRetry = { viewModel.verifyAccess() },
        onBack = { viewModel.selectTab(AppTab.DASHBOARD) },
        focusStudentId = focusStudentId,
        onConsumeFocusStudent = onConsumeFocusStudent
    )
}

@Composable
private fun AreaManagementTabContent(viewModel: AdmissionsViewModel) {
    val areasState by viewModel.areasState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val studentsList = remember(studentsState) {
        (studentsState as? UiState.Success)?.data.orEmpty()
    }
    AreaManagementScreen(
        areasState = areasState,
        students = studentsList,
        isSubmitting = isSubmitting,
        onAddArea = viewModel::addArea,
        onUpdateArea = viewModel::updateArea,
        onDeleteArea = viewModel::deleteArea,
        onRetry = { viewModel.verifyAccess() },
        onBack = { viewModel.selectTab(AppTab.DASHBOARD) }
    )
}

@Composable
private fun AccountSheetHost(
    viewModel: AdmissionsViewModel,
    access: AccessState.Authorized,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val authorizedUsersState by viewModel.authorizedUsersState.collectAsStateWithLifecycle()
    val areasState by viewModel.areasState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val areasList = remember(areasState) {
        (areasState as? UiState.Success)?.data.orEmpty()
    }
    val studentsList = remember(studentsState) {
        (studentsState as? UiState.Success)?.data.orEmpty()
    }
    AccountAndBackupSheet(
        accessInfo = access,
        authorizedUsersState = authorizedUsersState,
        areas = areasList,
        students = studentsList,
        isSubmitting = isSubmitting,
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
        notificationsEnabled = notificationsEnabled,
        onNotificationsEnabledChange = onNotificationsEnabledChange,
        onAddAuthorizedUser = viewModel::addAuthorizedUser,
        onRemoveAuthorizedUser = viewModel::removeAuthorizedUser,
        onRestoreBackup = viewModel::restoreBackup,
        onNotifyMessage = viewModel::notifyMessage,
        onLogout = onLogout,
        onDismiss = onDismiss
    )
}
