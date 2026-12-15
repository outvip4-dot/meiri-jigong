package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.WorkDatabase
import com.example.data.WorkLogRepository
import com.example.data.WorkPreferencesDataStore
import com.example.ui.WorkLogViewModel
import com.example.ui.components.WorkDayEditorSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CheckInScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.WorkLogTheme
import kotlinx.coroutines.launch

enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CHECK_IN(
        titleRes = R.string.tab_checkin,
        selectedIcon = Icons.Rounded.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_checkin",
    ),
    CALENDAR(
        titleRes = R.string.tab_calendar,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar",
    ),
    STATS(
        titleRes = R.string.tab_stats,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_stats",
    ),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorkLogTheme {
                WorkLogApp()
            }
        }
    }
}

@Composable
fun WorkLogApp() {
    val viewModel: WorkLogViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val database = WorkDatabase.getInstance(app)
                val prefsStore = WorkPreferencesDataStore(app)
                val repository = WorkLogRepository(database.workLogDao(), prefsStore)
                WorkLogViewModel(repository)
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(AppTab.CHECK_IN) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val copiedToastText = stringResource(R.string.copied_summary_toast)
    val copiedAnnualToastText = stringResource(R.string.copied_annual_summary_toast)

    if (activeTab != AppTab.CHECK_IN && state.editingDateKey == null) {
        BackHandler {
            activeTab = AppTab.CHECK_IN
        }
    }

    state.editingDateKey?.let { dateKey ->
        WorkDayEditorSheet(
            dateKey = dateKey,
            existingLog = state.logsByDate[dateKey],
            hoursPerDay = state.preferences.hoursPerDay,
            onSave = { days, note ->
                viewModel.setWorkDays(dateKey, days, note)
                viewModel.closeEditor()
            },
            onDelete = {
                viewModel.deleteLog(dateKey)
                viewModel.closeEditor()
            },
            onDismiss = { viewModel.closeEditor() },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val label = stringResource(tab.titleRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val label = stringResource(tab.titleRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                when (activeTab) {
                    AppTab.CHECK_IN -> {
                        CheckInScreen(
                            state = state,
                            onMainCheckInTap = { viewModel.punchOrCycleToday() },
                            onSelectTodayDuration = { duration ->
                                viewModel.setWorkDays(state.todayKey, duration.daysValue)
                            },
                            onOpenDayEditor = { dateKey -> viewModel.openEditorForDate(dateKey) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AppTab.CALENDAR -> {
                        CalendarScreen(
                            state = state,
                            onShiftMonth = { delta -> viewModel.shiftMonth(delta) },
                            onJumpToCurrentMonth = { viewModel.jumpToCurrentMonth() },
                            onOpenDayEditor = { dateKey -> viewModel.openEditorForDate(dateKey) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AppTab.STATS -> {
                        StatsScreen(
                            state = state,
                            onSelectStatsPeriod = { period -> viewModel.setStatsPeriod(period) },
                            onSelectMonthlyCalendarType = { type ->
                                viewModel.setMonthlyCalendarType(type)
                            },
                            onSelectAnnualCalendarType = { type ->
                                viewModel.setAnnualCalendarType(type)
                            },
                            onSelectAnnualMonthGroupingType = { type ->
                                viewModel.setAnnualMonthGroupingType(type)
                            },
                            onShiftStatsMonth = { delta -> viewModel.shiftStatsMonth(delta) },
                            onJumpToCurrentStatsMonth = { viewModel.jumpToCurrentStatsMonth() },
                            onShiftYear = { delta -> viewModel.shiftYear(delta) },
                            onJumpToCurrentYear = { viewModel.jumpToCurrentYear() },
                            onOpenMonthFromAnnual = { monthBucketKey, calendarType ->
                                viewModel.openMonthDetailFromAnnual(monthBucketKey, calendarType)
                            },
                            onCopyMonthlySummary = {
                                val report = viewModel.buildMonthlyReportText()
                                clipboardManager.setText(AnnotatedString(report))
                                scope.launch {
                                    snackbarHostState.showSnackbar(copiedToastText)
                                }
                            },
                            onCopyAnnualSummary = {
                                val report = viewModel.buildAnnualReportText()
                                clipboardManager.setText(AnnotatedString(report))
                                scope.launch {
                                    snackbarHostState.showSnackbar(copiedAnnualToastText)
                                }
                            },
                            onUpdateHoursPerDay = { hours -> viewModel.updateHoursPerDay(hours) },
                            onUpdateDailyWage = { wage -> viewModel.updateDailyWage(wage) },
                            onOpenDayEditor = { dateKey -> viewModel.openEditorForDate(dateKey) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
