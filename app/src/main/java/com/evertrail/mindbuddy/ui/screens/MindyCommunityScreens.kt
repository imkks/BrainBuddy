package com.evertrail.mindbuddy.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.COMMUNITY_CATEGORIES
import com.evertrail.mindbuddy.data.ChatEntity
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.data.worksheetById
import com.evertrail.mindbuddy.domain.Crisis
import com.evertrail.mindbuddy.domain.Route
import com.evertrail.mindbuddy.domain.planDayFor
import com.evertrail.mindbuddy.ui.theme.MindElevation
import com.evertrail.mindbuddy.ui.theme.MindIconSize
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

/** UI-only pause so Mindy feels present, not instant. Never applied to crisis text. */
private const val MINDY_TYPING_MS = 950L

/**
 * Mindy chat — a sprout companion in a paper garden. Breathing avatar in the
 * header, garden scene behind the empty state, organic bubbles with Mindy's
 * avatar on her side, quiet sage-tint user bubbles, one rationed amber dot.
 * Mindy is local and scripted (see ScriptedMindyService); crisis detection
 * lives there and its verbatim response is styled, never reworded, below.
 * The typing beat is presentation only: the send is held briefly in the
 * view-model scope, and crisis text skips the hold entirely. Crisis
 * bubbles carry the locale tap-to-call card (CrisisUi) immediately.
 * Suggestion cards are context-aware (today's mood, plan day, recent
 * worksheet) but scripted — copy says guided exercises, not AI therapy.
 */
@Composable
fun MindyScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var inputFocused by remember { mutableStateOf(false) }
    var speakReplies by remember { mutableStateOf(false) }
    // The message just sent, shown at once while Mindy "types"; the real
    // user + reply pair replaces it when the snapshot lands.
    var pendingText by remember { mutableStateOf<String?>(null) }
    var mindyTyping by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val dark = MindTheme.colors.isDark
    val hour = remember { LocalTime.now().hour }
    val tts = remember { TextToSpeech(context) { } }
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = spoken
        }
    }

    // Context for suggestion cards: real snapshot data only. Mindy is
    // scripted — these cards start guided exercises, they are not AI
    // inference, and the copy below says so plainly.
    val todayMood = snap.moods.firstOrNull { it.epochDay == vm.today.toEpochDay() }
    val planRoute = Route.fromId(snap.profile.routeId)
    val planStart = if (snap.profile.planStartEpochDay > 0) {
        LocalDate.ofEpochDay(snap.profile.planStartEpochDay)
    } else {
        vm.today
    }
    val planDay = planDayFor(planRoute, planStart, vm.today)
    val planWorksheet = worksheetById(planDay.worksheetTypeId)
    val recentWorksheet = snap.worksheets.maxByOrNull { it.updatedAt }
    val openTask = snap.tasks.firstOrNull { !it.done && it.kind != "mindy" }

    fun send(text: String) {
        // Safety first: a crisis message is never held for the typing beat.
        if (Crisis.isCrisis(text)) {
            vm.act { sendChat(vm.today, text) }
            return
        }
        if (mindyTyping) return
        pendingText = text
        mindyTyping = true
        // The delay runs inside vm.act (viewModelScope), so leaving the tab
        // mid-beat cannot lose the message; only the dots are UI state.
        vm.act {
            delay(MINDY_TYPING_MS)
            sendChat(vm.today, text)
        }
    }

    LaunchedEffect(snap.chats.size) {
        if (mindyTyping && snap.chats.lastOrNull()?.role == "mindy") {
            mindyTyping = false
            pendingText = null
        }
        if (snap.chats.isNotEmpty()) listState.animateScrollToItem(snap.chats.size - 1)
        val last = snap.chats.lastOrNull()
        if (speakReplies && last?.role == "mindy") {
            tts.speak(last.text, TextToSpeech.QUEUE_FLUSH, null, "mindy")
        }
    }

    // Reveal the pending bubble + typing dots as soon as they compose.
    LaunchedEffect(pendingText) {
        if (pendingText != null) {
            delay(60)
            val lastIndex = listState.layoutInfo.totalItemsCount - 1
            if (lastIndex >= 0) listState.animateScrollToItem(lastIndex)
        }
    }

    // Safety net: the typing dots never hang if a send fails to land.
    LaunchedEffect(mindyTyping) {
        if (mindyTyping) {
            delay(4_000)
            mindyTyping = false
            pendingText = null
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = MindSpacing.pageMargin),
    ) {
        Spacer(Modifier.height(MindSpacing.md))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
            modifier = Modifier.entrance(0),
        ) {
            SproutAvatar(size = 48.dp, breathing = true)
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                ) {
                    Text("Mindy", style = MaterialTheme.typography.headlineMedium)
                    // The screen's one amber element: she's here with you.
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(MindTheme.colors.amber, CircleShape),
                    )
                }
                Text(
                    "Guided CBT exercises · not AI therapy · on this device",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textMuted,
                )
            }
            val speakInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = { speakReplies = !speakReplies },
                interactionSource = speakInteraction,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (speakReplies) MindTheme.colors.sageTint
                    else Color.Transparent,
                ),
                modifier = Modifier
                    .size(MindSpacing.touchTarget)
                    .pressFeedback(speakInteraction),
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = if (speakReplies) "Stop speaking replies"
                    else "Speak replies aloud",
                    tint = if (speakReplies) MaterialTheme.colorScheme.primary
                    else MindTheme.colors.textMuted,
                    modifier = Modifier.size(MindIconSize.large),
                )
            }
        }
        Spacer(Modifier.height(MindSpacing.xs))
        HillsDivider(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            dark = dark,
        )

        val pending = pendingText
        if (snap.chats.isEmpty() && pending == null) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .entrance(1),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    GardenScene(
                        modifier = Modifier.fillMaxSize(),
                        hour = hour,
                        dark = dark,
                        progress = 0f,
                    )
                    Box(Modifier.padding(bottom = MindSpacing.lg)) {
                        SproutAvatar(size = 104.dp, breathing = true)
                    }
                }
                Spacer(Modifier.height(MindSpacing.lg))
                Column(Modifier.entrance(2)) {
                    Text(
                        "Hi${if (snap.profile.name.isNotBlank()) ", ${snap.profile.name}" else ""} — I'm Mindy",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(MindSpacing.xs))
                    Text(
                        "I'm a set of guided CBT exercises that run on this device — not AI therapy, " +
                            "and not a therapist. I can help you notice thoughts, plan small steps, " +
                            "and practise skills, one exercise at a time.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MindTheme.colors.textSecondary,
                    )
                }
                // Context line: what Mindy actually knows, said plainly.
                // No invented insight — mood/plan/worksheet are the user's
                // own logged data, or the line admits there is none yet.
                Spacer(Modifier.height(MindSpacing.md))
                Text(
                    when {
                        todayMood != null && todayMood.score <= 2 ->
                            "You logged a heavy mood today. We can go gently — " +
                                "breathing or grounding first, no big tasks."
                        todayMood != null && todayMood.score >= 4 ->
                            "You logged a brighter mood today. Worth noticing " +
                                "what helped, while it is fresh."
                        todayMood != null ->
                            "You checked in today. ${planDay.title} is your plan " +
                                "focus: ${planDay.focus}"
                        else ->
                            "No mood check-in yet today. ${planDay.title} is your " +
                                "plan focus: ${planDay.focus}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textSecondary,
                )
                SectionTitle("Start a guided exercise")
                Row(horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm)) {
                    if (todayMood == null) {
                        SuggestionCard(
                            icon = Icons.Filled.FavoriteBorder,
                            title = "Check in first",
                            subtitle = "One minute: how is today, honestly?",
                            modifier = Modifier.weight(1f),
                            entranceIndex = 3,
                        ) { navigate(Screen.MoodCheckin) }
                    } else if (todayMood.score <= 2) {
                        SuggestionCard(
                            icon = Icons.Filled.FavoriteBorder,
                            title = "Today feels heavy",
                            subtitle = "A gentle, scripted way through it",
                            modifier = Modifier.weight(1f),
                            entranceIndex = 3,
                        ) { send("I feel low and sad today") }
                    } else {
                        SuggestionCard(
                            icon = Icons.Filled.FavoriteBorder,
                            title = "What helped today?",
                            subtitle = "Name it so future-you can reuse it",
                            modifier = Modifier.weight(1f),
                            entranceIndex = 3,
                        ) { send("I feel better today, thank you") }
                    }
                    SuggestionCard(
                        icon = Icons.Filled.Refresh,
                        title = "Slow breathing",
                        subtitle = "Out longer than in, a few rounds",
                        modifier = Modifier.weight(1f),
                        entranceIndex = 4,
                    ) { send("I feel stressed and overwhelmed, can we slow down?") }
                }
                Spacer(Modifier.height(MindSpacing.sm))
                SuggestionCard(
                    icon = Icons.Filled.Create,
                    title = "Today's plan: ${planWorksheet.title}",
                    subtitle = "${planDay.title} · ${planWorksheet.minutes} min worksheet",
                    modifier = Modifier.fillMaxWidth(),
                    wide = true,
                    entranceIndex = 5,
                ) { navigate(Screen.WorksheetPlayer(planWorksheet.id)) }
                Spacer(Modifier.height(MindSpacing.sm))
                SuggestionCard(
                    icon = Icons.Filled.Place,
                    title = "Grounding: 5-4-3-2-1",
                    subtitle = "Name 5 things you see, 4 you hear, 3 you feel…",
                    modifier = Modifier.fillMaxWidth(),
                    wide = true,
                    entranceIndex = 6,
                ) { send("I need grounding, I feel overwhelmed") }
                if (recentWorksheet != null) {
                    Spacer(Modifier.height(MindSpacing.sm))
                    SuggestionCard(
                        icon = Icons.Filled.Create,
                        title = if (recentWorksheet.status == "completed") {
                            "Revisit: ${recentWorksheet.title}"
                        } else {
                            "Continue: ${recentWorksheet.title}"
                        },
                        subtitle = if (recentWorksheet.status == "completed") {
                            "Your most recent worksheet — what still fits?"
                        } else {
                            "Pick up your most recent worksheet where you left it"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        wide = true,
                        entranceIndex = 7,
                    ) {
                        navigate(
                            Screen.WorksheetPlayer(
                                recentWorksheet.typeId,
                                recentWorksheet.id,
                            ),
                        )
                    }
                }
                if (openTask != null) {
                    Spacer(Modifier.height(MindSpacing.sm))
                    Text(
                        "Still open today: ${openTask.title}. One small step counts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Spacer(Modifier.height(MindSpacing.md))
                // Support is always one tap away, not only after a crisis
                // message: quiet row, expands to the tap-to-call card.
                SuggestionCard(
                    icon = Icons.Filled.Call,
                    title = "Need support right now?",
                    subtitle = "Helplines for your country, tap to call",
                    modifier = Modifier.fillMaxWidth(),
                    wide = true,
                    entranceIndex = 8,
                ) { showHelp = !showHelp }
                if (showHelp) {
                    Spacer(Modifier.height(MindSpacing.sm))
                    CrisisHelpCard()
                }
                Spacer(Modifier.height(MindSpacing.lg))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = MindSpacing.md),
                verticalArrangement = Arrangement.spacedBy(MindSpacing.sm),
            ) {
                itemsIndexed(snap.chats, key = { _, chat -> chat.id }) { index, chat ->
                    // One muted time under the last message of each minute run.
                    val next = snap.chats.getOrNull(index + 1)
                    val prev = snap.chats.getOrNull(index - 1)
                    val showTime = next == null ||
                        next.createdAt / 60_000 != chat.createdAt / 60_000
                    // Avatar anchors the last bubble of each Mindy run.
                    val showAvatar = chat.role != "user" &&
                        (next == null || next.role == "user")
                    ChatBubble(
                        chat = chat,
                        showTime = showTime,
                        showAvatar = showAvatar,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                                placementSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                            )
                            .padding(
                                top = if (prev != null && prev.role != chat.role) {
                                    MindSpacing.xs
                                } else {
                                    0.dp
                                },
                            ),
                    )
                }
                if (pending != null) {
                    item(key = "pending-user") {
                        ChatBubble(
                            chat = ChatEntity(
                                id = -1,
                                role = "user",
                                text = pending,
                                createdAt = System.currentTimeMillis(),
                            ),
                            showTime = false,
                            showAvatar = false,
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                                placementSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                            ),
                        )
                    }
                }
                if (mindyTyping) {
                    item(key = "mindy-typing") {
                        TypingBubble(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                                placementSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                            ),
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = MindSpacing.xs),
            ) {
                // Context chips: today's plan worksheet leads, then the
                // two standing exercises, then support — always present.
                SuggestionChip(
                    Icons.Filled.Create,
                    "Today's plan: ${planWorksheet.title}",
                ) { navigate(Screen.WorksheetPlayer(planWorksheet.id)) }
                SuggestionChip(Icons.Filled.Refresh, "Slow breathing") {
                    send("I feel stressed and overwhelmed, can we slow down?")
                }
                SuggestionChip(Icons.Filled.Place, "Grounding: 5-4-3-2-1") {
                    send("I need grounding, I feel overwhelmed")
                }
                SuggestionChip(Icons.Filled.Call, "Need support now?") {
                    showHelp = !showHelp
                }
            }
        }

        if (showHelp && snap.chats.isNotEmpty()) {
            CrisisHelpCard(modifier = Modifier.padding(bottom = MindSpacing.sm))
        }

        // Elevated input bar: one soft sheet-radius surface, hairline that
        // turns pine on focus, pine send button nested at inner radius.
        val barBorder by animateColorAsState(
            targetValue = if (inputFocused) MaterialTheme.colorScheme.primary
            else MindTheme.colors.hairline,
            animationSpec = tween(MindMotion.fastMs, easing = MindMotion.easing),
            label = "inputBorder",
        )
        Surface(
            shape = RoundedCornerShape(MindRadius.sheet),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, barBorder),
            shadowElevation = MindElevation.flat,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MindSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.xxs),
                modifier = Modifier.padding(MindSpacing.xs),
            ) {
                val voiceInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to Mindy")
                        }
                        runCatching { speechLauncher.launch(intent) }
                    },
                    interactionSource = voiceInteraction,
                    modifier = Modifier
                        .size(MindSpacing.touchTarget)
                        .pressFeedback(voiceInteraction),
                ) {
                    Icon(
                        Icons.Filled.Call,
                        contentDescription = "Voice input",
                        tint = MindTheme.colors.textMuted,
                        modifier = Modifier.size(MindIconSize.large),
                    )
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text("Message Mindy", color = MindTheme.colors.textMuted)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { inputFocused = it.isFocused }
                        .semantics { contentDescription = "Message Mindy" },
                    maxLines = 4,
                    shape = RoundedCornerShape(MindRadius.inner),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                val sendInteraction = remember { MutableInteractionSource() }
                FilledIconButton(
                    onClick = {
                        val text = input.trim()
                        if (text.isNotEmpty() && (Crisis.isCrisis(text) || !mindyTyping)) {
                            input = ""
                            send(text)
                        }
                    },
                    // Held only for the typing beat; crisis text can always send.
                    enabled = input.isNotBlank() &&
                        (!mindyTyping || Crisis.isCrisis(input)),
                    interactionSource = sendInteraction,
                    shape = RoundedCornerShape(MindRadius.inner),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MindTheme.colors.textMuted,
                    ),
                    modifier = Modifier
                        .size(MindSpacing.touchTarget)
                        .pressFeedback(sendInteraction),
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowUp,
                        contentDescription = "Send",
                        modifier = Modifier.size(MindIconSize.large),
                    )
                }
            }
        }
    }
}

/**
 * A starting point, not a plain row: icon chip, title, one quiet line of
 * what happens next. Two-up cards sit beside wide worksheet/grounding
 * cards so the empty state has a rhythm instead of a list.
 */
@Composable
private fun SuggestionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    entranceIndex: Int = 0,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(MindRadius.card)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        shadowElevation = MindElevation.flat,
        modifier = modifier
            .entrance(entranceIndex)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .pressFeedback(interaction),
    ) {
        if (wide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                modifier = Modifier
                    .heightIn(min = 76.dp)
                    .padding(horizontal = MindSpacing.md, vertical = MindSpacing.sm),
            ) {
                IconChip(icon)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MindTheme.colors.textMuted,
                    modifier = Modifier.size(MindIconSize.standard),
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(MindSpacing.sm),
                modifier = Modifier
                    .heightIn(min = 140.dp)
                    .padding(MindSpacing.md),
            ) {
                IconChip(icon)
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(MindSpacing.xxs))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MindTheme.colors.textMuted,
                    )
                }
            }
        }
    }
}

/** Mindy is composing: her avatar and three dots rising in turn, gently. */
@Composable
private fun TypingBubble(modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .entrance(),
        horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
        verticalAlignment = Alignment.Bottom,
    ) {
        SproutAvatar(size = 32.dp, breathing = true)
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomEnd = 20.dp,
                bottomStart = 6.dp,
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MindTheme.colors.hairline),
            shadowElevation = MindElevation.flat,
            modifier = Modifier.semantics { contentDescription = "Mindy is typing" },
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    horizontal = MindSpacing.md,
                    vertical = MindSpacing.sm,
                ),
            ) {
                repeat(3) { index -> TypingDot(index) }
            }
        }
    }
}

@Composable
private fun TypingDot(index: Int) {
    val transition = rememberInfiniteTransition(label = "mindyTyping")
    val lift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = MindMotion.easing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(index * 140),
        ),
        label = "typingDot$index",
    )
    Box(
        Modifier
            .size(7.dp)
            .graphicsLayer {
                translationY = -4.dp.toPx() * lift
                alpha = 0.4f + 0.6f * lift
            }
            .background(MaterialTheme.colorScheme.primary, CircleShape),
    )
}

/**
 * One message. User: quiet sage tint, tail at the bottom-right. Mindy: flat
 * surface-low with a hairline, tail at the bottom-left beside her avatar.
 * The crisis response (verbatim [Crisis.RESPONSE] from the local service)
 * gets a pine border and a plain label so the helplines stay the most
 * legible thing on screen; its words are never altered here.
 */
@Composable
private fun ChatBubble(
    chat: ChatEntity,
    showTime: Boolean,
    showAvatar: Boolean,
    modifier: Modifier = Modifier,
) {
    val isUser = chat.role == "user"
    val isCrisis = !isUser && (chat.text == Crisis.RESPONSE || chat.text.startsWith("I'm really glad you told me"))
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
    )
    Row(
        modifier
            .fillMaxWidth()
            .entrance(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isUser) {
            // Fixed slot keeps every Mindy bubble on one left edge; the
            // avatar itself only anchors the last bubble of a run.
            Box(Modifier.size(32.dp), contentAlignment = Alignment.BottomCenter) {
                if (showAvatar) SproutAvatar(size = 32.dp, breathing = false)
            }
            Spacer(Modifier.size(MindSpacing.xs))
        }
        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            Surface(
                shape = shape,
                color = when {
                    isUser -> MindTheme.colors.sageTint
                    isCrisis -> MindTheme.colors.sageTint
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = when {
                    isUser -> null
                    isCrisis -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    else -> BorderStroke(1.dp, MindTheme.colors.hairline)
                },
                shadowElevation = MindElevation.flat,
                modifier = Modifier
                    .widthIn(max = if (isCrisis) 320.dp else 300.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = when {
                            isUser -> "You: ${chat.text}"
                            isCrisis -> "Mindy, support right now: ${chat.text}"
                            else -> "Mindy: ${chat.text}"
                        }
                    },
            ) {
                Column(
                    Modifier.padding(
                        horizontal = MindSpacing.md,
                        vertical = MindSpacing.sm,
                    ),
                ) {
                    if (isCrisis) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                        ) {
                            LineIcon(
                                Icons.Filled.Call,
                                contentDescription = null,
                                size = MindIconSize.small,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                "Support right now",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(MindSpacing.xs))
                    }
                    Text(chat.text, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (isCrisis) {
                // Locale-picked tap-to-call numbers under the supportive
                // text. Shown immediately with the bubble — crisis help
                // is never behind the typing animation or a further tap.
                Spacer(Modifier.height(MindSpacing.xs))
                CrisisHelpCard(
                    compact = true,
                    modifier = Modifier.widthIn(max = 340.dp),
                )
            }
            if (showTime) {
                Text(
                    formatChatTime(chat.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MindTheme.colors.textMuted,
                    modifier = Modifier.padding(
                        start = if (isUser) 0.dp else MindSpacing.xxs,
                        end = if (isUser) MindSpacing.xxs else 0.dp,
                        top = MindSpacing.xxs,
                    ),
                )
            }
        }
    }
}

/** Action chip (not a toggle): icon, hairline, 48dp target, quiet press. */
@Composable
private fun SuggestionChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(MindRadius.chip)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        shadowElevation = MindElevation.flat,
        modifier = Modifier
            .heightIn(min = MindSpacing.touchTarget)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .pressFeedback(interaction),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = MindSpacing.sm),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(MindIconSize.small),
            )
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** "14:32" today, "3 Dec, 14:32" before that. Real message time, muted. */
private fun formatChatTime(millis: Long): String {
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val pattern = if (zoned.toLocalDate() == LocalDate.now()) "HH:mm" else "d MMM, HH:mm"
    return zoned.format(DateTimeFormatter.ofPattern(pattern))
}

// Parked: no tab/route reaches Community (see App.kt). Kept intact for a future
// moderated-backend decision; re-adding needs Screen routes + a nav entry point.
@Composable
fun CommunityScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    var category by remember { mutableStateOf("All Posts") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("Newest") }
    val posts = snap.posts
        .filter { category == "All Posts" || it.category == category }
        .let { list ->
            when (sort) {
                "Most supported" -> list.sortedByDescending { p -> if (p.liked) 1 else 0 }
                "Most replies" -> list.sortedByDescending { p -> snap.replies.count { it.postId == p.id } }
                else -> list
            }
        }

    Page(title = "Community") {
        Text(
            "Local-only for now: your posts and reflections are stored on this device, " +
                "not shared with anyone. A real community needs a moderated backend — that's a future decision, " +
                "and we won't fake other people in the meantime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionTitle("Categories")
        COMMUNITY_CATEGORIES.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cat ->
                    SelectChip(cat, category == cat) { category = cat }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        SectionTitle("Sort")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Newest", "Most supported", "Most replies").forEach { s ->
                SelectChip(s, sort == s) { sort = s }
            }
        }
        SectionTitle("Write a reflection")
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            label = { Text("Title") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = body, onValueChange = { body = it },
            label = { Text("What's on your mind?") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Post locally", enabled = title.isNotBlank() && body.isNotBlank()) {
            val cat = if (category == "All Posts") "General" else category
            vm.act { addPost(cat, title.trim(), body.trim()) }
            title = ""; body = ""
        }
        SectionTitle(if (category == "All Posts") "Your posts" else category)
        if (posts.isEmpty()) {
            Text("Nothing here yet. Your first reflection can be one honest sentence.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        posts.forEach { post ->
            val replies = snap.replies.count { it.postId == post.id }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (snap.profile.nickname.ifBlank { snap.profile.name }.firstOrNull()?.uppercase() ?: "M"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(post.title, style = MaterialTheme.typography.titleMedium)
                    Text(post.body, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${post.category} · ${formatDate(post.createdAt)} · " +
                            "${if (post.liked) "Supported" else "Support"} · $replies replies" +
                            if (post.saved) " · Saved" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip(if (post.liked) "Supported" else "Support", post.liked) {
                    vm.act { updatePost(post.copy(liked = !post.liked)) }
                }
                SelectChip(if (post.saved) "Saved" else "Save", post.saved) {
                    vm.act { updatePost(post.copy(saved = !post.saved)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun PostDetailScreen(vm: AppViewModel, snap: Snapshot, postId: Long, onDone: () -> Unit) {
    val post = snap.posts.firstOrNull { it.id == postId }
    var reply by remember { mutableStateOf("") }
    Page(title = "Reflection", onBack = onDone) {
        if (post == null) {
            Text("This post no longer exists.", style = MaterialTheme.typography.bodyLarge)
            return@Page
        }
        Text(post.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text("${post.category} · ${formatDate(post.createdAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(post.body, style = MaterialTheme.typography.bodyLarge)
        SectionTitle("Replies")
        val replies = snap.replies.filter { it.postId == postId }
        if (replies.isEmpty()) {
            Text("No replies yet. A kind note to yourself counts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        replies.forEach { r ->
            FlatRow(r.body, formatDate(r.createdAt))
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = reply, onValueChange = { reply = it },
            label = { Text("Reply") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Add reply", enabled = reply.isNotBlank()) {
            vm.act { addReply(postId, reply.trim()) }
            reply = ""
        }
        Spacer(Modifier.height(12.dp))
        QuietButton("Report (local note)") {
            vm.act { addReply(postId, "[Reported locally for review]") }
        }
        Spacer(Modifier.height(12.dp))
        QuietButton("Delete post") {
            vm.act { deletePost(postId) }
            onDone()
        }
    }
}

fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))
