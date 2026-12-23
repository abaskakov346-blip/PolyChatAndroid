@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.polychat.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polychat.app.ui.MainViewModel
import com.polychat.app.ui.theme.Purple
import com.polychat.app.ui.theme.Surface2
import com.polychat.app.ui.theme.TextPrimary
import com.polychat.app.ui.theme.TextSecondary

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: (() -> Unit)? = null) {
    val settings by vm.settings.collectAsState()
    var baseUrl by rememberSaveable { mutableStateOf("") }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var useLocalAi by rememberSaveable { mutableStateOf(true) }
    var chatStyle by rememberSaveable { mutableStateOf("flirt") }
    var loaded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settings.baseUrl, settings.apiKey, settings.model, settings.useLocalAi, settings.chatStyle, loaded) {
        if (!loaded) {
            baseUrl = settings.baseUrl
            apiKey = settings.apiKey
            model = settings.model
            useLocalAi = settings.useLocalAi
            chatStyle = settings.chatStyle
            loaded = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Настройки", fontWeight = FontWeight.SemiBold, color = TextPrimary) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Подключение ИИ (OpenAI-совместимый API)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                "Подойдёт OpenAI, OpenRouter, LM Studio, Ollama (совместимый endpoint) и любой другой провайдер. " +
                    "В приложении нет рекламы, подписок и встроенных лимитов. Настройки хранятся только на этом устройстве.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )

            Surface(color = Surface2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Встроенный PolyChat AI", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Отвечает сразу, офлайн и без ключа. Выключи, чтобы использовать только API.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = useLocalAi,
                        onCheckedChange = { useLocalAi = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Purple,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = Color(0xFF2A2A33)
                        )
                    )
                }
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                placeholder = { Text("https://api.openai.com/v1/") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API-ключ") },
                placeholder = { Text("sk-...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Модель") },
                placeholder = { Text("gpt-4o-mini") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Surface(color = Surface2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Стиль общения", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Как девушки будут отвечать в чате. Режимы «Флирт/Романтичный/Дерзкий флирт» — игривые и тёплые, но без 18+ и пошлости.", color = TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    val styles = listOf(
                        "neutral" to "Нейтральный",
                        "friendly" to "Дружеский",
                        "flirt" to "Флирт",
                        "romantic" to "Романтичный",
                        "playful" to "Игривый",
                        "spicy" to "Дерзкий флирт"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        styles.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { (key, label) ->
                                    FilterChip(
                                        selected = chatStyle == key,
                                        onClick = { chatStyle = key },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Purple,
                                            selectedLabelColor = Color.White,
                                            containerColor = Color(0xFF1A1A22),
                                            labelColor = TextPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { vm.saveSettings(baseUrl, apiKey, model, useLocalAi, chatStyle) { onBack?.invoke() } },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White)
            ) {
                Text("Сохранить", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(4.dp))
            Surface(color = Surface2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Примеры", fontWeight = FontWeight.SemiBold, color = TextPrimary, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "• OpenAI: https://api.openai.com/v1/  ·  модель gpt-4o-mini\n" +
                            "• OpenRouter: https://openrouter.ai/api/v1/  ·  модель openai/gpt-4o-mini\n" +
                            "• Ollama (локально): http://10.0.2.2:11434/v1/  ·  модель llama3.1\n\n" +
                            "Сообщения отправляются только на выбранный тобой API-endpoint.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
