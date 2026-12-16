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

@Composable
fun LabeebApp(profile: DeviceProfile) {

    var message by remember { mutableStateOf("") }
    var showDevice by remember { mutableStateOf(false) }

    val chat = remember {
        mutableStateListOf(
            ChatMessage(
                "أهلاً بك! أنا لبيب. كيف يمكنني مساعدتك اليوم؟",
                false
            )
        )
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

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
                            .background(CardColor)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = Accent.copy(alpha = 0.15f)
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Accent,
                                modifier = Modifier
                                    .padding(11.dp)
                                    .size(27.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                "لَبِيب",
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(7.dp),
                                    shape = CircleShape,
                                    color = Color(0xFFFFB74D)
                                ) {}

                                Spacer(Modifier.width(6.dp))

                                Text(
                                    "نسخة تجريبية",
                                    color = SecondaryText,
                                    fontSize = 11.sp
                                )
                            }
                        }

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
                                tint = Accent
                            )
                        }
                    }
                },

                bottomBar = {

                    if (!showDevice) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CardColor)
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(
                                    horizontal = 12.dp,
                                    vertical = 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            OutlinedTextField(
                                value = message,
                                onValueChange = {
                                    message = it
                                },
                                modifier = Modifier.weight(1f),
                                placeholder = {
                                    Text(
                                        "اكتب رسالتك إلى لبيب...",
                                        color = SecondaryText
                                    )
                                },
                                shape = RoundedCornerShape(25.dp),
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Accent,
                                    unfocusedBorderColor = Color.DarkGray,
                                    cursorColor = Accent
                                ),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = ImeAction.Send
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (message.isNotBlank()) {
                                            sendMessage(
                                                message,
                                                chat
                                            )
                                            message = ""
                                        }
                                    }
                                )
                            )

                            Spacer(Modifier.width(8.dp))

                            FilledIconButton(
                                onClick = {
                                    if (message.isNotBlank()) {
                                        sendMessage(
                                            message,
                                            chat
                                        )
                                        message = ""
                                    }
                                },
                                modifier = Modifier.size(52.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Accent,
                                    contentColor = Background
                                )
                            ) {

                                Icon(
                                    Icons.Default.Send,
                                    contentDescription = "إرسال"
                                )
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

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(
                            top = 20.dp,
                            bottom = 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        item {

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {

                                Surface(
                                    shape = CircleShape,
                                    color = Accent.copy(alpha = 0.12f)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Accent,
                                        modifier = Modifier
                                            .padding(22.dp)
                                            .size(43.dp)
                                    )
                                }

                                Spacer(Modifier.height(15.dp))

                                Text(
                                    "مرحباً، أنا لبيب",
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(Modifier.height(7.dp))

                                Text(
                                    "مساعدك الذكي في مكان واحد",
                                    color = SecondaryText,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        items(chat) { item ->

                            ChatBubble(item)
                        }
                    }
                }
            }
        }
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
            Arrangement.End
    ) {

        Surface(
            color = if (message.isUser)
                Color(0xFF174B56)
            else
                CardColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {

            Text(
                text = message.text,
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 24.sp,
                modifier = Modifier.padding(15.dp)
            )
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
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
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
