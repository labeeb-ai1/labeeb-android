package com.labeeb.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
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

private const val LABEEB_SERVER =
"https://labeeb-android.onrender.com/chat"

private val Background = Color(0xFF080D16)
private val CardColor = Color(0xFF151E2D)
private val Accent = Color(0xFF35C6D0)
private val SecondaryText = Color(0xFFAAB5C5)
private val UserBubble = Color(0xFF164B56)
private val AssistantBubble = Color(0xFF151E2D)

class MainActivity : ComponentActivity() {

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val profile = DeviceProfiler.inspect(this)

    setContent {
        LabeebApp(profile)
    }
}

}

data class DeviceProfile(
val model: String,
val androidVersion: String,
val ramTotalGb: Double,
val ramAvailableGb: Double,
val memoryClassMb: Int,
val cpuCores: Int,
val freeStorageGb: Double,
val tier: String,
val recommendedModel: String,
val note: String
)

object DeviceProfiler {

fun inspect(context: Context): DeviceProfile {

    val am = context.getSystemService(
        Context.ACTIVITY_SERVICE
    ) as ActivityManager

    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)

    val totalRam =
        info.totalMem / 1024.0 / 1024.0 / 1024.0

    val availableRam =
        info.availMem / 1024.0 / 1024.0 / 1024.0

    val stat = StatFs(
        Environment.getDataDirectory().path
    )

    val freeGb =
        stat.availableBytes / 1024.0 / 1024.0 / 1024.0

    val cores = Runtime.getRuntime().availableProcessors()
    val memoryClass = am.memoryClass

    val tier = when {
        totalRam < 3.0 || memoryClass < 192 ->
            "فائق الخفة"

        totalRam < 5.5 || memoryClass < 256 ->
            "خفيف"

        totalRam < 7.5 ->
            "متوسط"

        totalRam < 11.5 ->
            "متقدم"

        else ->
            "عالي الأداء"
    }

    val model = when (tier) {
        "فائق الخفة" -> "نموذج صغير جداً"
        "خفيف" -> "نموذج صغير ومكمّم"
        "متوسط" -> "نموذج متوسط ومكمّم"
        else -> "نموذج أكبر حسب إمكانيات الجهاز"
    }

    val note = if (availableRam < 0.8) {
        "الذاكرة المتاحة منخفضة حالياً."
    } else {
        "التصنيف أولي، ويحتاج اختبار الأداء الفعلي."
    }

    return DeviceProfile(
        model = "${Build.MANUFACTURER} ${Build.MODEL}",
        androidVersion = Build.VERSION.RELEASE ?: "غير معروف",
        ramTotalGb = totalRam,
        ramAvailableGb = availableRam,
        memoryClassMb = memoryClass,
        cpuCores = cores,
        freeStorageGb = freeGb,
        tier = tier,
        recommendedModel = model,
        note = note
    )
}

}

data class ChatMessage(
val text: String,
val isUser: Boolean
)

data class ChatSession(
val id: Long,
var title: String,
val messages: SnapshotStateList<ChatMessage>
)

@Composable
fun LabeebApp(profile: DeviceProfile) {

val sessions = remember {
    mutableStateListOf<ChatSession>()
}

var activeSessionId by remember {
    mutableLongStateOf(-1L)
}

var message by remember {
    mutableStateOf("")
}

var showDevice by remember {
    mutableStateOf(false)
}

var isLoading by remember {
    mutableStateOf(false)
}

var drawerState = rememberDrawerState(
    initialValue = DrawerValue.Closed
)

val scope = rememberCoroutineScope()
val listState = rememberLazyListState()

val activeSession = sessions.find {
    it.id == activeSessionId
}

val chat = activeSession?.messages

fun newConversation() {

    val session = ChatSession(
        id = System.currentTimeMillis(),
        title = "محادثة جديدة",
        messages = mutableStateListOf()
    )

    sessions.add(0, session)
    activeSessionId = session.id
    showDevice = false
}

fun submitMessage() {

    val userText = message.trim()

    if (userText.isBlank() || isLoading) {
        return
    }

    var session = sessions.find {
        it.id == activeSessionId
    }

    if (session == null) {

        session = ChatSession(
            id = System.currentTimeMillis(),
            title = userText.take(30),
            messages = mutableStateListOf()
        )

        sessions.add(0, session)
        activeSessionId = session.id
    }

    val targetSession = session

    if (targetSession.messages.isEmpty()) {
        targetSession.title = userText.take(30)
    }

    message = ""

    targetSession.messages.add(
        ChatMessage(userText, true)
    )

    targetSession.messages.add(
        ChatMessage("لبيب يفكر...", false)
    )

    val loadingIndex = targetSession.messages.lastIndex

    isLoading = true

    scope.launch {

        val history = targetSession.messages
            .dropLast(1)
            .takeLast(12)
            .joinToString("\n") { item ->

                if (item.isUser) {
                    "المستخدم: ${item.text}"
                } else {
                    "لبيب: ${item.text}"
                }
            }

        val result = requestLabeebReply(history)

        if (loadingIndex < targetSession.messages.size) {
            targetSession.messages[loadingIndex] =
                ChatMessage(result, false)
        }

        isLoading = false
    }
}

LaunchedEffect(chat?.size, activeSessionId) {

    val count = chat?.size ?: 0

    if (count > 0) {
        listState.animateScrollToItem(count - 1)
    }
}

MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Accent,
        background = Background,
        surface = CardColor
    )
) {

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {

        ModalNavigationDrawer(
            drawerState = drawerState,

            drawerContent = {

                ModalDrawerSheet(
                    drawerContainerColor = CardColor,
                    drawerContentColor = Color.White,
                    drawerShape = RoundedCornerShape(
                        topStart = 0.dp,
                        bottomStart = 0.dp
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(16.dp)
                    ) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = 22.dp,
                                    bottom = 25.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            LabeebLogo()

                            Spacer(Modifier.width(12.dp))

                            Text(
                                "لبيب",
                                color = Color.White,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                newConversation()
                                scope.launch {
                                    drawerState.close()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent,
                                contentColor = Background
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {

                            Icon(
                                Icons.Default.Add,
                                contentDescription = null
                            )

                            Spacer(Modifier.width(8.dp))

                            Text("محادثة جديدة")
                        }

                        Spacer(Modifier.height(28.dp))

                        Text(
                            "المحادثات",
                            color = SecondaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(12.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {

                            items(
                                items = sessions,
                                key = { it.id }
                            ) { session ->

                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            session.title,
                                            maxLines = 1,
                                            color = Color.White
                                        )
                                    },
                                    selected = activeSessionId == session.id,
                                    onClick = {

                                        activeSessionId = session.id
                                        showDevice = false

                                        scope.launch {
                                            drawerState.close()
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            Icons.Default.Chat,
                                            contentDescription = null
                                        )
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor =
                                            Accent.copy(alpha = 0.15f),
                                        unselectedContainerColor =
                                            Color.Transparent,
                                        selectedIconColor = Accent,
                                        unselectedIconColor = SecondaryText
                                    )
                                )
                            }
                        }

                        HorizontalDivider(
                            color = Color(0xFF283548)
                        )

                        NavigationDrawerItem(
                            label = {
                                Text("معلومات الجهاز")
                            },
                            selected = showDevice,
                            onClick = {

                                showDevice = true

                                scope.launch {
                                    drawerState.close()
                                }
                            },
                            icon = {
                                Icon(
                                    Icons.Default.PhoneAndroid,
                                    contentDescription = null
                                )
                            }
                        )
                    }
                }
            }
        ) {

            Scaffold(
                containerColor = Background,

                topBar = {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Background)
                            .statusBarsPadding()
                            .height(60.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        IconButton(
                            onClick = {
                                scope.launch {
                                    drawerState.open()
                                }
                            }
                        ) {

                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "القائمة",
                                tint = Color.White
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        LabeebLogo()

                        Spacer(Modifier.width(10.dp))

                        Text(
                            "لبيب",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = {
                                newConversation()
                            }
                        ) {

                            Icon(
                                Icons.Default.Add,
                                contentDescription = "محادثة جديدة",
                                tint = Accent
                            )
                        }
                    }
                },

                bottomBar = {

                    if (!showDevice) {

                        Surface(
                            color = Background,
                            shadowElevation = 12.dp
                        ) {

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()
                                    .padding(
                                        horizontal = 13.dp,
                                        vertical = 12.dp
                                    ),
                                verticalAlignment = Alignment.Bottom
                            ) {

                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = CardColor,
                                    shape = RoundedCornerShape(25.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        Color(0xFF283548)
                                    )
                                ) {

                                    OutlinedTextField(
                                        value = message,
                                        onValueChange = {
                                            message = it
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = {
                                            Text(
                                                "اسأل لبيب...",
                                                color = SecondaryText,
                                                fontSize = 15.sp
                                            )
                                        },
                                        shape = RoundedCornerShape(25.dp),
                                        maxLines = 5,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            cursorColor = Accent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            imeAction = ImeAction.Send
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                submitMessage()
                                            }
                                        )
                                    )
                                }

                                Spacer(Modifier.width(9.dp))

                                FilledIconButton(
                                    onClick = {
                                        submitMessage()
                                    },
                                    enabled = message.isNotBlank() && !isLoading,
                                    modifier = Modifier.size(52.dp),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = Accent,
                                        contentColor = Background,
                                        disabledContainerColor = Color(0xFF263442),
                                        disabledContentColor = SecondaryText
                                    )
                                ) {

                                    if (isLoading) {

                                        CircularProgressIndicator(
                                            modifier = Modifier.size(21.dp),
                                            color = Accent,
                                            strokeWidth = 2.dp
                                        )

                                    } else {

                                        Icon(
                                            Icons.Default.Send,
                                            contentDescription = "إرسال",
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
     
