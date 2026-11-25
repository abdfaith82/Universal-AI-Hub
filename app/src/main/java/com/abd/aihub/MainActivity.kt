package com.abd.aihub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

// تطبيق أصلي بالكامل: كود جديد، وتصميم جديد، ولا ينسخ كود أي تطبيق آخر.
// الفكرة: مركز واحد يفتح المواقع الرسمية للمساعدات الستة داخل التطبيق
// (WebView)، وتسجّل الدخول أنت بنفسك بحسابك في كل موقع — بلا أتمتة
// لتسجيل الدخول وبلا سرقة جلسات وبلا نسخ شعارات.

data class AiService(
    val id: String,
    val name: String,
    val company: String,
    val url: String,
    val color: Color,
    val initials: String,
    val desc: String,
    val strength: String,
    val limit: String
)

fun servicesList() = listOf(
    AiService(
        "chatgpt", "ChatGPT", "OpenAI", "https://chatgpt.com",
        Color(0xFF0E7A5F), "GP",
        "الأشهر والأوسع استخداماً: كتابة وبحث وبرمجة وصور وصوت.",
        "الأفضل للاستخدام العام والمهام المتنوعة.",
        "مجاني بحد للرسائل؛ المزايا الكاملة باشتراك Plus."
    ),
    AiService(
        "grok", "Grok", "xAI", "https://grok.com",
        Color(0xFF1D1D1F), "Gk",
        "أخبار لحظية من منصة X، وتوليد صور وفيديو (Imagine) وصوت.",
        "الأفضل للأخبار العاجلة وما يدور الآن على X.",
        "مجاني بحد محدود؛ المزايا الكاملة باشتراك SuperGrok."
    ),
    AiService(
        "gemini", "Gemini", "Google", "https://gemini.google.com",
        Color(0xFF1A73E8), "Ge",
        "مساعد جوجل: بحث وملفات طويلة، ويتكامل مع Gmail وDrive.",
        "الأفضل إذا كان عملك كله في حساب جوجل.",
        "مجاني؛ المزايا المتقدمة باشتراك Google AI Pro/Ultra."
    ),
    AiService(
        "claude", "Claude", "Anthropic", "https://claude.ai",
        Color(0xFFD97757), "Cl",
        "كتابة وتحليل وبرمجة وملفات طويلة، مع مشاريع وملفات Artifacts.",
        "الأفضل للكتابة الطويلة والتحليل والبرمجة الدقيقة.",
        "مجاني بحد يومي؛ المزايا الكاملة باشتراك Pro."
    ),
    AiService(
        "metaai", "Meta AI", "Meta", "https://meta.ai",
        Color(0xFF0082FB), "Me",
        "مساعد ميتا: مدمج أيضاً في واتساب وإنستغرام وفيسبوك.",
        "الأفضل للمحادثة السريعة المجانية بلا تعقيد.",
        "مجاني بلا خطة مدفوعة معلنة."
    ),
    AiService(
        "antigravity", "Antigravity", "Google", "https://antigravity.google",
        Color(0xFF7C4DFF), "An",
        "منصة جوجل لبرمجة الوكلاء: يكتب الكود ويشغّله ويختبره بنفسه.",
        "الأفضل للبرمجة الاحترافية بوكلاء مستقلين.",
        "سطح مكتب فقط (ويندوز/ماك/لينكس) — بلا تطبيق أندرويد، وتديره من الهاتف عبر واجهة التحكم عن بعد في الموقع."
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AiHubApp()
            }
        }
    }
}

@Composable
fun AiHubApp() {
    val context = LocalContext.current
    val services = remember { servicesList() }
    var selected by remember { mutableStateOf(0) }
    var inBrowser by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun copyPrompt() {
        if (prompt.isBlank()) {
            Toast.makeText(context, "اكتب سؤالك أولاً", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("prompt", prompt))
        Toast.makeText(context, "تم نسخ السؤال — الصقه في صندوق المحادثة", Toast.LENGTH_SHORT).show()
    }

    fun openService(index: Int) {
        selected = index
        inBrowser = true
    }

    BackHandler(enabled = inBrowser) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            inBrowser = false
        }
    }

    if (!inBrowser) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "AI Hub",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "مركز الذكاء الموحد — ستة مساعدات في تطبيق واحد",
                    fontSize = 15.sp,
                    color = Color(0xFF555555)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("اكتب سؤالك مرة واحدة هنا…") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "انسخ سؤالك ثم افتح أي مساعد والصقه — هكذا تسألهم كلهم بنفس السؤال دون إعادة كتابته.",
                    fontSize = 13.sp,
                    color = Color(0xFF666666)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { copyPrompt() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("📋 نسخ السؤال")
                }
            }
            items(services) { service ->
                val index = services.indexOf(service)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(48.dp)
                                    .background(service.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    service.initials,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(service.name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text(service.company, fontSize = 13.sp, color = Color(0xFF666666))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(service.desc, fontSize = 14.sp)
                        Text("✓ ${service.strength}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(service.limit, fontSize = 13.sp, color = Color(0xFF666666))
                        Spacer(modifier = Modifier.height(10.dp))
                        Row {
                            Button(
                                onClick = { openService(index) },
                                colors = ButtonDefaults.buttonColors(containerColor = service.color)
                            ) {
                                Text("فتح ${service.name}")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    copyPrompt()
                                    openService(index)
                                }
                            ) {
                                Text("إرسال السؤال إليه")
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "ملاحظة صادقة: هذا التطبيق لا يملك هذه الخدمات ولا ينسخها — هو مركز أصلي يفتح مواقعها الرسمية داخل التطبيق، وتسجّل الدخول أنت بحسابك في كل موقع. Antigravity تحديداً بلا تطبيق موبايل أصلاً: هو برنامج سطح مكتب (ويندوز/ماك/لينكس)، وفي هذا التطبيق تفتح موقعه الرسمي وتدير جلسة سطح المكتب عن بعد من متصفح هاتفك.",
                    fontSize = 12.sp,
                    color = Color(0xFF777777)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    } else {
        val service = services[selected]
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(
                selectedTabIndex = selected,
                edgePadding = 8.dp
            ) {
                services.forEachIndexed { index, item ->
                    Tab(
                        selected = selected == index,
                        onClick = { selected = index },
                        text = { Text(item.name, fontSize = 13.sp) }
                    )
                }
            }
            if (service.id == "antigravity") {
                Text(
                    "تنبيه: Antigravity برنامج سطح مكتب فقط — بلا تطبيق أندرويد. من هنا تفتح موقعه الرسمي وتدير جلسة جهازك عن بعد.",
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFFFF3CD)).padding(10.dp),
                    fontSize = 13.sp
                )
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webViewClient = WebViewClient()
                        webChromeClient = WebChromeClient()
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        tag = service.url
                        loadUrl(service.url)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    val target = services[selected].url
                    if (wv.tag != target) {
                        wv.tag = target
                        wv.loadUrl(target)
                    }
                    webViewRef = wv
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { webViewRef?.goBack() },
                    modifier = Modifier.weight(1f)
                ) { Text("◀ رجوع") }
                OutlinedButton(
                    onClick = { webViewRef?.goForward() },
                    modifier = Modifier.weight(1f)
                ) { Text("تقدم ▶") }
                OutlinedButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier.weight(1f)
                ) { Text("↻ تحديث") }
                OutlinedButton(
                    onClick = { inBrowser = false },
                    modifier = Modifier.weight(1f)
                ) { Text("🏠 الرئيسية") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { copyPrompt() },
                    modifier = Modifier.weight(1f)
                ) { Text("📋 نسخ سؤالي") }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(services[selected].url))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("🌐 فتح في المتصفح") }
            }
        }
    }
}
