package com.evertrail.mindbuddy.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.COMMUNITY_CATEGORIES
import com.evertrail.mindbuddy.data.ChatEntity
import com.evertrail.mindbuddy.data.Snapshot
import com.evertrail.mindbuddy.domain.Crisis
import com.evertrail.mindbuddy.ui.theme.MindElevation
import com.evertrail.mindbuddy.ui.theme.MindIconSize
import com.evertrail.mindbuddy.ui.theme.MindRadius
import com.evertrail.mindbuddy.ui.theme.MindSpacing
import com.evertrail.mindbuddy.ui.theme.MindTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Mindy chat — calm paper journal. Quiet sage-tint user bubbles, flat
 * hairline assistant bubbles, no amber on this screen. Mindy is local and
 * scripted (see ScriptedMindyService); crisis detection lives there and its
 * verbatim response is styled, never reworded, below.
 */
@Composable
fun MindyScreen(vm: AppViewModel, snap: Snapshot, navigate: (Screen) -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var speakReplies by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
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

    LaunchedEffect(snap.chats.size) {
        if (snap.chats.isNotEmpty()) listState.animateScrollToItem(snap.chats.size - 1)
        val last = snap.chats.lastOrNull()
        if (speakReplies && last?.role == "mindy") {
            tts.speak(last.text, TextToSpeech.QUEUE_FLUSH, null, "mindy")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = MindSpacing.pageMargin)
            .entrance(),
    ) {
        Spacer(Modifier.height(MindSpacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mindy", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Local CBT companion · not a therapist · unlimited, free",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MindTheme.colors.textMuted,
                )
            }
            IconButton(
                onClick = { speakReplies = !speakReplies },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (speakReplies) MindTheme.colors.sageTint
                    else Color.Transparent,
                ),
                modifier = Modifier.size(MindSpacing.touchTarget),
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
        Spacer(Modifier.height(MindSpacing.sm))
        HairlineDivider()

        if (snap.chats.isEmpty()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(MindSpacing.xl))
                SproutIllustration(Modifier.size(72.dp))
                Spacer(Modifier.height(MindSpacing.md))
                Text(
                    "Hi${if (snap.profile.name.isNotBlank()) ", ${snap.profile.name}" else ""} — I'm Mindy. " +
                        "I can help you notice thoughts, plan small steps, and practise CBT skills. " +
                        "Everything stays on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                SectionTitle("Try one of these")
                // Named onClick: FlatRow's last parameter is trailingContent,
                // so a trailing lambda would not bind to onClick.
                FlatRow("I'm feeling anxious", onClick = {
                    vm.act { sendChat(vm.today, "I'm feeling anxious") }
                })
                FlatRow("I keep overthinking", onClick = {
                    vm.act { sendChat(vm.today, "I keep overthinking") }
                })
                FlatRow(
                    "Open a thought record", "Step-by-step worksheet", chevron = true,
                    onClick = { navigate(Screen.WorksheetPlayer("thought_record")) },
                )
                FlatRow(
                    "Grounding: 5-4-3-2-1",
                    "Name 5 things you see, 4 you hear, 3 you feel…",
                    onClick = {
                        vm.act { sendChat(vm.today, "I need grounding, I feel overwhelmed") }
                    },
                )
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
                    val showTime = next == null ||
                        next.createdAt / 60_000 != chat.createdAt / 60_000
                    ChatBubble(
                        chat = chat,
                        showTime = showTime,
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                            placementSpec = tween(MindMotion.standardMs, easing = MindMotion.easing),
                        ),
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(MindSpacing.xs),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = MindSpacing.xs),
            ) {
                SuggestionChip("Open a thought record") {
                    navigate(Screen.WorksheetPlayer("thought_record"))
                }
                SuggestionChip("Grounding: 5-4-3-2-1") {
                    vm.act { sendChat(vm.today, "I need grounding, I feel overwhelmed") }
                }
            }
        }

        HairlineDivider()
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(MindSpacing.xxs),
            modifier = Modifier.padding(vertical = MindSpacing.sm),
        ) {
            IconButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to Mindy")
                    }
                    runCatching { speechLauncher.launch(intent) }
                },
                modifier = Modifier.size(MindSpacing.touchTarget),
            ) {
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "Voice input",
                    tint = MindTheme.colors.textMuted,
                    modifier = Modifier.size(MindIconSize.large),
                )
            }
            // Styled as QuietTextField, kept direct for maxLines.
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Message Mindy") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                shape = RoundedCornerShape(MindRadius.control),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MindTheme.colors.hairline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MindTheme.colors.textMuted,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )
            val sendInteraction = remember { MutableInteractionSource() }
            FilledIconButton(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        input = ""
                        vm.act { sendChat(vm.today, text) }
                    }
                },
                enabled = input.isNotBlank(),
                interactionSource = sendInteraction,
                shape = RoundedCornerShape(MindRadius.control),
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
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    modifier = Modifier.size(MindIconSize.standard),
                )
            }
        }
    }
}

/**
 * One message. User: quiet sage tint. Mindy: flat surface-low with a
 * hairline. The crisis response (verbatim [Crisis.RESPONSE] from the local
 * service) gets a pine border and a plain label so the helplines stay the
 * most legible thing on screen; its words are never altered here.
 */
@Composable
private fun ChatBubble(chat: ChatEntity, showTime: Boolean, modifier: Modifier = Modifier) {
    val isUser = chat.role == "user"
    val isCrisis = !isUser && chat.text == Crisis.RESPONSE
    val shape = RoundedCornerShape(
        topStart = MindRadius.card,
        topEnd = MindRadius.card,
        bottomEnd = if (isUser) 4.dp else MindRadius.card,
        bottomStart = if (isUser) MindRadius.card else 4.dp,
    )
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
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
                isCrisis -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                else -> BorderStroke(1.dp, MindTheme.colors.hairline)
            },
            shadowElevation = MindElevation.flat,
            modifier = Modifier
                .widthIn(max = if (isCrisis) 340.dp else 320.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = when {
                        isUser -> "You: ${chat.text}"
                        isCrisis -> "Mindy, support right now: ${chat.text}"
                        else -> "Mindy: ${chat.text}"
                    }
                },
        ) {
            Column(Modifier.padding(horizontal = MindSpacing.md, vertical = MindSpacing.sm)) {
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

/** Action chip (not a toggle): hairline, 48dp target, quiet press feedback. */
@Composable
private fun SuggestionChip(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(MindRadius.chip),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MindTheme.colors.hairline),
        shadowElevation = MindElevation.flat,
        modifier = Modifier
            .heightIn(min = MindSpacing.touchTarget)
            .clip(RoundedCornerShape(MindRadius.chip))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .pressFeedback(interaction),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = MindSpacing.sm),
            )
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
