package com.labeeb.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private const val LABEEB_SERVER = "https://labeeb-android.onrender.com/chat"

private val AppBackground = Color(0xFF101114)
private val PanelColor = Color(0xFF191B20)
private val PanelRaised = Color(0xFF22252B)
private val AccentColor = Color(0xFFD7D9DE)
private val MainText = Color(0xFFF3F3F4)
private val MutedText = Color(0xFF9A9DA5)
private val UserBubble = Color(0xFF30343B)
private val AssistantBubble = Color(0xFF191B20)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val profile = DeviceProfiler.read(this)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AppBackground
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        LabeebApp(profile)
                    }
                }
            }
        }
    }
}

data class DeviceProfile(
    val model: String,
    val androidVersion: String,
    val ramTotalGb: String,
    val ramAvailableGb: String,
    val storageFreeGb: String,
    val processor: String
)

object DeviceProfiler {
    fun read(context: Context): DeviceProfile {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memory)

        val totalRam = memory.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availableRam = memory.availMem / (1024.0 * 1024.0 * 1024.0)

        val stat = StatFs(context.filesDir.absolutePath)
        val freeStorage = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)

        val model = "${Build.MANUFACTURER} ${Build.MODEL}"
        val processor = Build.SOC_MODEL.takeIf { Build.VERSION.SDK_INT >= 31 && it.isNotBlank() }
            ?: Build.HARDWARE

        return DeviceProfile(
            model = model,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            ramTotalGb = String.format(Locale.US, "%.1f GB", totalRam),
            ramAvailableGb = String.format(Locale.US, "%.1f GB", availableRam),
            storageFreeGb = String.format(Locale.US, "%.1f GB", freeStorage),
            processor = processor
        )
    }
}

data class ChatMessage(
    val text: String,
    val fromUser: Boolean
)

class ChatSession(
    val id: Long,
    var title: String = "محادثة جديدة",
    val messages: androidx.compose.runtime.snapshots.SnapshotStateList<ChatMessage> =
        mutableStateListOf()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabeebApp(profile: DeviceProfile) {
    val sessions = remember {
        mutableStateListOf(
            ChatSession(
                id = 1L,
                messages = mutableStateListOf(
                    ChatMessage(
                        "مرحباً! أنا لبيب، مساعدك الذكي. كيف أستطيع مساعدتك اليوم؟",
                        false
                    )
                )
            )
        )
    }
    var activeId by remember { mutableStateOf(1L) }
    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showDeviceInfo by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val activeSession = sessions.firstOrNull { it.id == activeId } ?: sessions.first()

    fun createNewChat() {
        val newId = (sessions.maxOfOrNull { it.id } ?: 0L) + 1L
        sessions.add(0, ChatSession(newId))
        activeId = newId
        showDeviceInfo = false
        input = ""
    }

    fun sendMessage() {
        val prompt = input.trim()
        if (prompt.isEmpty() || isLoading) return

        activeSession.messages.add(ChatMessage(prompt, true))
        if (activeSession.title == "محادثة جديدة") {
            activeSession.title = prompt.take(28)
        }
        input = ""
        isLoading = true

        val history = activeSession.messages
            .takeLast(12)
            .joinToString("\n") { message ->
                if (message.fromUser) "المستخدم: ${message.text}"
                else "لبيب: ${message.text}"
            }

        scope.launch {
            val answer = withContext(Dispatchers.IO) {
                requestLabeebReply(history)
            }
            activeSession.messages.add(ChatMessage(answer, false))
            isLoading = false
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = PanelColor,
                drawerContentColor = MainText
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LabeebLogo()
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("لبيب", color = MainText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text("مساعدك الذكي", color = MutedText, fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            createNewChat()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PanelRaised,
                            contentColor = MainText
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("محادثة جديدة")
                    }

                    Spacer(Modifier.height(18.dp))
                    Text("المحادثات", color = MutedText, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(sessions, key = { it.id }) { session ->
                            Surface(
                                onClick = {
                                    activeId = session.id
                                    showDeviceInfo = false
                                    scope.launch { drawerState.close() }
                                },
                                color = if (session.id == activeId) PanelRaised else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Chat, contentDescription = null, tint = MutedText)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        session.title,
                                        color = MainText,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (sessions.size > 1) {
                                                sessions.remove(session)
                                                if (activeId == session.id) activeId = sessions.first().id
                                            } else {
                                                session.messages.clear()
                                                session.title = "محادثة جديدة"
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "حذف المحادثة",
                                            tint = MutedText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Divider(color = PanelRaised)
                    Surface(
                        onClick = {
                            showDeviceInfo = true
                            scope.launch { drawerState.close() }
                        },
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MutedText)
                            Spacer(Modifier.width(10.dp))
                            Text("معلومات الجهاز", color = MainText)
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = AppBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (showDeviceInfo) "معلومات الجهاز" else "لبيب",
                                color = MainText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            if (!showDeviceInfo) {
                                Text("مساعدك الذكي", color = MutedText, fontSize = 11.sp)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (showDeviceInfo) showDeviceInfo = false
                                else scope.launch { drawerState.open() }
                            }
                        ) {
                            Icon(
                                if (showDeviceInfo) Icons.Default.ArrowBack else Icons.Default.Menu,
                                contentDescription = "القائمة",
                                tint = MainText
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AppBackground
                    )
                )
            }
        ) { innerPadding ->
            if (showDeviceInfo) {
                DeviceScreen(
                    profile = profile,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeSession.messages.size) {
                        if (activeSession.messages.isNotEmpty()) {
                            listState.animateScrollToItem(activeSession.messages.lastIndex)
                        }
                    }

                    if (activeSession.messages.isEmpty()) {
                        WelcomeScreen(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item { Spacer(Modifier.height(8.dp)) }
                            items(activeSession.messages) { message ->
                                ChatBubble(message)
                            }
                            if (isLoading) {
                                item {
                                    Text(
                                        "لبيب يكتب الآن...",
                                        color = MutedText,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            item { Spacer(Modifier.height(8.dp)) }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppBackground)
                            .windowInsetsPadding(WindowInsets.ime)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("اكتب رسالتك إلى لبيب...", color = MutedText) },
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 5,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendMessage() }),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MainText,
                                unfocusedTextColor = MainText,
                                focusedContainerColor = PanelColor,
                                unfocusedContainerColor = PanelColor,
                                focusedBorderColor = AccentColor,
                                unfocusedBorderColor = PanelRaised,
                                cursorColor = AccentColor
                            )
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { sendMessage() },
                            enabled = input.isNotBlank() && !isLoading,
                            modifier = Modifier
                                .size(52.dp)
                                .background(
                                    if (input.isNotBlank() && !isLoading) AccentColor else PanelRaised,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = "إرسال",
                                tint = if (input.isNotBlank() && !isLoading) AppBackground else MutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeebLogo() {
    Box(
        modifier = Modifier
            .size(48.dp)
            .background(AccentColor, RoundedCornerShape(15.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "ل",
            color = AppBackground,
            fontSize = 31.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun WelcomeScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LabeebLogo()
        Spacer(Modifier.height(20.dp))
        Text(
            "أهلاً بك في لبيب",
            color = MainText,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "اسأل، تعلّم، اكتب، حلّل، ودع لبيب يساعدك.",
            color = MutedText,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            color = if (message.fromUser) UserBubble else AssistantBubble,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 5.dp else 18.dp,
                bottomEnd = if (message.fromUser) 18.dp else 5.dp
            ),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Text(
                text = message.text,
                color = MainText,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun DeviceScreen(profile: DeviceProfile, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(
                "إمكانيات هاتفك",
                color = MainText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "يعرض لبيب معلومات الجهاز الأساسية لتقدير الإمكانيات المتاحة.",
                color = MutedText,
                fontSize = 13.sp
            )
        }
        item {
            InfoCard("معلومات عامة") {
                Detail("الجهاز", profile.model)
                Detail("إصدار النظام", profile.androidVersion)
                Detail("المعالج", profile.processor)
            }
        }
        item {
            InfoCard("الذاكرة والتخزين") {
                Detail("إجمالي RAM الفعلية", profile.ramTotalGb)
                Detail("RAM المتاحة حالياً", profile.ramAvailableGb)
                Detail("التخزين المتاح", profile.storageFreeGb)
            }
        }
        item {
            InfoCard("ملاحظة") {
                Text(
                    "يقرأ لبيب الذاكرة الفعلية التي يعلنها نظام أندرويد، ولا يضيف RAM الافتراضية إلى الإجمالي. اختيار نماذج الذكاء الاصطناعي المحلية يحتاج إلى فحص إضافي لقدرات الجهاز.",
                    color = MutedText,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PanelColor),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = MainText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MutedText, fontSize = 13.sp)
        Spacer(Modifier.width(12.dp))
        Text(value, color = MainText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

private fun requestLabeebReply(conversation: String): String {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL(LABEEB_SERVER).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        val body = JSONObject().put("message", conversation).toString()
        connection.outputStream.use { output ->
            output.write(body.toByteArray(Charsets.UTF_8))
        }

        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

        if (status !in 200..299) {
            val serverError = runCatching {
                JSONObject(responseText).optString("error")
            }.getOrNull().orEmpty()
            "تعذّر الاتصال بالخادم (HTTP $status). ${serverError.ifBlank { "حاول مجدداً بعد قليل." }}"
        } else {
            val json = JSONObject(responseText)
            json.optString("reply").ifBlank {
                if (json.optBoolean("success")) "وصل رد فارغ من الخادم." else "لم يصل رد مفهوم من الخادم."
            }
        }
    } catch (exception: Exception) {
        "تعذّر الاتصال بلبيب: ${exception.localizedMessage ?: "تحقق من الإنترنت وحاول مجدداً."}"
    } finally {
        connection?.disconnect()
    }
}
