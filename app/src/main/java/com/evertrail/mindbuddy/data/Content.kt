package com.evertrail.mindbuddy.data

import com.evertrail.mindbuddy.domain.Route

/**
 * Authored local seed content. The original served most content from its backend;
 * quiz questions below reuse the user's own embedded questions where recovered.
 * Clinical review is required before any release.
 */

val LIKERT_OPTIONS = listOf("Never", "Sometimes", "Often", "Almost always")

val QUIZ_QUESTIONS: Map<Route, List<String>> = mapOf(
    Route.ANXIETY to listOf(
        "How often do you feel anxious or worried?",
        "How difficult is it to control your worry?",
        "How often do you avoid situations due to anxiety?",
        "Do you experience sudden anxiety spikes (panic attacks)?",
        "How often do you have trouble sleeping due to worry?",
        "How does anxiety affect your concentration?",
        "Do you tend to assume the worst outcomes?",
        "How often do you worry about future events?",
    ),
    Route.DEPRESSION to listOf(
        "How would you describe your mood most days?",
        "How is your energy level on most days?",
        "How is your sleep affected?",
        "How has your appetite changed recently?",
        "Do you still enjoy activities that used to interest you?",
        "Do you feel isolated or lonely?",
        "How often do you cry?",
        "How do you feel about yourself most days?",
    ),
    Route.OVERTHINKING to listOf(
        "How often do you find yourself overthinking situations?",
        "How long does overthinking usually last once it starts?",
        "What emotions do you experience when overthinking?",
        "How does overthinking affect your sleep?",
        "How does overthinking impact your decision-making?",
        "How is your concentration affected by overthinking?",
        "Do you often replay past conversations in your mind?",
        "How easy is it for you to let go of a thought once it starts?",
    ),
    Route.PROCRASTINATION to listOf(
        "How often do you leave tasks until the last minute?",
        "How often do you delay starting even when you know it matters?",
        "How much does procrastination affect your sleep or rest?",
        "How often do you feel guilty or stressed about delayed tasks?",
        "How often do you avoid tasks because they feel too big?",
        "How often do you get distracted when you sit down to work?",
        "How much does delaying affect your confidence?",
        "How often do deadlines have to force you to start?",
    ),
    Route.ADHD to listOf(
        "How often do you have trouble sustaining attention on tasks?",
        "How often do you forget appointments, items or commitments?",
        "How often do you feel restless or unable to sit still?",
        "How often do you interrupt others or finish their sentences?",
        "How often do you struggle to organise tasks and time?",
        "How often do you lose things you need day to day?",
        "How often do you act impulsively without thinking it through?",
        "How much do these patterns affect work, study or relationships?",
    ),
    Route.GROWTH to listOf(
        "How often do you feel stuck in your personal growth?",
        "How much do you want to build better daily habits?",
        "How often does self-doubt hold you back?",
        "How much do you want to improve how you handle stress?",
        "How often do you compare yourself to others?",
        "How much do you want to grow your confidence?",
        "How often do you reflect on your thoughts and feelings?",
        "How ready do you feel to work on yourself consistently?",
    ),
)

data class WorksheetType(
    val id: String,
    val title: String,
    val description: String,
    val group: String,
    val minutes: Int,
    val prompts: List<String>,
)

/** 14 schema types from the original + sentence completion + ADHD planner. */
val WORKSHEETS: List<WorksheetType> = listOf(
    WorksheetType("thought_record", "Thought Record", "Catch an unhelpful thought and examine it like a kind scientist.", "For anxious thoughts", 8, listOf(
        "What was the situation? Where were you, who was there, what happened?",
        "What went through your mind? Write the exact thought.",
        "What emotions did you feel, and how strong (0–100)?",
        "What is the evidence for this thought?",
        "What is the evidence against it? What would you tell a friend?",
        "What is a more balanced thought, and how do you feel now?",
    )),
    WorksheetType("abc_model", "ABC Model", "Separate the event, your beliefs about it, and the consequences.", "For anxious thoughts", 7, listOf(
        "A — Activating event: what actually happened, facts only?",
        "B — Beliefs: what did you tell yourself about it?",
        "C — Consequences: how did you feel and what did you do?",
        "Which belief was most unhelpful or exaggerated?",
        "What is a more helpful belief you could practise instead?",
    )),
    WorksheetType("challenging_anxious_thoughts", "Challenging Anxious Thoughts", "Question anxious predictions before they run the day.", "For anxious thoughts", 5, listOf(
        "What is the anxious prediction, exactly?",
        "How likely is it really, from 0–100%? What has happened before?",
        "If it did happen, how would you cope, step by step?",
    )),
    WorksheetType("examining_evidence", "Examining the Evidence", "Put a worrying thought on trial, fairly.", "For anxious thoughts", 6, listOf(
        "Write the thought as a clear statement.",
        "Evidence that supports it (facts, not feelings):",
        "Evidence that does not support it:",
        "Verdict: what is the fairest conclusion?",
    )),
    WorksheetType("identify_triggers", "Identify Triggers", "Find the situations that reliably set off difficult feelings.", "For anxious thoughts", 5, listOf(
        "When did you last feel this way? What was happening just before?",
        "What do those moments have in common (place, people, time, body state)?",
        "What is one small change that could make the next trigger easier?",
    )),
    WorksheetType("socratic_questions", "Socratic Questions", "Eleven gentle questions that loosen a stuck thought.", "For anxious thoughts", 12, listOf(
        "What is the thought you want to examine?",
        "What evidence supports it?",
        "What evidence goes against it?",
        "Is there another way to look at this situation?",
        "What is the worst that could realistically happen?",
        "What is the best that could happen?",
        "What is most likely to happen?",
        "If the worst happened, how would you cope?",
        "What would you tell a friend thinking this?",
        "How will this feel in a week, a month, a year?",
        "What is a more balanced way to see it now?",
    )),
    WorksheetType("keeping_thought_as_thought", "Keeping Thought as Thought", "Thoughts are mental events, not facts or commands.", "For overthinking", 6, listOf(
        "Write the sticky thought exactly as it appears.",
        "Rewrite it: 'I am having the thought that…' — notice the distance.",
        "What does this thought want you to do or avoid?",
        "What matters to you here, underneath the noise?",
        "What small step fits your values, thought or no thought?",
    )),
    WorksheetType("distractions_cope", "Distractions to Cope", "Build a menu of healthy ways to shift attention.", "For low days", 5, listOf(
        "When do you most need a distraction that actually helps?",
        "Which activities absorb you in a good way (move, make, connect, senses)?",
        "What could you prepare in advance so it is easy to start?",
        "Which one will you try next time, and when?",
    )),
    WorksheetType("behavioral_action", "Behavioral Action", "Small actions first; motivation often follows.", "For low days", 6, listOf(
        "What have you been avoiding or putting off?",
        "What is the smallest visible first step (under 10 minutes)?",
        "When exactly will you do it, and where?",
        "What might get in the way, and how will you handle it?",
        "Afterwards: what did you notice about mood and energy?",
    )),
    WorksheetType("challenge_avoidance", "Challenge Avoidance", "Approach feared things gradually and safely.", "For anxious thoughts", 7, listOf(
        "What are you avoiding, and what do you fear will happen?",
        "Build a ladder: easiest version to hardest version.",
        "Which rung will you try first, and when?",
        "Afterwards: what actually happened? What did you learn?",
    )),
    WorksheetType("manage_stress", "Manage Your Stress", "Map your stress load and lighten it deliberately.", "For focus", 8, listOf(
        "What is taking most of your energy right now?",
        "Which parts can you influence, and which can you not?",
        "What is your body telling you (sleep, tension, appetite)?",
        "What has helped you recover before?",
        "What will you say no to, delay, or simplify this week?",
        "What is one restorative thing you will schedule?",
    )),
    WorksheetType("positive_reframing", "Positive Reframing", "Find the fair, useful angle without pretending.", "For low days", 5, listOf(
        "Describe the situation that is bothering you.",
        "What is your current interpretation of it?",
        "What else could it mean? What is the kindest fair reading?",
        "What can this teach you, or make possible?",
    )),
    WorksheetType("prepare_negative_emotions", "Prepare for Negative Emotions", "Plan for hard moments before they arrive.", "For low days", 5, listOf(
        "Which difficult emotion tends to catch you off guard?",
        "What usually triggers it, and what are the early signs?",
        "What is your plan for the first ten minutes next time?",
    )),
    WorksheetType("self_esteem", "Self-Esteem", "Collect evidence of your worth and capability.", "For low days", 8, listOf(
        "Write three things you handled reasonably well recently, however small.",
        "What would someone who cares about you say are your strengths?",
        "Which harsh self-judgment shows up most? Where did it come from?",
        "What is a fairer, evidence-based view of yourself?",
        "What is one kind thing you can do for yourself today?",
        "Finish: 'I deserve care and respect because…'",
    )),
    WorksheetType("sentence_completion", "Sentence Completion", "Finish the stems honestly; notice what surfaces.", "For focus", 6, listOf(
        "Right now, I feel…",
        "What I need most today is…",
        "One thing I keep avoiding is…",
        "I am proud that I…",
        "If I were kinder to myself, I would…",
        "Tomorrow, one small step I can take is…",
    )),
    WorksheetType("adhd_planner", "ADHD Planner", "External structure for a busy brain: plan, sprint, review.", "For focus", 7, listOf(
        "Brain dump: everything on your mind, unfiltered.",
        "Pick the top 3. What is the very first physical step of #1?",
        "Time-box it: how many minutes, and what is the reward after?",
        "What distractions will you remove or park before starting?",
        "Review: what got done, what slipped, what will you adjust?",
    )),
)

fun worksheetById(id: String): WorksheetType = WORKSHEETS.firstOrNull { it.id == id } ?: WORKSHEETS.first()

val MOOD_LABELS = listOf("Terrible", "Bad", "Okay", "Good", "Very Good")
val EMOTION_TAGS = listOf("Happy", "Sad", "Anxious", "Angry", "Stressed", "Tired", "Neutral", "Calm")

data class Activity(val title: String, val minutes: Int, val effort: String, val category: String)

val ACTIVITIES = listOf(
    Activity("Call a friend", 15, "Light", "Connect"),
    Activity("Clean the kitchen", 20, "Medium", "Home"),
    Activity("Listen to music", 10, "Light", "Rest"),
    Activity("Read a book", 20, "Light", "Rest"),
    Activity("Meditation", 10, "Light", "Calm"),
    Activity("Walk outside", 20, "Light", "Move"),
    Activity("Stretch gently", 10, "Light", "Move"),
    Activity("Cook a simple meal", 30, "Medium", "Home"),
    Activity("Water the plants", 10, "Light", "Home"),
    Activity("Write in a journal", 10, "Light", "Reflect"),
    Activity("Take a shower and get dressed", 15, "Light", "Care"),
    Activity("Tidy one small area", 15, "Medium", "Home"),
    Activity("Message someone you like", 5, "Light", "Connect"),
    Activity("Sit in sunlight", 10, "Light", "Rest"),
    Activity("Do a short workout", 25, "Hard", "Move"),
    Activity("Draw or doodle", 15, "Light", "Create"),
    Activity("Make tea and drink it slowly", 10, "Light", "Calm"),
    Activity("Plan tomorrow in three lines", 10, "Light", "Reflect"),
)

val AFFIRMATIONS = listOf(
    "I can take this one small step at a time.",
    "My feelings are information, not instructions.",
    "I have survived every hard day so far.",
    "Rest is productive too.",
    "I am allowed to be a work in progress.",
    "This feeling will pass, like others before it.",
    "I deserve the same kindness I give others.",
    "Small progress is still progress.",
    "I can notice a thought without obeying it.",
    "My worth is not measured by my output.",
    "I can ask for help; that is strength.",
    "Today I will be gentle with my pace.",
    "I am more than my worst moment.",
    "Breathing slowly, I can steady myself.",
    "I can handle uncertainty one hour at a time.",
    "What I practise grows stronger.",
    "I release the need to be perfect today.",
    "My needs matter too.",
    "I can start again, as many times as needed.",
    "I trust myself to cope with what comes.",
    "Healing is not linear, and that is normal.",
    "I choose curiosity over self-criticism.",
    "I am enough, even on low days.",
    "One kind action can change a day.",
    "I can let thoughts pass like weather.",
    "My future self is grateful for today's small step.",
    "I am learning, and learning takes time.",
    "Calm is a skill I can practise.",
    "I matter to the people around me.",
    "Today, done is better than perfect.",
)

val TIPS = listOf(
    "Name the feeling out loud; labelling emotions reduces their intensity.",
    "Two minutes of slow breathing (out longer than in) calms the nervous system.",
    "Schedule worry: give rumination a 15-minute window, then postpone it.",
    "Make the first step embarrassingly small; starting is the hard part.",
    "Daylight before noon helps sleep tonight.",
    "Write the thought down; paper holds it so your head doesn't have to.",
    "Ask: what would I say to a friend in this exact situation?",
    "Move for five minutes before deciding you can't do more.",
    "Keep a 'done list' next to your to-do list.",
    "Notice 5 things you can see, 4 you can hear, 3 you can feel.",
    "Limit news and scrolling when your mood is low.",
    "Eat, hydrate, rest — check the basics before judging yourself.",
    "Plan one pleasant thing daily, however small.",
    "Catch 'always' and 'never' thoughts; they are rarely accurate.",
    "Break tasks into steps you could do in ten minutes.",
    "Talk to someone; isolation feeds low mood.",
    "Set a regular wake time, even on weekends.",
    "Reward effort, not only outcomes.",
    "If a thought repeats, ask what problem it is trying to solve.",
    "Prepare tomorrow's first step tonight.",
    "Gentle self-talk is a skill, not a personality trait.",
    "Avoidance feels good for minutes and costs hours.",
    "Track mood for a week before concluding what helps.",
    "One thing at a time is a legitimate strategy.",
    "Celebrate finishing small things; momentum is real.",
    "Your brain predicts; it does not prophesy.",
    "Keep your phone out of the bedroom if you can.",
    "Say no to one non-essential thing this week.",
    "Revisit a worksheet that helped before.",
    "Progress photos beat perfect plans: note one win daily.",
)

data class Lesson(val id: String, val title: String, val minutes: Int, val body: String)
data class CourseKit(
    val id: String, val title: String, val description: String,
    val lessons: List<Lesson>, val test: List<TestQuestion>,
)
data class TestQuestion(val question: String, val options: List<String>, val correctIndex: Int)

val COURSE_KITS = listOf(
    CourseKit(
        "essential", "Essential Mind Wellness Kit",
        "Core CBT skills: thoughts, feelings, behaviour, and how they loop.",
        listOf(
            Lesson("essential_1", "How CBT sees the loop", 6, "Cognitive Behavioural Therapy starts from a simple loop: situations trigger thoughts, thoughts shape feelings, feelings drive behaviour, and behaviour creates new situations.\n\nYou cannot always change the situation, but thoughts and behaviour are workable. That is hopeful news: small changes anywhere in the loop can shift the whole system.\n\nTry today: notice one loop. Write the situation, the thought, the feeling, and what you did. Awareness is the first skill."),
            Lesson("essential_2", "Automatic thoughts", 7, "Automatic thoughts are the quick interpretations your mind offers — 'they think I'm boring', 'I'll fail anyway'. They feel like facts, but they are guesses, often biased by mood.\n\nCBT does not ask you to think positively. It asks you to think accurately: catch the thought, write it down, and check the evidence like a kind scientist.\n\nTry today: complete a Thought Record for one moment that stung."),
            Lesson("essential_3", "Behaviour first", 6, "When mood is low, motivation disappears — waiting to feel like it rarely works. Behavioural activation flips the order: act small first, and let mood follow.\n\nPleasure and achievement both matter. A short walk (pleasure) and clearing one drawer (achievement) each feed mood differently.\n\nTry today: schedule one pleasant and one useful activity, ten minutes each."),
            Lesson("essential_4", "Sleep, energy and mood", 6, "Sleep and mood push on each other. Poor sleep lowers emotional resilience; anxiety and low mood disturb sleep.\n\nAnchors that help: a regular wake time, daylight early, screens dimmed late, and a wind-down routine. If worry visits at night, park it on paper for tomorrow's worry window.\n\nTry today: choose your wake time for the week and protect it."),
        ),
        listOf(
            TestQuestion("In the CBT loop, what can you usually work on most directly?", listOf("Other people", "Thoughts and behaviour", "The past"), 1),
            TestQuestion("Automatic thoughts are best treated as…", listOf("Facts", "Guesses to check", "Commands to obey"), 1),
            TestQuestion("Behavioural activation suggests…", listOf("Wait for motivation", "Act small first, mood follows", "Avoid everything hard"), 1),
        ),
    ),
    CourseKit(
        "growth", "Growth Mind Wellness Kit",
        "Confidence, habits and self-compassion for the longer term.",
        listOf(
            Lesson("growth_1", "Self-compassion is a skill", 6, "Self-criticism feels motivating but usually drains energy and increases avoidance. Self-compassion — treating yourself as you would a good friend — is linked to persistence and recovery from setbacks.\n\nIt has three parts: kindness, common humanity ('others struggle too'), and mindfulness of the feeling without drowning in it.\n\nTry today: rewrite one self-critical sentence in a friend's voice."),
            Lesson("growth_2", "Habits that stick", 7, "Habits stick when they are tiny, attached to an existing routine, and immediately rewarding. 'After breakfast, I write one line' beats 'I will journal daily'.\n\nDesign for your worst day, not your best. A two-minute version keeps the chain alive.\n\nTry today: shrink one habit until it feels almost too easy, then anchor it."),
            Lesson("growth_3", "Working with setbacks", 6, "Setbacks are data, not verdicts. A growth reading asks: what happened, what can I learn, what will I adjust?\n\nWatch for all-or-nothing thinking: one missed day does not erase progress. The skill is returning, not never slipping.\n\nTry today: write one setback and one adjustment, without judgement."),
            Lesson("growth_4", "Values and direction", 6, "Goals end; values give direction. 'Be a caring friend', 'keep learning', 'look after my body' can guide daily choices even when motivation dips.\n\nWhen a thought is sticky, ask: what would acting on my values look like in the next ten minutes?\n\nTry today: name one value and one small action that expresses it."),
        ),
        listOf(
            TestQuestion("Self-compassion mainly helps by…", listOf("Lowering standards", "Supporting persistence after setbacks", "Avoiding responsibility"), 1),
            TestQuestion("A sticky habit is usually…", listOf("Huge and heroic", "Tiny and anchored to a routine", "Kept secret"), 1),
            TestQuestion("A setback is best read as…", listOf("A verdict", "Data for adjustment", "Proof to quit"), 1),
        ),
    ),
)

data class ChallengeDef(val id: String, val title: String, val description: String, val targetDays: Int)

val CHALLENGES = listOf(
    ChallengeDef("mood_7", "Track your mood for 7 days straight!", "Check in with your mood every day for a week and watch patterns appear.", 7),
    ChallengeDef("walk_5", "Five walks", "Take a ten-minute walk on five different days.", 5),
    ChallengeDef("worksheet_3", "Three worksheets", "Complete three worksheets this week — any types you like.", 3),
    ChallengeDef("gratitude_7", "Seven small gratitudes", "Note one thing you are grateful for, seven days running.", 7),
    ChallengeDef("sleep_7", "Steady wake time", "Wake at the same time (±30 min) for seven days.", 7),
    ChallengeDef("kind_5", "Kind self-talk", "Catch one self-critical thought a day and rewrite it kindly, five days.", 5),
)

val COMMUNITY_CATEGORIES = listOf(
    "All Posts", "Anxiety & Stress", "ADHD", "Overthinking", "Procrastination",
    "Personal Growth", "Mood Swings", "Loneliness", "Relationships", "General",
)
