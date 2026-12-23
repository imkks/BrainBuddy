package com.evertrail.mindbuddy.ui

import android.app.Activity
import android.app.Application
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.data.AFFIRMATIONS
import com.evertrail.mindbuddy.data.EMOTION_TAGS
import com.evertrail.mindbuddy.data.MOOD_LABELS
import com.evertrail.mindbuddy.data.ProfileEntity
import com.evertrail.mindbuddy.data.QUIZ_QUESTIONS
import com.evertrail.mindbuddy.data.Repository
import com.evertrail.mindbuddy.data.Settings
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.data.TIPS
import com.evertrail.mindbuddy.data.worksheetById
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.dailyPick
import com.evertrail.mindbuddy.domain.generatePlan
import com.evertrail.mindbuddy.domain.levelFor
import com.evertrail.mindbuddy.domain.planDayFor
import com.evertrail.mindbuddy.domain.scoreQuiz
import com.evertrail.mindbuddy.notifications.Reminders
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

sealed interface Screen {
    data object Onboarding : Screen
    data class PlanResult(val route: Route, val score: Int) : Screen
    data object Today : Screen
    data object MoodCheckin : Screen
    data object Affirmation : Screen
    data object Tools : Screen
    data class WorksheetPlayer(val typeId: String, val existingId: Long = 0) : Screen
    data object Behavioral : Screen
    data object Mindy : Screen
    data object Courses : Screen
    data class LessonDetail(val kitId: String, val lessonId: String) : Screen
    data class KnowledgeTest(val kitId: String) : Screen
    data object Challenges : Screen
    data object Insights : Screen
    data object History : Screen
    data object Points : Screen
    data object Profile : Screen
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repository(app)
    val today: LocalDate = LocalDate.now()

    /** Mood face tapped on Today, carried into the check-in so it starts selected. */
    var pendingMoodScore: Int = 0

    private val _snapshot = MutableStateFlow<Snapshot?>(null)
    val snapshot: StateFlow<Snapshot?> = _snapshot
    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings

    init {
        viewModelScope.launch { repo.settings.collect { _settings.value = it } }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { _snapshot.value = repo.snapshot(today) }
    }

    fun act(block: suspend Repository.() -> Unit) {
        viewModelScope.launch {
            repo.block()
            _snapshot.value = repo.snapshot(today)
        }
    }

    fun saveSettings(s: Settings) {
        viewModelScope.launch {
            repo.saveSettings(s)
            if (s.reminderEnabled) Reminders.scheduleDaily(getApplication(), s.reminderHour)
            else Reminders.cancelDaily(getApplication())
        }
    }
}

private data class Tab(val screen: Screen, val label: String, val icon: ImageVector)

// Community is parked (user decision 2026-12-23): CommunityScreen/PostDetailScreen,
// repository and DB code are retained, but there is no tab or route to them.
private val TABS = listOf(
    Tab(Screen.Today, "Today", Icons.Filled.DateRange),
    Tab(Screen.Mindy, "Mindy", Icons.Filled.Face),
    Tab(Screen.Tools, "Tools", Icons.Filled.Build),
    Tab(Screen.Profile, "Profile", Icons.Filled.Person),
)

@Composable
fun MindBuddyRoot(vm: AppViewModel = viewModel()) {
    val snapshot by vm.snapshot.collectAsState()
    val settings by vm.settings.collectAsState()
    var screen by remember { mutableStateOf<Screen?>(null) }

    // Edge-to-edge is enabled in MainActivity; keep system bar icons readable
    // against the paper / pine-charcoal background in both themes.
    val isDark = MindTheme.colors.isDark
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }

    LaunchedEffect(snapshot) {
        if (screen == null && snapshot != null) {
            screen = if (snapshot!!.profile.onboarded) Screen.Today else Screen.Onboarding
        }
    }

    val snap = snapshot
    val current = screen
    if (snap == null || current == null) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SproutIllustration(Modifier.size(80.dp).entrance())
                Spacer(Modifier.height(MindSpacing.md))
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        return
    }

    val showTabs = current in TABS.map { it.screen } ||
        current is Screen.Courses ||
        current is Screen.Challenges || current is Screen.Insights
    // Insights lives under Profile, Courses/Challenges under Tools, so the
    // selected tab always matches where the user actually is.
    val selectedTab = when (current) {
        is Screen.Courses, is Screen.Challenges -> Screen.Tools
        is Screen.Insights -> Screen.Profile
        else -> current
    }
    val tabIndex = TABS.indexOfFirst { it.screen == selectedTab }
    var previousTabIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(current) {
        if (tabIndex >= 0) previousTabIndex = tabIndex
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showTabs) {
                Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    HairlineDivider()
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background,
                        tonalElevation = 0.dp,
                    ) {
                        TABS.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab.screen,
                                onClick = { screen = tab.screen },
                                icon = {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                },
                                label = {
                                    Text(tab.label, style = MaterialTheme.typography.labelMedium)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    // Sage at ~15% over paper, not the bright mint.
                                    indicatorColor = MindTheme.colors.sageTint,
                                    unselectedIconColor = MindTheme.colors.textMuted,
                                    unselectedTextColor = MindTheme.colors.textMuted,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            CalmCrossfade(
                targetState = current,
                forward = tabIndex < 0 || tabIndex >= previousTabIndex,
            ) { s ->
                when (s) {
                    is Screen.Onboarding -> OnboardingScreen(vm) { route, score ->
                        screen = Screen.PlanResult(route, score)
                    }
                    is Screen.PlanResult -> PlanResultScreen(vm, settings, s.route, s.score) {
                        screen = Screen.Today
                    }
                    is Screen.Today -> TodayScreen(vm, snap) { screen = it }
                    is Screen.MoodCheckin -> MoodCheckinScreen(vm) { screen = Screen.Today }
                    is Screen.Affirmation -> AffirmationScreen(vm, snap) { screen = Screen.Today }
                    is Screen.Tools -> ToolsScreen(vm, snap) { screen = it }
                    is Screen.WorksheetPlayer -> WorksheetPlayerScreen(vm, snap, s.typeId, s.existingId) { screen = Screen.Tools }
                    is Screen.Behavioral -> BehavioralScreen(vm, snap) { screen = Screen.Tools }
                    is Screen.Mindy -> MindyScreen(vm, snap) { screen = it }
                    is Screen.Courses -> CoursesScreen(vm, snap) { screen = it }
                    is Screen.LessonDetail -> LessonScreen(vm, snap, s.kitId, s.lessonId) { screen = Screen.Courses }
                    is Screen.KnowledgeTest -> KnowledgeTestScreen(vm, snap, s.kitId) { screen = Screen.Courses }
                    is Screen.Challenges -> ChallengesScreen(vm, snap) { screen = Screen.Tools }
                    is Screen.Insights -> InsightsScreen(vm, snap) { screen = it }
                    is Screen.History -> HistoryScreen(vm, snap) { screen = Screen.Profile }
                    is Screen.Points -> PointsScreen(snap) { screen = Screen.Profile }
                    is Screen.Profile -> ProfileScreen(vm, snap, settings) { screen = it }
                }
            }
        }
    }
}

/** Quiet radio mark for single-select rows: hairline ring, pine centre when chosen. */
@Composable
private fun RadioMark(selected: Boolean) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else MindTheme.colors.textMuted
    val centre = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.5.dp.toPx()
        drawCircle(ring, radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
        if (selected) {
            drawCircle(centre, radius = size.minDimension * 0.26f)
        }
    }
}

@Composable
private fun OnboardingScreen(vm: AppViewModel, onDone: (Route, Int) -> Unit) {
    var step by remember { mutableIntStateOf(0) } // 0 welcome,1 name,2 age,3 gender,4 familiarity,5 route,6 quiz
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var familiarity by remember { mutableStateOf("") }
    var route by remember { mutableStateOf(Route.ANXIETY) }
    var routeChosen by remember { mutableStateOf(false) }
    val answers = remember { mutableStateListOf<Int>() }
    val questions = QUIZ_QUESTIONS[route].orEmpty()
    val totalSteps = 6 + questions.size
    val progressStep = when {
        step <= 5 -> step
        else -> 5 + answers.size + 1
    }
    var previousProgress by remember { mutableIntStateOf(0) }
    LaunchedEffect(progressStep) { previousProgress = progressStep }

    Page(
        // The wordmark lives only here; every other screen is titled by context.
        title = if (step == 0) "MindBuddy" else "Getting to know you",
        onBack = if (step == 0) {
            null
        } else {
            {
                when {
                    step < 6 -> step -= 1
                    answers.isNotEmpty() -> answers.removeAt(answers.lastIndex)
                    else -> step = 5
                }
            }
        },
    ) {
        if (step > 0) {
            StepProgress(
                currentStep = progressStep.coerceAtLeast(1),
                totalSteps = totalSteps,
            )
            Spacer(Modifier.height(MindSpacing.lg))
        }
        CalmCrossfade(
            targetState = progressStep,
            forward = progressStep >= previousProgress,
            label = "onboardingStep",
        ) {
            Column(Modifier.fillMaxWidth()) {
                when (step) {
                    0 -> {
                        Column(
                            Modifier.fillMaxWidth().entrance(0),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            JournalPlantIllustration(Modifier.fillMaxWidth(0.88f))
                        }
                        Spacer(Modifier.height(MindSpacing.lg))
                        Text(
                            "A steadier mind, one small step a day",
                            style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.entrance(1),
                        )
                        Spacer(Modifier.height(MindSpacing.sm))
                        Text(
                            "MindBuddy uses CBT — practical skills for anxious thoughts, low mood " +
                                "and overthinking. Everything here is free, works offline, and " +
                                "your data stays on this device.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MindTheme.colors.textSecondary,
                            modifier = Modifier.entrance(1),
                        )
                        Spacer(Modifier.height(MindSpacing.md))
                        Column(Modifier.entrance(2)) {
                            FlatRow(
                                "A personal plan",
                                "Built from a short quiz, adjusted by you",
                                icon = Icons.Filled.DateRange,
                            )
                            FlatRow(
                                "Daily practices",
                                "Mood check-ins, worksheets and affirmations",
                                icon = Icons.Filled.Edit,
                            )
                            FlatRow(
                                "Mindy, your CBT companion",
                                "Supportive chat with crisis safety built in",
                                icon = Icons.Filled.Face,
                            )
                        }
                        Spacer(Modifier.height(MindSpacing.lg))
                        PrimaryButton("Build my plan", modifier = Modifier.entrance(3)) { step = 1 }
                        Spacer(Modifier.height(MindSpacing.xs))
                        QuietTextButton(
                            "Skip for now — just look around",
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .entrance(3),
                        ) {
                            vm.act {
                                saveProfile(ProfileEntity(onboarded = true, planStartEpochDay = vm.today.toEpochDay()))
                            }
                            onDone(Route.GROWTH, 0)
                        }
                    }
                    1 -> {
                        Text("What should we call you?", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(MindSpacing.md))
                        QuietTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "First name",
                            placeholder = "Your name",
                            singleLine = true,
                        )
                        Spacer(Modifier.height(MindSpacing.xs))
                        Text(
                            "This stays on this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MindTheme.colors.textMuted,
                        )
                        Spacer(Modifier.height(MindSpacing.lg))
                        PrimaryButton("Continue", enabled = name.isNotBlank()) { step = 2 }
                    }
                    2 -> ChoiceStep(
                        "What is your age range?",
                        listOf("Under 18", "18–24", "25–34", "35–44", "45–54", "55+"),
                        age,
                    ) { age = it; step = 3 }
                    3 -> ChoiceStep(
                        "What is your gender?",
                        listOf("Female", "Male", "Non-binary", "Prefer not to say"),
                        gender,
                    ) { gender = it; step = 4 }
                    4 -> ChoiceStep(
                        "How familiar are you with CBT?",
                        listOf("I'm very familiar with it", "I've heard of it", "It's new to me"),
                        familiarity,
                    ) { familiarity = it; step = 5 }
                    5 -> {
                        Text("What brings you here?", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(MindSpacing.xs))
                        Text(
                            "Pick the closest one. You can change this later",
                            color = MindTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(MindSpacing.sm))
                        Route.entries.forEach { r ->
                            val selected = routeChosen && r == route
                            FlatRow(
                                r.title,
                                r.planName,
                                selected = selected,
                                trailingContent = { RadioMark(selected) },
                                // Named: FlatRow's last param is trailingContent,
                                // so a trailing lambda would not bind to onClick.
                                onClick = {
                                    route = r
                                    routeChosen = true
                                    answers.clear()
                                    step = 6
                                },
                            )
                        }
                    }
                    else -> {
                        val idx = answers.size
                        if (idx < questions.size) {
                            Text(
                                "Question ${idx + 1} of ${questions.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MindTheme.colors.textMuted,
                            )
                            Spacer(Modifier.height(MindSpacing.xs))
                            Text(questions[idx], style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(MindSpacing.md))
                            listOf("Never", "Sometimes", "Often", "Almost always")
                                .forEachIndexed { value, label ->
                                    FlatRow(
                                        label,
                                        trailingContent = { RadioMark(false) },
                                        onClick = {
                                        answers.add(value)
                                        if (answers.size == questions.size) {
                                            val result = scoreQuiz(route, answers)
                                            vm.act {
                                                saveProfile(
                                                    ProfileEntity(
                                                        name = name.trim(), nickname = name.trim(),
                                                        ageRange = age, gender = gender,
                                                        cbtFamiliarity = familiarity,
                                                        routeId = route.id, quizScore = result.scorePercent,
                                                        planStartEpochDay = vm.today.toEpochDay(),
                                                        onboarded = true,
                                                    ),
                                                )
                                            }
                                            onDone(route, result.scorePercent)
                                        }
                                        },
                                    )
                                }
                            Spacer(Modifier.height(MindSpacing.sm))
                            Text(
                                "Answer honestly — this is self-reflection, not a diagnosis",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceStep(title: String, options: List<String>, selected: String, onPick: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(MindSpacing.sm))
    options.forEach { option ->
        val isSelected = option == selected
        FlatRow(
            option,
            selected = isSelected,
            trailingContent = { RadioMark(isSelected) },
            onClick = { onPick(option) },
        )
    }
}

private fun formatHour(hour: Int): String {
    val hour12 = ((hour + 11) % 12) + 1
    val suffix = if (hour < 12) "am" else "pm"
    return "$hour12:00 $suffix"
}

@Composable
private fun PlanResultScreen(
    vm: AppViewModel,
    settings: Settings,
    route: Route,
    score: Int,
    onDone: () -> Unit,
) {
    val level = when {
        score < 34 -> "Mild"
        score < 67 -> "Moderate"
        else -> "High"
    }
    Page(title = "Your personal plan") {
        Text(
            route.planName,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.entrance(0),
        )
        Spacer(Modifier.height(MindSpacing.xs))
        Column(Modifier.entrance(1)) {
            if (score > 0) {
                Text(
                    "${route.title} reflection score: $score% · $level",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(MindSpacing.xs))
                Text(
                    scoreQuiz(route, listOf(score * 3 / 100)).summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MindTheme.colors.textSecondary,
                )
            } else {
                Text(
                    "A gentle starter plan. Take the quiz any time from Profile to personalise it",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MindTheme.colors.textSecondary,
                )
            }
        }
        SectionTitle("Your first week")
        Column(Modifier.entrance(2)) {
            generatePlan(route).forEach { day ->
                val isToday = day.dayOffset == 0
                FlatRow(
                    day.title,
                    "${day.focus} · ${worksheetById(day.worksheetTypeId).title}",
                    trailing = if (isToday) "Today" else null,
                    leading = {
                        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            if (isToday) {
                                // The one amber element on this screen.
                                SunMark(size = 20.dp, contentDescription = "Today")
                            } else {
                                Text(
                                    "${day.dayOffset + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MindTheme.colors.textMuted,
                                )
                            }
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(MindSpacing.md))
        FlatRow(
            "Daily reminder",
            "A gentle nudge at ${formatHour(settings.reminderHour)}, on this device only",
            showDivider = false,
            trailingContent = {
                Switch(
                    checked = settings.reminderEnabled,
                    onCheckedChange = { vm.saveSettings(settings.copy(reminderEnabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedBorderColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MindTheme.colors.textMuted,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = MindTheme.colors.hairline,
                    ),
                )
            },
        )
        HairlineDivider()
        Spacer(Modifier.height(MindSpacing.md))
        Text(
            "Everything is free — no trial, no paywall",
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
        Spacer(Modifier.height(MindSpacing.lg))
        PrimaryButton("Start today", modifier = Modifier.entrance(3)) { onDone() }
    }
}

/**
 * Kept for existing callers (worksheet mood before/after in ToolsScreens);
 * delegates to the design-system [MoodSelector] with the same contract:
 * [selected] is a 1–5 score, 0 = none, [onPick] receives 1–5.
 */
@Composable
fun MoodFaces(selected: Int, onPick: (Int) -> Unit) {
    MoodSelector(selected = selected, onPick = onPick)
}

@Composable
private fun TodayScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val today = vm.today
    val route = Route.fromId(snap.profile.routeId)
    val start = if (snap.profile.planStartEpochDay > 0) {
        LocalDate.ofEpochDay(snap.profile.planStartEpochDay)
    } else {
        today
    }
    val plan = planDayFor(route, start, today)
    val streak = snap.streak(today)
    val level = levelFor(snap.totalPoints)
    val dayNumber = (ChronoUnit.DAYS.between(start, today) + 1).coerceAtLeast(1)
    val todayMood = snap.moods.firstOrNull { it.epochDay == today.toEpochDay() }
    val firstRun = snap.moods.isEmpty() && snap.totalPoints == 0
    val tasks = snap.tasks.sortedBy { taskOrder(it.kind) }

    Page(
        title = "Today",
        subtitle = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
            modifier = Modifier.entrance(0),
        ) {
            Image(
                painterResource(R.drawable.mindpoint_coin),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                listOfNotNull(
                    if (streak > 0) "$streak-day streak" else null,
                    "${snap.totalPoints} MindPoints",
                    level.name,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textSecondary,
            )
        }
        if (firstRun) {
            Spacer(Modifier.height(MindSpacing.xs))
            Text(
                "A gentle start: check in below, then take the first step in your plan",
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textMuted,
            )
        }

        SectionTitle("How is your mind right now?")
        if (todayMood == null) {
            MoodSelector(selected = 0, modifier = Modifier.entrance(1)) { picked ->
                vm.pendingMoodScore = picked
                navigate(Screen.MoodCheckin)
            }
        } else {
            val moodLevel = MoodLevel.fromScore(todayMood.score)
            val moodLabel = moodLevel?.label
                ?: MOOD_LABELS.getOrElse(todayMood.score - 1) { "Okay" }
            val moodDetail = listOf(todayMood.tags.replace(",", ", "), todayMood.note)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            FlatRow(
                "You felt $moodLabel",
                moodDetail.ifBlank { "Tap to check in again" },
                trailing = "Again",
                leading = {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        if (moodLevel != null) {
                            MoodFaceIcon(moodLevel, size = 26.dp)
                        }
                    }
                },
                onClick = { navigate(Screen.MoodCheckin) },
            )
        }

        SectionTitle("Your plan for today", trailing = "Day $dayNumber")
        Text(
            "${plan.title} — ${plan.focus}",
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(MindSpacing.xs))
        if (tasks.isEmpty()) {
            EmptyState(
                title = "Nothing planned for today",
                message = "Your daily steps will appear here",
            )
        } else {
            Column(Modifier.entrance(2)) {
                tasks.forEach { task ->
                    FlatRow(
                        task.title,
                        task.detail.ifBlank { null },
                        done = task.done,
                        leading = { AnimatedTick(done = task.done) },
                        trailingContent = {
                            // Points while open; once done the tick says it all.
                            if (!task.done && task.points > 0) {
                                Text(
                                    "+${task.points}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MindTheme.colors.textMuted,
                                )
                            }
                        },
                        onClick = {
                        when (task.kind) {
                            "mood" -> navigate(Screen.MoodCheckin)
                            "affirmation", "tip" -> navigate(Screen.Affirmation)
                            "worksheet" -> navigate(Screen.WorksheetPlayer(plan.worksheetTypeId))
                            "mindy" -> navigate(Screen.Mindy)
                            "course" -> navigate(Screen.Courses)
                            "challenge" -> navigate(Screen.Challenges)
                            else -> vm.act { completeTask(task, today) }
                        }
                        },
                    )
                }
            }
            if (tasks.all { it.done }) {
                Spacer(Modifier.height(MindSpacing.sm))
                Text(
                    "Everything for today is done. Rest counts too",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            }
        }

        SectionTitle("Daily affirmation")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(MindRadius.control))
                .clickable(role = Role.Button) { navigate(Screen.Affirmation) }
                .padding(vertical = MindSpacing.sm)
                .entrance(3),
        ) {
            Text(
                dailyPick(AFFIRMATIONS, today),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(MindSpacing.xxs))
            Text(
                dailyPick(TIPS, today, salt = 7),
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textMuted,
            )
        }
    }
}

private fun taskOrder(kind: String): Int = when (kind) {
    "mood" -> 0; "affirmation" -> 1; "worksheet" -> 2; "mindy" -> 3
    "course" -> 4; "challenge" -> 5; "tip" -> 6; else -> 7
}

@Composable
private fun MoodCheckinScreen(vm: AppViewModel, onDone: () -> Unit) {
    val initialScore = remember {
        vm.pendingMoodScore.also { vm.pendingMoodScore = 0 }
    }
    var score by remember { mutableIntStateOf(initialScore) }
    val tags = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }
    var energy by remember { mutableIntStateOf(5) }

    Page(
        title = "Mood check-in",
        subtitle = vm.today.format(DateTimeFormatter.ofPattern("EEE d MMM")),
        onBack = onDone,
    ) {
        Text(
            "How are you, honestly?",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.entrance(0),
        )
        Spacer(Modifier.height(MindSpacing.md))
        MoodSelector(selected = score, modifier = Modifier.entrance(1)) { score = it }
        Spacer(Modifier.height(MindSpacing.md))
        HairlineDivider()

        SectionTitle("What is shaping this?")
        Column(Modifier.entrance(2)) {
            EMOTION_TAGS.chunked(4).forEachIndexed { rowIndex, rowTags ->
                if (rowIndex > 0) Spacer(Modifier.height(MindSpacing.xs))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowTags.forEach { tag ->
                        SelectChip(tag, tag in tags) {
                            if (tag in tags) tags.remove(tag) else tags.add(tag)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(MindSpacing.md))
        HairlineDivider()

        SectionTitle("Energy", trailing = "$energy of 10")
        Slider(
            value = energy.toFloat(),
            onValueChange = { energy = it.roundToInt() },
            valueRange = 0f..10f,
            steps = 9,
            colors = SliderDefaults.colors(
                // The amber thumb is this screen's one amber element.
                thumbColor = MindTheme.colors.amber,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MindTheme.colors.hairline,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Drained",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
            Text(
                "Charged",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }

        SectionTitle("Journal")
        QuietTextField(
            value = note,
            onValueChange = { note = it },
            label = "One line about today",
            placeholder = "If you like",
            minLines = 3,
        )
        Spacer(Modifier.height(MindSpacing.lg))
        PrimaryButton("Save check-in", enabled = score > 0) {
            vm.act { addMood(vm.today, score, tags.toList(), note.trim(), energy) }
            onDone()
        }
        if (score == 0) {
            Spacer(Modifier.height(MindSpacing.xs))
            Text(
                "Pick a face above to save your check-in",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AffirmationScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val today = vm.today
    val affirmationTask = snap.tasks.firstOrNull { it.kind == "affirmation" }
    val tipTask = snap.tasks.firstOrNull { it.kind == "tip" }
    Page(title = "Daily affirmation", onBack = onDone) {
        Column(
            Modifier.fillMaxWidth().entrance(0),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(MindSpacing.xxl))
            // The one amber element on this screen.
            SunMark(size = 28.dp)
            Spacer(Modifier.height(MindSpacing.lg))
            Text(
                dailyPick(AFFIRMATIONS, today),
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(MindSpacing.sm))
            Text(
                today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(MindSpacing.xxl))
        }
        Column(Modifier.entrance(1)) {
            HairlineDivider()
            Spacer(Modifier.height(MindSpacing.md))
            Text("Why this helps", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(MindSpacing.xxs))
            Text(
                "Repeating a believable, kind statement gives your mind an alternative to its " +
                    "harshest automatic thoughts. It works best when it feels mostly true — " +
                    "adjust the words until it does",
                style = MaterialTheme.typography.bodyLarge,
                color = MindTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(MindSpacing.md))
            HairlineDivider()
            Spacer(Modifier.height(MindSpacing.md))
            Text("Try it today", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(MindSpacing.xxs))
            Text(
                dailyPick(TIPS, today, salt = 7),
                style = MaterialTheme.typography.bodyLarge,
                color = MindTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(MindSpacing.md))
            HairlineDivider()
        }
        Spacer(Modifier.height(MindSpacing.lg))
        PrimaryButton(
            if (affirmationTask?.done == true) "Done for today" else "Mark as read",
            modifier = Modifier.entrance(2),
        ) {
            vm.act {
                affirmationTask?.let { completeTask(it, today) }
                tipTask?.let { completeTask(it, today) }
            }
            onDone()
        }
    }
}
