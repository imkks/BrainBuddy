package com.evertrail.mindbuddy.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.evertrail.mindbuddy.data.COMMUNITY_CATEGORIES
import com.evertrail.mindbuddy.data.Snapshot
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Mindy", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Local CBT companion · not a therapist · unlimited, free",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { speakReplies = !speakReplies }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = if (speakReplies) "Stop speaking replies" else "Speak replies aloud",
                    tint = if (speakReplies) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (snap.chats.isEmpty()) {
            Column(Modifier.weight(1f)) {
                Spacer(Modifier.height(24.dp))
                Text(
                    "Hi${if (snap.profile.name.isNotBlank()) ", ${snap.profile.name}" else ""} — I'm Mindy. " +
                        "I can help you notice thoughts, plan small steps, and practise CBT skills. " +
                        "Everything stays on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                SectionTitle("Try one of these")
                FlatRow("I'm feeling anxious") { vm.act { sendChat(vm.today, "I'm feeling anxious") } }
                FlatRow("I keep overthinking") { vm.act { sendChat(vm.today, "I keep overthinking") } }
                FlatRow("Open a thought record", "Step-by-step worksheet") {
                    navigate(Screen.WorksheetPlayer("thought_record"))
                }
                FlatRow("Grounding: 5-4-3-2-1", "Name 5 things you see, 4 you hear, 3 you feel…") {
                    vm.act { sendChat(vm.today, "I need grounding, I feel overwhelmed") }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(snap.chats, key = { it.id }) { chat ->
                    val isUser = chat.role == "user"
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isUser) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.widthIn(max = 300.dp),
                        ) {
                            Text(
                                chat.text,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to Mindy")
                    }
                    runCatching { speechLauncher.launch(intent) }
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Filled.Call, contentDescription = "Voice input")
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Message Mindy") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
            )
            IconButton(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        input = ""
                        vm.act { sendChat(vm.today, text) }
                    }
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send",
                    tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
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
