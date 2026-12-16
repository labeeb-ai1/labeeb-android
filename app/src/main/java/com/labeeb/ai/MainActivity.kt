package com.labeeb.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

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

        val totalRam = info.totalMem / 1024.0 / 1024.0 / 1024.0
        val availableRam = info.availMem / 1024.0 / 1024.0 / 1024.0

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes / 1024.0 / 1024.0 / 1024.0

        val cores = Runtime.getRuntime().availableProcessors()
        val memoryClass = am.memoryClass

        val tier = when {
            totalRam < 3.0 || memoryClass < 192 -> "فائق الخفة"
            totalRam < 5.5 || memoryClass < 256 -> "خفيف"
            totalRam < 7.5 -> "متوسط"
            totalRam < 11.5 -> "متقدم"
            else -> "عالي الأداء"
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

private val Background = Color(0xFF080D16)
private val CardColor = Color(0xFF151E2D)
private val Accent = Color(0xFF35C6D0)
private val SecondaryText = Color(0xFFAAB5C5)
private val UserBubble = Color(0xFF164B56)
private val AssistantBubble = Color(0xFF151E2D)

@Composable
fun LabeebApp(profile: DeviceProfile) {

    var message by remember { mutableStateOf("") }
    var showDevice by remember { mutableStateOf(false) }

    val chat = remember {
        mutableStateListOf<ChatMessage>()
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun submitMessage() {
        if (message.isNotBlank()) {
            sendMessage(message.trim(), chat)
            message = ""
        }
    }

    LaunchedEffect(chat.size) {
        if (chat.isNotEmpty()) {
            listState.animateScrollToItem(chat.size - 1)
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

            Scaffold(
                containerColor = Background,

                topBar = {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Background)
                            .statusBarsPadding()
                            .height(52.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {

                        IconButton(
                            onClick = {
                                showDevice = !showDevice
                            }
                        ) {

                            Icon(
                                if (showDevice)
                                    Icons.Default.Chat
                                else
                                    Icons.Default.PhoneAndroid,
                                contentDescription = "معلومات الجهاز",
                                tint = Accent,
                                modifier = Modifier.size(24.dp)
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
                                    shape = RoundedCornerShape(27.dp),
                                    border = androidx.compose.foundation.BorderStroke(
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
                                                "اكتب رسالتك...",
                                                color = SecondaryText,
                                                fontSize = 15.sp
                                            )
                                        },
                                        shape = RoundedCornerShape(27.dp),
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
                                    enabled = message.isNotBlank(),
                                    modifier = Modifier
                                        .size(52.dp),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = Accent,
                                        contentColor = Background,
                                        disabledContainerColor = Color(0xFF263442),
                                        disabledContentColor = SecondaryText
                                    )
                                ) {

                                    Icon(
                                        Icons.Default.Send,
                                        contentDescription = "إرسال",
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

            ) { padding ->

                if (showDevice) {

                    DeviceScreen(
                        profile = profile,
                        modifier = Modifier.padding(padding)
                    )

                } else {

                    if (chat.isEmpty()) {

                        WelcomeScreen(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                        )

                    } else {

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .padding(horizontal = 14.dp),
                            contentPadding = PaddingValues(
                                top = 14.dp,
                                bottom = 20.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {

                            items(chat) { item ->
                                ChatBubble(item)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WelcomeScreen(
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Accent.copy(alpha = 0.12f)
        ) {

            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Accent,
                modifier = Modifier
                    .padding(25.dp)
                    .size(48.dp)
            )
        }

        Spacer(Modifier.height(25.dp))

        Text(
            "كيف أقدر أساعدك؟",
            color = Color.White,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(11.dp))

        Text(
            "ابدأ محادثتك مع لبيب",
            color = SecondaryText,
            fontSize = 15.sp
        )
    }
}

fun sendMessage(
    text: String,
    chat: MutableList<ChatMessage>
) {

    chat.add(
        ChatMessage(text, true)
    )

    chat.add(
        ChatMessage(
            "وصلت رسالتك بنجاح. محرك الذكاء الاصطناعي لم يتم ربطه بعد.",
            false
        )
    )
}

@Composable
fun ChatBubble(message: ChatMessage) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser)
            Arrangement.Start
        else
            Arrangement.End,
        verticalAlignment = Alignment.Top
    ) {

        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            horizontalAlignment = if (message.isUser)
                Alignment.Start
            else
                Alignment.End
        ) {

            if (!message.isUser) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        bottom = 7.dp,
                        end = 5.dp
                    )
                ) {

                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(15.dp)
                    )

                    Spacer(Modifier.width(6.dp))

                    Text(
                        "لبيب",
                        color = Accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                color = if (message.isUser)
                    UserBubble
                else
                    AssistantBubble,
                shape = RoundedCornerShape(
                    topStart = 21.dp,
                    topEnd = 21.dp,
                    bottomStart = if (message.isUser) 21.dp else 5.dp,
                    bottomEnd = if (message.isUser) 5.dp else 21.dp
                ),
                border = if (message.isUser) null else
                    androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color(0xFF263548)
                    )
            ) {

                Text(
                    text = message.text,
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 26.sp,
                    modifier = Modifier.padding(
                        horizontal = 17.dp,
                        vertical = 13.dp
                    )
                )
            }
        }
    }
}

@Composable
fun DeviceScreen(
    profile: DeviceProfile,
    modifier: Modifier = Modifier
) {

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        item {

            Text(
                "معلومات الجهاز",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {

            InfoCard("مواصفات الهاتف") {

                Detail("الجهاز", profile.model)
                Detail("إصدار أندرويد", profile.androidVersion)

                Detail(
                    "الذاكرة الفعلية",
                    String.format(
                        Locale.US,
                        "%.1f GB",
                        profile.ramTotalGb
                    )
                )

                Detail(
                    "الذاكرة المتاحة",
                    String.format(
                        Locale.US,
                        "%.1f GB",
                        profile.ramAvailableGb
                    )
                )

                Detail(
                    "التخزين المتاح",
                    String.format(
                        Locale.US,
                        "%.1f GB",
                        profile.freeStorageGb
                    )
                )

                Detail(
                    "أنوية المعالج",
                    profile.cpuCores.toString()
                )
            }
        }

        item {

            InfoCard("التكيّف الذكي") {

                Text(
                    "مستوى الجهاز: ${profile.tier}",
                    color = Accent,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    profile.recommendedModel,
                    color = Color.White
                )

                Text(
                    profile.note,
                    color = SecondaryText,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun InfoCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {

    Surface(
        color = CardColor,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color(0xFF263548)
        )
    ) {

        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {

            Text(
                title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            content()
        }
    }
}

@Composable
fun Detail(
    label: String,
    value: String
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(
            label,
            color = SecondaryText,
            fontSize = 13.sp
        )

        Text(
            value,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
