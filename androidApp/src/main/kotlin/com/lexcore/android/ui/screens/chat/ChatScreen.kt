package com.lexcore.android.ui.screens.chat

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lexcore.android.ui.components.LexCoreTopBar
import com.lexcore.android.ui.components.LoadingScreen
import com.lexcore.android.ui.theme.LexCoreColors
import com.lexcore.domain.model.*
import com.lexcore.presentation.viewmodel.*
import kotlinx.datetime.*
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    caseId: String,
    onBack: () -> Unit,
    vm: ChatViewModel = koinInject<ChatViewModel>()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(caseId) { vm.onEvent(ChatEvent.LoadCase(caseId)) }

    // Auto-scroll to bottom on new messages
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Case Chat", fontWeight = FontWeight.SemiBold, color = Color.White)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(6.dp).background(
                                        if (state.isConnected) LexCoreColors.Success else LexCoreColors.Gray500,
                                        CircleShape
                                    )
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (state.isConnected) "Connected" else "Reconnecting…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(0.6f)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = LexCoreColors.Navy900)
                )

                // Channel tabs (CLIENT_FACING / INTERNAL)
                if (state.channels.size > 1) {
                    ScrollableTabRow(
                        selectedTabIndex = state.channels.indexOfFirst { it.id == state.selectedChannelId }.coerceAtLeast(0),
                        containerColor   = LexCoreColors.Navy800,
                        contentColor     = Color.White,
                        edgePadding      = 0.dp
                    ) {
                        state.channels.forEach { channel ->
                            Tab(
                                selected = channel.id == state.selectedChannelId,
                                onClick  = { vm.onEvent(ChatEvent.SelectChannel(channel.id)) },
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (channel.channel == MessageChannel.CLIENT_FACING)
                                                Icons.Outlined.People else Icons.Filled.LockPerson,
                                            null, Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (channel.channel == MessageChannel.CLIENT_FACING)
                                                "Client" else "Internal",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        containerColor = LexCoreColors.Gray50
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> LoadingScreen()
                state.messages.isEmpty() -> {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Forum, null, Modifier.size(56.dp), tint = LexCoreColors.Gray500)
                            Spacer(Modifier.height(12.dp))
                            Text("No messages yet", style = MaterialTheme.typography.titleSmall, color = LexCoreColors.Gray500)
                            Text("Start the conversation below", style = MaterialTheme.typography.bodySmall, color = LexCoreColors.Gray500)
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Group messages by date
                        val grouped = state.messages.groupBy {
                            it.createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date
                        }
                        grouped.forEach { (date, msgs) ->
                            item(key = "date-$date") {
                                DateDivider(date.toString())
                            }
                            items(msgs, key = { it.id }) { message ->
                                MessageBubble(message = message)
                            }
                        }
                    }
                }
            }

            // Input bar
            ChatInputBar(
                draft     = state.draftText,
                isSending = state.isSending,
                onDraftChange = { vm.onEvent(ChatEvent.UpdateDraft(it)) },
                onSend    = { vm.onEvent(ChatEvent.SendMessage) }
            )
        }
    }
}

@Composable
private fun DateDivider(date: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Divider(Modifier.weight(1f), color = LexCoreColors.Gray200)
        Surface(
            color = LexCoreColors.Gray200,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                date,
                style = MaterialTheme.typography.labelSmall,
                color = LexCoreColors.Gray700,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Divider(Modifier.weight(1f), color = LexCoreColors.Gray200)
    }
}

@Composable
private fun MessageBubble(message: Message) {
    // TODO: compare with current user ID from auth state
    val isMine = false // Replace with: message.senderId == currentUserId

    val bubbleColor = when {
        message.isRetracted -> LexCoreColors.Gray200
        isMine              -> LexCoreColors.Navy800
        else                -> Color.White
    }
    val textColor = when {
        message.isRetracted -> LexCoreColors.Gray500
        isMine              -> Color.White
        else                -> LexCoreColors.Navy900
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = if (isMine) 16.dp else 4.dp,
                topEnd   = if (isMine) 4.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd   = 16.dp
            ),
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (message.isRetracted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Block, null, Modifier.size(14.dp), tint = LexCoreColors.Gray500)
                        Spacer(Modifier.width(4.dp))
                        Text("Message retracted", color = LexCoreColors.Gray500,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    }
                } else {
                    Text(
                        text = message.content ?: "",
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = message.createdAt
                        .toLocalDateTime(TimeZone.currentSystemDefault())
                        .time.toString().substring(0, 5),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun ChatInputBar(
    draft: String,
    isSending: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Surface(
        shadowElevation = 8.dp,
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = { Text("Type a message…", color = LexCoreColors.Gray500) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = LexCoreColors.Navy500,
                    unfocusedBorderColor = LexCoreColors.Gray200
                )
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick  = onSend,
                enabled  = draft.isNotBlank() && !isSending,
                colors   = IconButtonDefaults.filledIconButtonColors(
                    containerColor = LexCoreColors.Navy800,
                    contentColor   = Color.White
                )
            ) {
                if (isSending) {
                    CircularProgressIndicator(Modifier.size(18.dp), Color.White, 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, "Send")
                }
            }
        }
    }
}
