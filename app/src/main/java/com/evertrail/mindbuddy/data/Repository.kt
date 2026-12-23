package com.evertrail.mindbuddy.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.evertrail.mindbuddy.domain.Crisis
import com.evertrail.mindbuddy.domain.Points
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.currentStreak
import com.evertrail.mindbuddy.domain.dailyPick
import com.evertrail.mindbuddy.domain.ReminderSchedule
import com.evertrail.mindbuddy.domain.RetentionStatus
import com.evertrail.mindbuddy.domain.TodaySection
import com.evertrail.mindbuddy.domain.canPlanRestDay
import com.evertrail.mindbuddy.domain.isValidSelection
import com.evertrail.mindbuddy.domain.levelFor
import com.evertrail.mindbuddy.domain.orderToday
import com.evertrail.mindbuddy.domain.planDayFor
import com.evertrail.mindbuddy.domain.pointsForTaskKind
import com.evertrail.mindbuddy.domain.retentionStatus
import com.evertrail.mindbuddy.domain.streakAwardDue
import com.evertrail.mindbuddy.domain.todaySections
import com.evertrail.mindbuddy.domain.worksheetComplete
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Settings(
    val reminderEnabled: Boolean = false,
    /** Legacy single-hour field, kept in sync with [reminderSchedule] for existing UI. */
    val reminderHour: Int = 9,
    val themeMode: String = "system", // system | light | dark
    val language: String = "English",
    /** Exact shape {time "HH:MM", days Mon-first 0..6}; defaults all days. */
    val reminderMinute: Int = 0,
    val reminderDays: Set<Int> = (0..6).toSet(),
) {
    val reminderSchedule: ReminderSchedule
        get() = ReminderSchedule(reminderHour, reminderMinute, reminderDays)
}

/** Exact mood-catalog selection (option keys per section). */
data class MoodSelection(
    val emotions: List<String> = emptyList(),
    val triggers: List<String> = emptyList(),
    val sleep: List<String> = emptyList(),
    val mindfulActivities: List<String> = emptyList(),
    val symptoms: List<String> = emptyList(),
) {
    /** Drop unknown keys, dedupe, enforce caps — storage never holds invalid data. */
    fun sanitized(): MoodSelection {
        fun clean(fieldKey: String, values: List<String>): List<String> {
            val section = moodSection(fieldKey)
            val valid = values.filter { it in section.keys }.distinct()
            return if (section.maxSelection in 1..998) valid.take(section.maxSelection) else valid
        }
        return MoodSelection(
            emotions = clean("emotions", emotions),
            triggers = clean("trigger", triggers),
            sleep = clean("sleep", sleep),
            mindfulActivities = clean("mindful_activity", mindfulActivities),
            symptoms = clean("symptomps", symptoms),
        )
    }

    fun isValid(): Boolean = listOf(
        "emotions" to emotions, "trigger" to triggers, "sleep" to sleep,
        "mindful_activity" to mindfulActivities, "symptomps" to symptoms,
    ).all { (fieldKey, values) ->
        val section = moodSection(fieldKey)
        isValidSelection(values, section.keys, section.maxSelection)
    }
}

data class Snapshot(
    val profile: ProfileEntity = ProfileEntity(),
    val moods: List<MoodEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val worksheets: List<WorksheetEntity> = emptyList(),
    val behaviorals: List<BehavioralEntity> = emptyList(),
    val chats: List<ChatEntity> = emptyList(),
    val points: List<PointsEntity> = emptyList(),
    val activeDays: Set<LocalDate> = emptySet(),
    val challenges: List<ChallengeEntity> = emptyList(),
    val courseProgress: List<CourseProgressEntity> = emptyList(),
    val posts: List<CommunityPostEntity> = emptyList(),
    val replies: List<CommunityReplyEntity> = emptyList(),
    // Lane C retention: planned rest days + last celebrated level are the
    // only persisted retention state (DataStore keys below); freezes are
    // derived deterministically from activeDays + restDays.
    val restDays: Set<LocalDate> = emptySet(),
    val celebratedLevelThreshold: Int? = null,
    val retention: RetentionStatus? = null,
) {
    val totalPoints: Int get() = points.sumOf { it.amount }
    /** Streak counting active, frozen and planned-rest days as covered. */
    fun streak(today: LocalDate): Int =
        retention?.streak ?: retentionStatus(activeDays, restDays, today).streak

    /** Today tasks in proven order: mood -> knowledge tests -> courses -> tips -> affirmations. */
    val orderedTasks: List<TaskEntity> get() = orderToday(tasks) { it.kind }
    val todayTaskSections: List<Pair<TodaySection, List<TaskEntity>>>
        get() = todaySections(tasks) { it.kind }
}

/** Backend seam: a future proxy/BYOK implementation can replace the scripted one. */
interface MindyChatService {
    suspend fun reply(history: List<ChatEntity>, userText: String): String
}

/** Backend seam: community is local-only until a moderated backend exists. */
interface CommunityService {
    val isLocalOnly: Boolean
}

class LocalCommunityService : CommunityService {
    override val isLocalOnly: Boolean = true
}

/**
 * Local scripted CBT companion. Not a therapist, no diagnosis, crisis-safe.
 * Keyword-routed supportive responses with concrete CBT micro-steps.
 */
class ScriptedMindyService(
    private val crisisCountry: () -> CrisisCountry = { CrisisData.forLocale() },
) : MindyChatService {
    override suspend fun reply(history: List<ChatEntity>, userText: String): String {
        val recentUser = history.filter { it.role == "user" }.map { it.text }
        if (Crisis.isCrisisContext(recentUser, userText)) {
            return crisisSupportText(crisisCountry())
        }
        val t = userText.lowercase()
        return when {
            anyOf(t, "anxious", "anxiety", "panic", "worried", "worry", "nervous") ->
                "That anxious feeling is uncomfortable, and it makes sense you'd want it to ease. Let's slow it down together.\n\n" +
                    "First, breathe out slowly — longer out than in, a few times. Then name the exact prediction your mind is making. " +
                    "Anxious thoughts are guesses, not facts; we can check the evidence together in a Thought Record (Tools tab) if you'd like.\n\n" +
                    "What is the worry saying will happen?"
            anyOf(t, "sad", "depressed", "low", "empty", "cry", "hopeless", "lonely") ->
                "I'm sorry today feels heavy. Low mood lies about our worth and our energy — small actions still count, even tiny ones.\n\n" +
                    "One gentle option: pick one pleasant or useful thing for ten minutes (a walk, a shower, messaging someone). " +
                    "Behaviour often lifts mood before motivation arrives. The Behavioral Activation planner in Tools can help you choose.\n\n" +
                    "What feels even slightly doable right now?"
            anyOf(t, "overthink", "ruminat", "can't stop thinking", "cant stop thinking", "loop") ->
                "Overthinking loops feel productive but usually just rehearse fear. Try labelling it: 'I am having the thought that…' — it creates a little distance.\n\n" +
                    "Another trick is a worry window: give the loop 15 minutes later today, and gently postpone it until then. " +
                    "The 'Keeping Thought as Thought' worksheet walks through this.\n\nWhat is the loop circling around?"
            anyOf(t, "procrastinat", "putting off", "can't start", "cant start", "delay") ->
                "Avoidance usually protects us from a feeling — boredom, fear of failing, overwhelm. The antidote is a first step so small it feels almost silly.\n\n" +
                    "What is the task? Let's shrink it to a two-minute start and time-box it. The Behavioral Action worksheet is built for exactly this."
            anyOf(t, "focus", "adhd", "distracted", "concentrat", "forget") ->
                "A busy brain needs external structure, not more willpower. Put the plan on paper, one task at a time, with a timer and a break.\n\n" +
                    "The ADHD Planner worksheet starts with a brain dump, then picks a top 3. Want to try a 10-minute sprint on one thing together?"
            anyOf(t, "sleep", "insomnia", "awake", "tired") ->
                "Poor sleep makes everything harder, including mood. Anchors that help: same wake time daily, daylight early, dim screens late, and parking worries on paper before bed.\n\n" +
                    "If your mind races at night, a worry window earlier in the evening can help. How has your sleep been this week?"
            anyOf(t, "stress", "overwhelmed", "too much", "burnout", "burned out") ->
                "That sounds like a lot to carry. Let's sort it: what can you influence, what can you simplify or delay, and what needs rest rather than effort?\n\n" +
                    "The Manage Your Stress worksheet maps exactly that. And check the basics — food, water, sleep — before judging yourself."
            anyOf(t, "angry", "anger", "frustrat", "irritat") ->
                "Anger often signals a crossed boundary or an unmet need. Before responding, a pause helps: step away, breathe out slowly, unclench your jaw and hands.\n\n" +
                    "When you're ready, an ABC Model worksheet can separate what happened from what it meant to you. What set it off?"
            anyOf(t, "thank", "better", "good today", "happy", "proud") ->
                "I'm glad to hear that. Noticing what helped is how good days become more frequent — what do you think made the difference?\n\n" +
                    "Recording it in your mood journal helps future-you remember what works."
            anyOf(t, "hello", "hi ", "hey") || t.trim() in setOf("hi", "hello", "hey") ->
                "Hi, I'm Mindy — a local CBT companion in this app. I'm not a therapist, but I can help you notice thoughts, plan small steps, and practise skills.\n\n" +
                    "How are you feeling today, in a word or two?"
            else ->
                "Thank you for sharing that. Let's look at it together, gently.\n\n" +
                    "What went through your mind in that moment, and what did you feel? Naming the thought and the feeling separately is often where change starts. " +
                    "If you'd like structure, a Thought Record in the Tools tab walks through it step by step."
        }
    }

    private fun anyOf(text: String, vararg keys: String): Boolean = keys.any { it in text }
}

class Repository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = MindBuddyDb.get(appContext).dao()
    val mindy: MindyChatService = ScriptedMindyService {
        // Same saved override the crisis card uses, so bubble text and
        // tap-to-call rows can never disagree on country.
        val override = appContext
            .getSharedPreferences("crisis_help", Context.MODE_PRIVATE)
            .getString("country_override", null)
        if (override.isNullOrBlank()) CrisisData.forLocale()
        else CrisisData.forCountry(override)
    }
    val community: CommunityService = LocalCommunityService()

    val settings: Flow<Settings> = appContext.dataStore.data.map { p ->
        // Migration: absent reminder_time/reminder_days -> legacy hour, all days.
        val schedule = ReminderSchedule.parse(
            time = p[stringPreferencesKey("reminder_time")],
            daysCsv = p[stringPreferencesKey("reminder_days")],
            legacyHour = p[intPreferencesKey("reminder_hour")] ?: 9,
        )
        Settings(
            reminderEnabled = p[booleanPreferencesKey("reminder_enabled")] ?: false,
            reminderHour = schedule.hour,
            themeMode = p[stringPreferencesKey("theme_mode")] ?: "system",
            language = p[stringPreferencesKey("language")] ?: "English",
            reminderMinute = schedule.minute,
            reminderDays = schedule.days,
        )
    }

    suspend fun saveSettings(s: Settings) {
        appContext.dataStore.edit { p ->
            p[booleanPreferencesKey("reminder_enabled")] = s.reminderEnabled
            p[intPreferencesKey("reminder_hour")] = s.reminderHour // legacy mirror
            p[stringPreferencesKey("reminder_time")] = s.reminderSchedule.timeString
            p[stringPreferencesKey("reminder_days")] = s.reminderSchedule.daysCsv
            p[stringPreferencesKey("theme_mode")] = s.themeMode
            p[stringPreferencesKey("language")] = s.language
        }
    }

    suspend fun snapshot(today: LocalDate): Snapshot {
        ensureTodayTasks(today)
        val prefs = appContext.dataStore.data.first()
        val restDays = parseEpochDays(prefs[stringPreferencesKey(KEY_REST_DAYS)])
        val celebrated = prefs[intPreferencesKey(KEY_CELEBRATED_LEVEL)]
            ?.takeIf { it >= 0 }
        val activeDays = dao.activeDays().map { LocalDate.ofEpochDay(it) }.toSet()
        val retention = retentionStatus(activeDays, restDays, today)
        // First run (or pre-retention install): record the current level
        // silently so existing points never trigger a retroactive party.
        if (celebrated == null) {
            val baseline = levelFor(dao.points().sumOf { it.amount }).threshold
            appContext.dataStore.edit {
                it[intPreferencesKey(KEY_CELEBRATED_LEVEL)] = baseline
            }
        }
        return Snapshot(
            profile = dao.profile() ?: ProfileEntity(),
            moods = dao.moods(),
            tasks = dao.tasks(today.toEpochDay()),
            worksheets = dao.worksheets(),
            behaviorals = dao.behaviorals(),
            chats = dao.chats(),
            points = dao.points(),
            activeDays = activeDays,
            challenges = dao.challenges(),
            courseProgress = dao.courseProgress(),
            posts = dao.posts(),
            replies = dao.replies(),
            restDays = restDays,
            celebratedLevelThreshold = celebrated
                ?: levelFor(dao.points().sumOf { it.amount }).threshold,
            retention = retention,
        )
    }

    // ------------------------------------------------ Lane C retention
    // DataStore keys (settings store): "retention_rest_days" (comma-joined
    // epoch days), "retention_celebrated_level" (level threshold, -1/unset
    // = never recorded). Freezes are derived, never stored.

    /** Plans [day] (today/tomorrow) as a rest day if the rules allow it. */
    suspend fun planRestDay(day: LocalDate, today: LocalDate): Boolean {
        val prefs = appContext.dataStore.data.first()
        val restDays = parseEpochDays(prefs[stringPreferencesKey(KEY_REST_DAYS)])
        val activeDays = dao.activeDays().map { LocalDate.ofEpochDay(it) }.toSet()
        if (!canPlanRestDay(day, today, activeDays, restDays)) return false
        saveRestDays(restDays + day)
        checkStreakBonus(today)
        return true
    }

    suspend fun cancelRestDay(day: LocalDate, today: LocalDate = LocalDate.now()) {
        if (day.isBefore(today)) return // never rewrite streak history
        val prefs = appContext.dataStore.data.first()
        val restDays = parseEpochDays(prefs[stringPreferencesKey(KEY_REST_DAYS)])
        saveRestDays(restDays - day)
    }

    private suspend fun saveRestDays(days: Set<LocalDate>) {
        val csv = days.map { d -> d.toEpochDay() }.sorted().joinToString(",")
        appContext.dataStore.edit { it[stringPreferencesKey(KEY_REST_DAYS)] = csv }
        // Mirror for the widget, which cannot read DataStore cheaply.
        appContext.getSharedPreferences("retention", Context.MODE_PRIVATE)
            .edit().putString(KEY_REST_DAYS, csv).apply()
    }

    /** Records that the level-up moment for [threshold] has been shown. */
    suspend fun markLevelCelebrated(threshold: Int) {
        appContext.dataStore.edit {
            it[intPreferencesKey(KEY_CELEBRATED_LEVEL)] = threshold
        }
    }

    /**
     * 60-second bad-day mode: mood tap + one tiny action + affirmation.
     * Counts fully — same mood award and active-day marking as a normal
     * check-in, plus the affirmation task if still open. A mood already
     * logged today is not double-awarded; the day already counts.
     */
    suspend fun completeBadDay(today: LocalDate, score: Int) {
        val existing = dao.moods().firstOrNull { it.epochDay == today.toEpochDay() }
        if (existing == null) {
            addMood(today, score, listOf("Bad-day mode"), "", energy = 5)
        } else {
            // Re-picked score updates today's latest check-in; no extra award.
            dao.deleteMood(existing.id)
            dao.insertMood(existing.copy(id = 0, score = score.coerceIn(1, 5)))
            dao.markActive(DailyEntity(today.toEpochDay()))
        }
        dao.tasks(today.toEpochDay())
            .firstOrNull { it.kind == "affirmation" && !it.done }
            ?.let { completeTask(it, today) }
    }

    private suspend fun ensureTodayTasks(today: LocalDate) {
        val profile = dao.profile() ?: return
        if (!profile.onboarded) return
        val route = Route.fromId(profile.routeId)
        val start = if (profile.planStartEpochDay > 0) LocalDate.ofEpochDay(profile.planStartEpochDay) else today
        val plan = planDayFor(route, start, today)
        val day = today.toEpochDay()
        val affirmation = dailyPick(AFFIRMATIONS, today)
        val tip = dailyPick(TIPS, today, salt = 7)
        val worksheet = worksheetById(plan.worksheetTypeId)
        // Route change / quiz retake mid-day: an undone worksheet task from
        // the old route must regenerate, not linger with the old title.
        dao.tasks(day).firstOrNull { it.kind == "worksheet" && !it.done }
            ?.takeIf { it.title != worksheet.title }
            ?.let { dao.deleteTask(it.id) }
        dao.insertTasks(
            listOf(
                TaskEntity("$day:mood", day, "mood", "Mood check-in", "How are you feeling today?", points = Points.MOOD),
                TaskEntity("$day:affirmation", day, "affirmation", "Daily affirmation", affirmation, points = Points.AFFIRMATION),
                TaskEntity("$day:tip", day, "tip", "Daily tip", tip, points = Points.AFFIRMATION),
                TaskEntity("$day:worksheet", day, "worksheet", worksheet.title, plan.focus, points = Points.WORKSHEET),
                TaskEntity("$day:mindy", day, "mindy", "Talk with Mindy", "A few minutes of reflection.", points = Points.MINDY_CHAT),
                TaskEntity("$day:course", day, "course", "Wellness kit lesson", "Continue your course.", points = Points.COURSE_LESSON),
                TaskEntity("$day:challenge", day, "challenge", "Challenge check-in", "Keep your streak going.", points = Points.CHALLENGE_DAY),
                TaskEntity("$day:test", day, "knowledge_test", "Knowledge test", "Check what stuck from your kit.", points = Points.KNOWLEDGE_TEST),
            ),
        )
    }

    suspend fun saveProfile(p: ProfileEntity) = dao.saveProfile(p)

    /**
     * Idempotent award: [key] is unique in the ledger, so re-taps, races,
     * re-saves and re-imports can never pay twice for the same source.
     * [markActive] is false for 0-point content views (affirmation/tip):
     * viewing content alone does not build a streak.
     */
    private suspend fun awardOnce(
        today: LocalDate,
        amount: Int,
        reason: String,
        key: String,
        markActive: Boolean = true,
    ): Boolean {
        var paid = amount == 0
        if (amount > 0) {
            val rowId = dao.insertPointsIgnore(
                PointsEntity(
                    epochDay = today.toEpochDay(), amount = amount,
                    reason = reason, awardKey = key,
                ),
            )
            paid = rowId != -1L
        }
        if (markActive) dao.markActive(DailyEntity(today.toEpochDay()))
        if (paid || markActive) checkStreakBonus(today)
        return paid
    }

    private suspend fun award(today: LocalDate, amount: Int, reason: String) {
        // Legacy unkeyed path kept only for one-off reasons; prefer awardOnce.
        awardOnce(today, amount, reason, key = "legacy:$reason:${today.toEpochDay()}:${System.nanoTime()}")
    }

    /**
     * Weekly bonus on the *covered* streak (active + freeze + rest — the
     * streak the user sees), paid once per multiple of 7 reached, keyed
     * by the date that multiple was reached so rest/freeze days and late
     * evaluation can neither skip nor double it.
     */
    suspend fun checkStreakBonus(today: LocalDate) {
        val prefs = appContext.dataStore.data.first()
        val restDays = parseEpochDays(prefs[stringPreferencesKey(KEY_REST_DAYS)])
        val activeDays = dao.activeDays().map { LocalDate.ofEpochDay(it) }.toSet()
        val retention = retentionStatus(activeDays, restDays, today)
        val streak = retention.streak
        if (streak < 7) return
        val runEnd = if (today in retention.coveredDays) today else today.minusDays(1)
        val runStart = runEnd.minusDays((streak - 1).toLong())
        var multiple = 7
        while (multiple <= streak) {
            val reached = runStart.plusDays((multiple - 1).toLong())
            dao.insertPointsIgnore(
                PointsEntity(
                    epochDay = today.toEpochDay(), amount = Points.STREAK_7,
                    reason = "7-day streak", awardKey = "streak:${reached.toEpochDay()}",
                ),
            )
            multiple += 7
        }
    }

    suspend fun completeTask(task: TaskEntity, today: LocalDate) {
        // Atomic claim: only the caller that flips done 0->1 awards, so
        // stale objects / double-tap races cannot double-pay.
        if (dao.markTaskDone(task.id) == 0) return
        val contentView = task.kind == "affirmation" || task.kind == "tip"
        awardOnce(
            today, pointsForTaskKind(task.kind), task.title,
            key = "task:${task.id}", markActive = !contentView,
        )
    }

    /** Legacy/import path: [tags] are emotion labels. Kept for existing callers. */
    suspend fun addMood(today: LocalDate, score: Int, tags: List<String>, note: String, energy: Int) {
        val emotionKeys = moodSection("emotions").options
            .filter { it.label in tags || it.key in tags }.map { it.key }
        addMood(today, score, MoodSelection(emotions = emotionKeys), note, energy, legacyTags = tags)
    }

    /** Exact-catalog check-in. [note] is the journal field, retained as before. */
    suspend fun addMood(
        today: LocalDate,
        score: Int,
        selection: MoodSelection,
        note: String,
        energy: Int,
        legacyTags: List<String>? = null,
    ) {
        val clean = selection.sanitized()
        val emotionLabels = clean.emotions.map { moodSection("emotions").labelFor(it) }
        dao.insertMood(
            MoodEntity(
                epochDay = today.toEpochDay(), createdAt = System.currentTimeMillis(),
                score = score.coerceIn(1, 5),
                tags = (legacyTags?.takeIf { it.isNotEmpty() } ?: emotionLabels).joinToString(","),
                note = note,
                energy = energy.coerceIn(0, 10),
                emotions = clean.emotions.joinToString(","),
                triggers = clean.triggers.joinToString(","),
                sleep = clean.sleep.joinToString(","),
                mindfulActivities = clean.mindfulActivities.joinToString(","),
                symptoms = clean.symptoms.joinToString(","),
            ),
        )
        awardOnce(today, Points.MOOD, "Mood record", key = "mood:${today.toEpochDay()}")
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "mood" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    suspend fun deleteMood(id: Long) = dao.deleteMood(id)

    suspend fun saveWorksheet(w: WorksheetEntity, today: LocalDate): Long {
        // Exact rule: completion requires every element answered. An incomplete
        // "completed" save is stored as a draft and awards nothing.
        val promptCount = worksheetById(w.typeId).prompts.size
        val answers = if (w.answers.isEmpty()) emptyList() else w.answers.split("\u001F")
        val effective = if (w.status == "completed" && !worksheetComplete(answers, promptCount)) {
            w.copy(status = "draft")
        } else {
            w
        }
        val id = if (effective.id == 0L) dao.insertWorksheet(effective)
            else { dao.updateWorksheet(effective); effective.id }
        if (effective.status == "completed") {
            awardOnce(
                today, Points.WORKSHEET, "Worksheet: ${effective.title}",
                key = "worksheet:$id",
            )
            dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "worksheet" && !it.done }
                ?.let { dao.updateTask(it.copy(done = true)) }
        }
        return id
    }

    suspend fun deleteWorksheet(id: Long) = dao.deleteWorksheet(id)

    suspend fun saveBehavioral(b: BehavioralEntity, today: LocalDate) {
        // Repository enforces the exact shape too (UI checks are not a
        // boundary): a completed plan needs 3+3 valid items.
        if (b.done) {
            val acts = b.activities.split("\u001F")
            val resps = b.responsibilities.split("\u001F")
            require(
                com.evertrail.mindbuddy.domain.isValidBehavioralPlan(acts, resps),
            ) { "Behavioural plan needs exactly 3 activities and 3 responsibilities" }
        }
        // Exact discrete 0..8 ratings; -1 after-sentinel preserved.
        val clean = b.copy(
            depressionBefore = b.depressionBefore.coerceIn(0, 8),
            pleasureBefore = b.pleasureBefore.coerceIn(0, 8),
            achievementBefore = b.achievementBefore.coerceIn(0, 8),
            depressionAfter = if (b.depressionAfter < 0) -1 else b.depressionAfter.coerceIn(0, 8),
            pleasureAfter = if (b.pleasureAfter < 0) -1 else b.pleasureAfter.coerceIn(0, 8),
            achievementAfter = if (b.achievementAfter < 0) -1 else b.achievementAfter.coerceIn(0, 8),
        )
        val wasDone = clean.id != 0L &&
            dao.behaviorals().firstOrNull { it.id == clean.id }?.done == true
        if (clean.id == 0L) dao.insertBehavioral(clean) else dao.updateBehavioral(clean)
        if (clean.done && !wasDone) {
            awardOnce(
                today, Points.BEHAVIORAL, "Behavioral activation",
                key = "ba:${today.toEpochDay()}",
            )
        }
    }

    suspend fun sendChat(today: LocalDate, text: String) {
        dao.insertChat(ChatEntity(role = "user", text = text, createdAt = System.currentTimeMillis()))
        val history = dao.chats()
        val reply = mindy.reply(history, text)
        dao.insertChat(ChatEntity(role = "mindy", text = reply, createdAt = System.currentTimeMillis() + 1))
        // One Mindy point per day; crisis messages never earn points.
        val recentUser = history.filter { it.role == "user" }.map { it.text }
        if (!Crisis.isCrisisContext(recentUser, text)) {
            awardOnce(today, Points.MINDY_CHAT, "Mindy chat", key = "mindy:${today.toEpochDay()}")
        } else {
            dao.markActive(DailyEntity(today.toEpochDay()))
        }
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "mindy" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    suspend fun clearChats() = dao.clearChats()

    suspend fun joinChallenge(id: String, today: LocalDate) {
        val existing = dao.challenges().firstOrNull { it.id == id }
        if (existing == null) {
            dao.insertChallengeIgnore(
                ChallengeEntity(id = id, joinedEpochDay = today.toEpochDay()),
            )
        } else if (existing.left) {
            // Rejoin restores the tombstone; check-ins are never reset.
            dao.saveChallenge(existing.copy(left = false))
        }
    }

    suspend fun leaveChallenge(id: String) {
        val existing = dao.challenges().firstOrNull { it.id == id } ?: return
        dao.saveChallenge(existing.copy(left = true))
    }

    /**
     * Challenge check-in. Where a real log exists the day must be backed
     * by it (mood logged, worksheet completed today); self-reported
     * challenges (walk/gratitude/sleep/kind) stay manual but are labelled
     * as such in the UI. Completed challenges pay nothing further.
     */
    suspend fun checkinChallenge(id: String, today: LocalDate): Boolean {
        val existing = dao.challenges().firstOrNull { it.id == id } ?: return false
        if (existing.left || existing.completed) return false
        val backed = when (id) {
            "mood_7", "gratitude_7" ->
                dao.moods().any { it.epochDay == today.toEpochDay() }
            "worksheet_3" -> dao.worksheets().any {
                it.status == "completed" &&
                    java.time.Instant.ofEpochMilli(it.updatedAt)
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDate() == today
            }
            else -> true // self-reported
        }
        if (!backed) return false
        val days = existing.checkinDays.split(",").filter { it.isNotBlank() }
            .map { it.toLong() }.toMutableSet()
        if (!days.add(today.toEpochDay())) return false
        val def = CHALLENGES.firstOrNull { it.id == id }
        val completed = def != null && days.size >= def.targetDays
        dao.saveChallenge(
            existing.copy(checkinDays = days.sorted().joinToString(","), completed = completed),
        )
        awardOnce(
            today, Points.CHALLENGE_DAY, "Challenge check-in",
            key = "challenge:$id:${today.toEpochDay()}",
        )
        if (completed && !existing.completed) {
            awardOnce(
                today, Points.CHALLENGE_COMPLETE, "Challenge complete",
                key = "challenge-complete:$id",
            )
        }
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "challenge" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
        return true
    }

    suspend fun completeLesson(lessonId: String, today: LocalDate) {
        val existing = dao.courseProgress().firstOrNull { it.lessonId == lessonId }
        if (existing != null && existing.completedAt > 0) {
            // Already-learned lesson still clears today's course task and
            // counts the day; it just pays no further points.
            dao.markActive(DailyEntity(today.toEpochDay()))
            dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "course" && !it.done }
                ?.let { dao.updateTask(it.copy(done = true)) }
            return
        }
        dao.saveCourseProgress(
            (existing ?: CourseProgressEntity(lessonId)).copy(completedAt = System.currentTimeMillis()),
        )
        awardOnce(today, Points.COURSE_LESSON, "Course lesson", key = "lesson:$lessonId")
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "course" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    /**
     * Knowledge test, original shape: pass = correct >= required where
     * required is two-thirds of total (2/3 passes). Percent is rounded
     * for display, never truncated into the pass comparison. Best score
     * is kept (fail-after-pass cannot re-arm the point), award once ever.
     */
    suspend fun recordQuiz(kitId: String, correct: Int, total: Int, today: LocalDate): Int {
        require(total > 0 && correct in 0..total) { "Invalid quiz result" }
        val pct = (correct * 100 + total / 2) / total
        val passed = correct * 3 >= total * 2
        val key = "quiz:$kitId"
        val existing = dao.courseProgress().firstOrNull { it.lessonId == key }
        dao.saveCourseProgress(
            (existing ?: CourseProgressEntity(key)).copy(
                quizScore = maxOf(existing?.quizScore ?: -1, pct),
                quizAttemptAt = System.currentTimeMillis(),
                completedAt = if (passed) {
                    existing?.completedAt?.takeIf { it > 0 }
                        ?: System.currentTimeMillis()
                } else existing?.completedAt ?: 0,
            ),
        )
        if (passed) {
            awardOnce(today, Points.KNOWLEDGE_TEST, "Knowledge test", key = "test:$kitId")
            dao.tasks(today.toEpochDay())
                .firstOrNull { it.kind == "knowledge_test" && !it.done }
                ?.let { dao.updateTask(it.copy(done = true)) }
        }
        return pct
    }

    suspend fun addPost(category: String, title: String, body: String) {
        dao.insertPost(
            CommunityPostEntity(
                category = category, title = title, body = body,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun updatePost(p: CommunityPostEntity) = dao.updatePost(p)

    suspend fun deletePost(id: Long) {
        dao.deleteReplies(id)
        dao.deletePost(id)
    }

    suspend fun addReply(postId: Long, body: String) {
        dao.insertReply(CommunityReplyEntity(postId = postId, body = body, createdAt = System.currentTimeMillis()))
    }

    suspend fun wipeAll() {
        // Everything: Room, DataStore, onboarding/reminder/crisis prefs,
        // live alarms and the posted notification. A "delete all" that
        // leaves quiz answers in SharedPrefs or alarms firing is a lie.
        dao.wipeMoods(); dao.wipeTasks(); dao.wipeWorksheets(); dao.wipeBehaviorals()
        dao.wipePoints(); dao.wipeDaily(); dao.wipeChallenges(); dao.wipeCourses()
        dao.wipePosts(); dao.wipeReplies(); dao.clearChats(); dao.wipeProfile()
        appContext.dataStore.edit { it.clear() }
        listOf("onboarding", "reminders", "crisis_help", "retention").forEach { name ->
            appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
                .edit().clear().apply()
        }
        com.evertrail.mindbuddy.notifications.Reminders.cancelWeekly(appContext)
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as android.app.NotificationManager
        manager.cancel(1001)
    }

    suspend fun exportJson(today: LocalDate): String {
        val s = snapshot(today)
        val root = JSONObject()
        root.put("app", "MindBuddy local export")
        root.put("version", 2)
        root.put("exportedEpochDay", today.toEpochDay())
        root.put("profile", JSONObject().apply {
            put("name", s.profile.name); put("nickname", s.profile.nickname)
            put("ageRange", s.profile.ageRange); put("gender", s.profile.gender)
            put("cbtFamiliarity", s.profile.cbtFamiliarity)
            put("route", s.profile.routeId); put("quizScore", s.profile.quizScore)
            put("planStartEpochDay", s.profile.planStartEpochDay)
            put("onboarded", s.profile.onboarded)
        })
        root.put("moods", JSONArray().apply {
            s.moods.forEach { m ->
                put(JSONObject().apply {
                    put("epochDay", m.epochDay); put("createdAt", m.createdAt)
                    put("score", m.score); put("tags", m.tags); put("note", m.note)
                    put("energy", m.energy); put("emotions", m.emotions)
                    put("triggers", m.triggers); put("sleep", m.sleep)
                    put("mindfulActivities", m.mindfulActivities)
                    put("symptoms", m.symptoms)
                })
            }
        })
        root.put("worksheets", JSONArray().apply {
            s.worksheets.forEach { w ->
                put(JSONObject().apply {
                    put("type", w.typeId); put("title", w.title); put("status", w.status)
                    put("answers", w.answers); put("moodBefore", w.moodBefore)
                    put("moodAfter", w.moodAfter)
                    put("plannedEpochDay", w.plannedEpochDay)
                    put("createdAt", w.createdAt); put("updatedAt", w.updatedAt)
                })
            }
        })
        root.put("behaviorals", JSONArray().apply {
            s.behaviorals.forEach { b ->
                put(JSONObject().apply {
                    put("epochDay", b.epochDay); put("activities", b.activities)
                    put("responsibilities", b.responsibilities)
                    put("durationMinutes", b.durationMinutes)
                    put("reminder", b.reminder); put("done", b.done)
                    put("depressionBefore", b.depressionBefore)
                    put("pleasureBefore", b.pleasureBefore)
                    put("achievementBefore", b.achievementBefore)
                    put("depressionAfter", b.depressionAfter)
                    put("pleasureAfter", b.pleasureAfter)
                    put("achievementAfter", b.achievementAfter)
                    put("createdAt", b.createdAt)
                })
            }
        })
        root.put("pointsLedger", JSONArray().apply {
            s.points.forEach { pt ->
                put(JSONObject().apply {
                    put("epochDay", pt.epochDay); put("amount", pt.amount)
                    put("reason", pt.reason); put("awardKey", pt.awardKey ?: "")
                })
            }
        })
        root.put("challenges", JSONArray().apply {
            s.challenges.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("joinedEpochDay", c.joinedEpochDay)
                    put("checkinDays", c.checkinDays); put("completed", c.completed)
                    put("left", c.left)
                })
            }
        })
        root.put("courseProgress", JSONArray().apply {
            s.courseProgress.forEach { c ->
                put(JSONObject().apply {
                    put("lessonId", c.lessonId); put("completedAt", c.completedAt)
                    put("quizScore", c.quizScore); put("quizAttemptAt", c.quizAttemptAt)
                })
            }
        })
        root.put("totalPoints", s.totalPoints)
        root.put("activeDays", JSONArray(s.activeDays.map { it.toEpochDay() }.sorted()))
        root.put("restDays", JSONArray(s.restDays.map { it.toEpochDay() }.sorted()))
        return root.toString(2)
    }

    /**
     * Import mood entries from an export. Parse-all-then-insert: any
     * malformed entry aborts before anything is written. No points or
     * active-day awards (importing your own export must not inflate
     * either), catalog fields and timestamps preserved, duplicates on
     * (epochDay, createdAt, score, note) skipped, dates sanity-bounded.
     * Returns number inserted.
     */
    suspend fun importMoodsJson(text: String, today: LocalDate): Int {
        require(text.length <= 5_000_000) { "File too large" }
        val json = JSONObject(text)
        require(json.optString("app").contains("MindBuddy")) { "Not a MindBuddy export" }
        val moods = json.optJSONArray("moods") ?: return 0
        val parsed = (0 until moods.length()).map { i ->
            val m = moods.getJSONObject(i)
            val epochDay = m.getLong("epochDay")
            require(
                epochDay in (today.toEpochDay() - 3650)..today.toEpochDay(),
            ) { "Mood date out of range" }
            MoodEntity(
                epochDay = epochDay,
                createdAt = m.optLong("createdAt", System.currentTimeMillis()),
                score = m.optInt("score", 3).coerceIn(1, 5),
                tags = m.optString("tags"), note = m.optString("note"),
                energy = m.optInt("energy", 5).coerceIn(0, 10),
                emotions = m.optString("emotions"), triggers = m.optString("triggers"),
                sleep = m.optString("sleep"),
                mindfulActivities = m.optString("mindfulActivities"),
                symptoms = m.optString("symptoms"),
            )
        }
        val existing = dao.moods()
            .map { listOf(it.epochDay, it.createdAt, it.score, it.note) }.toSet()
        var inserted = 0
        for (mood in parsed) {
            val key = listOf(mood.epochDay, mood.createdAt, mood.score, mood.note)
            if (key in existing) continue
            dao.insertMood(mood)
            inserted++
        }
        return inserted
    }

    suspend fun currentSettings(): Settings = settings.first()
}

private const val KEY_REST_DAYS = "retention_rest_days"
private const val KEY_CELEBRATED_LEVEL = "retention_celebrated_level"

private fun parseEpochDays(raw: String?): Set<LocalDate> =
    raw.orEmpty().split(",").filter { it.isNotBlank() }
        .mapNotNull { it.trim().toLongOrNull() }
        .map { LocalDate.ofEpochDay(it) }.toSet()
