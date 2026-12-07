    package com.example.murekkep

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.murekkep.data.preferences.ThemeMode
import com.example.murekkep.ui.exams.ExamsRoute
import com.example.murekkep.ui.exams.ExamsViewModel
import com.example.murekkep.ui.home.HomeRoute
import com.example.murekkep.ui.home.HomeScreen
import com.example.murekkep.ui.home.StatisticsViewModel
import com.example.murekkep.ui.home.statisticsPreviewState
import com.example.murekkep.ui.navigation.PaperNavigationBar
import com.example.murekkep.ui.onboarding.PreferencesStepScreen
import com.example.murekkep.ui.onboarding.educationLabel
import com.example.murekkep.ui.onboarding.ProfileEditorDialog
import com.example.murekkep.ui.onboarding.ProfileSetupScreen
import com.example.murekkep.ui.onboarding.ProfileSetupStatus
import com.example.murekkep.ui.onboarding.ProfileSetupViewModel
import com.example.murekkep.ui.records.StudyRecordsRoute
import com.example.murekkep.ui.records.StudyRecordsViewModel
import com.example.murekkep.ui.schedule.ScheduleDeleteDialog
import com.example.murekkep.ui.schedule.ScheduleEditorDialog
import com.example.murekkep.ui.schedule.ScheduleUiState
import com.example.murekkep.ui.schedule.ScheduleViewModel
import com.example.murekkep.ui.schedule.WeeklyScheduleScreen
import com.example.murekkep.ui.settings.DeleteSubjectDialog
import com.example.murekkep.ui.settings.DataResetControls
import com.example.murekkep.data.database.resetAllData
import com.example.murekkep.ui.settings.ReminderSettingsScreen
import com.example.murekkep.ui.settings.SettingsScreen
import com.example.murekkep.ui.timer.TimerAlertSettings
import com.example.murekkep.ui.settings.SubjectEditorDialog
import com.example.murekkep.ui.settings.SubjectsScreen
import com.example.murekkep.ui.settings.SubjectsViewModel
import com.example.murekkep.ui.theme.MurekkepTheme
import com.example.murekkep.timer.OPEN_TIMER
import com.example.murekkep.ui.timer.TimerRoute
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val openTimer = MutableStateFlow(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == OPEN_TIMER) openTimer.value = true
    }

    override fun onStart() {
        super.onStart()
        (application as MurekkepApplication).recordAppOpened()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openTimer.value = intent.action == OPEN_TIMER && savedInstanceState == null
        enableEdgeToEdge()
        val container = (application as MurekkepApplication).container
        val themePreferences = container.themePreferences
        val examsFactory = viewModelFactory {
            initializer { ExamsViewModel(container.examRepository, container.profilePreferences) }
        }
        val statisticsFactory = viewModelFactory {
            initializer { StatisticsViewModel(container.statisticsRepository, createSavedStateHandle()) }
        }
        val recordsFactory = viewModelFactory {
            initializer { StudyRecordsViewModel(container.studyRecordRepository) }
        }
        val scheduleFactory = viewModelFactory {
            initializer { ScheduleViewModel(container.scheduleRepository) }
        }
        val subjectsFactory = viewModelFactory {
            initializer { SubjectsViewModel(container.subjectRepository) }
        }
        val themeModes = themePreferences.themeMode.flowWithLifecycle(lifecycle)
        val setupFactory = viewModelFactory {
            initializer { ProfileSetupViewModel(container.profilePreferences) }
        }

        setContent {
            val themeMode by themeModes.collectAsState(initial = ThemeMode.SYSTEM)
            val setup: ProfileSetupViewModel = viewModel(factory = setupFactory)
            val setupStatus by setup.status.collectAsStateWithLifecycle()
            val displayName by setup.displayName.collectAsStateWithLifecycle()
            val profile by container.profilePreferences.setup.collectAsStateWithLifecycle(initialValue = null)
            val shouldOpenTimer by openTimer.collectAsStateWithLifecycle()
            MurekkepApp(
                themeMode = themeMode,
                displayName = displayName,
                educationTitle = profile?.educationLevel?.let { educationLabel(it) },
                openTimer = shouldOpenTimer,
                onTimerOpened = { openTimer.value = false },
                timerContent = { circular -> TimerRoute(container.timerController, this@MainActivity, circular) },
                onThemeModeChange = { mode ->
                    lifecycleScope.launch {
                        try {
                            themePreferences.setThemeMode(mode)
                        } catch (error: IOException) {
                            Log.e("MainActivity", "Could not save theme mode", error)
                            Toast.makeText(
                                this@MainActivity,
                                R.string.theme_save_error,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onDarkThemeChange = ::updateSystemBars,
                startupContent = if (setupStatus == ProfileSetupStatus.COMPLETE) null else {
                    {
                        val form by setup.form.collectAsStateWithLifecycle()
                        val education by setup.education.collectAsStateWithLifecycle()
                        ProfileSetupScreen(
                            status = setupStatus,
                            form = form,
                            education = education,
                            onNameChange = setup::changeName,
                            onContinue = setup::continueWithName,
                            onSkip = setup::skipName,
                            onSelectEducation = setup::selectEducation,
                            onContinueWithEducation = setup::continueWithEducation,
                            onRetry = setup::retryLoading,
                            preferencesContent = {
                                val state by setup.preferencesStep.collectAsStateWithLifecycle()
                                PreferencesStepScreen(themeMode, state, setup::finishSetup)
                            }
                        )
                    }
                },
                onEditProfile = setup::openProfileEditor,
                reminderSettings = { ReminderSettingsScreen(container.reminderPreferences) },
                timerAlertSettings = { TimerAlertSettings(container.timerController) },
                resetContent = {
                    DataResetControls { all ->
                        if (all) resetAllData(applicationContext, container)
                        else container.database.studyRecordDao().deleteAll()
                    }
                },
                profileEditor = {
                    val editor by setup.profileEditor.collectAsStateWithLifecycle()
                    editor?.let { ProfileEditorDialog(it, setup::saveProfile, setup::closeProfileEditor) }
                },
                homeContent = { name, onTimer, onRecords, onSettings ->
                    val model: StatisticsViewModel = viewModel(factory = statisticsFactory)
                    HomeRoute(model, name, onTimer, onRecords, onSettings)
                },
                examsContent = {
                    val model: ExamsViewModel = viewModel(factory = examsFactory)
                    ExamsRoute(model)
                },
                recordsContent = {
                    val model: StudyRecordsViewModel = viewModel(factory = recordsFactory)
                    StudyRecordsRoute(model)
                },
                scheduleContent = {
                    val model: ScheduleViewModel = viewModel(factory = scheduleFactory)
                    val state by model.state.collectAsStateWithLifecycle()
                    val editor by model.editor.collectAsStateWithLifecycle()
                    val deletion by model.deletion.collectAsStateWithLifecycle()
                    WeeklyScheduleScreen(state, model::load, model::add, model::edit)
                    val request = deletion
                    if (request != null) {
                        ScheduleDeleteDialog(request, model::confirmDelete, model::closeDeletion)
                    } else {
                        editor?.let { form ->
                            ScheduleEditorDialog(
                                editor = form,
                                subjects = (state as? ScheduleUiState.Ready)?.activeSubjects.orEmpty(),
                                onChange = model::changeDraft,
                                onSave = model::save,
                                onDelete = model::requestDelete,
                                onDismiss = model::closeEditor
                            )
                        }
                    }
                },
                subjectsContent = {
                    val model: SubjectsViewModel = viewModel(factory = subjectsFactory)
                    val state by model.state.collectAsStateWithLifecycle()
                    val form by model.editor.collectAsStateWithLifecycle()
                    val archiveState by model.archiveState.collectAsStateWithLifecycle()
                    val deletion by model.deletion.collectAsStateWithLifecycle()
                    SubjectsScreen(
                        state = state,
                        onRetry = model::retry,
                        onAddSubject = model::openAddForm,
                        onEditSubject = model::openEditForm,
                        archiveState = archiveState,
                        onSetArchived = model::setSubjectArchived,
                        onDeleteSubject = model::openDeleteDialog
                    )
                    form?.let {
                        SubjectEditorDialog(
                            form = it,
                            onChangeName = model::changeSubjectName,
                            onSelectColor = model::selectSubjectColor,
                            onSave = model::saveSubject,
                            onDismiss = model::closeEditor
                        )
                    }
                    deletion?.let {
                        DeleteSubjectDialog(
                            dialog = it,
                            onConfirm = model::confirmDeleteSubject,
                            onDismiss = model::closeDeleteDialog
                        )
                    }
                }
            )
        }
    }

    private fun updateSystemBars(darkTheme: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, LEGACY_NAVIGATION_SCRIM) {
                darkTheme
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }
}

private const val LEGACY_NAVIGATION_SCRIM = 0x801B1B1B.toInt()
private const val SETTINGS_ROUTE = "settings"
private const val SUBJECTS_ROUTE = "subjects"

@Composable
private fun MurekkepApp(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    displayName: String? = null,
    educationTitle: String? = null,
    openTimer: Boolean = false,
    onTimerOpened: () -> Unit = {},
    timerContent: @Composable (Boolean) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onDarkThemeChange: (Boolean) -> Unit = {},
    startupContent: (@Composable () -> Unit)? = null,
    onEditProfile: () -> Unit = {},
    profileEditor: @Composable () -> Unit = {},
    reminderSettings: @Composable () -> Unit = {},
    resetContent: @Composable () -> Unit = {},
    timerAlertSettings: @Composable () -> Unit = {},
    homeContent: @Composable (String?, () -> Unit, () -> Unit, () -> Unit) -> Unit = { name, onTimer, onRecords, onSettings ->
        HomeScreen(name, statisticsPreviewState(), onTimer = onTimer, onRecords = onRecords, onSettings = onSettings)
    },
    examsContent: @Composable () -> Unit = {},
    recordsContent: @Composable () -> Unit = {},
    scheduleContent: @Composable () -> Unit = {},
    subjectsContent: @Composable () -> Unit = {}
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(darkTheme) {
        onDarkThemeChange(darkTheme)
    }

    MurekkepTheme(darkTheme = darkTheme) {
        if (startupContent == null) {
            MurekkepNavigation(
                themeMode = themeMode,
                displayName = displayName,
                educationTitle = educationTitle,
                openTimer = openTimer,
                onTimerOpened = onTimerOpened,
                timerContent = timerContent,
                onThemeModeChange = onThemeModeChange,
                onEditProfile = onEditProfile,
                profileEditor = profileEditor,
                reminderSettings = reminderSettings,
                resetContent = resetContent,
                timerAlertSettings = timerAlertSettings,
                homeContent = homeContent,
                examsContent = examsContent,
                recordsContent = recordsContent,
                scheduleContent = scheduleContent,
                subjectsContent = subjectsContent
            )
        } else {
            startupContent()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MurekkepNavigation(
    themeMode: ThemeMode,
    displayName: String?,
    educationTitle: String?,    openTimer: Boolean,
    onTimerOpened: () -> Unit,
    timerContent: @Composable (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onEditProfile: () -> Unit,
    profileEditor: @Composable () -> Unit,
    reminderSettings: @Composable () -> Unit,
    resetContent: @Composable () -> Unit,
    timerAlertSettings: @Composable () -> Unit,
    homeContent: @Composable (String?, () -> Unit, () -> Unit, () -> Unit) -> Unit,
    examsContent: @Composable () -> Unit,
    recordsContent: @Composable () -> Unit,
    scheduleContent: @Composable () -> Unit,
    subjectsContent: @Composable () -> Unit
) {
    val currentDisplayName by rememberUpdatedState(displayName)
    val currentThemeMode by rememberUpdatedState(themeMode)
    val currentOnEditProfile by rememberUpdatedState(onEditProfile)
    val currentProfileEditor by rememberUpdatedState(profileEditor)
    val currentOnThemeModeChange by rememberUpdatedState(onThemeModeChange)
    val navController = rememberNavController()
    var circularTimer by rememberSaveable { mutableStateOf(true) }
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route ?: AppDestination.HOME.route

    val activeTab = AppDestination.entries.firstOrNull { it.route == currentRoute }
    val title = when (currentRoute) {
        SETTINGS_ROUTE -> R.string.settings_title
        SUBJECTS_ROUTE -> R.string.subjects_title
        else -> (activeTab ?: AppDestination.HOME).title
    }
    val layoutType = if (activeTab == null) {
        NavigationSuiteType.None
    } else {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfo())
    }

    val useBottomBar = layoutType == NavigationSuiteType.NavigationBar
    val navigateToTab: (AppDestination) -> Unit = { destination ->
        if (destination != activeTab) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(openTimer) {
        if (openTimer) {
            navigateToTab(AppDestination.TIMER)
            onTimerOpened()
        }
    }

    NavigationSuiteScaffold(
        layoutType = if (useBottomBar) NavigationSuiteType.None else layoutType,
        navigationSuiteItems = {
            AppDestination.entries.forEach { destination ->
                val selected = activeTab == destination
                item(
                    icon = {
                        Icon(
                            painter = painterResource(destination.icon),
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(destination.title)) },
                    selected = selected,
                    onClick = { navigateToTab(destination) }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (useBottomBar && activeTab != null) {
                    PaperNavigationBar(selectedTab = activeTab, onTabClick = navigateToTab)
                }
            },
            topBar = {
                if (activeTab != AppDestination.HOME) TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Text(
                            text = stringResource(title),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.semantics { heading() }
                        )
                    },
                    navigationIcon = {
                        if (activeTab == null) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_back),
                                    contentDescription = stringResource(R.string.navigation_back)
                                )
                            }
                        }
                    },
                    actions = {
                        if (activeTab == AppDestination.TIMER) {
                            IconButton(onClick = { circularTimer = !circularTimer }) {
                                Icon(painterResource(if (circularTimer) R.drawable.ic_timer_linear else R.drawable.ic_timer),
                                    stringResource(if (circularTimer) R.string.stitch_timer_linear else R.string.stitch_timer_circular))
                            }
                        }
                        if (activeTab != null) {
                            IconButton(
                                onClick = {
                                    navController.navigate(SETTINGS_ROUTE) {
                                        launchSingleTop = true
                                    }
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_settings),
                                    contentDescription = stringResource(R.string.settings_title)
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppDestination.HOME.route,
                modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
            ) {
                composable(AppDestination.HOME.route) {
                    homeContent(
                        currentDisplayName,
                        { navigateToTab(AppDestination.TIMER) },
                        { navigateToTab(AppDestination.RECORDS) },
                        { navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true } }
                    )
                }
                composable(AppDestination.SCHEDULE.route) { scheduleContent() }
                composable(AppDestination.RECORDS.route) { recordsContent() }
                composable(AppDestination.TIMER.route) { timerContent(circularTimer) }
                composable(AppDestination.EXAMS.route) { examsContent() }
                composable(SETTINGS_ROUTE) {
                    SettingsScreen(
                        themeMode = currentThemeMode,
                        onThemeModeChange = currentOnThemeModeChange,
                        onProfileClick = currentOnEditProfile,
                        displayName = currentDisplayName,
                        educationTitle = educationTitle,
                        reminderContent = reminderSettings,
                        resetContent = resetContent,
                        timerAlertSettings = timerAlertSettings,
                        onSubjectsClick = {
                            navController.navigate(SUBJECTS_ROUTE) { launchSingleTop = true }
                        }
                    )
                    currentProfileEditor()
                }
                composable(SUBJECTS_ROUTE) {
                    subjectsContent()
                }
            }
        }
    }
}

internal enum class AppDestination(
    val route: String,
    @get:StringRes val title: Int,
    @get:DrawableRes val icon: Int
) {
    TIMER("timer", R.string.nav_timer, R.drawable.ic_timer),
    SCHEDULE("schedule", R.string.nav_schedule, R.drawable.ic_schedule),
    HOME("home", R.string.nav_home, R.drawable.ic_home),
    RECORDS("records", R.string.nav_records, R.drawable.ic_records),
    EXAMS("exams", R.string.nav_exams, R.drawable.ic_exams)
}

@PreviewScreenSizes
@Preview(name = "Ink Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, device = Devices.PHONE)
@Composable
private fun MurekkepAppPreview() {
    MurekkepApp()
}
