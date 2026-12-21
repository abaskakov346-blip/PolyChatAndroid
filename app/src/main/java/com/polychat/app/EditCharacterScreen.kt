@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.polychat.app

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.polychat.app.ui.MainViewModel
import com.polychat.app.ui.theme.Purple
import com.polychat.app.ui.theme.Surface2
import com.polychat.app.ui.theme.TextPrimary
import com.polychat.app.ui.theme.TextSecondary

private val avatarColors = listOf(
    0xFFB05C9E, 0xFF5B5BD6, 0xFFFF6FA5, 0xFFE07A4F,
    0xFF00B894, 0xFF00A8A8, 0xFF7C6AE6, 0xFF42A5F5, 0xFF26C6DA
)

private val avatarEmojis = listOf(
    "🙂", "😎", "🌸", "🌙", "🍥", "🎮", "🧭", "🚀", "🎬", "🔥", "🐾", "✨"
)

@Composable
fun EditCharacterScreen(
    vm: MainViewModel,
    characterId: Long,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val existing by vm.characterFlow(characterId).collectAsState()
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var tagline by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var personality by rememberSaveable { mutableStateOf("") }
    var greeting by rememberSaveable { mutableStateOf("") }
    var tags by rememberSaveable { mutableStateOf("") }
    var systemPrompt by rememberSaveable { mutableStateOf("") }
    var avatarColor by rememberSaveable { mutableLongStateOf(avatarColors.first()) }
    var avatarUri by rememberSaveable { mutableStateOf("") }
    var avatarEmoji by rememberSaveable { mutableStateOf("🙂") }
    var initialized by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            avatarUri = uri.toString()
        }
    }

    LaunchedEffect(existing?.id) {
        val e = existing
        if (!initialized && e != null) {
            name = e.name
            tagline = e.tagline
            description = e.description
            personality = e.personality
            greeting = e.greeting
            tags = e.tags
            systemPrompt = e.systemPrompt
            avatarColor = e.avatarColor
            avatarUri = e.avatarUri
            avatarEmoji = e.avatarEmoji
            initialized = true
        } else if (!initialized && characterId == 0L) {
            initialized = true
        }
    }

    val isNew = characterId == 0L
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isNew) "Создать персонажа" else "Редактировать",
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(
                    name = name.ifBlank { "?" },
                    color = Color(avatarColor),
                    size = 92,
                    emoji = avatarEmoji,
                    uri = avatarUri
                )
                Spacer(Modifier.size(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(arrayOf("image/*")) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF33333D))
                    ) {
                        Text(
                            if (avatarUri.isBlank()) "Выбрать фото" else "Заменить фото",
                            color = TextPrimary
                        )
                    }
                    if (avatarUri.isNotBlank()) {
                        TextButton(onClick = { avatarUri = "" }) {
                            Text("Убрать фото", color = TextSecondary)
                        }
                    }
                }
            }

            Text("Или выбери эмодзи", color = TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                avatarEmojis.forEach { e ->
                    val selected = avatarEmoji == e && avatarUri.isBlank()
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Surface2)
                            .then(
                                if (selected) Modifier.border(1.5.dp, Purple, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable {
                                avatarEmoji = e
                                avatarUri = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(e, fontSize = 21.sp)
                    }
                }
            }

            Text("Цвет фона", color = TextSecondary, fontSize = 13.sp)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                avatarColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .then(
                                if (avatarColor == c) Modifier.border(2.dp, Color.White, CircleShape) else Modifier
                            )
                            .clickable { avatarColor = c }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Имя *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it },
                label = { Text("Краткое описание") },
                placeholder = { Text("Например: Она пытается снова завоевать твоё сердце") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Биография") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = personality,
                onValueChange = { personality = it },
                label = { Text("Характер и стиль общения") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            OutlinedTextField(
                value = greeting,
                onValueChange = { greeting = it },
                label = { Text("Первое сообщение") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Теги (через запятую)") },
                placeholder = { Text("OC, Романтика, Заботливая") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = { Text("Дополнительные инструкции (необязательно)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val n = name.trim().ifEmpty { return@Button }
                    if (isNew) {
                        vm.createCharacter(
                            name = n,
                            tagline = tagline,
                            description = description,
                            personality = personality,
                            greeting = greeting,
                            systemPrompt = systemPrompt,
                            tags = tags,
                            avatarColor = avatarColor,
                            avatarUri = avatarUri,
                            avatarEmoji = avatarEmoji,
                            onSaved = onSaved
                        )
                    } else {
                        val base = existing ?: CharacterEntity(id = characterId, name = n, avatarColor = avatarColor)
                        vm.updateCharacter(
                            base.copy(
                                name = n,
                                tagline = tagline.trim(),
                                description = description.trim(),
                                personality = personality.trim(),
                                greeting = greeting.trim(),
                                systemPrompt = systemPrompt.trim(),
                                tags = tags.trim(),
                                avatarColor = avatarColor,
                                avatarUri = avatarUri,
                                avatarEmoji = avatarEmoji
                            )
                        ) { onSaved(characterId) }
                    }
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (isNew) "Создать" else "Сохранить", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
