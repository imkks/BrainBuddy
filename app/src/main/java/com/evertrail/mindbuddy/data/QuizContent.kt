package com.evertrail.mindbuddy.data

import com.evertrail.mindbuddy.domain.Route

/**
 * Onboarding self-check content (UI3 Lane B).
 *
 * Curated from the proven MindBuddy 1.3.7 quiz configs (Hermes decompile,
 * pseudo-JS lines 942043–945076): 6 routes × 25 answerable questions
 * (19 route + 6 shared general), types `selected` / `checkbox` / reverse-keyed
 * 5-point `rate` / one `yes-no`. We keep 14 per route — the funnel existed to
 * sell a paywall; ours only has to earn a plan (see Gap Analysis §B.1).
 *
 * Question ids, types and option sets below are the proven ones (`qa1`,
 * `qg4`, …; option wording from the configs' `enIdentifier` slugs — the
 * original title strings were server-delivered i18n, so statements are
 * authored here to match each config's `questionEnKey`). Two shared closing
 * questions are ours: proven `qg4` (daily time) plus `qg10` (a short daily
 * practice feeling doable), which feeds the anchor step.
 *
 * Every question feeds exactly one score dimension (see QuizScoring):
 * [QuizDimension.OVERALL] = how heavily this area is weighing right now,
 * [QuizDimension.THOUGHT_MANAGEMENT] = how much thoughts are managed vs
 * running the show, [QuizDimension.SELF_THERAPY] = readiness/resources for
 * self-guided practice. Option [QuizOption.value] is the normalised 0..1
 * contribution toward the high end of that dimension.
 */

enum class QuizQuestionType { SINGLE, MULTI, RATE, YES_NO }

enum class QuizDimension { OVERALL, SELF_THERAPY, THOUGHT_MANAGEMENT }

/** How a checkbox answer becomes a 0..1 contribution. */
enum class MultiScoring {
    /** Breadth: more selections = more of it, saturating at the cap. */
    BREADTH,

    /** Mean of the selected options' values (mixed helpful/unhelpful sets). */
    AVERAGE,
}

data class QuizOption(
    val label: String,
    /** Normalised contribution toward the dimension's high end, 0..1. */
    val value: Double = 0.0,
    /** Selecting this clears everything else ("None of these" etc.). */
    val exclusive: Boolean = false,
)

data class QuizQuestion(
    val id: String,
    val type: QuizQuestionType,
    val dimension: QuizDimension,
    val prompt: String,
    val options: List<QuizOption>,
    /** RATE only: true when agreeing means more of the dimension's high end. */
    val agreeIsHigh: Boolean = true,
    /** Flip the normalised contribution (burden checklist feeding a skill score). */
    val invert: Boolean = false,
    val multiScoring: MultiScoring = MultiScoring.BREADTH,
    /** BREADTH only: selections at which the contribution saturates at 1. */
    val breadthCap: Int = 4,
    val helper: String? = null,
)

/** Reverse-keyed rate scale, as proven: strongly disagree carries key 5 … strongly agree key 1. */
val RATE_LABELS = listOf(
    "Strongly disagree", "Disagree", "Neither", "Agree", "Strongly agree",
)

private fun single(
    id: String,
    dimension: QuizDimension,
    prompt: String,
    vararg options: Pair<String, Double>,
) = QuizQuestion(
    id, QuizQuestionType.SINGLE, dimension, prompt,
    options.map { QuizOption(it.first, it.second) },
)

private fun rate(
    id: String,
    dimension: QuizDimension,
    statement: String,
    agreeIsHigh: Boolean,
) = QuizQuestion(
    id, QuizQuestionType.RATE, dimension, statement,
    RATE_LABELS.map { QuizOption(it) },
    agreeIsHigh = agreeIsHigh,
    helper = "How true is this for you lately?",
)

private fun multi(
    id: String,
    dimension: QuizDimension,
    prompt: String,
    vararg options: QuizOption,
    scoring: MultiScoring = MultiScoring.BREADTH,
    breadthCap: Int = 4,
    invert: Boolean = false,
) = QuizQuestion(
    id, QuizQuestionType.MULTI, dimension, prompt, options.toList(),
    invert = invert, multiScoring = scoring, breadthCap = breadthCap,
    helper = "Choose any that fit",
)

private fun opt(label: String, value: Double = 1.0) = QuizOption(label, value)
private fun none(label: String = "None of these") = QuizOption(label, 0.0, exclusive = true)

/** Shared closing questions, asked on every route (proven `qg4` + our `qg10`). */
private val SHARED_CLOSING = listOf(
    single(
        "qg4", QuizDimension.SELF_THERAPY,
        "How much time could you give a daily practice?",
        "20+ minutes" to 1.0, "15 minutes" to 0.75,
        "10 minutes" to 0.5, "5 minutes" to 0.25,
    ),
    QuizQuestion(
        "qg10", QuizQuestionType.YES_NO, QuizDimension.SELF_THERAPY,
        "Would a short daily practice feel doable right now?",
        listOf(QuizOption("Yes", 1.0), QuizOption("Not yet", 0.2)),
        helper = "Either answer is fine — it just shapes your plan",
    ),
)

private val ANXIETY_QUESTIONS = listOf(
    single(
        "qa1", QuizDimension.OVERALL, "How often do you feel anxious or worried?",
        "Almost all the time" to 1.0, "Most of the time" to 0.67,
        "Sometimes" to 0.33, "Rarely" to 0.0,
    ),
    rate("qa2", QuizDimension.OVERALL, "My anxiety feels severe", agreeIsHigh = true),
    multi(
        "qa3", QuizDimension.OVERALL, "Which physical symptoms do you notice?",
        opt("Racing heart"), opt("Shortness of breath"), opt("Sweating"),
        opt("Trembling"), opt("Muscle tension"), opt("Nausea"), opt("Dizziness"), none(),
    ),
    rate(
        "qa6", QuizDimension.THOUGHT_MANAGEMENT,
        "I find it hard to control my worry", agreeIsHigh = false,
    ),
    multi(
        "qa9", QuizDimension.THOUGHT_MANAGEMENT, "Which anxious thoughts show up?",
        opt("Something bad will happen"), opt("I'm not good enough"),
        opt("Others are judging me"), opt("I'll fail"), opt("I'm losing control"), none(),
        invert = true, breadthCap = 3,
    ),
    rate(
        "qa11", QuizDimension.THOUGHT_MANAGEMENT,
        "Anxiety makes it hard to concentrate", agreeIsHigh = false,
    ),
    rate(
        "qa12", QuizDimension.THOUGHT_MANAGEMENT,
        "I avoid situations because of anxiety", agreeIsHigh = false,
    ),
    single(
        "qa4", QuizDimension.OVERALL, "How often does worry disturb your sleep?",
        "Every night" to 1.0, "Several times a week" to 0.67,
        "Occasionally" to 0.33, "Never" to 0.0,
    ),
    single(
        "qa7", QuizDimension.OVERALL, "How often do you get sudden spikes of anxiety or panic?",
        "Daily" to 1.0, "Weekly" to 0.67, "Monthly" to 0.33, "Never" to 0.0,
    ),
    multi(
        "qa5", QuizDimension.OVERALL, "What tends to trigger your anxiety?",
        opt("Social situations"), opt("Work or school"), opt("Health concerns"),
        opt("Future events"), opt("Money matters"), opt("Family issues"),
        opt("Daily decisions"), none(),
    ),
    multi(
        "qa10", QuizDimension.SELF_THERAPY, "What do you do to cope at the moment?",
        opt("Avoid the situation", 0.0), opt("Seek reassurance", 0.25),
        opt("Exercise", 1.0), opt("Breathing techniques", 1.0),
        opt("Medication", 0.5), none(),
        scoring = MultiScoring.AVERAGE,
    ),
    multi(
        "qa19", QuizDimension.SELF_THERAPY, "What would you most like to change?",
        opt("Reduce general anxiety"), opt("Sleep better"),
        opt("Improve relationships"), opt("Do better at work"),
        opt("Feel more socially confident"), none(),
        breadthCap = 3,
    ),
)

private val DEPRESSION_QUESTIONS = listOf(
    single(
        "qd1", QuizDimension.OVERALL, "How would you describe your mood most days?",
        "Very low" to 1.0, "Somewhat low" to 0.67, "Neutral" to 0.33, "Generally good" to 0.0,
    ),
    rate("qd2", QuizDimension.OVERALL, "My energy feels very low", agreeIsHigh = true),
    rate(
        "qd3", QuizDimension.OVERALL,
        "I struggle to enjoy things I used to like", agreeIsHigh = true,
    ),
    single(
        "qd5", QuizDimension.OVERALL, "How is your sleep?",
        "Very poor" to 1.0, "Poor" to 0.67, "Fair" to 0.33, "Good" to 0.0,
    ),
    single(
        "qd7", QuizDimension.OVERALL, "How do you feel about yourself most days?",
        "Very negative" to 1.0, "Somewhat negative" to 0.67,
        "Neutral" to 0.33, "Positive" to 0.0,
    ),
    single(
        "qd11", QuizDimension.OVERALL, "How often do you feel overwhelmed?",
        "All the time" to 1.0, "Often" to 0.67, "Sometimes" to 0.33, "Rarely" to 0.0,
    ),
    multi(
        "qd8", QuizDimension.THOUGHT_MANAGEMENT, "Which thoughts show up most?",
        opt("Hopelessness"), opt("Worthlessness"), opt("Guilt"),
        opt("Self-criticism"), opt("Fears about the future"), opt("Emptiness"), none(),
        invert = true, breadthCap = 3,
    ),
    rate(
        "qd9", QuizDimension.THOUGHT_MANAGEMENT,
        "Low mood makes it hard to concentrate", agreeIsHigh = false,
    ),
    rate(
        "qd10", QuizDimension.THOUGHT_MANAGEMENT,
        "I withdraw from people when I feel low", agreeIsHigh = false,
    ),
    multi(
        "qd14", QuizDimension.SELF_THERAPY, "What helps, even a little?",
        opt("Exercise", 1.0), opt("Social support", 1.0), opt("Hobbies", 0.75),
        opt("Rest", 0.5), QuizOption("Nothing helps", 0.0, exclusive = true),
        scoring = MultiScoring.AVERAGE,
    ),
    rate(
        "qd19", QuizDimension.SELF_THERAPY,
        "I feel supported by people around me", agreeIsHigh = true,
    ),
    multi(
        "qd18", QuizDimension.SELF_THERAPY, "What would you most like to improve?",
        opt("Mood"), opt("Energy"), opt("Sleep"), opt("Relationships"),
        opt("Self-image"), none(),
        breadthCap = 3,
    ),
)

private val OVERTHINKING_QUESTIONS = listOf(
    rate(
        "qo1", QuizDimension.OVERALL,
        "I find myself overthinking most days", agreeIsHigh = true,
    ),
    single(
        "qo2", QuizDimension.OVERALL, "Once it starts, how long does overthinking usually last?",
        "Several hours or more" to 1.0, "1–2 hours" to 0.67,
        "Less than an hour" to 0.33, "A few minutes" to 0.0,
    ),
    single(
        "qo8", QuizDimension.OVERALL, "How does overthinking affect your sleep?",
        "Severe impact" to 1.0, "Moderate impact" to 0.67,
        "Slight impact" to 0.33, "No impact" to 0.0,
    ),
    multi(
        "qo7", QuizDimension.OVERALL, "Which physical symptoms come with it?",
        opt("Headaches"), opt("Racing heart"), opt("Muscle tension"),
        opt("Sleep issues"), opt("Stomach problems"), opt("Fatigue"), none(),
    ),
    rate(
        "qo14", QuizDimension.OVERALL,
        "Overthinking leaves me feeling anxious", agreeIsHigh = true,
    ),
    rate(
        "qo3", QuizDimension.THOUGHT_MANAGEMENT,
        "I find it hard to let go of a thought once it starts", agreeIsHigh = false,
    ),
    rate(
        "qo10", QuizDimension.THOUGHT_MANAGEMENT,
        "Overthinking makes decisions hard", agreeIsHigh = false,
    ),
    rate(
        "qo15", QuizDimension.THOUGHT_MANAGEMENT,
        "I tend to assume the worst outcome", agreeIsHigh = false,
    ),
    rate(
        "qo16", QuizDimension.THOUGHT_MANAGEMENT,
        "Overthinking breaks my concentration", agreeIsHigh = false,
    ),
    multi(
        "qo9", QuizDimension.THOUGHT_MANAGEMENT, "What emotions come with the loop?",
        opt("Anxiety"), opt("Fear"), opt("Frustration"), opt("Sadness"),
        opt("Guilt"), opt("Shame"), none(),
        invert = true, breadthCap = 3,
    ),
    multi(
        "qo13", QuizDimension.SELF_THERAPY,
        "What do you do when you catch yourself overthinking?",
        opt("Try to distract myself", 0.5), opt("Talk to someone", 0.75),
        opt("Exercise", 1.0), opt("Meditation or breathing", 1.0),
        opt("Write my thoughts down", 1.0),
        QuizOption("Nothing specific", 0.0, exclusive = true),
        scoring = MultiScoring.AVERAGE,
    ),
    multi(
        "qo19", QuizDimension.SELF_THERAPY, "What would you like to achieve?",
        opt("Less anxiety"), opt("Better sleep"), opt("Clearer thinking"),
        opt("Faster decisions"), opt("Better relationships"), none(),
        breadthCap = 3,
    ),
)

private val PROCRASTINATION_QUESTIONS = listOf(
    single(
        "qp1", QuizDimension.OVERALL, "How often do you leave tasks until the last minute?",
        "All the time" to 1.0, "Often" to 0.75, "Sometimes" to 0.5,
        "Rarely" to 0.25, "Never" to 0.0,
    ),
    rate(
        "qp3", QuizDimension.OVERALL,
        "Thinking about a task makes me anxious", agreeIsHigh = true,
    ),
    single(
        "qp5", QuizDimension.OVERALL, "How do you feel after delaying something?",
        "Very guilty and anxious" to 1.0, "Somewhat guilty" to 0.67,
        "Slightly concerned" to 0.33, "No particular feelings" to 0.0,
    ),
    rate(
        "qp12", QuizDimension.OVERALL,
        "I often feel overwhelmed by what I have to do", agreeIsHigh = true,
    ),
    multi(
        "qp15", QuizDimension.OVERALL, "Which physical symptoms show up?",
        opt("Headaches"), opt("Muscle tension"), opt("Stomach issues"),
        opt("Fatigue"), opt("Sleep issues"), none(),
    ),
    rate(
        "qp4", QuizDimension.THOUGHT_MANAGEMENT,
        "I expect myself to do tasks perfectly", agreeIsHigh = false,
    ),
    rate(
        "qp14", QuizDimension.THOUGHT_MANAGEMENT,
        "Deciding where to start is hard for me", agreeIsHigh = false,
    ),
    rate(
        "qp2", QuizDimension.THOUGHT_MANAGEMENT,
        "I get easily distracted when I sit down to work", agreeIsHigh = false,
    ),
    single(
        "qp9", QuizDimension.THOUGHT_MANAGEMENT, "How do you talk to yourself after delaying?",
        "Very critical and negative" to 0.0, "Somewhat negative" to 0.33,
        "Neutral" to 0.67, "Supportive" to 1.0,
    ),
    rate(
        "qp7", QuizDimension.SELF_THERAPY,
        "I feel confident I can start tasks", agreeIsHigh = true,
    ),
    multi(
        "qp18", QuizDimension.SELF_THERAPY, "What have you tried so far?",
        opt("Time-management apps", 0.75), opt("To-do lists", 0.75),
        opt("Timer techniques", 1.0), opt("An accountability partner", 1.0),
        opt("Professional help", 1.0), opt("Meditation or mindfulness", 0.75), none(),
        scoring = MultiScoring.AVERAGE,
    ),
    multi(
        "qp19", QuizDimension.SELF_THERAPY, "What are your goals?",
        opt("Better productivity"), opt("Less anxiety"), opt("Better self-esteem"),
        opt("Career progress"), opt("Better relationships"), opt("Better mental well-being"),
        none(),
        breadthCap = 3,
    ),
)

private val ADHD_QUESTIONS = listOf(
    single(
        "qad1", QuizDimension.OVERALL, "How often do you get distracted from what you're doing?",
        "Very often" to 1.0, "Often" to 0.67, "Sometimes" to 0.33, "Rarely" to 0.0,
    ),
    multi(
        "qad6", QuizDimension.OVERALL, "Which daily activities feel challenging?",
        opt("Following instructions"), opt("Organising tasks"), opt("Time management"),
        opt("Maintaining focus"), opt("Completing paperwork"),
        opt("Sitting through meetings"), opt("Reading long texts"), none(),
    ),
    multi(
        "qad8", QuizDimension.OVERALL, "Which areas of life are most affected?",
        opt("Work or study"), opt("Relationships"), opt("Daily tasks"),
        opt("Managing money"), opt("Social activities"), opt("Self-care"),
        opt("Time management"), none(),
    ),
    single(
        "qad15", QuizDimension.OVERALL, "How is your sleep affected?",
        "Severe impact" to 1.0, "Moderate impact" to 0.67,
        "Slight impact" to 0.33, "No impact" to 0.0,
    ),
    single(
        "qad11", QuizDimension.OVERALL, "How is your short-term memory?",
        "Very poor" to 1.0, "Somewhat poor" to 0.67, "Average" to 0.33, "Good" to 0.0,
    ),
    rate(
        "qad2", QuizDimension.THOUGHT_MANAGEMENT,
        "I find it hard to stay focused on routine tasks", agreeIsHigh = false,
    ),
    rate(
        "qad4", QuizDimension.THOUGHT_MANAGEMENT,
        "I start several tasks and finish few of them", agreeIsHigh = false,
    ),
    rate(
        "qad7", QuizDimension.THOUGHT_MANAGEMENT,
        "My thoughts feel restless and racing", agreeIsHigh = false,
    ),
    rate(
        "qad9", QuizDimension.THOUGHT_MANAGEMENT,
        "Concentrating takes a lot of effort for me", agreeIsHigh = false,
    ),
    multi(
        "qad12", QuizDimension.SELF_THERAPY, "When do you find it easiest to focus?",
        opt("Under pressure", 0.25), opt("In quiet environments", 0.75),
        opt("With background noise", 0.5), opt("During physical activity", 0.75),
        opt("When I'm very interested", 1.0), none(),
        scoring = MultiScoring.AVERAGE,
    ),
    multi(
        "qad16", QuizDimension.SELF_THERAPY, "What strategies have you tried?",
        opt("Medication", 0.5), opt("Lists and reminders", 1.0),
        opt("Timer techniques", 1.0), opt("Changing my environment", 0.75),
        opt("Exercise", 1.0), opt("Professional help", 1.0), none(),
        scoring = MultiScoring.AVERAGE,
    ),
    multi(
        "qad19", QuizDimension.SELF_THERAPY, "What would you most like to improve?",
        opt("Focus and concentration"), opt("Organisation"), opt("Time management"),
        opt("Finishing tasks"), opt("Relationships"), opt("Work or study performance"),
        none(),
        breadthCap = 3,
    ),
)

private val GROWTH_QUESTIONS = listOf(
    single(
        "qpg1", QuizDimension.OVERALL, "How satisfied do you feel with life right now?",
        "Very low" to 1.0, "Low" to 0.67, "High" to 0.33, "Very high" to 0.0,
    ),
    rate(
        "qpg4", QuizDimension.OVERALL,
        "I feel stressed about the future", agreeIsHigh = true,
    ),
    multi(
        "qpg10", QuizDimension.OVERALL, "What blocks your personal growth?",
        opt("Fear of failure"), opt("Lack of motivation"), opt("Time constraints"),
        opt("Limited resources"), opt("Self-doubt"), opt("Unclear direction"), none(),
    ),
    multi(
        "qpg7", QuizDimension.OVERALL, "Which habits would you like to break?",
        opt("Procrastination"), opt("Social media overuse"), opt("Poor sleep schedule"),
        opt("Unhealthy eating"), opt("Self-criticism"), opt("Overthinking"), none(),
    ),
    rate(
        "qpg6", QuizDimension.THOUGHT_MANAGEMENT,
        "I feel confident in myself", agreeIsHigh = true,
    ),
    rate(
        "qpg9", QuizDimension.THOUGHT_MANAGEMENT,
        "I handle setbacks without spiralling", agreeIsHigh = true,
    ),
    rate(
        "qpg11", QuizDimension.THOUGHT_MANAGEMENT,
        "I know what I value and why", agreeIsHigh = true,
    ),
    rate(
        "qpg12", QuizDimension.THOUGHT_MANAGEMENT,
        "Change feels manageable to me", agreeIsHigh = true,
    ),
    rate(
        "qpg2", QuizDimension.SELF_THERAPY,
        "My goals feel clear to me", agreeIsHigh = true,
    ),
    multi(
        "qpg5", QuizDimension.SELF_THERAPY, "Which positive habits do you already have?",
        opt("Regular exercise"), opt("Healthy eating"), opt("Reading"),
        opt("Meditation"), opt("Time management"), opt("Journaling"),
        opt("Learning new skills"), none(),
        breadthCap = 4,
    ),
    multi(
        "qpg13", QuizDimension.SELF_THERAPY, "How do you look after yourself?",
        opt("Exercise"), opt("Meditation"), opt("Healthy eating"),
        opt("Regular breaks"), opt("Hobbies"), none(),
        breadthCap = 3,
    ),
    QuizQuestion(
        "qpg19", QuizQuestionType.YES_NO, QuizDimension.SELF_THERAPY,
        "Have you worked on your personal growth before?",
        listOf(QuizOption("Yes", 0.8), QuizOption("No", 0.4)),
    ),
)

/** 14 questions per route: 12 curated route questions + 2 shared closing. */
val QUIZ_QUESTIONS_V2: Map<Route, List<QuizQuestion>> = mapOf(
    Route.ANXIETY to ANXIETY_QUESTIONS + SHARED_CLOSING,
    Route.DEPRESSION to DEPRESSION_QUESTIONS + SHARED_CLOSING,
    Route.OVERTHINKING to OVERTHINKING_QUESTIONS + SHARED_CLOSING,
    Route.PROCRASTINATION to PROCRASTINATION_QUESTIONS + SHARED_CLOSING,
    Route.ADHD to ADHD_QUESTIONS + SHARED_CLOSING,
    Route.GROWTH to GROWTH_QUESTIONS + SHARED_CLOSING,
)

fun quizQuestionsFor(route: Route): List<QuizQuestion> =
    QUIZ_QUESTIONS_V2[route].orEmpty()
