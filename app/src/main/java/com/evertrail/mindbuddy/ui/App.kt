package com.evertrail.mindbuddy.ui

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evertrail.mindbuddy.R
import com.evertrail.mindbuddy.data.AFFIRMATIONS
import com.evertrail.mindbuddy.data.MOOD_LABELS
import com.evertrail.mindbuddy.data.ProfileEntity
import com.evertrail.mindbuddy.data.QuizQuestion
import com.evertrail.mindbuddy.data.QuizQuestionType
import com.evertrail.mindbuddy.data.quizQuestionsFor
import com.evertrail.mindbuddy.data.Repository
import com.evertrail.mindbuddy.data.Settings
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.data.TaskEntity
import com.evertrail.mindbuddy.data.TIPS
import com.evertrail.mindbuddy.data.worksheetById
import com.evertrail.mindbuddy.domain.ComebackState
import com.evertrail.mindbuddy.domain.FREEZE_EARN_EVERY_ACTIVE_DAYS
import com.evertrail.mindbuddy.domain.FREEZE_MAX_HELD
import com.evertrail.mindbuddy.domain.LEVELS
import com.evertrail.mindbuddy.domain.Level
import com.evertrail.mindbuddy.domain.Points
import com.evertrail.mindbuddy.domain.REST_MAX_PER_7_DAYS
import com.evertrail.mindbuddy.domain.RetentionStatus
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.canPlanRestDay
import com.evertrail.mindbuddy.domain.dailyPick
import com.evertrail.mindbuddy.domain.generatePlan
import com.evertrail.mindbuddy.domain.levelFor
import com.evertrail.mindbuddy.domain.levelProgress
import com.evertrail.mindbuddy.domain.levelToCelebrate
import com.evertrail.mindbuddy.domain.pointsToNextLevel
import com.evertrail.mindbuddy.domain.retentionStatus
import com.evertrail.mindbuddy.domain.planDayFor
import com.evertrail.mindbuddy.domain.QuizAnswer
import com.evertrail.mindbuddy.domain.QuizScores
import com.evertrail.mindbuddy.domain.overallBand
import com.evertrail.mindbuddy.domain.quizReflectionSummary
import com.evertrail.mindbuddy.domain.scoreQuizV2
import com.evertrail.mindbuddy.domain.selfTherapyBand
import com.evertrail.mindbuddy.domain.thoughtBand
import com.evertrail.mindbuddy.domain.toggleMultiSelection
import com.evertrail.mindbuddy.notifications.Reminders
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

sealed interface Screen {
    data object Onboarding : Screen
    data class PlanResult(val route: Route, val score: Int, val scores: QuizScores? = null) : Screen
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
    // Live clock: never frozen at ViewModel creation, so midnight and
    // timezone changes cannot stamp actions with yesterday.
    val today: LocalDate get() = LocalDate.now()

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
            com.evertrail.mindbuddy.widget.MindBuddyWidget.requestUpdate(getApplication())
        }
    }

    fun saveSettings(s: Settings) {
        viewModelScope.launch {
            repo.saveSettings(s)
            if (s.reminderEnabled) Reminders.scheduleWeekly(getApplication(), s.reminderSchedule)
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
fun MindBuddyRoot(vm: AppViewModel = viewModel(), initialOpen: String? = null) {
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

    LaunchedEffect(snapshot, initialOpen) {
        if (snapshot != null && snapshot!!.profile.onboarded && initialOpen != null) {
            // Widget/shortcut tap, including while already running.
            screen = when (initialOpen) {
                "mood" -> Screen.MoodCheckin
                "mindy" -> Screen.Mindy
                else -> Screen.Today
            }
        } else if (screen == null && snapshot != null) {
            screen = if (!snapshot!!.profile.onboarded) Screen.Onboarding
            else Screen.Today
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
                SproutAvatar(size = 72.dp, breathing = true)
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
                    is Screen.Onboarding -> OnboardingScreen(vm) { route, score, scores ->
                        screen = Screen.PlanResult(route, score, scores)
                    }
                    is Screen.PlanResult -> PlanResultScreen(vm, settings, s.route, s.score, s.scores) {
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

/** Quiet radio mark for single-select rows: hairline ring, pine centre that grows in. */
@Composable
private fun RadioMark(selected: Boolean) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else MindTheme.colors.textMuted
    val centre = MaterialTheme.colorScheme.primary
    val fill by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "radioFill",
    )
    Canvas(Modifier.size(22.dp)) {
        val stroke = 1.5.dp.toPx()
        drawCircle(ring, radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
        if (fill > 0f) {
            drawCircle(centre, radius = size.minDimension * 0.26f * fill)
        }
    }
}

/**
 * Single-select option row for onboarding: icon chip, animated sage fill and
 * border when chosen, radio mark on the right. Selection is visible for a
 * beat before the flow advances (callers delay, then move on).
 */
@Composable
private fun OptionRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        targetValue = if (selected) MindTheme.colors.sageTint else Color.Transparent,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "optionFill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondary
        else MindTheme.colors.hairline,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "optionBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 1f,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "optionScale",
    )
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(MindRadius.inner))
            .background(fill)
            .border(1.dp, borderColor, RoundedCornerShape(MindRadius.inner))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .pressFeedback(interaction)
            .padding(horizontal = MindSpacing.sm, vertical = MindSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
    ) {
        if (icon != null) IconChip(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
        }
        RadioMark(selected)
    }
}

/**
 * The five mood faces, expressive: the chosen face lifts, scales up and
 * takes the sage tint; the rest stay quiet. Used on Today (compact) and in
 * the check-in (large). [selected] is a 1–5 score, 0 = none.
 */
@Composable
private fun ExpressiveMoodRow(
    selected: Int,
    modifier: Modifier = Modifier,
    faceSize: androidx.compose.ui.unit.Dp = 34.dp,
    onPick: (Int) -> Unit,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
    ) {
        MoodLevel.entries.forEach { level ->
            val isSelected = selected == level.score
            val faceColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
                label = "moodFace",
            )
            val fill by animateColorAsState(
                targetValue = if (isSelected) MindTheme.colors.sageTint else Color.Transparent,
                animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
                label = "moodFill",
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.secondary
                else Color.Transparent,
                animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
                label = "moodBorder",
            )
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.12f else 1f,
                animationSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                label = "moodScale",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onPick(level.score) },
                    )
                    .semantics { contentDescription = level.label },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .widthIn(max = 72.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(RoundedCornerShape(MindRadius.inner))
                        .background(fill)
                        .border(1.dp, borderColor, RoundedCornerShape(MindRadius.inner)),
                ) {
                    MoodFaceIcon(level, size = faceSize, color = faceColor)
                }
                Text(
                    level.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MindTheme.colors.textMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** Greeting by time of day; the garden scene behind it uses the same hour. */
private fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}

@Composable
private fun OnboardingScreen(
    vm: AppViewModel,
    onDone: (Route, Int, QuizScores?) -> Unit,
) {
    val context = LocalContext.current
    // 0 welcome, 1 name, 2 age, 3 gender, 4 familiarity, 5 route, 6 quiz
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var familiarity by remember { mutableStateOf("") }
    var route by remember { mutableStateOf(Route.ANXIETY) }
    var routeChosen by remember { mutableStateOf(false) }
    var routeAdvancing by remember { mutableStateOf(false) }
    var quizIndex by remember { mutableIntStateOf(0) }
    var quizAdvancing by remember { mutableStateOf(false) }
    // Answers stay editable: going back shows the previous selection, and
    // tapping a different option replaces it before advancing again.
    val answers = remember { mutableStateMapOf<String, Set<Int>>() }
    val questions = quizQuestionsFor(route)
    val totalSteps = 5 + questions.size
    val progressStep = when {
        step <= 5 -> step
        else -> 5 + quizIndex + 1
    }
    var previousProgress by remember { mutableIntStateOf(0) }
    LaunchedEffect(progressStep) { previousProgress = progressStep }

    fun saveProfileAndFinish(scores: QuizScores?) {
        vm.act {
            saveProfile(
                ProfileEntity(
                    name = name.trim(), nickname = name.trim(),
                    ageRange = age, gender = gender,
                    cbtFamiliarity = familiarity,
                    routeId = route.id, quizScore = scores?.overall ?: 0,
                    planStartEpochDay = vm.today.toEpochDay(),
                    onboarded = true,
                ),
            )
        }
        OnboardingPrefs.saveQuiz(context, route, scores, answers)
        onDone(route, scores?.overall ?: 0, scores)
    }

    fun finishQuiz() {
        val scores = scoreQuizV2(
            questions,
            answers.mapValues { (id, selected) -> QuizAnswer(id, selected) },
        )
        saveProfileAndFinish(if (scores.hasAnyScore) scores else null)
    }

    fun advanceQuiz() {
        if (quizIndex < questions.lastIndex) quizIndex += 1 else finishQuiz()
    }

    // Let the chosen route row show its selection for a beat, then move on.
    LaunchedEffect(routeAdvancing) {
        if (routeAdvancing) {
            delay(240)
            routeAdvancing = false
            if (step == 5) step = 6
        }
    }
    // Same beat after a single-choice / rate / yes-no answer.
    LaunchedEffect(quizAdvancing) {
        if (quizAdvancing) {
            delay(240)
            quizAdvancing = false
            if (step == 6) advanceQuiz()
        }
    }

    Page(
        // The wordmark lives only here; every other screen is titled by context.
        title = if (step == 0) "MindBuddy" else "Getting to know you",
        trailing = if (step == 0) {
            {
                Image(
                    painterResource(R.drawable.app_logo),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape),
                )
            }
        } else {
            null
        },
        onBack = if (step == 0) {
            null
        } else {
            {
                if (!quizAdvancing && !routeAdvancing) {
                    when {
                        step < 6 -> step -= 1
                        quizIndex > 0 -> quizIndex -= 1
                        else -> step = 5
                    }
                }
            }
        },
    ) {
        if (step > 0) {
            // Garden-scene header: the path fills as answers land.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(MindRadius.sheet)),
            ) {
                GardenScene(
                    modifier = Modifier.fillMaxSize(),
                    hour = LocalTime.now().hour,
                    dark = MindTheme.colors.isDark,
                    progress = progressStep.toFloat() / totalSteps.coerceAtLeast(1),
                )
            }
            Spacer(Modifier.height(MindSpacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SproutAvatar(size = 36.dp, breathing = true)
                Spacer(Modifier.width(MindSpacing.sm))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Step ${progressStep.coerceAtLeast(1)} of $totalSteps",
                        style = MaterialTheme.typography.labelMedium,
                        color = MindTheme.colors.textMuted,
                    )
                    ProgressLine(
                        progress = progressStep.toFloat() / totalSteps.coerceAtLeast(1),
                        contentDescription = "Onboarding progress",
                    )
                }
            }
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
                        // Hero scene: the journal sits in today's garden.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(248.dp)
                                .clip(RoundedCornerShape(MindRadius.sheet))
                                .entrance(0),
                        ) {
                            GardenScene(
                                modifier = Modifier.fillMaxSize(),
                                hour = LocalTime.now().hour,
                                dark = MindTheme.colors.isDark,
                                progress = 0.3f,
                            )
                            JournalPlantIllustration(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.78f),
                            )
                        }
                        Spacer(Modifier.height(MindSpacing.lg))
                        Text(
                            "A steadier mind, one small step a day",
                            style = MaterialTheme.typography.displaySmall,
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
                                leading = { IconChip(Icons.Filled.DateRange) },
                            )
                            FlatRow(
                                "Daily practices",
                                "Mood check-ins, worksheets and affirmations",
                                leading = { IconChip(Icons.Filled.Edit) },
                            )
                            FlatRow(
                                "Mindy, your CBT companion",
                                "Supportive chat with crisis safety built in",
                                leading = { IconChip(Icons.Filled.Face) },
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
                            route = Route.GROWTH
                            saveProfileAndFinish(null)
                        }
                    }
                    1 -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SproutAvatar(size = 52.dp, breathing = true)
                            Spacer(Modifier.width(MindSpacing.sm))
                            Text(
                                "What should we call you?",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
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
                        Spacer(Modifier.height(MindSpacing.xs))
                        QuietTextButton(
                            "Skip",
                            modifier = Modifier.fillMaxWidth(),
                        ) { step = 2 }
                    }
                    2 -> ChoiceStep(
                        "What is your age range?",
                        listOf("Under 18", "18–24", "25–34", "35–44", "45–54", "55+"),
                        age,
                        Icons.Filled.DateRange,
                    ) { age = it; step = 3 }
                    3 -> ChoiceStep(
                        "What is your gender?",
                        listOf("Female", "Male", "Non-binary", "Prefer not to say"),
                        gender,
                        Icons.Filled.Person,
                    ) { gender = it; step = 4 }
                    4 -> ChoiceStep(
                        // Proven qg6 options.
                        "How familiar are you with CBT?",
                        listOf(
                            "I'm very familiar with it", "I know some basics",
                            "I've heard of it", "Never heard of it",
                        ),
                        familiarity,
                        Icons.Filled.Edit,
                    ) { familiarity = it; step = 5 }
                    5 -> {
                        Text(
                            "What brings you here?",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Spacer(Modifier.height(MindSpacing.xs))
                        Text(
                            "Pick the closest one. You can change this later",
                            color = MindTheme.colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(MindSpacing.md))
                        Route.entries.forEachIndexed { index, r ->
                            if (index > 0) Spacer(Modifier.height(MindSpacing.xs))
                            val selected = routeChosen && r == route
                            OptionRow(
                                title = r.title,
                                subtitle = r.planName,
                                icon = routeIcon(r),
                                selected = selected,
                                modifier = Modifier.entrance(index),
                            ) {
                                if (!routeAdvancing) {
                                    if (r != route) {
                                        answers.clear()
                                        quizIndex = 0
                                    }
                                    route = r
                                    routeChosen = true
                                    routeAdvancing = true
                                }
                            }
                        }
                        Spacer(Modifier.height(MindSpacing.md))
                        QuietTextButton(
                            "Skip the quiz — start with a gentle plan",
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            route = Route.GROWTH
                            saveProfileAndFinish(null)
                        }
                    }
                    else -> {
                        val question = questions.getOrNull(quizIndex)
                        if (question != null) {
                            QuizQuestionStep(
                                question = question,
                                index = quizIndex,
                                total = questions.size,
                                selected = answers[question.id].orEmpty(),
                                onSelect = { optionIndex ->
                                    if (!quizAdvancing) {
                                        when (question.type) {
                                            QuizQuestionType.MULTI -> answers[question.id] =
                                                toggleMultiSelection(
                                                    question,
                                                    answers[question.id].orEmpty(),
                                                    optionIndex,
                                                )
                                            else -> {
                                                answers[question.id] = setOf(optionIndex)
                                                quizAdvancing = true
                                            }
                                        }
                                    }
                                },
                                onContinue = { advanceQuiz() },
                                onSkipRemaining = { finishQuiz() },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * One quiz question per screen. Single-choice, rate and yes-no advance on
 * tap (after a beat so the selection registers); checkbox multi waits for
 * Continue, with "None of these" disabling the rest. Large tap targets,
 * calm entrances, honest self-check framing.
 */
@Composable
private fun QuizQuestionStep(
    question: QuizQuestion,
    index: Int,
    total: Int,
    selected: Set<Int>,
    onSelect: (Int) -> Unit,
    onContinue: () -> Unit,
    onSkipRemaining: () -> Unit,
) {
    Text(
        "Question ${index + 1} of $total",
        style = MaterialTheme.typography.labelMedium,
        color = MindTheme.colors.textMuted,
    )
    Spacer(Modifier.height(MindSpacing.xs))
    Text(
        question.prompt,
        style = MaterialTheme.typography.headlineMedium,
    )
    if (question.helper != null) {
        Spacer(Modifier.height(MindSpacing.xs))
        Text(
            question.helper,
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )
    }
    Spacer(Modifier.height(MindSpacing.md))
    question.options.forEachIndexed { optionIndex, option ->
        if (optionIndex > 0) Spacer(Modifier.height(MindSpacing.xs))
        val isSelected = optionIndex in selected
        if (question.type == QuizQuestionType.MULTI) {
            CheckRow(
                title = option.label,
                selected = isSelected,
                modifier = Modifier.entrance(optionIndex),
            ) { onSelect(optionIndex) }
        } else {
            OptionRow(
                title = option.label,
                selected = isSelected,
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .entrance(optionIndex),
            ) { onSelect(optionIndex) }
        }
    }
    if (question.type == QuizQuestionType.MULTI) {
        Spacer(Modifier.height(MindSpacing.lg))
        PrimaryButton(
            if (index == total - 1) "See my reflection" else "Continue",
            enabled = selected.isNotEmpty(),
        ) { onContinue() }
    }
    Spacer(Modifier.height(MindSpacing.sm))
    Text(
        "Answer honestly — this is self-reflection, not a diagnosis. " +
            "You can go back and change any answer.",
        style = MaterialTheme.typography.bodySmall,
        color = MindTheme.colors.textMuted,
    )
    Spacer(Modifier.height(MindSpacing.xs))
    QuietTextButton(
        "Skip the remaining questions",
        modifier = Modifier.fillMaxWidth(),
    ) { onSkipRemaining() }
}

/** Checkbox row for multi-select quiz questions: square mark, sage fill. */
@Composable
private fun CheckRow(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        targetValue = if (selected) MindTheme.colors.sageTint else Color.Transparent,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "checkFill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondary
        else MindTheme.colors.hairline,
        animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
        label = "checkBorder",
    )
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(MindRadius.inner))
            .background(fill)
            .border(1.dp, borderColor, RoundedCornerShape(MindRadius.inner))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .pressFeedback(interaction)
            .padding(horizontal = MindSpacing.sm, vertical = MindSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                )
                .border(
                    1.5.dp,
                    if (selected) MaterialTheme.colorScheme.primary
                    else MindTheme.colors.textMuted,
                    RoundedCornerShape(6.dp),
                ),
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Onboarding-only persistence that has no home in Settings/Profile yet
 * (Lane A owns those). Coordinator: migrate these keys into the settings
 * DataStore and wire per-weekday scheduling + the first-Today highlight.
 *
 * - [KEY_FIRST_TODAY]: set when onboarding finishes; Today should highlight
 *   one primary action (the mood check-in) while it is present and clear it
 *   after the first mood/task completion.
 * - Anchor keys: cue label, custom cue text, reminder minute, and
 *   Mon-first weekday indices (Mon=0 … Sun=6, as in the original) as CSV.
 *   The hour + enabled flag already persist via Settings; the current
 *   scheduler only honours a daily hour.
 */
private object OnboardingPrefs {
    const val FILE = "onboarding"
    const val KEY_QUIZ_ROUTE = "quiz_route"
    const val KEY_QUIZ_OVERALL = "quiz_overall"
    const val KEY_QUIZ_SELF_THERAPY = "quiz_self_therapy"
    const val KEY_QUIZ_THOUGHT_MANAGEMENT = "quiz_thought_management"
    const val KEY_QUIZ_ANSWERS = "quiz_answers"
    const val KEY_ANCHOR_CUE = "anchor_cue"
    const val KEY_ANCHOR_CUSTOM = "anchor_custom"
    const val KEY_REMINDER_MINUTE = "reminder_minute"
    const val KEY_REMINDER_DAYS = "reminder_days"
    const val KEY_FIRST_TODAY = "first_today_primary_action"

    fun saveQuiz(
        context: Context,
        route: Route,
        scores: QuizScores?,
        answers: Map<String, Set<Int>>,
    ) {
        val editor = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
        editor.putString(KEY_QUIZ_ROUTE, route.id)
        if (scores?.overall != null) editor.putInt(KEY_QUIZ_OVERALL, scores.overall)
        if (scores?.selfTherapy != null) {
            editor.putInt(KEY_QUIZ_SELF_THERAPY, scores.selfTherapy)
        }
        if (scores?.thoughtManagement != null) {
            editor.putInt(KEY_QUIZ_THOUGHT_MANAGEMENT, scores.thoughtManagement)
        }
        editor.putString(
            KEY_QUIZ_ANSWERS,
            answers.entries.joinToString(";") { (id, selected) ->
                "$id=${selected.sorted().joinToString(",")}"
            },
        )
        editor.apply()
    }

    fun saveAnchor(
        context: Context,
        cue: String,
        customCue: String,
        minute: Int,
        daysMonFirst: List<Int>,
    ) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(KEY_ANCHOR_CUE, cue)
            .putString(KEY_ANCHOR_CUSTOM, customCue)
            .putInt(KEY_REMINDER_MINUTE, minute)
            .putString(KEY_REMINDER_DAYS, daysMonFirst.joinToString(","))
            .apply()
    }

    fun markFirstToday(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(KEY_FIRST_TODAY, "mood_checkin")
            .apply()
    }
}

/** Decorative chip icon per route; the words carry the meaning. */
private fun routeIcon(route: Route): ImageVector = when (route) {
    Route.ANXIETY -> Icons.Filled.Notifications
    Route.DEPRESSION -> Icons.Filled.Face
    Route.OVERTHINKING -> Icons.Filled.Refresh
    Route.PROCRASTINATION -> Icons.Filled.PlayArrow
    Route.ADHD -> Icons.Filled.Build
    Route.GROWTH -> Icons.Filled.Star
}

@Composable
private fun ChoiceStep(
    title: String,
    options: List<String>,
    selected: String,
    icon: ImageVector,
    onPick: (String) -> Unit,
) {
    var pending by remember(title) { mutableStateOf<String?>(null) }
    LaunchedEffect(pending) {
        val picked = pending ?: return@LaunchedEffect
        delay(240)
        onPick(picked)
    }
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(MindSpacing.md))
    options.forEachIndexed { index, option ->
        if (index > 0) Spacer(Modifier.height(MindSpacing.xs))
        OptionRow(
            title = option,
            icon = icon,
            selected = (pending ?: selected) == option,
            modifier = Modifier.entrance(index),
        ) {
            if (pending == null) pending = option
        }
    }
}

private fun formatTime(hour: Int, minute: Int): String {
    val hour12 = ((hour + 11) % 12) + 1
    val suffix = if (hour < 12) "am" else "pm"
    return if (minute == 0) "$hour12:00 $suffix"
    else "$hour12:${minute.toString().padStart(2, '0')} $suffix"
}

/**
 * Semicircular score gauge: hairline track, pine (or the screen's one amber)
 * fill sweeping in calmly, band ticks at 40/70. Static under reduced motion
 * via [rememberAnimatedProgress]. The number is a reflection score, and the
 * band label always travels with it — never colour alone.
 */
@Composable
private fun ScoreGauge(
    score: Int,
    label: String,
    bandLabel: String,
    modifier: Modifier = Modifier,
    amber: Boolean = false,
    large: Boolean = false,
) {
    val animated = rememberAnimatedProgress(score / 100f)
    val track = MindTheme.colors.hairline
    val fill = if (amber) MindTheme.colors.amber else MaterialTheme.colorScheme.primary
    val tick = MindTheme.colors.textMuted
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.semantics {
            contentDescription = "$label: $score out of 100, $bandLabel"
        },
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(if (large) 104.dp else 72.dp),
            ) {
                val stroke = (if (large) 10.dp else 7.dp).toPx()
                val radius = (size.width / 2f - stroke).coerceAtMost(size.height - stroke)
                val topLeft = Offset(size.width / 2f - radius, size.height - radius - stroke / 2f)
                val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
                drawArc(
                    color = track, startAngle = 180f, sweepAngle = 180f,
                    useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                if (animated > 0f) {
                    drawArc(
                        color = fill, startAngle = 180f, sweepAngle = 180f * animated,
                        useCenter = false, topLeft = topLeft, size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                // Band boundaries at 40 and 70.
                listOf(0.4f, 0.7f).forEach { fraction ->
                    val angle = Math.toRadians(180.0 + 180.0 * fraction)
                    val centre = Offset(size.width / 2f, size.height - stroke / 2f)
                    val inner = radius - stroke * 0.9f
                    val outer = radius + stroke * 0.9f
                    drawLine(
                        tick,
                        Offset(
                            centre.x + (inner * cos(angle)).toFloat(),
                            centre.y + (inner * sin(angle)).toFloat(),
                        ),
                        Offset(
                            centre.x + (outer * cos(angle)).toFloat(),
                            centre.y + (outer * sin(angle)).toFloat(),
                        ),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CountUpText(
                    value = score,
                    style = if (large) MaterialTheme.typography.displaySmall
                    else MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier,
                )
                Text(
                    "out of 100",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            bandLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** Honest promise: what the plan will and won't do. No paywall, no teaser. */
@Composable
private fun PromiseSection() {
    SectionTitle("Our promise", mark = SectionMark.Sun)
    Spacer(Modifier.height(MindSpacing.xs))
    Text(
        "Everything in MindBuddy is free — no trial, no paywall, nothing held back.",
        style = MaterialTheme.typography.bodyMedium,
        color = MindTheme.colors.textSecondary,
    )
    Spacer(Modifier.height(MindSpacing.sm))
    val willDo = listOf(
        "Give you one small, clear step a day" to
            "Short CBT practices that fit around real life",
        "Adapt as you go" to
            "Your mood check-ins and worksheets shape what comes next",
        "Stay private and offline" to
            "Your answers and journal never leave this device",
    )
    willDo.forEach { (title, subtitle) ->
        FlatRow(
            title, subtitle,
            leading = { IconChip(Icons.Filled.Check) },
        )
    }
    val wontDo = listOf(
        "Diagnose you" to
            "Scores here are self-reflection, not a clinical assessment",
        "Replace a therapist or doctor" to
            "If things feel heavy, please reach out to a professional too",
        "Promise a cure or a timeline" to
            "Change is usually gradual; we'll show your progress honestly",
    )
    wontDo.forEach { (title, subtitle) ->
        FlatRow(
            title, subtitle,
            leading = { IconChip(Icons.Filled.Close) },
        )
    }
}

@Composable
private fun PlanResultScreen(
    vm: AppViewModel,
    settings: Settings,
    route: Route,
    score: Int,
    scores: QuizScores?,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    // Phase 0: result + promise + 7-day preview. Phase 1: anchor ending.
    var phase by remember { mutableIntStateOf(0) }
    val week = generatePlan(route)

    fun finish() {
        OnboardingPrefs.markFirstToday(context)
        onDone()
    }

    Page(
        title = if (phase == 0) "Your personal plan" else "Anchor your practice",
        onBack = if (phase == 1) ({ phase = 0 }) else null,
    ) {
        CalmCrossfade(targetState = phase, forward = phase == 1, label = "planPhase") { p ->
            Column(Modifier.fillMaxWidth()) {
                if (p == 1) {
                    AnchorStep(vm, settings, onSaved = { finish() }, onSkip = { finish() })
                } else {
                    // The week ahead as a garden at day one: mostly still to grow.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .clip(RoundedCornerShape(MindRadius.sheet))
                            .entrance(0),
                    ) {
                        GardenScene(
                            modifier = Modifier.fillMaxSize(),
                            hour = LocalTime.now().hour,
                            dark = MindTheme.colors.isDark,
                            progress = 1f / week.size.coerceAtLeast(1),
                        )
                    }
                    Spacer(Modifier.height(MindSpacing.lg))
                    Text(
                        route.planName,
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.entrance(1),
                    )
                    Spacer(Modifier.height(MindSpacing.md))
                    if (scores != null && scores.hasAnyScore) {
                        Column(Modifier.entrance(2)) {
                            val overall = scores.overall
                            if (overall != null) {
                                ScoreGauge(
                                    score = overall,
                                    label = "Overall reflection",
                                    bandLabel = overallBand(overall).label,
                                    amber = true,
                                    large = true,
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .align(Alignment.CenterHorizontally),
                                )
                            }
                            val thought = scores.thoughtManagement
                            val selfTherapy = scores.selfTherapy
                            if (thought != null || selfTherapy != null) {
                                Spacer(Modifier.height(MindSpacing.md))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(MindSpacing.md),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (thought != null) {
                                        ScoreGauge(
                                            score = thought,
                                            label = "Thought management",
                                            bandLabel = thoughtBand(thought).label,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (selfTherapy != null) {
                                        ScoreGauge(
                                            score = selfTherapy,
                                            label = "Self-therapy readiness",
                                            bandLabel = selfTherapyBand(selfTherapy).label,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(MindSpacing.md))
                            Text(
                                quizReflectionSummary(route, scores),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MindTheme.colors.textSecondary,
                            )
                            Spacer(Modifier.height(MindSpacing.xs))
                            Text(
                                "Based on ${scores.answeredCount} of ${scores.totalCount} answers. " +
                                    "This is a self-check to shape your plan — not a diagnosis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textMuted,
                            )
                        }
                    } else {
                        Text(
                            if (score > 0) {
                                "Your reflection score was $score out of 100 " +
                                    "(${overallBand(score).label.lowercase()}). " +
                                    "This is a self-check to shape your plan — not a diagnosis."
                            } else {
                                "A gentle starter plan. You can take the quiz any time to personalise it further."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MindTheme.colors.textSecondary,
                            modifier = Modifier.entrance(2),
                        )
                    }

                    PromiseSection()

                    SectionTitle("Your first week")
                    PathNodes(
                        total = week.size,
                        done = 1,
                        modifier = Modifier.fillMaxWidth().height(28.dp).entrance(3),
                    )
                    Spacer(Modifier.height(MindSpacing.sm))
                    Column(Modifier.entrance(3)) {
                        week.forEachIndexed { index, day ->
                            val isToday = day.dayOffset == 0
                            Row(Modifier.height(IntrinsicSize.Min)) {
                                // Journey rail: amber sun on today, quiet numbered nodes ahead.
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(36.dp).fillMaxHeight(),
                                ) {
                                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                        if (isToday) {
                                            SunMark(size = 24.dp, breathing = true)
                                        } else {
                                            Box(
                                                Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        1.dp,
                                                        MindTheme.colors.hairline,
                                                        CircleShape,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    "${day.dayOffset + 1}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MindTheme.colors.textMuted,
                                                )
                                            }
                                        }
                                    }
                                    if (index < week.lastIndex) {
                                        Box(
                                            Modifier
                                                .width(2.dp)
                                                .weight(1f)
                                                .background(MindTheme.colors.hairline),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(MindSpacing.sm))
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .padding(bottom = MindSpacing.md),
                                ) {
                                    Text(
                                        if (isToday) "${day.title} · today" else day.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isToday) MaterialTheme.colorScheme.onSurface
                                        else MindTheme.colors.textSecondary,
                                    )
                                    Text(
                                        "${day.focus} · ${worksheetById(day.worksheetTypeId).title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MindTheme.colors.textMuted,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(MindSpacing.md))
                    PrimaryButton("Set my daily anchor", modifier = Modifier.entrance(4)) {
                        phase = 1
                    }
                    Spacer(Modifier.height(MindSpacing.xs))
                    QuietTextButton(
                        "Skip for now — start today",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .entrance(4),
                    ) { finish() }
                }
            }
        }
    }
}

/** Anchor cue with a sensible suggested time; custom cue keeps the chosen time. */
private data class AnchorCue(val label: String, val hour: Int, val minute: Int)

private val ANCHOR_CUES = listOf(
    AnchorCue("Waking up", 7, 30),
    AnchorCue("After breakfast", 8, 30),
    AnchorCue("On my commute", 8, 0),
    AnchorCue("After lunch", 13, 0),
    AnchorCue("In the evening", 19, 0),
    AnchorCue("Before bed", 21, 30),
)

private val WEEKDAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/**
 * Ending anchor step: "After what?" cue, time, Mon-first weekdays, and the
 * notification ask in context with a graceful decline. Hour + enabled persist
 * through the existing Settings API; cue/minute/weekdays persist via
 * [OnboardingPrefs] until the settings store grows those fields.
 */
@Composable
private fun AnchorStep(
    vm: AppViewModel,
    settings: Settings,
    onSaved: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    var cue by remember { mutableStateOf(ANCHOR_CUES[1]) }
    var customSelected by remember { mutableStateOf(false) }
    var customCue by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(cue.hour) }
    var minute by remember { mutableIntStateOf(cue.minute) }
    // Mon-first, weekdays on by default.
    val days = remember {
        mutableStateListOf(true, true, true, true, true, false, false)
    }
    var permissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionAsked by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted
        permissionAsked = true
    }

    fun save(withReminder: Boolean) {
        OnboardingPrefs.saveAnchor(
            context = context,
            cue = if (customSelected) "custom" else cue.label,
            customCue = customCue.trim(),
            minute = minute,
            daysMonFirst = days.indices.filter { days[it] },
        )
        vm.saveSettings(
            settings.copy(
                reminderEnabled = withReminder && permissionGranted,
                reminderHour = hour,
                reminderMinute = minute,
                reminderDays = days.indices.filter { days[it] }.toSet(),
            ),
        )
        onSaved()
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(MindRadius.sheet))
            .entrance(0),
    ) {
        GardenScene(
            modifier = Modifier.fillMaxSize(),
            hour = hour,
            dark = MindTheme.colors.isDark,
            progress = 0.85f,
        )
    }
    Spacer(Modifier.height(MindSpacing.lg))
    Text(
        "After what?",
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.entrance(1),
    )
    Spacer(Modifier.height(MindSpacing.xs))
    Text(
        "Practices stick when they hang on something you already do. " +
            "Pick your anchor — you can change it any time.",
        style = MaterialTheme.typography.bodyMedium,
        color = MindTheme.colors.textSecondary,
        modifier = Modifier.entrance(1),
    )
    Spacer(Modifier.height(MindSpacing.md))
    Column(Modifier.entrance(2)) {
        ANCHOR_CUES.forEachIndexed { index, option ->
            if (index > 0) Spacer(Modifier.height(MindSpacing.xs))
            OptionRow(
                title = option.label,
                subtitle = "Around ${formatTime(option.hour, option.minute)}",
                selected = !customSelected && cue == option,
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                cue = option
                customSelected = false
                hour = option.hour
                minute = option.minute
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        OptionRow(
            title = "Something else",
            subtitle = "Name your own moment",
            selected = customSelected,
            modifier = Modifier.heightIn(min = 56.dp),
        ) { customSelected = true }
        if (customSelected) {
            Spacer(Modifier.height(MindSpacing.sm))
            QuietTextField(
                value = customCue,
                onValueChange = { customCue = it },
                label = "After…",
                placeholder = "e.g. walking the dog",
                singleLine = true,
            )
        }
    }

    SectionTitle("What time?")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
        modifier = Modifier.entrance(3),
    ) {
        TimeStepper(
            label = "Hour",
            value = ((hour + 11) % 12) + 1,
            onDecrement = { hour = (hour + 23) % 24 },
            onIncrement = { hour = (hour + 1) % 24 },
            modifier = Modifier.weight(1f),
        )
        Text(":", style = MaterialTheme.typography.headlineMedium)
        TimeStepper(
            label = "Minutes",
            value = minute,
            onDecrement = { minute = (minute + 45) % 60 },
            onIncrement = { minute = (minute + 15) % 60 },
            modifier = Modifier.weight(1f),
        )
        SelectChip(if (hour < 12) "am" else "pm", selected = true) {
            hour = (hour + 12) % 24
        }
    }
    Spacer(Modifier.height(MindSpacing.xs))
    Text(
        "Your anchor: ${if (customSelected) customCue.ifBlank { "your moment" } else cue.label.lowercase()} · ${formatTime(hour, minute)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MindTheme.colors.textSecondary,
    )

    SectionTitle("Which days?")
    Column(Modifier.entrance(4)) {
        WEEKDAY_LABELS.chunked(4).forEachIndexed { rowIndex, rowLabels ->
            if (rowIndex > 0) Spacer(Modifier.height(MindSpacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs)) {
                rowLabels.forEachIndexed { columnIndex, label ->
                    val dayIndex = rowIndex * 4 + columnIndex
                    SelectChip(
                        label = label,
                        selected = days[dayIndex],
                        modifier = Modifier.weight(1f),
                    ) { days[dayIndex] = !days[dayIndex] }
                }
                // Keep chip widths even on the short second row.
                repeat(4 - rowLabels.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs)) {
            QuietTextButton("Weekdays") {
                for (i in days.indices) days[i] = i < 5
            }
            QuietTextButton("Every day") {
                for (i in days.indices) days[i] = true
            }
        }
        if (days.none { it }) {
            Text(
                "Pick at least one day, or skip the reminder below.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }
    }

    SectionTitle("A gentle nudge?")
    Column(Modifier.entrance(5)) {
        Text(
            "One quiet notification at your anchor time, on this device only — " +
                "never ads, never more than once a day. You can turn it off in Profile.",
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(MindSpacing.sm))
        when {
            permissionGranted -> FlatRow(
                "Notifications are on",
                "We'll nudge you at ${formatTime(hour, minute)}",
                showDivider = false,
                leading = { IconChip(Icons.Filled.Notifications) },
            )
            permissionAsked -> Text(
                "No problem — your anchor still works without a nudge, " +
                    "and you can allow notifications later in Profile.",
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textSecondary,
            )
            else -> QuietButton("Allow notifications") {
                if (Build.VERSION.SDK_INT >= 33) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    permissionGranted = true
                }
            }
        }
    }

    Spacer(Modifier.height(MindSpacing.lg))
    PrimaryButton(
        if (permissionGranted) "Save my anchor and reminder" else "Save my anchor",
        enabled = days.any { it } && (!customSelected || customCue.isNotBlank()),
        modifier = Modifier.entrance(6),
    ) { save(withReminder = true) }
    Spacer(Modifier.height(MindSpacing.xs))
    QuietTextButton(
        "No reminder — just save my anchor",
        modifier = Modifier
            .fillMaxWidth()
            .entrance(6),
    ) { save(withReminder = false) }
    QuietTextButton(
        "Skip for now",
        modifier = Modifier
            .fillMaxWidth()
            .entrance(6),
    ) { onSkip() }
}

/** Big-target − / value / + stepper for the anchor time. */
@Composable
private fun TimeStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
        ) {
            StepperButton("−", "Decrease $label", onDecrement)
            Text(
                value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.widthIn(min = 44.dp),
                textAlign = TextAlign.Center,
            )
            StepperButton("+", "Increase $label", onIncrement)
        }
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
    }
}

@Composable
private fun StepperButton(symbol: String, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(1.dp, MindTheme.colors.hairline, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .pressFeedback(interaction)
            .semantics { contentDescription = description },
    ) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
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

/**
 * Today (UI3 Lane C retention composition): living garden hero with
 * streak / MindPoints / next-level progress, a shame-free comeback card
 * when yesterday was missed or frozen, ONE highlighted primary action
 * (mood check-in, else the plan task), the 60-second bad-day version,
 * then optional sections in the proven order — mood, knowledge tests,
 * courses, daily tip, affirmation — plus the remaining plan path and
 * the streak-freeze / planned-rest card. Everything else stays quiet
 * so the one action reads instantly.
 */
@Composable
private fun TodayScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val today = vm.today
    val hour = LocalTime.now().hour
    val route = Route.fromId(snap.profile.routeId)
    val start = if (snap.profile.planStartEpochDay > 0) {
        LocalDate.ofEpochDay(snap.profile.planStartEpochDay)
    } else {
        today
    }
    val plan = planDayFor(route, start, today)
    val retention = snap.retention ?: retentionStatus(snap.activeDays, snap.restDays, today)
    val streak = retention.streak
    val level = levelFor(snap.totalPoints)
    val nextLevel = LEVELS.firstOrNull { it.threshold > snap.totalPoints }
    val toNext = pointsToNextLevel(snap.totalPoints)
    val dayNumber = (ChronoUnit.DAYS.between(start, today) + 1).coerceAtLeast(1)
    val todayMood = snap.moods.firstOrNull { it.epochDay == today.toEpochDay() }
    val firstRun = snap.moods.isEmpty() && snap.totalPoints == 0
    val tasks = snap.orderedTasks
    val doneCount = tasks.count { it.done }
    val firstName = snap.profile.nickname.ifBlank { snap.profile.name }
        .trim().substringBefore(' ')

    // The one primary action: mood first, then the plan worksheet, then
    // whatever step is next. Null when the day is fully tended.
    // Primary: mood, then plan worksheet, then first undone in proven
    // order — but 0-point content (affirmation/tip) never outranks
    // practice. A planned rest day suppresses the primary entirely.
    val primaryTask = if (retention.todayIsRest && !retention.todayActive) {
        null
    } else when {
        todayMood == null -> tasks.firstOrNull { it.kind == "mood" && !it.done }
            ?: tasks.firstOrNull { !it.done && it.kind !in setOf("affirmation", "tip") }
        else -> tasks.firstOrNull { it.kind == "worksheet" && !it.done }
            ?: tasks.firstOrNull { !it.done && it.kind !in setOf("affirmation", "tip") }
            ?: tasks.firstOrNull { !it.done }
    }
    // Affirmation/tip/course/test render in their own sections below;
    // excluding them here stops the same item appearing twice.
    val remainingTasks = tasks.filter {
        it.id != primaryTask?.id &&
            it.kind !in setOf("affirmation", "tip", "course", "knowledge_test")
    }

    fun openTask(task: TaskEntity) {
        when (task.kind) {
            "mood" -> navigate(Screen.MoodCheckin)
            "affirmation", "tip" -> navigate(Screen.Affirmation)
            "worksheet" -> navigate(Screen.WorksheetPlayer(plan.worksheetTypeId))
            "mindy" -> navigate(Screen.Mindy)
            "course" -> navigate(Screen.Courses)
            "challenge" -> navigate(Screen.Challenges)
            else -> vm.act { completeTask(task, today) }
        }
    }

    // Leaf burst when a task newly completes — including returning here
    // after finishing one on another screen. Not on first composition.
    var burstTrigger by remember { mutableIntStateOf(0) }
    var knownDone by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(tasks) {
        val doneNow = tasks.filter { it.done }.map { it.id }.toSet()
        val before = knownDone
        if (before != null && doneNow.any { it !in before }) burstTrigger += 1
        knownDone = doneNow
    }

    // Level-up moment: shown once per level. The celebrated threshold is
    // stored the moment the overlay appears, so it never repeats — even
    // if the app is closed with the overlay still up.
    var celebrateLevel by remember { mutableStateOf<Level?>(null) }
    var celebrationDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(snap.totalPoints, snap.celebratedLevelThreshold) {
        if (!celebrationDismissed && celebrateLevel == null) {
            val crossed = levelToCelebrate(snap.totalPoints, snap.celebratedLevelThreshold)
            if (crossed != null) {
                celebrateLevel = crossed
                vm.act { markLevelCelebrated(crossed.threshold) }
            }
        }
    }

    var showBadDay by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Living hero: today's garden at this hour, growing with the plan.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(304.dp),
            ) {
                GardenScene(
                    modifier = Modifier.fillMaxSize(),
                    hour = hour,
                    dark = MindTheme.colors.isDark,
                    progress = if (tasks.isEmpty()) 0f
                    else doneCount.toFloat() / tasks.size.toFloat(),
                )
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = MindSpacing.pageMargin)
                        .padding(top = MindSpacing.md, bottom = MindSpacing.md),
                ) {
                    Text(
                        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                        modifier = Modifier.entrance(0),
                    )
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Text(
                        if (firstName.isBlank()) greetingFor(hour)
                        else "${greetingFor(hour)}, $firstName",
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier.entrance(0),
                    )
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Text(
                        "Day $dayNumber · ${plan.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                        modifier = Modifier.entrance(1),
                    )
                    Spacer(Modifier.weight(1f))
                    // Streak, points and next level: progress you can see
                    // without opening another screen.
                    Column(Modifier.entrance(1)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                        ) {
                            Image(
                                painterResource(R.drawable.mindpoint_coin),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            CountUpText(
                                value = snap.totalPoints,
                                style = MaterialTheme.typography.titleMedium,
                                color = MindTheme.colors.textPrimary,
                                modifier = Modifier,
                            )
                            Text(
                                listOfNotNull(
                                    "MindPoints",
                                    if (streak > 0) "$streak-day streak" else null,
                                    level.name,
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MindTheme.colors.textSecondary,
                            )
                        }
                        if (nextLevel != null && toNext != null) {
                            Spacer(Modifier.height(MindSpacing.xs))
                            ProgressLine(
                                progress = levelProgress(snap.totalPoints),
                                showAmberDot = false,
                                contentDescription = "$toNext MindPoints to ${nextLevel.name}",
                            )
                            Spacer(Modifier.height(MindSpacing.xxs))
                            Text(
                                "$toNext MindPoints to ${nextLevel.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MindTheme.colors.textSecondary,
                            )
                        }
                    }
                }
            }

            Column(Modifier.padding(horizontal = MindSpacing.pageMargin)) {
                if (firstRun) {
                    Spacer(Modifier.height(MindSpacing.md))
                    Text(
                        "A gentle start: one check-in below is a whole day tended",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textMuted,
                    )
                }

                // Comeback first: a returning user hears "welcome back",
                // never a scolding, before any ask.
                ComebackCard(retention.comeback, streak) { showBadDay = true }

                // ---- The one primary action
                SectionTitle(
                    when {
                        primaryTask == null -> "Today is tended"
                        todayMood == null -> "One thing for today"
                        else -> "Your plan for today"
                    },
                    trailing = "Day $dayNumber",
                    mark = SectionMark.Sun,
                )
                Box {
                    Column(Modifier.entrance(2)) {
                        when {
                            primaryTask == null -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                            ) {
                                SproutAvatar(size = 48.dp, breathing = true)
                                Text(
                                    "Everything for today is done. Rest counts too",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MindTheme.colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            todayMood == null && primaryTask.kind == "mood" -> PrimaryMoodCard(
                                points = Points.MOOD,
                            ) { picked ->
                                vm.pendingMoodScore = picked
                                navigate(Screen.MoodCheckin)
                            }
                            else -> PrimaryTaskCard(
                                task = primaryTask,
                                planFocus = plan.focus,
                            ) { openTask(primaryTask) }
                        }
                        if (tasks.isNotEmpty()) {
                            Spacer(Modifier.height(MindSpacing.sm))
                            PathNodes(
                                total = tasks.size,
                                done = doneCount,
                                modifier = Modifier.fillMaxWidth().height(28.dp),
                            )
                        }
                    }
                    LeafBurst(
                        trigger = burstTrigger,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                // Bad-day door: always visible, never framed as lesser.
                if (!retention.todayCovered || todayMood == null) {
                    Spacer(Modifier.height(MindSpacing.md))
                    QuietButton("Rough day? The 60-second version counts fully") {
                        showBadDay = true
                    }
                }

                // Remaining plan steps, explicitly optional.
                if (remainingTasks.isNotEmpty()) {
                    SectionTitle("Then, only if you have energy")
                    Column(Modifier.entrance(3)) {
                        remainingTasks.forEachIndexed { index, task ->
                            TaskPathRow(
                                task = task,
                                isNext = false,
                                showDivider = index < remainingTasks.lastIndex,
                            ) { openTask(task) }
                        }
                    }
                }

                // ---- Optional sections, proven order:
                // mood → knowledge tests → courses → tips → affirmations.
                if (todayMood != null) {
                    SectionTitle("How is your mind right now?")
                    MoodStatusRow(todayMood.score, todayMood.tags, todayMood.note) {
                        navigate(Screen.MoodCheckin)
                    }
                }

                SectionTitle("Learn a little")
                FlatRow(
                    title = "Knowledge test",
                    subtitle = "Check what stuck from your kit",
                    icon = Icons.Filled.CheckCircle,
                    trailing = "+${Points.KNOWLEDGE_TEST}",
                    chevron = true,
                    onClick = { navigate(Screen.Courses) },
                )
                FlatRow(
                    title = "Wellness kit lessons",
                    subtitle = "Short lessons from your plan",
                    icon = Icons.Filled.PlayArrow,
                    trailing = "+${Points.COURSE_LESSON}",
                    chevron = true,
                    showDivider = false,
                    onClick = { navigate(Screen.Courses) },
                )

                SectionTitle("Daily tip")
                Text(
                    dailyPick(TIPS, today, salt = 7),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MindTheme.colors.textSecondary,
                )

                SectionTitle("Daily affirmation")
                // Calm scene card: breathing sun, the words, hills along the foot.
                val affirmationInteraction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(MindRadius.card))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            1.dp,
                            MindTheme.colors.hairline,
                            RoundedCornerShape(MindRadius.card),
                        )
                        .clickable(
                            interactionSource = affirmationInteraction,
                            indication = null,
                            role = Role.Button,
                        ) { navigate(Screen.Affirmation) }
                        .pressFeedback(affirmationInteraction)
                        .entrance(4),
                ) {
                    Column(Modifier.padding(MindSpacing.cardPadding)) {
                        SunMark(size = 28.dp, breathing = true)
                        Spacer(Modifier.height(MindSpacing.sm))
                        Text(
                            dailyPick(AFFIRMATIONS, today),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    HillsDivider(
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        dark = MindTheme.colors.isDark,
                    )
                }

                // Streak protection: freezes held, planned rest.
                SectionTitle("Your streak, protected")
                StreakProtectionCard(vm, snap, retention)

                Spacer(Modifier.height(MindSpacing.xl))
                HillsDivider(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    dark = MindTheme.colors.isDark,
                )
                Spacer(Modifier.height(MindSpacing.xxl))
            }
        }

        if (showBadDay) {
            BadDaySheet(
                today = today,
                alreadyCheckedIn = todayMood != null,
                onComplete = { score -> vm.act { completeBadDay(today, score) } },
                onClose = { showBadDay = false },
            )
        }

        val celebrating = celebrateLevel
        if (celebrating != null && !celebrationDismissed) {
            LevelUpOverlay(level = celebrating) {
                celebrationDismissed = true
                celebrateLevel = null
            }
        }
    }
}

/** One step on today's path: animated tick, quiet points, next step lifted. */
@Composable
private fun TaskPathRow(
    task: TaskEntity,
    isNext: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        targetValue = if (isNext) MindTheme.colors.sageTint else Color.Transparent,
        animationSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
        label = "nextStepFill",
    )
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(MindRadius.inner))
                .background(fill)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                )
                .pressFeedback(interaction)
                .padding(horizontal = MindSpacing.sm, vertical = MindSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
        ) {
            AnimatedTick(done = task.done, size = 26.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = if (isNext) MaterialTheme.typography.titleMedium
                    else MaterialTheme.typography.bodyLarge,
                    color = if (task.done) MindTheme.colors.textMuted
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                )
                if (task.detail.isNotBlank()) {
                    Text(
                        task.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
            }
            // Points while open; once done the tick says it all.
            if (!task.done && task.points > 0) {
                Text(
                    "+${task.points}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
            if (isNext) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MindTheme.colors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (showDivider) HairlineDivider(insetStart = 42.dp)
    }
}

private fun taskOrder(kind: String): Int = when (kind) {
    "mood" -> 0; "affirmation" -> 1; "worksheet" -> 2; "mindy" -> 3
    "course" -> 4; "challenge" -> 5; "tip" -> 6; else -> 7
}

/** The highlighted primary action when it is the mood check-in. */
@Composable
private fun PrimaryMoodCard(points: Int, onPick: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MindRadius.card))
            .background(MindTheme.colors.sageTint)
            .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(MindRadius.card))
            .padding(MindSpacing.cardPadding),
    ) {
        Text("How is your mind right now?", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(MindSpacing.xxs))
        Text(
            "One tap to start. This alone tends the day · +$points MindPoints",
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(MindSpacing.md))
        ExpressiveMoodRow(selected = 0, onPick = onPick)
    }
}

/** The highlighted primary action when it is a plan step. */
@Composable
private fun PrimaryTaskCard(task: TaskEntity, planFocus: String, onOpen: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MindRadius.card))
            .background(MindTheme.colors.sageTint)
            .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(MindRadius.card))
            .padding(MindSpacing.cardPadding),
    ) {
        Text(task.title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(MindSpacing.xxs))
        Text(
            task.detail.ifBlank { planFocus },
            style = MaterialTheme.typography.bodyMedium,
            color = MindTheme.colors.textSecondary,
        )
        Spacer(Modifier.height(MindSpacing.md))
        PrimaryButton(
            when (task.kind) {
                "worksheet" -> "Start the worksheet"
                "mindy" -> "Talk with Mindy"
                "course" -> "Continue the lesson"
                "challenge" -> "Check in to the challenge"
                "affirmation", "tip" -> "Read today's words"
                else -> "Begin"
            } + (if (task.points > 0) " · +${task.points} MindPoints" else ""),
            onClick = onOpen,
        )
        Spacer(Modifier.height(MindSpacing.xs))
        Text(
            "Just this one. Everything below is optional.",
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )
    }
}

/** Today's logged mood, tappable to check in again. */
@Composable
private fun MoodStatusRow(score: Int, tags: String, note: String, onClick: () -> Unit) {
    val moodLevel = MoodLevel.fromScore(score)
    val moodLabel = moodLevel?.label ?: MOOD_LABELS.getOrElse(score - 1) { "Okay" }
    val moodDetail = listOf(tags.replace(",", ", "), note)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MindRadius.card))
            .background(MindTheme.colors.sageTint)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .pressFeedback(interaction)
            .padding(MindSpacing.md)
            .entrance(2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
    ) {
        if (moodLevel != null) {
            MoodFaceIcon(moodLevel, size = 40.dp, color = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text("You felt $moodLabel", style = MaterialTheme.typography.titleMedium)
            Text(
                moodDetail.ifBlank { "Tap to check in again" },
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textSecondary,
            )
        }
        Text(
            "Again",
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textSecondary,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MindTheme.colors.textMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Shame-free return. Frozen/rested yesterday is reassurance; a missed
 * yesterday is never-miss-twice with the smallest possible ask; a longer
 * gap is a fresh start with no debt. Renders nothing on a normal day.
 */
@Composable
private fun ComebackCard(comeback: ComebackState, streak: Int, onBadDay: () -> Unit) {
    if (comeback == ComebackState.NONE) return
    Spacer(Modifier.height(MindSpacing.md))
    QuietCard(modifier = Modifier.entrance(1)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SproutAvatar(size = 44.dp, breathing = true)
            Spacer(Modifier.width(MindSpacing.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    when (comeback) {
                        ComebackState.FROZEN_YESTERDAY -> "Your freeze covered yesterday"
                        ComebackState.RESTED_YESTERDAY -> "Yesterday was rest, as planned"
                        ComebackState.MISSED_YESTERDAY -> "Welcome back"
                        ComebackState.LONGER_GAP -> "Good to see you again"
                        ComebackState.NONE -> ""
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    when (comeback) {
                        ComebackState.FROZEN_YESTERDAY ->
                            "Life happened and your streak held anyway" +
                                if (streak > 0) " — $streak days and counting." else "."
                        ComebackState.RESTED_YESTERDAY ->
                            "Rest was the plan, not a miss. Your streak is intact."
                        ComebackState.MISSED_YESTERDAY ->
                            "Yesterday got away; that happens to everyone. " +
                                "Never miss twice is the whole trick — today's " +
                                "smallest step is the one that counts."
                        ComebackState.LONGER_GAP ->
                            "No catching up, no debt. Gardens regrow from " +
                                "wherever you start again, and today is a fine start."
                        ComebackState.NONE -> ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            }
        }
        if (comeback == ComebackState.MISSED_YESTERDAY ||
            comeback == ComebackState.LONGER_GAP
        ) {
            Spacer(Modifier.height(MindSpacing.sm))
            QuietButton("Start with the 60-second version", onClick = onBadDay)
        }
    }
}

/**
 * Streak freezes held + planned rest. Freezes are earned automatically
 * (one per seven active days, two held at most) and spent automatically
 * on a missed day; rest days are planned here for today or tomorrow.
 */
@Composable
private fun StreakProtectionCard(
    vm: AppViewModel,
    snap: Snapshot,
    retention: RetentionStatus,
) {
    val today = vm.today
    val tomorrow = today.plusDays(1)
    QuietCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Held freezes as sprouts; empty slots stay soil-pale.
            Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.xxs)) {
                repeat(FREEZE_MAX_HELD) { index ->
                    if (index < retention.freezesHeld) {
                        SproutAvatar(size = 32.dp, breathing = false)
                    } else {
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(1.dp, MindTheme.colors.hairline, CircleShape),
                        )
                    }
                }
            }
            Spacer(Modifier.width(MindSpacing.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    "${retention.freezesHeld} of $FREEZE_MAX_HELD streak freezes held",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Earn one every $FREEZE_EARN_EVERY_ACTIVE_DAYS active days. " +
                        "If a day gets missed, a freeze covers it on its own — " +
                        "your streak survives real life." +
                        (retention.activeDaysToNextFreeze?.let {
                            " Next freeze in $it active " +
                                (if (it == 1) "day." else "days.")
                        } ?: " You are holding the most you can."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(MindSpacing.md))
        when {
            retention.todayIsRest -> {
                Text(
                    "Today is a planned rest day. It counts, and your streak " +
                        "is safe. Changed your mind? Checking in still works.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(MindSpacing.sm))
                QuietButton("Cancel today's rest day") {
                    vm.act { cancelRestDay(today) }
                }
            }
            tomorrow in snap.restDays -> {
                Text(
                    "Tomorrow is planned as a rest day. It will count, and " +
                        "your streak will hold.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(MindSpacing.sm))
                QuietButton("Cancel tomorrow's rest day") {
                    vm.act { cancelRestDay(tomorrow) }
                }
            }
            canPlanRestDay(today, today, snap.activeDays, snap.restDays) -> {
                QuietButton("Plan today as a rest day") {
                    vm.act { planRestDay(today, today) }
                }
                Spacer(Modifier.height(MindSpacing.xs))
                Text(
                    "Rest on purpose, without losing your streak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
            canPlanRestDay(tomorrow, today, snap.activeDays, snap.restDays) -> {
                QuietButton("Plan tomorrow as a rest day") {
                    vm.act { planRestDay(tomorrow, today) }
                }
                Spacer(Modifier.height(MindSpacing.xs))
                Text(
                    "Today already counts. Tomorrow can be rest, on purpose.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                )
            }
            else -> Text(
                "Rest days are planned for today or tomorrow, up to " +
                    "$REST_MAX_PER_7_DAYS in a week — enough to protect the " +
                    "streak, never a replacement for showing up.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }
    }
}

/**
 * 60-second bad-day mode: one screen, mood tap + one tiny action + the
 * day's affirmation. Counts fully toward streak and MindPoints — the
 * copy says so plainly, because on a bad day that is the point.
 */
@Composable
private fun BadDaySheet(
    today: LocalDate,
    alreadyCheckedIn: Boolean,
    onComplete: (Int) -> Unit,
    onClose: () -> Unit,
) {
    var score by remember { mutableIntStateOf(0) }
    var action by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    val tinyActions = listOf(
        "Drink a glass of water",
        "Step outside for a minute",
        "Four slow breaths, out longer than in",
        "Stretch your shoulders and jaw",
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MindSpacing.pageMargin),
    ) {
        Spacer(Modifier.height(MindSpacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("The 60-second version", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "For rough days. This counts fully for your streak — " +
                        "the day is tended, no debt attached.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(MindSpacing.touchTarget)) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to today",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        if (done) {
            Spacer(Modifier.height(MindSpacing.xl))
            Column(
                Modifier.fillMaxWidth().entrance(0),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SproutAvatar(size = 72.dp, breathing = true)
                Spacer(Modifier.height(MindSpacing.md))
                Text("Counted. Fully.", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(MindSpacing.xs))
                Text(
                    "Today is tended and your streak holds. " +
                        "Rest now if you need to.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MindTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(MindSpacing.lg))
                PrimaryButton("Back to today", onClick = onClose)
            }
            Spacer(Modifier.height(MindSpacing.xxl))
            return@Column
        }

        SectionTitle("How is it, honestly?")
        ExpressiveMoodRow(selected = score, modifier = Modifier.entrance(1)) { score = it }
        if (alreadyCheckedIn) {
            Spacer(Modifier.height(MindSpacing.xs))
            Text(
                "You already checked in today — that counts. Pick again " +
                    "only if it has shifted.",
                style = MaterialTheme.typography.bodySmall,
                color = MindTheme.colors.textMuted,
            )
        }

        SectionTitle("One tiny thing")
        Column(
            verticalArrangement = Arrangement.spacedBy(MindSpacing.xs),
            modifier = Modifier.entrance(2),
        ) {
            tinyActions.forEach { tiny ->
                SelectChip(
                    label = tiny,
                    selected = action == tiny,
                    modifier = Modifier.fillMaxWidth(),
                ) { action = tiny }
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        Text(
            "Tap one when it is done, or tap to promise yourself the next minute.",
            style = MaterialTheme.typography.bodySmall,
            color = MindTheme.colors.textMuted,
        )

        SectionTitle("And this, for today")
        QuietCard(modifier = Modifier.entrance(3)) {
            SunMark(size = 24.dp, breathing = true)
            Spacer(Modifier.height(MindSpacing.sm))
            Text(
                dailyPick(AFFIRMATIONS, today),
                style = MaterialTheme.typography.titleLarge,
            )
        }

        Spacer(Modifier.height(MindSpacing.lg))
        PrimaryButton(
            "Done — this counts fully",
            enabled = score > 0 && action != null,
        ) {
            onComplete(score)
            done = true
        }
        Spacer(Modifier.height(MindSpacing.sm))
        QuietTextButton("Not right now", modifier = Modifier.fillMaxWidth(), onClick = onClose)
        Spacer(Modifier.height(MindSpacing.xxl))
    }
}

/**
 * Level-up celebration: a calm garden moment, not confetti. Dismissible,
 * shown once per level (the caller stores the threshold on appearance),
 * and static under reduced motion via the shared motion helpers.
 */
@Composable
private fun LevelUpOverlay(level: Level, onDismiss: () -> Unit) {
    var burst by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { burst = 1 }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = MindSpacing.pageMargin),
        contentAlignment = Alignment.Center,
    ) {
        Box {
            QuietCard(modifier = Modifier.entrance(0)) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SunMark(size = 32.dp, breathing = true)
                    Spacer(Modifier.height(MindSpacing.sm))
                    Image(
                        painterResource(badgeRes(level.badgeResName)),
                        contentDescription = "${level.name} badge",
                        modifier = Modifier.size(88.dp),
                    )
                    Spacer(Modifier.height(MindSpacing.md))
                    Text(
                        "You reached ${level.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(MindSpacing.xs))
                    Text(
                        "Small days, tended often. That is how this garden " +
                            "grew — and it keeps growing at your pace.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MindTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(MindSpacing.lg))
                    PrimaryButton("Keep growing", onClick = onDismiss)
                }
            }
            LeafBurst(trigger = burst, modifier = Modifier.matchParentSize())
        }
    }
}

/** One kind, true line per mood — shown under the big face in the check-in. */
private fun moodLine(score: Int): String = when (score) {
    1 -> "Heavy days count too. Small steps are enough today"
    2 -> "Low is information, not failure"
    3 -> "Okay is a fine place to start"
    4 -> "Steady ground. A good day to build on"
    5 -> "Bright today. Notice what helped"
    else -> "Pick the closest one. There is no wrong answer"
}

@Composable
private fun MoodCheckinScreen(vm: AppViewModel, onDone: () -> Unit) {
    val initialScore = remember {
        vm.pendingMoodScore.also { vm.pendingMoodScore = 0 }
    }
    var score by remember { mutableIntStateOf(initialScore) }
    // Exact mood catalog selections, one list per section (emotions/triggers/
    // sleep/mindful activities/symptoms), caps enforced on toggle.
    // Fully-qualified: Lane A owns only this section of App.kt, not its imports.
    val moodSections = com.evertrail.mindbuddy.data.MOOD_SECTIONS
    val selections = remember { moodSections.map { mutableStateListOf<String>() } }
    var note by remember { mutableStateOf("") }
    var energy by remember { mutableIntStateOf(5) }

    Page(
        title = "Mood check-in",
        subtitle = vm.today.format(DateTimeFormatter.ofPattern("EEE d MMM")),
        onBack = onDone,
    ) {
        Text(
            "How are you, honestly?",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.entrance(0),
        )
        Spacer(Modifier.height(MindSpacing.md))

        // The wash behind the faces shifts with the mood: muted for heavy,
        // sage through the middle, warm amber tint only for bright.
        val scheme = MaterialTheme.colorScheme
        val washTarget = when (score) {
            1 -> scheme.surfaceVariant
            2 -> lerp(scheme.surfaceContainerLow, scheme.secondaryContainer, 0.55f)
            3 -> scheme.secondaryContainer
            4 -> lerp(scheme.secondaryContainer, scheme.tertiaryContainer, 0.35f)
            5 -> scheme.tertiaryContainer
            else -> scheme.surfaceContainerLow
        }
        val wash by animateColorAsState(
            targetValue = washTarget,
            animationSpec = tween(MindMotion.slowMs, easing = MindMotion.easing),
            label = "moodWash",
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(MindRadius.sheet))
                .background(wash)
                .padding(MindSpacing.lg)
                .entrance(1),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CalmCrossfade(targetState = score, label = "moodPreview") { s ->
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val level = MoodLevel.fromScore(s)
                    if (level != null) {
                        MoodFaceIcon(
                            level,
                            size = 76.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(MindSpacing.sm))
                        Text(level.label, style = MaterialTheme.typography.titleLarge)
                    } else {
                        SproutAvatar(size = 64.dp, breathing = true)
                        Spacer(Modifier.height(MindSpacing.sm))
                        Text("Right now", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Text(
                        moodLine(s),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MindTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(MindSpacing.lg))
            ExpressiveMoodRow(selected = score, faceSize = 38.dp) { score = it }
        }
        Spacer(Modifier.height(MindSpacing.md))
        HairlineDivider()

        // Grouped exact catalog: emotions (max 3), triggers (max 3), sleep
        // (max 1), mindful activities (uncapped), symptoms (max 2). Chips
        // disable at the cap; the count in each header says where you stand.
        moodSections.forEachIndexed { sectionIndex, section ->
            val selected = selections[sectionIndex]
            val capped = section.maxSelection in 1..998
            SectionTitle(
                section.title,
                trailing = if (capped) {
                    "${selected.size} of ${section.maxSelection}"
                } else {
                    "${selected.size} chosen"
                },
            )
            Column(Modifier.entrance(2 + sectionIndex.coerceAtMost(3))) {
                section.options.chunked(3).forEachIndexed { rowIndex, rowOptions ->
                    if (rowIndex > 0) Spacer(Modifier.height(MindSpacing.xs))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowOptions.forEach { option ->
                            val isSelected = option.key in selected
                            SelectChip(
                                "${option.emoji} ${option.label}",
                                isSelected,
                                modifier = Modifier.weight(1f),
                                enabled = isSelected || !capped ||
                                    selected.size < section.maxSelection,
                            ) {
                                val next = com.evertrail.mindbuddy.domain.toggleCapped(
                                    selected.toList(), option.key, section.maxSelection,
                                )
                                if (next != null) {
                                    selected.clear()
                                    selected.addAll(next)
                                }
                            }
                        }
                        repeat(3 - rowOptions.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(MindSpacing.md))
            HairlineDivider()
        }

        SectionTitle("Energy", trailing = "$energy of 10")
        // Energy as sun height: drained at the horizon, charged at midday.
        val animatedEnergy by animateFloatAsState(
            targetValue = energy.toFloat(),
            animationSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
            label = "energySun",
        )
        val arcColor = MaterialTheme.colorScheme.secondary
        val horizonColor = MindTheme.colors.hairline
        val sunColor = MindTheme.colors.amber
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(88.dp)
                .semantics { contentDescription = "Energy $energy of 10" },
        ) {
            val cx = size.width / 2f
            val horizonY = size.height - 12.dp.toPx()
            val radius = minOf(size.width / 2f - 24.dp.toPx(), horizonY - 16.dp.toPx())
            val stroke = 1.5.dp.toPx()
            // Sun path arc and horizon line.
            drawArc(
                color = arcColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - radius, horizonY - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            drawLine(
                horizonColor,
                Offset(0f, horizonY),
                Offset(size.width, horizonY),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            // The sun itself, riding the arc. Amber lives here on this screen.
            val angle = Math.toRadians(180.0 + 180.0 * (animatedEnergy / 10f))
            val sunCentre = Offset(
                cx + (radius * cos(angle)).toFloat(),
                horizonY + (radius * sin(angle)).toFloat(),
            )
            val sunR = 9.dp.toPx()
            drawCircle(sunColor, radius = sunR * 0.55f, center = sunCentre, style = Stroke(stroke))
            for (i in 0 until 8) {
                val ray = i * Math.PI / 4.0
                drawLine(
                    sunColor,
                    Offset(
                        sunCentre.x + (sunR * 0.78f * cos(ray)).toFloat(),
                        sunCentre.y + (sunR * 0.78f * sin(ray)).toFloat(),
                    ),
                    Offset(
                        sunCentre.x + (sunR * 1.15f * cos(ray)).toFloat(),
                        sunCentre.y + (sunR * 1.15f * sin(ray)).toFloat(),
                    ),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
        Slider(
            value = energy.toFloat(),
            onValueChange = { energy = it.roundToInt() },
            valueRange = 0f..10f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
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
            vm.act {
                addMood(
                    vm.today, score,
                    com.evertrail.mindbuddy.data.MoodSelection(
                        emotions = selections[0].toList(),
                        triggers = selections[1].toList(),
                        sleep = selections[2].toList(),
                        mindfulActivities = selections[3].toList(),
                        symptoms = selections[4].toList(),
                    ),
                    note.trim(), energy,
                )
            }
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
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // Full-bleed calm scene: today's garden, breathing sun at its centre.
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp),
        ) {
            GardenScene(
                modifier = Modifier.fillMaxSize(),
                hour = LocalTime.now().hour,
                dark = MindTheme.colors.isDark,
                progress = 0.6f,
            )
            IconButton(
                onClick = onDone,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(MindSpacing.sm)
                    .size(MindSpacing.touchTarget)
                    .clip(CircleShape)
                    .background(MindTheme.colors.sageTint),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                "Today's affirmation",
                style = MaterialTheme.typography.bodyMedium,
                color = MindTheme.colors.textSecondary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = MindSpacing.md),
            )
            Box(Modifier.align(Alignment.Center)) {
                SunMark(size = 56.dp, breathing = true)
            }
        }

        Column(Modifier.padding(horizontal = MindSpacing.pageMargin)) {
            Spacer(Modifier.height(MindSpacing.xl))
            Column(
                Modifier.fillMaxWidth().entrance(0),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    dailyPick(AFFIRMATIONS, today),
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(MindSpacing.sm))
                Text(
                    today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(MindSpacing.xl))
            Column(Modifier.entrance(1)) {
                HairlineDivider()
                Row(
                    Modifier.padding(vertical = MindSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                ) {
                    IconChip(Icons.Filled.Info)
                    Column(Modifier.weight(1f)) {
                        Text("Why this helps", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(MindSpacing.xxs))
                        Text(
                            "Repeating a believable, kind statement gives your mind an alternative to its " +
                                "harshest automatic thoughts. It works best when it feels mostly true — " +
                                "adjust the words until it does",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                }
                HairlineDivider()
                Row(
                    Modifier.padding(vertical = MindSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                ) {
                    IconChip(Icons.Filled.PlayArrow)
                    Column(Modifier.weight(1f)) {
                        Text("Try it today", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(MindSpacing.xxs))
                        Text(
                            dailyPick(TIPS, today, salt = 7),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MindTheme.colors.textSecondary,
                        )
                    }
                }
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
            Spacer(Modifier.height(MindSpacing.xl))
            HillsDivider(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                dark = MindTheme.colors.isDark,
            )
            Spacer(Modifier.height(MindSpacing.xxl))
        }
    }
}
