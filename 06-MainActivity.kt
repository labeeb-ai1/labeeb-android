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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val profile = DeviceProfiler.inspect(this)
        setContent { LabeebApp(profile) }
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
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)

        val totalRam = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            info.totalMem / 1024.0 / 1024.0 / 1024.0
        } else {
            am.memoryClass / 1024.0
        }
        val availableRam = info.availMem / 1024.0 / 1024.0 / 1024.0
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes / 1024.0 / 1024.0 / 1024.0
        val cores = Runtime.getRuntime().availableProcessors()
        val memoryClass = am.memoryClass

        // Use physical RAM and Android's app memory class; do not count swap/virtual RAM as physical RAM.
        val tier = when {
            totalRam < 3.0 || memoryClass < 192 -> "فائق الخفة"
            totalRam < 5.5 || memoryClass < 256 -> "خفيف"
            totalRam < 7.5 -> "متوسط"
            totalRam < 11.5 -> "متقدم"
            else -> "عالي الأداء"
        }
        val model = when (tier) {
            "فائق الخفة" -> "نموذج نصي صغير جداً (يُحدد بعد اختبار الأداء)"
            "خفيف" -> "نموذج نصي صغير ومكمّم"
            "متوسط" -> "نموذج محلي متوسط ومكمّم"
            else -> "نموذج محلي أكبر حسب الذاكرة المتاحة"
        }
        val note = if (availableRam < 0.8) {
            "الذاكرة المتاحة منخفضة حالياً؛ سيُفضّل تأجيل تشغيل النموذج المحلي."
        } else {
            "هذا تصنيف أولي. اختيار النموذج النهائي يعتمد أيضاً على سرعة المعالج والحرارة واختبارات فعلية."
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

@Composable
fun LabeebApp(profile: DeviceProfile) {
    val bg = Color(0xFF080B12)
    val card = Color(0xFF141B28)
    val accent = Color(0xFF35C6D0)
    var message by remember { mutableStateOf("") }
    var chat by remember { mutableStateOf(listOf("لبيب: أهلاً بك. أنا لبيب، وهذه النسخة الأولية من التطبيق.")) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            background = bg,
            surface = card,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(containerColor = bg) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = accent.copy(alpha = 0.15f), shape = RoundedCornerShape(16.dp)) {
                            Icon(Icons.Default.AutoAwesome, null, tint = accent, modifier = Modifier.padding(13.dp).size(28.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("لَبِيب", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("يفهمك، يفكر معك، ويساعدك", color = Color.LightGray, fontSize = 13.sp)
                        }
                    }
                }
                item {
                    InfoCard("حالة الجهاز", card) {
                        Detail("الجهاز", profile.model)
                        Detail("إصدار أندرويد", profile.androidVersion)
                        Detail("RAM فعلية", String.format(Locale.US, "%.1f GB", profile.ramTotalGb))
                        Detail("RAM متاحة الآن", String.format(Locale.US, "%.1f GB", profile.ramAvailableGb))
                        Detail("مساحة التخزين المتاحة", String.format(Locale.US, "%.1f GB", profile.freeStorageGb))
                        Detail("أنوية المعالج", profile.cpuCores.toString())
                    }
                }
                item {
                    InfoCard("التكيّف الذكي", card) {
                        Text("وضع التشغيل المقترح: ${profile.tier}", color = accent, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(profile.recommendedModel, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Text(profile.note, color = Color.LightGray, fontSize = 12.sp)
                    }
                }
                item {
                    Text("المحادثة", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                items(chat.size) { index ->
                    Surface(color = card, shape = RoundedCornerShape(14.dp)) {
                        Text(chat[index], modifier = Modifier.fillMaxWidth().padding(14.dp), color = Color.White)
                    }
                }
                item {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("اكتب إلى لبيب") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (message.isNotBlank()) {
                                chat = chat + "أنت: $message" +
                                    "لبيب: هذه نسخة تأسيسية؛ لم يتم ربط نموذج الذكاء الاصطناعي بعد."
                                message = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Send, null)
                        Spacer(Modifier.width(8.dp))
                        Text("إرسال")
                    }
                }
                item {
                    Text(
                        "الإصدار 0.1.0 • نموذج أولي للواجهة وفحص الجهاز",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
fun InfoCard(title: String, color: Color, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = color, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            content()
        }
    }
}

@Composable
fun Detail(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.LightGray, fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
