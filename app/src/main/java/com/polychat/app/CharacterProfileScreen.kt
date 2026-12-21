package com.polychat.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polychat.app.ui.MainViewModel
import com.polychat.app.ui.theme.Bg
import com.polychat.app.ui.theme.Purple
import com.polychat.app.ui.theme.Surface2
import com.polychat.app.ui.theme.TextPrimary
import com.polychat.app.ui.theme.TextSecondary

@Composable
fun CharacterProfileScreen(
    vm: MainViewModel,
    characterId: Long,
    onBack: () -> Unit,
    onChat: () -> Unit,
    onEdit: () -> Unit
) {
    val c by vm.characterFlow(characterId).collectAsState()
    val context = LocalContext.current
    val character = c
    if (character == null) {
        Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Purple)
        }
        return
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth()) {
                CharacterPhoto(
                    c = character,
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.86f),
                    emojiSize = 120,
                    cornerRadius = 0.dp,
                    showCount = true
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.5f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f)
                                )
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp).statusBarsPadding()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White)
                }
                IconButton(
                    onClick = { shareCharacter(context, character) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).statusBarsPadding()
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Поделиться", tint = Color.White)
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = 28.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = character.name,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Создатель: ${character.creatorName.ifBlank { "PolyChat" }} · ${formatCount(character.chatCount)} сообщений",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    FollowButton(following = character.isFollowing) { vm.toggleFollow(character) }
                }

                Spacer(Modifier.height(12.dp))
                TagsRow(character.tags, max = 8)

                if (character.description.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = character.description,
                        color = TextPrimary.copy(alpha = 0.92f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }

                if (character.greeting.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Surface(color = Surface2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Первое сообщение", color = TextSecondary, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "«${character.greeting}»",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onChat,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Начать чат", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                if (character.isUserCreated) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFF33333D)),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Редактировать персонажа", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowButton(following: Boolean, onClick: () -> Unit) {
    if (following) {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Purple.copy(alpha = 0.7f)),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.height(36.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Purple, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Вы подписаны", color = Purple, fontSize = 13.sp)
        }
    } else {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.height(36.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Подписаться", fontSize = 13.sp)
        }
    }
}
