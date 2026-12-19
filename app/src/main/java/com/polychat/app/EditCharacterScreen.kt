@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.polychat.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.polychat.app.data.CharacterEntity
import com.polychat.app.ui.MainViewModel

private val avatarColors = listOf(
    0xFF7C6AE6, 0xFF00BFA6, 0xFFFF7A90, 0xFFFFA726, 0xFF42A5F5, 0xFF66BB6A, 0xFFEF5350, 0xFF26C6DA
)

@Composable
fun EditCharacterScreen(
    vm: MainViewModel,
    characterId: Long,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val existing by vm.characterFlow(characterId).collectAsState()
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var personality by rememberSaveable { mutableStateOf("") }
    var greeting by rememberSaveable { mutableStateOf("") }
    var systemPrompt by rememberSaveable { mutableStateOf("") }
    var avatarColor by rememberSaveable { mutableLongStateOf(avatarColors.first()) }
    var initialized by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(existing?.id) {
        val e = existing
        if (!initialized && e != null) {
            name = e.name
            description = e.description
            personality = e.personality
            greeting = e.greeting
            systemPrompt = e.systemPrompt
            avatarColor = e.avatarColor
            initialized = true
        } else if (!initialized && characterId == 0L) {
            initialized = true
        }
    }

    val isNew = characterId == 0L
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "Новый персонаж" else "Редактировать", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") }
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
            Text("Аватар", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                avatarColors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .then(
                                if (avatarColor == c) Modifier.border(2.dp, Color.White, CircleShape) else Modifier
                            )
                            .clickable { avatarColor = c }
                    )
                }
            }

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Имя *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Короткое описание") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(value = personality, onValueChange = { personality = it }, label = { Text("Характер / стиль") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(value = greeting, onValueChange = { greeting = it }, label = { Text("Первое сообщение персонажа") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(value = systemPrompt, onValueChange = { systemPrompt = it }, label = { Text("Системные инструкции (опционально)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val n = name.trim().ifEmpty { return@Button }
                    if (isNew) {
                        vm.createCharacterWithGreeting(
                            name = n,
                            description = description,
                            personality = personality,
                            greeting = greeting,
                            systemPrompt = systemPrompt,
                            avatarColor = avatarColor,
                            onSaved = onSaved
                        )
                    } else {
                        val base = existing ?: CharacterEntity(id = characterId, name = n, description = "", personality = "", greeting = "", avatarColor = avatarColor, systemPrompt = "")
                        vm.updateCharacter(
                            base.copy(
                                name = n,
                                description = description.trim(),
                                personality = personality.trim(),
                                greeting = greeting.trim(),
                                systemPrompt = systemPrompt.trim(),
                                avatarColor = avatarColor
                            )
                        ) { onSaved(characterId) }
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сохранить")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
