package io.github.luis123ok.linguacast.ui.meeting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.luis123ok.linguacast.model.Language
import io.github.luis123ok.linguacast.model.Participant
import io.github.luis123ok.linguacast.model.Segment
import io.github.luis123ok.linguacast.model.TranscriptState
import io.github.luis123ok.linguacast.ui.components.AnalysisPanel
import io.github.luis123ok.linguacast.ui.components.CaptionList

private enum class RoomPanel { NONE, CHAT, TRANSCRIPT, SHARE, LANGUAGE }

/** A video-call style room: people as tiles, translated subtitles and a control bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingRoomScreen(controller: MeetingController, onLeave: () -> Unit) {
    val state by controller.backend.state.collectAsState()
    val connection by controller.backend.connectionInfo.collectAsState()
    val participants by controller.backend.participants.collectAsState()
    val meetingName by controller.backend.meetingName.collectAsState()
    val myLanguage by controller.myLanguage.collectAsState()
    val micOn by controller.micOn.collectAsState()
    val level by controller.speech.level.collectAsState()
    val captionsOn by controller.captionsOn.collectAsState()
    val readAloud by controller.readAloud.collectAsState()
    val unread by controller.unreadChat.collectAsState()
    val speechError by controller.speechError.collectAsState()
    var panel by remember { mutableStateOf(RoomPanel.NONE) }

    LaunchedEffect(panel) { controller.setChatOpen(panel == RoomPanel.CHAT) }

    // Before the first sync arrives, show at least me.
    val people = participants.ifEmpty { listOf(Participant(controller.myName, myLanguage, controller.isHost)) }
    val speakingNow = speakingNames(state) + if (micOn && level > SPEAKING_LEVEL) setOf(controller.myName) else emptySet()

    Box(Modifier.fillMaxSize().background(MeetingColors.Background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            RoomHeader(
                title = meetingName.ifBlank { "Meeting" },
                code = controller.roomCode,
                people = people.size,
                status = connection?.takeIf { !it.connected || people.size <= 1 }?.detail,
                onShare = { panel = RoomPanel.SHARE },
            )

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                val columns = when {
                    maxWidth > 900.dp -> 3
                    maxWidth > 560.dp || people.size > 2 -> 2
                    else -> 1
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(people, key = { it.name }) { person ->
                        ParticipantTile(
                            name = person.name,
                            language = person.language,
                            isHost = person.isHost,
                            isMe = person.name == controller.myName,
                            speaking = person.name in speakingNow,
                        )
                    }
                }
                if (captionsOn) {
                    Subtitles(state, myLanguage, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                }
            }

            speechError?.let {
                Text(it, color = MeetingColors.Danger, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
            }

            ControlBar(
                micOn = micOn,
                captionsOn = captionsOn,
                unreadChat = unread,
                readAloud = readAloud,
                isHost = controller.isHost,
                onMic = controller::toggleMic,
                onCaptions = controller::toggleCaptions,
                onChat = { panel = RoomPanel.CHAT },
                onShare = { panel = RoomPanel.SHARE },
                onReadAloud = controller::toggleReadAloud,
                onLanguage = { panel = RoomPanel.LANGUAGE },
                onTranscript = { panel = RoomPanel.TRANSCRIPT },
                onClear = controller::clear,
                onLeave = onLeave,
            )
        }
    }

    when (panel) {
        RoomPanel.NONE -> Unit
        RoomPanel.CHAT -> ModalBottomSheet(onDismissRequest = { panel = RoomPanel.NONE }) {
            ChatPanel(state.segments.filter { it.isChat }, controller.myName, myLanguage, controller::sendChat)
        }
        RoomPanel.TRANSCRIPT -> ModalBottomSheet(onDismissRequest = { panel = RoomPanel.NONE }) {
            Column(Modifier.padding(horizontal = 16.dp).heightIn(max = 620.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Transcript & live analysis", style = MaterialTheme.typography.titleMedium)
                Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    AnalysisPanel(state.analysis, state.isAnalyzing)
                }
                CaptionList(
                    state = state.copy(segments = state.segments.filterNot { it.isChat }),
                    presentation = false,
                    emptyHint = "Nothing has been said yet.",
                    modifier = Modifier.heightIn(max = 360.dp),
                )
            }
        }
        RoomPanel.SHARE -> ShareDialog(
            code = controller.roomCode,
            link = controller.shareLink,
            onDismiss = { panel = RoomPanel.NONE },
        )
        RoomPanel.LANGUAGE -> LanguageDialog(
            selected = myLanguage,
            onSelect = {
                controller.setLanguage(it)
                panel = RoomPanel.NONE
            },
            onDismiss = { panel = RoomPanel.NONE },
        )
    }
}

/** People who are talking right now, or whose last sentence is still being translated. */
private fun speakingNames(state: TranscriptState): Set<String> =
    state.partials.filterValues { it.isNotBlank() }.keys + state.segments.filter { it.isPending && !it.isChat }.map { it.speaker }

@Composable
private fun RoomHeader(title: String, code: String, people: Int, status: String?, onShare: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = MeetingColors.OnDark,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "$code · $people ${if (people == 1) "person" else "people"}",
                color = MeetingColors.Muted,
                style = MaterialTheme.typography.bodySmall,
            )
            status?.let { Text(it, color = MeetingColors.Muted, style = MaterialTheme.typography.labelSmall) }
        }
        IconButton(onClick = onShare) {
            Icon(Icons.Filled.PersonAdd, contentDescription = "Invite people", tint = MeetingColors.OnDark)
        }
    }
}

/** The last lines of the conversation, in my language, over the bottom of the grid. */
@Composable
private fun Subtitles(state: TranscriptState, myLanguage: Language, modifier: Modifier = Modifier) {
    val spoken = state.segments.filterNot { it.isChat }.takeLast(2)
    val partials = state.partials.filterValues { it.isNotBlank() }
    if (spoken.isEmpty() && partials.isEmpty()) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xCC000000))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        spoken.forEach { segment ->
            val text = if (segment.isPending) segment.original else segment.textFor(myLanguage) ?: segment.original
            Text(
                "${segment.speaker}: $text",
                color = Color.White,
                fontStyle = if (segment.isPending) FontStyle.Italic else FontStyle.Normal,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        partials.forEach { (speaker, text) ->
            Text("$speaker: $text", color = MeetingColors.Muted, fontStyle = FontStyle.Italic)
        }
    }
}

@Composable
private fun ControlBar(
    micOn: Boolean,
    captionsOn: Boolean,
    unreadChat: Int,
    readAloud: Boolean,
    isHost: Boolean,
    onMic: () -> Unit,
    onCaptions: () -> Unit,
    onChat: () -> Unit,
    onShare: () -> Unit,
    onReadAloud: () -> Unit,
    onLanguage: () -> Unit,
    onTranscript: () -> Unit,
    onClear: () -> Unit,
    onLeave: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundControl(
            icon = if (micOn) Icons.Filled.Mic else Icons.Filled.MicOff,
            description = if (micOn) "Turn off microphone" else "Turn on microphone",
            container = if (micOn) MeetingColors.Control else MeetingColors.Danger,
            onClick = onMic,
        )
        RoundControl(
            icon = if (captionsOn) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionDisabled,
            description = if (captionsOn) "Hide subtitles" else "Show subtitles",
            container = if (captionsOn) MaterialTheme.colorScheme.primary else MeetingColors.Control,
            onClick = onCaptions,
        )
        RoundControl(
            icon = if (readAloud) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            description = if (readAloud) "Stop reading translations aloud" else "Read translations aloud",
            container = if (readAloud) MaterialTheme.colorScheme.primary else MeetingColors.Control,
            onClick = onReadAloud,
        )
        BadgedBox(badge = { if (unreadChat > 0) Badge { Text("$unreadChat") } }) {
            RoundControl(Icons.AutoMirrored.Filled.Chat, "Chat", MeetingColors.Control, onChat)
        }
        Box {
            RoundControl(Icons.Filled.MoreVert, "More options", MeetingColors.Control) { menu = true }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(if (captionsOn) "Turn off subtitles" else "Turn on subtitles") },
                    leadingIcon = { Icon(Icons.Filled.ClosedCaption, contentDescription = null) },
                    onClick = {
                        menu = false
                        onCaptions()
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (readAloud) "Stop reading translations aloud" else "Read translations aloud") },
                    leadingIcon = {
                        Icon(if (readAloud) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, null)
                    },
                    onClick = {
                        menu = false
                        onReadAloud()
                    },
                )
                DropdownMenuItem(
                    text = { Text("My language") },
                    leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null) },
                    onClick = {
                        menu = false
                        onLanguage()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Transcript & analysis") },
                    leadingIcon = { Icon(Icons.Filled.Insights, contentDescription = null) },
                    onClick = {
                        menu = false
                        onTranscript()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Share meeting") },
                    leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                    onClick = {
                        menu = false
                        onShare()
                    },
                )
                if (isHost) {
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Clear transcript for everyone") },
                        leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                        onClick = {
                            menu = false
                            onClear()
                        },
                    )
                }
            }
        }
        RoundControl(Icons.Filled.CallEnd, "Leave meeting", MeetingColors.Danger, onLeave)
    }
}

@Composable
private fun RoundControl(icon: ImageVector, description: String, container: Color, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = container, contentColor = Color.White),
        modifier = Modifier.size(48.dp),
    ) {
        Icon(icon, contentDescription = description)
    }
}

@Composable
private fun ChatPanel(messages: List<Segment>, myName: String, myLanguage: Language, onSend: (String) -> Unit) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }

    Column(Modifier.padding(horizontal = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("In-meeting chat", style = MaterialTheme.typography.titleMedium)
        Text(
            "Messages are translated into each person's language.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
        LazyColumn(Modifier.heightIn(min = 120.dp, max = 380.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (messages.isEmpty()) {
                item { Text("No messages yet. Say hello!", color = MaterialTheme.colorScheme.outline) }
            }
            items(messages, key = { it.id }) { message ->
                ChatBubble(message, isMine = message.speaker == myName, myLanguage = myLanguage)
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Send a message to everyone") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
            )
            IconButton(
                onClick = {
                    onSend(draft)
                    draft = ""
                },
                enabled = draft.isNotBlank(),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

@Composable
private fun ChatBubble(message: Segment, isMine: Boolean, myLanguage: Language) {
    val translated = if (message.isPending) null else message.textFor(myLanguage)
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    ) {
        Text(
            if (isMine) "You" else message.speaker,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Column(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(translated ?: message.original, fontWeight = FontWeight.Medium)
            when {
                message.isPending -> Text("Translating…", style = MaterialTheme.typography.labelSmall)
                translated != null && translated != message.original -> Text(
                    message.original,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                )
            }
        }
    }
}

@Composable
private fun ShareDialog(code: String, link: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invite people") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Anyone with the code or the link can join from Android, Desktop or the browser.")
                Text("Meeting code", style = MaterialTheme.typography.labelLarge)
                SelectionContainer { Text(code, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
                Text("Link", style = MaterialTheme.typography.labelLarge)
                SelectionContainer { Text(link, style = MaterialTheme.typography.bodySmall) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        clipboard.setText(AnnotatedString(link))
                        copied = "Link copied"
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Text(" Copy link")
                    }
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = "Code copied"
                    }) { Text("Copy code") }
                }
                copied?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun LanguageDialog(selected: Language, onSelect: (Language) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("My language") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "You speak in this language and read everyone else translated into it.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Language.entries.forEach { language ->
                    TextButton(onClick = { onSelect(language) }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${language.badge} · ${language.displayName} (${language.englishName})",
                            fontWeight = if (language == selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

private const val SPEAKING_LEVEL = 0.12f
