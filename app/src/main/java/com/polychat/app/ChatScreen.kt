@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.polychat.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polychat.app.data.CharacterEntity
import com.polychat.app.data.MessageEntity
import com.polychat.app.ui.MainViewModel
import com.polychat.app.ui.theme.Bg
import com.polychat.app.ui.theme.BubbleBot
import com.polychat.app.ui.theme.BubbleUser
import com.polychat.app.ui.theme.Purple
import com.polychat.app.ui.theme.Stroke
import com.polychat.app.ui.theme.Surface2
import com.polychat.app.ui.theme.TextMuted
import com.polychat.app.ui.theme.TextPrimary
import com.polychat.app.ui.theme.TextSecondary

@Composable
fun ChatScreen(
    vm: MainViewModel,
    characterId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenProfile: () -> Unit = {}
) {
    val character by vm.characterFlow(characterId).collectAsState()
    val messages by vm.messagesFlow(characterId).collectAsState()
    val sending = vm.sending
    val error = vm.sendError
    var input by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    LaunchedEffect(character?.id, messages.size) {
        val c = character
        if (c != null && messages.isEmpty() && c.greeting.isNotBlank()) {
            vm.addGreetingIfEmpty(c.id)
        }
    }

    LaunchedEffect(messages.size, sending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1 + if (sending) 1 else 0).coerceAtLeast(0))
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenProfile)
                    ) {
                        val c = character
                        if (c != null) {
                            Avatar(name = c.name, color = Color(c.avatarColor), size = 38, emoji = c.avatarEmoji, uri = c.avatarUri)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(c.name, fontWeight = FontWeight.SemiBold, maxLines = 1, color = TextPrimary)
                                Text(
                                    if (sending) "печатает…" else (c.tagline.ifBlank { "онлайн" }),
                                    fontSize = 12.sp,
                                    color = if (sending) Purple else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Text("Чат", color = TextPrimary)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { if (!sending) vm.regenerateLast(characterId) },
                        enabled = !sending && messages.any { it.role == "user" }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Перегенерировать", tint = TextPrimary)
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Меню", tint = TextPrimary)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Перегенерировать") },
                                onClick = { menuOpen = false; if (!sending) vm.regenerateLast(characterId) }
                            )
                            DropdownMenuItem(
                                text = { Text("Поделиться") },
                                onClick = { menuOpen = false; character?.let { shareCharacter(context, it) } }
                            )
                            DropdownMenuItem(
                                text = { Text("Редактировать") },
                                onClick = { menuOpen = false; onEdit() }
                            )
                            DropdownMenuItem(
                                text = { Text("Очистить чат") },
                                onClick = { menuOpen = false; confirmClear = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить персонажа", color = Color(0xFFFF7A7A)) },
                                onClick = { menuOpen = false; confirmDelete = true }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(msg, character)
                }
                if (sending) {
                    item {
                        Row(
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = BubbleBot, shape = RoundedCornerShape(18.dp)) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Purple
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("печатает…", color = TextSecondary, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (error != null) {
                Surface(color = Color(0xFF3A1D24), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(error, color = Color(0xFFFFD7DD), modifier = Modifier.weight(1f), fontSize = 13.sp)
                        TextButton(onClick = { vm.clearError() }) { Text("Понятно", color = Color.White) }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Написать сообщение…", color = TextMuted) },
                    maxLines = 5,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Purple.copy(alpha = 0.6f),
                        unfocusedBorderColor = Stroke,
                        focusedContainerColor = Surface2,
                        unfocusedContainerColor = Surface2,
                        cursorColor = Purple,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val text = input.trim()
                        if (text.isNotEmpty() && !sending) {
                            vm.sendMessage(characterId, text)
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && !sending,
                    modifier = Modifier.size(46.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (input.isNotBlank() && !sending) Purple else Surface2,
                        contentColor = if (input.isNotBlank() && !sending) Color.White else TextMuted,
                        disabledContainerColor = Surface2,
                        disabledContentColor = TextMuted
                    )
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Отправить",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Очистить чат?", color = TextPrimary) },
            text = { Text("Все сообщения в этом чате будут удалены.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { vm.clearChat(characterId); confirmClear = false }) {
                    Text("Очистить", color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Отмена", color = TextSecondary) }
            }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Удалить персонажа?", color = TextPrimary) },
            text = { Text("Персонаж и вся переписка с ним будут удалены.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val c = character ?: return@TextButton
                    vm.deleteCharacter(c) { confirmDelete = false; onBack() }
                }) { Text("Удалить", color = Color(0xFFFF7A7A)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun MessageBubble(msg: MessageEntity, character: CharacterEntity? = null) {
    val isUser = msg.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isUser && character != null) {
            Avatar(
                name = character.name,
                color = Color(character.avatarColor),
                size = 28,
                emoji = character.avatarEmoji,
                uri = character.avatarUri
            )
            Spacer(Modifier.width(6.dp))
        }
        Surface(
            color = if (isUser) BubbleUser else BubbleBot,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = msg.content,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                color = TextPrimary,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
        }
    }
}
