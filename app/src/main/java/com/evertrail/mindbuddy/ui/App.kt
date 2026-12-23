package com.evertrail.mindbuddy.ui

import android.app.Application
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
    Tab(Screen.Today, "Today", Icons.Filled.Star),
    Tab(Screen.Mindy, "Mindy", Icons.Filled.Face),
    Tab(Screen.Tools, "Tools", Icons.Filled.Build),
    Tab(Screen.Profile, "Profile", Icons.Filled.Person),
)

@Composable
fun MindBuddyRoot(vm: AppViewModel = viewModel()) {
    val snapshot by vm.snapshot.collectAsState()
    val settings by vm.settings.collectAsState()
    var screen by remember { mutableStateOf<Screen?>(null) }

    LaunchedEffect(snapshot) {
        if (screen == null && snapshot != null) {
            screen = if (snapshot!!.profile.onboarded) Screen.Today else Screen.Onboarding
        }
    }

    val snap = snapshot
    val current = screen
    if (snap == null || current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val showTabs = current in TABS.map { it.screen } ||
        current is Screen.Courses ||
        current is Screen.Challenges || current is Screen.Insights
    val selectedTab = when (current) {
        is Screen.Courses, is Screen.Challenges -> Screen.Tools
        is Screen.Insights -> Screen.Profile
        else -> current
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showTabs) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                        TABS.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab.screen,
                                onClick = { screen = tab.screen },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = current) {
                is Screen.Onboarding -> OnboardingScreen(vm) { route, score ->
                    screen = Screen.PlanResult(route, score)
                }
                is Screen.PlanResult -> PlanResultScreen(vm, s.route, s.score) { screen = Screen.Today }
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
                null -> Unit
            }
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
    val answers = remember { mutableStateListOf<Int>() }
    val questions = QUIZ_QUESTIONS[route].orEmpty()
    val totalSteps = 6 + questions.size
    val progressStep = when {
        step <= 5 -> step
        else -> 5 + answers.size + 1
    }

    Page(title = if (step == 0) "MindBuddy" else "Getting to know you") {
        if (step > 0) {
            LinearProgressIndicator(
                progress = { (progressStep.toFloat() / totalSteps).coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
        }
        when (step) {
            0 -> {
                Image(
                    painterResource(R.drawable.app_logo),
                    contentDescription = "MindBuddy logo",
                    modifier = Modifier.size(88.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text("A calmer mind, one small practice at a time.", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(12.dp))
                Text(
                    "MindBuddy uses CBT — practical skills for anxious thoughts, low mood and overthinking. " +
                        "Everything here is free, works offline, and your data stays on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SectionTitle("What you get")
                FlatRow("A personal plan", "Built from a short quiz, adjusted by you")
                FlatRow("Daily practices", "Mood check-ins, worksheets, affirmations")
                FlatRow("Mindy, your CBT companion", "Supportive chat with crisis-safety built in")
                Spacer(Modifier.height(24.dp))
                PrimaryButton("Begin") { step = 1 }
                Spacer(Modifier.height(12.dp))
                QuietButton("Skip — just look around") {
                    vm.act {
                        saveProfile(ProfileEntity(onboarded = true, planStartEpochDay = vm.today.toEpochDay()))
                    }
                    onDone(Route.GROWTH, 0)
                }
            }
            1 -> {
                Text("What should we call you?", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("First name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
                PrimaryButton("Continue", enabled = name.isNotBlank()) { step = 2 }
            }
            2 -> ChoiceStep("What is your age range?", listOf("Under 18", "18–24", "25–34", "35–44", "45–54", "55+"), age) {
                age = it; step = 3
            }
            3 -> ChoiceStep("What is your gender?", listOf("Female", "Male", "Non-binary", "Prefer not to say"), gender) {
                gender = it; step = 4
            }
            4 -> ChoiceStep(
                "How familiar are you with CBT?",
                listOf("I'm very familiar with it", "I've heard of it", "It's new to me"),
                familiarity,
            ) { familiarity = it; step = 5 }
            5 -> {
                Text("What brings you here?", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text("Choose the area you'd most like to work on. You can change this later.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Route.entries.forEach { r ->
                    FlatRow(r.title, r.planName) { route = r; answers.clear(); step = 6 }
                }
            }
            else -> {
                val idx = answers.size
                if (idx < questions.size) {
                    Text("Question ${idx + 1} of ${questions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(questions[idx], style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    listOf("Never", "Sometimes", "Often", "Almost always").forEachIndexed { value, label ->
                        FlatRow(label) {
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
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Answer honestly — this is self-reflection, not a diagnosis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ChoiceStep(title: String, options: List<String>, selected: String, onPick: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    options.forEach { option ->
        FlatRow(option, done = option == selected) { onPick(option) }
    }
}

@Composable
private fun PlanResultScreen(vm: AppViewModel, route: Route, score: Int, onDone: () -> Unit) {
    val result = remember(route, score) {
        // Recompute summary text from stored score for display.
        val pct = score
        val level = when {
            pct < 34 -> "Mild"; pct < 67 -> "Moderate"; else -> "High"
        }
        level to pct
    }
    Page(title = "Your personal plan") {
        Text(route.planName, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        if (score > 0) {
            Text("${route.title} reflection score: $score% · ${result.first}",
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(scoreQuiz(route, listOf(score * 3 / 100)).summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("A gentle starter plan. Take the quiz any time from Profile to personalise it.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionTitle("Your first week")
        generatePlan(route).forEach { day ->
            FlatRow(
                day.title,
                "${day.focus} · ${worksheetById(day.worksheetTypeId).title}",
                trailing = if (day.dayOffset == 0) "Today" else null,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("Everything is free — no trial, no paywall. Reminders are optional and stay on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Start today") { onDone() }
    }
}


@Composable
private fun MoodFace(score: Int, color: Color) {
    Canvas(Modifier.size(34.dp)) {
        val stroke = 2.dp.toPx()
        drawCircle(color, radius = size.minDimension / 2 - stroke, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        val eyeY = size.height * 0.38f
        drawCircle(color, radius = 2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * 0.35f, eyeY))
        drawCircle(color, radius = 2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * 0.65f, eyeY))
        val mouthY = size.height * 0.62f
        val curve = (score - 3) * size.height * 0.07f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.32f, mouthY - curve)
            quadraticBezierTo(size.width * 0.5f, mouthY + curve, size.width * 0.68f, mouthY - curve)
        }
        drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
    }
}

@Composable
fun MoodFaces(selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        MOOD_LABELS.forEachIndexed { i, label ->
            val value = i + 1
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = if (selected == value) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    modifier = Modifier.size(56.dp),
                    onClick = { onPick(value) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MoodFace(
                            score = value,
                            color = if (selected == value) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TodayScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val today = vm.today
    val route = Route.fromId(snap.profile.routeId)
    val start = if (snap.profile.planStartEpochDay > 0) {
        LocalDate.ofEpochDay(snap.profile.planStartEpochDay)
    } else today
    val plan = planDayFor(route, start, today)
    val streak = snap.streak(today)
    val level = levelFor(snap.totalPoints)
    val todayMood = snap.moods.firstOrNull { it.epochDay == today.toEpochDay() }

    Page(title = "Today") {
        Text(
            today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(painterResource(R.drawable.mindpoint_coin), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                "${snap.totalPoints} MindPoints · $streak-day streak · ${level.name}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        if (snap.profile.name.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text("Hello, ${snap.profile.name}.", style = MaterialTheme.typography.headlineSmall)
        }
        SectionTitle("How is your mood today?")
        if (todayMood == null) {
            MoodFaces(selected = 0) { navigate(Screen.MoodCheckin) }
        } else {
            FlatRow(
                "You felt ${MOOD_LABELS.getOrElse(todayMood.score - 1) { "Okay" }}",
                listOf(todayMood.tags.replace(",", ", "), todayMood.note).filter { it.isNotBlank() }.joinToString(" · "),
                trailing = "Again",
            ) { navigate(Screen.MoodCheckin) }
        }
        SectionTitle("Your plan · ${plan.title}")
        Text(plan.focus, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        snap.tasks.sortedBy { taskOrder(it.kind) }.forEach { task ->
            FlatRow(task.title, task.detail, trailing = "+${task.points}", done = task.done) {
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
        }
        SectionTitle("Daily affirmation")
        Text(
            dailyPick(AFFIRMATIONS, today),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(8.dp))
        Text(dailyPick(TIPS, today, salt = 7), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun taskOrder(kind: String): Int = when (kind) {
    "mood" -> 0; "affirmation" -> 1; "worksheet" -> 2; "mindy" -> 3
    "course" -> 4; "challenge" -> 5; "tip" -> 6; else -> 7
}

@Composable
private fun MoodCheckinScreen(vm: AppViewModel, onDone: () -> Unit) {
    var score by remember { mutableIntStateOf(0) }
    val tags = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }
    var energy by remember { mutableIntStateOf(5) }

    Page(title = "Mood check-in", onBack = onDone) {
        Text("How is your mood today?", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        MoodFaces(selected = score) { score = it }
        SectionTitle("What else is present?")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            EMOTION_TAGS.take(4).forEach { tag ->
                SelectChip(tag, tag in tags) { if (tag in tags) tags.remove(tag) else tags.add(tag) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            EMOTION_TAGS.drop(4).forEach { tag ->
                SelectChip(tag, tag in tags) { if (tag in tags) tags.remove(tag) else tags.add(tag) }
            }
        }
        SectionTitle("Energy")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = energy.toFloat(),
                onValueChange = { energy = it.toInt() },
                valueRange = 0f..10f, steps = 9,
                modifier = Modifier.weight(1f),
            )
            Text("$energy/10", style = MaterialTheme.typography.labelLarge)
        }
        SectionTitle("Journal (optional)")
        OutlinedTextField(
            value = note, onValueChange = { note = it },
            label = { Text("One line about today") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Save check-in", enabled = score > 0) {
            vm.act { addMood(vm.today, score, tags.toList(), note.trim(), energy) }
            onDone()
        }
    }
}

@Composable
private fun AffirmationScreen(vm: AppViewModel, snap: Snapshot, onDone: () -> Unit) {
    val today = vm.today
    val affirmationTask = snap.tasks.firstOrNull { it.kind == "affirmation" }
    val tipTask = snap.tasks.firstOrNull { it.kind == "tip" }
    Page(title = "Daily affirmation", onBack = onDone) {
        Spacer(Modifier.height(32.dp))
        Icon(Icons.Filled.Star, contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(16.dp))
        Text(dailyPick(AFFIRMATIONS, today), style = MaterialTheme.typography.headlineLarge)
        SectionTitle("Why it helps")
        Text(
            "Repeating a believable, kind statement gives your mind an alternative to its harshest automatic thoughts. " +
                "It works best when it feels mostly true — adjust the words until it does.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionTitle("Today's tip")
        Text(dailyPick(TIPS, today, salt = 7), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(32.dp))
        PrimaryButton(if (affirmationTask?.done == true) "Done for today" else "Mark as read") {
            vm.act {
                affirmationTask?.let { completeTask(it, today) }
                tipTask?.let { completeTask(it, today) }
            }
            onDone()
        }
    }
}
