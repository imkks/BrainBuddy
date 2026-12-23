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
import com.evertrail.mindbuddy.domain.planDayFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Settings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val themeMode: String = "system", // system | light | dark
    val language: String = "English",
)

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
) {
    val totalPoints: Int get() = points.sumOf { it.amount }
    fun streak(today: LocalDate): Int = currentStreak(activeDays, today)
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
class ScriptedMindyService : MindyChatService {
    override suspend fun reply(history: List<ChatEntity>, userText: String): String {
        if (Crisis.isCrisis(userText)) return Crisis.RESPONSE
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
    val mindy: MindyChatService = ScriptedMindyService()
    val community: CommunityService = LocalCommunityService()

    val settings: Flow<Settings> = appContext.dataStore.data.map { p ->
        Settings(
            reminderEnabled = p[booleanPreferencesKey("reminder_enabled")] ?: false,
            reminderHour = p[intPreferencesKey("reminder_hour")] ?: 9,
            themeMode = p[stringPreferencesKey("theme_mode")] ?: "system",
            language = p[stringPreferencesKey("language")] ?: "English",
        )
    }

    suspend fun saveSettings(s: Settings) {
        appContext.dataStore.edit { p ->
            p[booleanPreferencesKey("reminder_enabled")] = s.reminderEnabled
            p[intPreferencesKey("reminder_hour")] = s.reminderHour
            p[stringPreferencesKey("theme_mode")] = s.themeMode
            p[stringPreferencesKey("language")] = s.language
        }
    }

    suspend fun snapshot(today: LocalDate): Snapshot {
        ensureTodayTasks(today)
        return Snapshot(
            profile = dao.profile() ?: ProfileEntity(),
            moods = dao.moods(),
            tasks = dao.tasks(today.toEpochDay()),
            worksheets = dao.worksheets(),
            behaviorals = dao.behaviorals(),
            chats = dao.chats(),
            points = dao.points(),
            activeDays = dao.activeDays().map { LocalDate.ofEpochDay(it) }.toSet(),
            challenges = dao.challenges(),
            courseProgress = dao.courseProgress(),
            posts = dao.posts(),
            replies = dao.replies(),
        )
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
        dao.insertTasks(
            listOf(
                TaskEntity("$day:mood", day, "mood", "Mood check-in", "How are you feeling today?", points = Points.MOOD),
                TaskEntity("$day:affirmation", day, "affirmation", "Daily affirmation", affirmation, points = Points.AFFIRMATION),
                TaskEntity("$day:tip", day, "tip", "Daily tip", tip, points = Points.AFFIRMATION),
                TaskEntity("$day:worksheet", day, "worksheet", worksheet.title, plan.focus, points = Points.WORKSHEET),
                TaskEntity("$day:mindy", day, "mindy", "Talk with Mindy", "A few minutes of reflection.", points = Points.MINDY_CHAT),
                TaskEntity("$day:course", day, "course", "Wellness kit lesson", "Continue your course.", points = Points.COURSE_LESSON),
                TaskEntity("$day:challenge", day, "challenge", "Challenge check-in", "Keep your streak going.", points = Points.CHALLENGE_DAY),
            ),
        )
    }

    suspend fun saveProfile(p: ProfileEntity) = dao.saveProfile(p)

    private suspend fun award(today: LocalDate, amount: Int, reason: String) {
        if (amount <= 0) return
        dao.insertPoints(PointsEntity(epochDay = today.toEpochDay(), amount = amount, reason = reason))
        dao.markActive(DailyEntity(today.toEpochDay()))
        val streak = currentStreak(dao.activeDays().map { LocalDate.ofEpochDay(it) }.toSet(), today)
        if (streak > 0 && streak % 7 == 0) {
            val already = dao.points().any { it.epochDay == today.toEpochDay() && it.reason == "7-day streak" }
            if (!already) {
                dao.insertPoints(PointsEntity(epochDay = today.toEpochDay(), amount = Points.STREAK_7, reason = "7-day streak"))
            }
        }
    }

    suspend fun completeTask(task: TaskEntity, today: LocalDate) {
        if (task.done) return
        dao.updateTask(task.copy(done = true))
        award(today, task.points, task.title)
    }

    suspend fun addMood(today: LocalDate, score: Int, tags: List<String>, note: String, energy: Int) {
        dao.insertMood(
            MoodEntity(
                epochDay = today.toEpochDay(), createdAt = System.currentTimeMillis(),
                score = score.coerceIn(1, 5), tags = tags.joinToString(","), note = note,
                energy = energy.coerceIn(0, 10),
            ),
        )
        award(today, Points.MOOD, "Mood record")
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "mood" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    suspend fun deleteMood(id: Long) = dao.deleteMood(id)

    suspend fun saveWorksheet(w: WorksheetEntity, today: LocalDate): Long {
        val id = if (w.id == 0L) dao.insertWorksheet(w) else { dao.updateWorksheet(w); w.id }
        if (w.status == "completed") {
            award(today, Points.WORKSHEET, "Worksheet: ${w.title}")
            dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "worksheet" && !it.done }
                ?.let { dao.updateTask(it.copy(done = true)) }
        }
        return id
    }

    suspend fun deleteWorksheet(id: Long) = dao.deleteWorksheet(id)

    suspend fun saveBehavioral(b: BehavioralEntity, today: LocalDate) {
        if (b.id == 0L) dao.insertBehavioral(b) else dao.updateBehavioral(b)
        if (b.done) award(today, Points.BEHAVIORAL, "Behavioral activation")
    }

    suspend fun sendChat(today: LocalDate, text: String) {
        dao.insertChat(ChatEntity(role = "user", text = text, createdAt = System.currentTimeMillis()))
        val history = dao.chats()
        val reply = mindy.reply(history, text)
        dao.insertChat(ChatEntity(role = "mindy", text = reply, createdAt = System.currentTimeMillis() + 1))
        award(today, Points.MINDY_CHAT, "Mindy chat")
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "mindy" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    suspend fun clearChats() = dao.clearChats()

    suspend fun joinChallenge(id: String, today: LocalDate) {
        dao.saveChallenge(ChallengeEntity(id = id, joinedEpochDay = today.toEpochDay()))
    }

    suspend fun leaveChallenge(id: String) = dao.deleteChallenge(id)

    suspend fun checkinChallenge(id: String, today: LocalDate) {
        val existing = dao.challenges().firstOrNull { it.id == id } ?: return
        val days = existing.checkinDays.split(",").filter { it.isNotBlank() }.map { it.toLong() }.toMutableSet()
        if (!days.add(today.toEpochDay())) return
        val def = CHALLENGES.firstOrNull { it.id == id }
        val completed = def != null && days.size >= def.targetDays
        dao.saveChallenge(
            existing.copy(checkinDays = days.sorted().joinToString(","), completed = completed),
        )
        award(today, Points.CHALLENGE_DAY, "Challenge check-in")
        if (completed && !existing.completed) award(today, Points.CHALLENGE_COMPLETE, "Challenge complete")
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "challenge" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    suspend fun completeLesson(lessonId: String, today: LocalDate) {
        val existing = dao.courseProgress().firstOrNull { it.lessonId == lessonId }
        if (existing != null && existing.completedAt > 0) return
        dao.saveCourseProgress(
            (existing ?: CourseProgressEntity(lessonId)).copy(completedAt = System.currentTimeMillis()),
        )
        award(today, Points.COURSE_LESSON, "Course lesson")
        dao.tasks(today.toEpochDay()).firstOrNull { it.kind == "course" && !it.done }
            ?.let { dao.updateTask(it.copy(done = true)) }
    }

    /** Returns score percent; records attempt (48h retry rule enforced in UI via quizAttemptAt). */
    suspend fun recordQuiz(kitId: String, correct: Int, total: Int, today: LocalDate): Int {
        val pct = if (total == 0) 0 else correct * 100 / total
        val key = "quiz:$kitId"
        val existing = dao.courseProgress().firstOrNull { it.lessonId == key }
        dao.saveCourseProgress(
            (existing ?: CourseProgressEntity(key)).copy(
                quizScore = pct, quizAttemptAt = System.currentTimeMillis(),
                completedAt = if (pct >= 67) System.currentTimeMillis() else existing?.completedAt ?: 0,
            ),
        )
        if (pct >= 67 && (existing == null || existing.quizScore < 67)) {
            award(today, Points.KNOWLEDGE_TEST, "Knowledge test")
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
        dao.wipeMoods(); dao.wipeTasks(); dao.wipeWorksheets(); dao.wipeBehaviorals()
        dao.wipePoints(); dao.wipeDaily(); dao.wipeChallenges(); dao.wipeCourses()
        dao.wipePosts(); dao.wipeReplies(); dao.clearChats(); dao.wipeProfile()
    }

    suspend fun exportJson(today: LocalDate): String {
        val s = snapshot(today)
        val root = JSONObject()
        root.put("app", "MindBuddy local export")
        root.put("exportedEpochDay", today.toEpochDay())
        root.put("profile", JSONObject().apply {
            put("name", s.profile.name); put("nickname", s.profile.nickname)
            put("route", s.profile.routeId); put("quizScore", s.profile.quizScore)
        })
        root.put("moods", JSONArray().apply {
            s.moods.forEach { m ->
                put(JSONObject().apply {
                    put("epochDay", m.epochDay); put("score", m.score)
                    put("tags", m.tags); put("note", m.note); put("energy", m.energy)
                })
            }
        })
        root.put("worksheets", JSONArray().apply {
            s.worksheets.forEach { w ->
                put(JSONObject().apply {
                    put("type", w.typeId); put("title", w.title); put("status", w.status)
                    put("answers", w.answers)
                })
            }
        })
        root.put("totalPoints", s.totalPoints)
        root.put("activeDays", JSONArray(s.activeDays.map { it.toEpochDay() }))
        return root.toString(2)
    }

    suspend fun currentSettings(): Settings = settings.first()
}
