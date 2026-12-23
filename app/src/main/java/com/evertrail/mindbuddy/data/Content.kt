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
    /** Original element ids (q1..; Socratic skips q6). Empty = q1..qn. */
    val elementIds: List<String> = emptyList(),
    /** Original per-element description/hint, aligned with [prompts]. */
    val promptHints: List<String> = emptyList(),
) {
    fun elementId(index: Int): String = elementIds.getOrElse(index) { "q${index + 1}" }
    fun promptHint(index: Int): String = promptHints.getOrElse(index) { "" }
}

/**
 * Exact embedded schemas recovered from the original bundle: 12 sentence-
 * completion types + ABC Model (5) + Behavioral Action (5), element titles and
 * descriptions verbatim. Our ids stay stable (examining_evidence, manage_stress,
 * prepare_negative_emotions, distractions_cope) so saved rows/plans keep working.
 * sentence_completion and adhd_planner are authored extras. Descriptions are
 * ours where the original text was off-topic copy-paste (self-esteem,
 * distractions, prepare-for-negative-emotions). Completion requires every
 * element non-empty; no mood before/after wrap on generic worksheets.
 */
val WORKSHEETS: List<WorksheetType> = listOf(
    WorksheetType("thought_record", "Thought Record", "Catch an unhelpful thought and examine it like a kind scientist.", "For anxious thoughts", 8, listOf(
        "Situation - What happened?",
        "Thought - What did you think at that moment?",
        "Emotion - How did you feel?",
        "Behavior - What did you do?",
        "Physical Sensations - What did you feel in your body?",
        "Alternate Thought - What might be another interpretation of this situation?",
    ), promptHints = listOf(
        "Describe the situation that led to unwanted emotions or behaviors. Record only the facts of what happened, without any interpretation.",
        "Thoughts are like an inner monologue. They can be statements or questions.",
        "Write a single word or a description of a feeling. If your feelings changed throughout the experience, describe that process.",
        "Record what you did in response to the situation.",
        "Describe if you experienced tension, fatigue, shaking, physical irritability, pain or feeling nauseous.",
        "What's a different thought you could've had? The goal isn't to be overly positive—you just want to be fair.",
    )),
    WorksheetType("abc_model", "ABC Model", "See how thoughts, feelings, and actions connect.", "For anxious thoughts", 7, listOf(
        "Activating Event - What happened?",
        "Beliefs/Thoughts - What went through your mind?",
        "Consequences - What were your emotions and actions?",
        "Alternative Belief - What's another way to think about this?",
        "New Consequences - How might you feel/act with this new thought?",
    ), promptHints = listOf(
        "Describe the specific situation that triggered your response. Only include facts, not interpretations.",
        "Record your automatic thoughts, assumptions, and interpretations about the event.",
        "Note both your emotional response and what you did as a result.",
        "Try to find a more balanced or realistic thought about the situation.",
        "Consider how different thoughts might lead to different emotions and behaviors.",
    )),
    WorksheetType("challenging_anxious_thoughts", "Challenging Anxious Thoughts", "Question anxious predictions before they run the day.", "For anxious thoughts", 5, listOf(
        "What are you recently feeling anxious about?",
        "If your anxious thought come true, what is the worst that could happen?",
        "If your thought does come true, would it still matter one week? One month? One year?",
    )),
    WorksheetType("examining_evidence", "Examining The Evidence", "Put a worrying thought on trial, fairly.", "For anxious thoughts", 6, listOf(
        "What negative or unhelpful thought have you had recently?",
        "What evidence supports that your thought might be true?",
        "What evidence supports that your thought might not be true?",
        "Considering all the evidences, what is another perspective to think about your negative thought?",
    )),
    WorksheetType("identify_triggers", "Identify Triggers", "Find the situations that reliably set off difficult feelings.", "For anxious thoughts", 5, listOf(
        "What is something that triggers a strong negative emotional reaction in yourself?",
        "How does this trigger affect your thoughts and actions?",
        "What strategies can you use to cope with or reduce the impact of this trigger?",
    )),
    WorksheetType("socratic_questions", "Socratic Questioning", "Question your thoughts with guided reflection.", "For anxious thoughts", 12, listOf(
        "What is the evidence for this thought? Against it?",
        "Am I basing this thought on facts, or on feelings?",
        "Is this thought black and white, when reality is more complicated?",
        "Could I be misinterpreting the evidence? Am I making any assumptions?",
        "Might other people have different interpretations of this same situation? What are they?",
        "Am I looking at all the evidence, or just what supports my thought?",
        "Could my thought be exaggeration of what's true?",
        "Am I having this thought out of habit, or do the facts support it?",
        "Is my thought a likely scenario, or is it the worst case scenario?",
        "What will matter a year from now? What about five years from now?",
        "If my friend were in this situation, what would I tell them?",
    ), elementIds = listOf("q1", "q2", "q3", "q4", "q5", "q7", "q8", "q9", "q10", "q11", "q12"),
        promptHints = listOf(
            "",
            "Ask yourself — is this coming from what I know, or how I feel right now?",
            "",
            "Are you jumping to conclusions or filling in gaps without enough facts?",
            "Imagine how someone else might see this — could their view be different?",
            "Try to consider everything — not only what fits your current belief.",
            "Check if your thought makes things seem worse or bigger than they really are.",
            "Is this a pattern of thinking you often fall into, or is it truly based on facts?",
            "",
            "Zoom out — will this still affect you in the long run?",
            "Step outside yourself. What advice would you give to someone you care about?",
        )),
    WorksheetType("keeping_thought_as_thought", "Keeping Thought As Thought", "Thoughts are mental events, not facts or commands.", "For overthinking", 6, listOf(
        "Write down a distressing thought you had recently:",
        "Now write the same thought filling the blank part:",
        "Do the same with this blank:",
        "Now write the same thought filling the blank part:",
        "How do you feel about the distressing thought now?",
    ), promptHints = listOf(
        "",
        "I am aware that ...",
        "I have noticed ...",
        "I am having the thought that ...",
        "",
    )),
    WorksheetType("distractions_cope", "Using Distractions to Cope", "Build a menu of healthy ways to shift attention.", "For low days", 5, listOf(
        "What is a situation in which you automatically seek distractions in response to rapidly escalating emotions?",
        "Are distractions in alignment with your values in this situation, or are there better ways to react?",
        "What are the distractions you usually lean on? Are they effective?",
        "Are there healthier distractions you can cultivate in your life?",
    ), promptHints = listOf(
        "Reflect on recent experiences and identify patterns.",
        "Think about the short-term and long-term consequences of using distractions.",
        "Reflect on whether these distractions are truely helping you cope or just delaying the inevitable.",
        "Consider activities that align with your values and goals.",
    )),
    WorksheetType("behavioral_action", "Behavioral Action", "Boost your mood through positive actions.", "For low days", 6, listOf(
        "List Activities You Enjoy",
        "List Responsibilities You've Been Avoiding",
        "Which activity or responsibility did you complete?",
        "How do you feel before the activity?",
        "How do you feel after completing the activity?",
    ), promptHints = listOf(
        "Write down up to 3 activities that make you feel good.",
        "Write down up to 3 responsibilities you want to take care of.",
        "Select the task you've completed today.",
        "Rate your mood before beginning this activity: depression, pleasure, and achievement right now (0–8 each). The Behavioural Activation planner in Tools records these as buttons.",
        "Reflect on your mood after finishing the activity: depression, pleasure, and achievement (0–8 each).",
    )),
    WorksheetType("challenge_avoidance", "Challenge Avoidance", "Approach feared things gradually and safely.", "For anxious thoughts", 7, listOf(
        "What painful thoughts, feelings, or sensations showed up today?",
        "What did you do to escape, avoid, or get rid of them?",
        "What did it cost you? Think health, relationship, time, suffering",
        "What could you do differently next time?",
    )),
    WorksheetType("manage_stress", "Manage Your Stress", "Map your stress load and lighten it deliberately.", "For focus", 8, listOf(
        "What are you currently stressed about?",
        "What is the source of your stress?",
        "What is this stress telling you? Any lessons to be learnt?",
        "What is within your control that you can change?",
        "What is out of your control that you can accept or let go of?",
        "What is one thing you can do right now to reduce your stress?",
    )),
    WorksheetType("positive_reframing", "Positive Reframing", "Find the fair, useful angle without pretending.", "For low days", 5, listOf(
        "What negative thought or feeling are you currently having?",
        "What are some benefits of thinking or feeling this way?",
        "How might this thought or feeling help you in some way?",
        "What does this thought or feeling show about you and your values that is positive? Meaningful? Amazing?",
    )),
    WorksheetType("prepare_negative_emotions", "Prepare for Negative Emotions", "Plan for hard moments before they arrive.", "For low days", 5, listOf(
        "Describe a situation that is likely to prompt unpleasant emotions.",
        "Decide what coping or problem-solving skill you want to use in this situation.",
        "How exactly will you cope with the situation and with your emotions",
    ), promptHints = listOf(
        "",
        "Choose a skill that has been helpful in the past or one you'd like to try.",
        "",
    )),
    WorksheetType("self_esteem", "Self Esteem", "Collect evidence of your worth and capability.", "For low days", 8, listOf(
        "I was really happy when...",
        "Something that my friends like about me is...",
        "I'm proud of...",
        "My family was happy when I...",
        "In school, I'm good at...",
        "Something that makes me unique is...",
    )),
    // Authored extras (not in the original embedded schemas).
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

/** One exact mood-catalog option: stable [key] is stored, [label] is shown. */
data class MoodOption(
    val key: String,
    val label: String,
    val emoji: String,
    val classification: String = "", // positive | negative | ""
)

/**
 * One exact mood section. [fieldKey] matches the original payload field
 * (note the original's "symptomps" spelling is kept for the field key only).
 * [maxSelection] 999 = uncapped, as embedded.
 */
data class MoodSection(
    val fieldKey: String,
    val title: String,
    val maxSelection: Int,
    val options: List<MoodOption>,
) {
    val keys: Set<String> get() = options.map { it.key }.toSet()
    fun labelFor(key: String): String = options.firstOrNull { it.key == key }?.label ?: key
}

/** Exact embedded mood catalog: 22 emotions (max 3), 12 triggers (max 3),
 *  sleep (max 1), 4 mindful activities (uncapped), 17 symptoms (max 2). */
val MOOD_SECTIONS: List<MoodSection> = listOf(
    MoodSection("emotions", "Emotions", 3, listOf(
        MoodOption("excited", "Excited", "😆", "positive"),
        MoodOption("relaxed", "Relaxed", "😌", "positive"),
        MoodOption("grateful", "Grateful", "😊", "positive"),
        MoodOption("content", "Content", "🙂", "positive"),
        MoodOption("motivated", "Motivated", "😊", "positive"),
        MoodOption("proud", "Proud", "😎", "positive"),
        MoodOption("satisfied", "Satisfied", "😌", "positive"),
        MoodOption("energized", "Energized", "⚡", "positive"),
        MoodOption("happy", "Happy", "😍", "positive"),
        MoodOption("loving", "Loving", "❤️", "positive"),
        MoodOption("sad", "Sad", "😢", "negative"),
        MoodOption("stressed", "Stressed", "😰", "negative"),
        MoodOption("not_sure", "Not sure", "🤔", "negative"),
        MoodOption("tired", "Tired", "😴", "negative"),
        MoodOption("angry", "Angry", "😡", "negative"),
        MoodOption("hopeless", "Hopeless", "😞", "negative"),
        MoodOption("panicking", "Panicking", "😱", "negative"),
        MoodOption("exhausted", "Exhausted", "😫", "negative"),
        MoodOption("down", "Down", "😔", "negative"),
        MoodOption("anxious", "Anxious", "😟", "negative"),
        MoodOption("frustrated", "Frustrated", "😤", "negative"),
        MoodOption("unmotivated", "Unmotivated", "😕", "negative"),
    )),
    MoodSection("trigger", "Triggers", 3, listOf(
        MoodOption("myself", "Myself", "🙂"),
        MoodOption("work", "Work", "💼"),
        MoodOption("relationship", "Relationship", "❤️"),
        MoodOption("family", "Family", "👨‍👩‍👧‍👦"),
        MoodOption("friends", "Friends", "👯‍♀️"),
        MoodOption("sleep", "Sleep", "🌙"),
        MoodOption("health", "Health", "❤️‍🩹"),
        MoodOption("food", "Food", "🍕"),
        MoodOption("exercise", "Exercise", "🏋️‍♂️"),
        MoodOption("finance", "Finance", "💰"),
        MoodOption("home", "Home", "🏠"),
        MoodOption("hobbies", "Hobbies", "🎮"),
    )),
    MoodSection("sleep", "Sleep", 1, listOf(
        MoodOption("poor", "Poor", "😴"),
        MoodOption("okay", "Okay", "😌"),
        MoodOption("good", "Good", "🙂"),
        MoodOption("awesome", "Awesome", "😃"),
    )),
    MoodSection("mindful_activity", "Mindful Activity", 999, listOf(
        MoodOption("meditation", "Meditation", "🧘"),
        MoodOption("reading", "Reading", "📖"),
        MoodOption("exercise", "Exercise", "🏋️‍♂️"),
        MoodOption("walking", "Walking", "🚶‍♀️"),
    )),
    MoodSection("symptomps", "Symptoms", 2, listOf(
        MoodOption("panic_attacks", "Panic attacks", "😱", "negative"),
        MoodOption("constant_sadness", "Constant sadness", "😢", "negative"),
        MoodOption("mood_swings", "Mood swings", "🌦️", "negative"),
        MoodOption("self_harming", "Self-harming", "😱", "negative"),
        MoodOption("isolation", "Isolation", "🧍‍♂️", "negative"),
        MoodOption("thinking_circles", "Thinking circles", "🔄", "negative"),
        MoodOption("low_sex_drive", "Low sex drive", "❓", "negative"),
        MoodOption("easily_distracted", "Easily distracted", "👀", "negative"),
        MoodOption("anxious_thoughts", "Anxious thoughts", "🤯", "negative"),
        MoodOption("forgot_to_eat", "Forgot to eat", "❌", "negative"),
        MoodOption("fasting", "Fasting", "🍽️", "negative"),
        MoodOption("full_meal", "Full meal", "🍔", "negative"),
        MoodOption("junk_food", "Junk food", "🍟", "negative"),
        MoodOption("snack", "Snack", "🍩", "negative"),
        MoodOption("caffeinated_drink", "Caffeinated drink", "☕", "negative"),
        MoodOption("medication", "Medication", "💊", "negative"),
        MoodOption("supplement", "Supplement", "🩹", "negative"),
    )),
)

fun moodSection(fieldKey: String): MoodSection = MOOD_SECTIONS.first { it.fieldKey == fieldKey }

/** Legacy alias: emotion labels (old 8-tag UI stored labels in `tags`). */
val EMOTION_TAGS: List<String> = moodSection("emotions").options.map { it.label }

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
