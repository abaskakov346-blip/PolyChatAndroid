package com.polychat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.polychat.app.data.CharacterEntity
import com.polychat.app.ui.MainViewModel
import com.polychat.app.ui.theme.Bg
import com.polychat.app.ui.theme.PolyChatTheme
import com.polychat.app.ui.theme.Purple
import com.polychat.app.ui.theme.Surface2
import com.polychat.app.ui.theme.TextMuted
import com.polychat.app.ui.theme.TextPrimary
import com.polychat.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PolyChatApp).container
        setContent {
            PolyChatTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container.repository, container.settingsStore))
                LaunchedEffect(Unit) { vm.seedIfNeeded() }
                Root(vm)
            }
        }
    }
}

private sealed class Tab(val route: String, val label: String) {
    data object Home : Tab("home", "Главная")
    data object Chats : Tab("chats", "Чаты")
    data object Explore : Tab("explore", "Исследовать")
    data object Profile : Tab("profile", "Профиль")
}

@Composable
fun Root(vm: MainViewModel) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val mainRoutes = setOf(Tab.Home.route, Tab.Chats.route, Tab.Explore.route, Tab.Profile.route)
    val showBottomBar = currentRoute in mainRoutes

    fun navigateTab(route: String) {
        if (currentRoute != route) {
            nav.navigate(route) {
                popUpTo(Tab.Home.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            if (showBottomBar) {
                PolyBottomBar(
                    currentRoute = currentRoute,
                    onTab = { navigateTab(it) },
                    onCreate = { nav.navigate("create") }
                )
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = Tab.Home.route, modifier = Modifier.padding(padding)) {
            composable(Tab.Home.route) {
                FeedScreen(vm, onOpen = { id -> nav.navigate("character/$id") })
            }
            composable(Tab.Explore.route) {
                FeedScreen(
                    vm,
                    onOpen = { id -> nav.navigate("character/$id") },
                    title = "Исследовать",
                    showTopTabs = false
                )
            }
            composable(Tab.Chats.route) {
                ChatsScreen(
                    vm,
                    onOpen = { id -> nav.navigate("chat/$id") },
                    onExplore = { navigateTab(Tab.Explore.route) }
                )
            }
            composable(Tab.Profile.route) {
                ProfileScreen(
                    vm,
                    onOpenCharacter = { id -> nav.navigate("character/$id") },
                    onEditCharacter = { id -> nav.navigate("edit/$id") },
                    onOpenSettings = { nav.navigate("settings") },
                    onOpenCreate = { nav.navigate("create") }
                )
            }
            composable("create") {
                EditCharacterScreen(
                    vm = vm,
                    characterId = 0L,
                    onBack = { nav.popBackStack() },
                    onSaved = { savedId -> nav.navigate("chat/$savedId") { popUpTo(Tab.Home.route) } }
                )
            }
            composable("settings") {
                SettingsScreen(vm, onBack = { nav.popBackStack() })
            }
            composable("chat/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { bs ->
                val id = bs.arguments?.getLong("id") ?: 0L
                ChatScreen(
                    vm = vm,
                    characterId = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("edit/$id") },
                    onOpenProfile = { nav.navigate("character/$id") }
                )
            }
            composable("character/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { bs ->
                val id = bs.arguments?.getLong("id") ?: 0L
                CharacterProfileScreen(
                    vm = vm,
                    characterId = id,
                    onBack = { nav.popBackStack() },
                    onChat = { nav.navigate("chat/$id") },
                    onEdit = { nav.navigate("edit/$id") }
                )
            }
            composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { bs ->
                val id = bs.arguments?.getLong("id") ?: 0L
                EditCharacterScreen(
                    vm = vm,
                    characterId = id,
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun PolyBottomBar(currentRoute: String?, onTab: (String) -> Unit, onCreate: () -> Unit) {
    Surface(color = Color(0xFF0E0E11)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomBarIcon(Tab.Home, Icons.Default.Home, currentRoute, onTab)
            BottomBarIcon(Tab.Chats, Icons.AutoMirrored.Filled.Chat, currentRoute, onTab)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onCreate),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Создать персонажа",
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp)
                )
            }
            BottomBarIcon(Tab.Explore, Icons.Default.Explore, currentRoute, onTab)
            BottomBarIcon(Tab.Profile, Icons.Default.Person, currentRoute, onTab)
        }
    }
}

@Composable
private fun BottomBarIcon(tab: Tab, icon: ImageVector, currentRoute: String?, onTab: (String) -> Unit) {
    val selected = currentRoute == tab.route
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .clickable { onTab(tab.route) },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tab.label,
            tint = if (selected) Color.White else TextMuted,
            modifier = Modifier.size(25.dp)
        )
    }
}

private val feedCategories = listOf("Для вас", "OC", "Аниме", "Кино и ТВ", "Знаменитости", "Игры", "Помощники")

@Composable
fun FeedScreen(
    vm: MainViewModel,
    onOpen: (Long) -> Unit,
    title: String? = null,
    showTopTabs: Boolean = true
) {
    val characters by vm.characters.collectAsState()
    var followingMode by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Для вас") }

    val base = if (showTopTabs && followingMode) characters.filter { it.isFollowing } else characters
    val filtered = base.filter { c ->
        val q = query.trim().lowercase()
        val matchQ = q.isEmpty() || listOf(c.name, c.tagline, c.description, c.tags, c.personality)
            .any { it.lowercase().contains(q) }
        val matchCat = selectedCategory == "Для вас" ||
            c.tags.split(",").any { it.trim().equals(selectedCategory, ignoreCase = true) }
        matchQ && matchCat
    }.sortedWith(compareByDescending<CharacterEntity> { it.chatCount }.thenByDescending { it.createdAt })

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (title != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    title,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.padding(start = 2.dp, top = 8.dp)
                )
            }
        }
        if (showTopTabs) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                FeedTopTabs(following = followingMode, onChange = { followingMode = it })
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SearchField(query = query, onQueryChange = { query = it })
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryRow(selected = selectedCategory, onSelect = { selectedCategory = it })
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            PageDots()
        }
        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyFeed(
                    following = showTopTabs && followingMode,
                    loading = characters.isEmpty() && query.isBlank(),
                    onExplore = { followingMode = false }
                )
            }
        } else {
            items(filtered, key = { it.id }) { c ->
                CharacterCard(c, onClick = { onOpen(c.id) })
            }
        }
    }
}

@Composable
private fun FeedTopTabs(following: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FeedTabTitle("Подписки", selected = following, onClick = { onChange(true) })
        Spacer(Modifier.width(34.dp))
        FeedTabTitle("Исследовать", selected = !following, onClick = { onChange(false) })
    }
}

@Composable
private fun FeedTabTitle(text: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) TextPrimary else TextMuted
        )
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .width(22.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) Color.White else Color.Transparent)
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Surface2,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Поиск по имени, биографии, тегам",
                        color = TextMuted,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(Purple),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Очистить",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        feedCategories.forEach { cat ->
            val isSelected = cat == selected
            Text(
                text = cat,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) TextPrimary else TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(cat) }
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun PageDots() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { i ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (i == 0) 6.dp else 5.dp)
                    .clip(CircleShape)
                    .background(if (i == 0) TextPrimary else TextMuted.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun EmptyFeed(following: Boolean, loading: Boolean, onExplore: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 64.dp, start = 20.dp, end = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (loading) {
            CircularProgressIndicator(color = Purple, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        } else {
            Text(if (following) "💜" else "🔍", fontSize = 42.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (following) "Пока нет подписок" else "Ничего не найдено",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (following) "Открой персонажа и нажми «Подписаться», чтобы он появился здесь."
                else "Попробуй изменить запрос или выбрать другую категорию.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            if (following) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onExplore,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White)
                ) {
                    Text("Смотреть персонажей")
                }
            }
        }
    }
}

@Composable
fun CharacterCard(c: CharacterEntity, onClick: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        CharacterPhoto(
            c = c,
            modifier = Modifier.fillMaxWidth().aspectRatio(0.80f),
            emojiSize = 64,
            cornerRadius = 14.dp,
            showCount = true
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = c.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { shareCharacter(context, c) }, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = "Поделиться",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = c.tagline.ifBlank { c.description }.ifBlank { "Начни общение первым" },
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        TagsRow(c.tags, max = 3)
    }
}

@Composable
fun ChatsScreen(vm: MainViewModel, onOpen: (Long) -> Unit, onExplore: () -> Unit) {
    val characters by vm.characters.collectAsState()
    val idsWithMessages by vm.characterIdsWithMessages.collectAsState()
    val chats = idsWithMessages.mapNotNull { id -> characters.firstOrNull { it.id == id } }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(
                "Чаты",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
            )
        }
        if (chats.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 110.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("💬", fontSize = 44.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Пока нет чатов", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Найди персонажа по душе и начни общение — переписка сохранится здесь.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onExplore,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White)
                    ) {
                        Text("Найти персонажа")
                    }
                }
            }
        } else {
            items(chats, key = { it.id }) { c ->
                ChatListRow(vm, c, onClick = { onOpen(c.id) })
            }
        }
    }
}

@Composable
private fun ChatListRow(vm: MainViewModel, c: CharacterEntity, onClick: () -> Unit) {
    val msgs by vm.messagesFlow(c.id).collectAsState()
    val last = msgs.lastOrNull()
    val preview = last?.content ?: c.greeting.ifBlank { "Начни общение" }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(name = c.name, color = Color(c.avatarColor), size = 56, emoji = c.avatarEmoji, uri = c.avatarUri)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    c.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    preview,
                    color = TextSecondary,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (last != null) {
                Spacer(Modifier.width(8.dp))
                Text(formatChatTime(last.timestamp), color = TextMuted, fontSize = 12.sp)
            }
        }
        HorizontalDivider(color = Color(0xFF1C1C22), modifier = Modifier.padding(start = 84.dp))
    }
}

private fun formatChatTime(ts: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val fmt = SimpleDateFormat(if (sameDay) "HH:mm" else "dd.MM", Locale.getDefault())
    return fmt.format(Date(ts))
}
