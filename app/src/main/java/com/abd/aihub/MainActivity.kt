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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.mutableStateListOf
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
// v1.1 — مقسّم المهام: المهمة الرئيسية تُقسَّم محلياً (قوالب مهنية حسب
// نوع المهمة، بلا أي API خارجي) إلى مهام فرعية، كل واحدة تُسند إلى
// النموذج الأقوى فيها. الإرسال يدوي ومشروع: يُنسخ السؤال المجهّز
// ويُفتح تبويب النموذج، فتلصقه أنت بيدك — لا حقن جافاسكربت في الصفحات
// ولا أتمتة لتسجيل الدخول، لأن ذلك يخالف شروط تلك المواقع ويتكسر مع
// كل تحديث. ثم تلصق نتيجة كل نموذج في بطاقته، ويدمجها التطبيق في
// تقرير نهائي واحد.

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

data class SubTask(
    val role: String,
    val modelIndex: Int,
    val instruction: String,
    val prompt: String,
    val result: String = "",
    val status: String = "لم يُرسل"
)

// كل نوع مهمة يُقسَّم إلى 6 أدوار مهنية، وكل دور يُسند إلى النموذج
// الأقوى فيه. التقسيم محلي بالكامل — قوالب ثابتة يملؤها نص مهمتك.
fun splitTask(mainTask: String, type: String): List<SubTask> {
    // (الدور بالعربية، رقم النموذج، التعليمات بالإنجليزية لأن النماذج
    // تجيب أدق بها في المهام التقنية، مع نص المهمة الأصلي كما كتبه المستخدم)
    val roles: List<Triple<String, Int, String>> = when (type) {
        "بحث" -> listOf(
            Triple("الخلفية والتعريفات", 2, "Give the essential background and clear definitions. Cover only this part, in depth, with headings."),
            Triple("آخر الأخبار والتطورات", 1, "Report the very latest news, updates and trends. Mention dates and what changed recently. Cover only this part."),
            Triple("التحليل العميق والمقارنة", 3, "Analyse deeply: compare viewpoints, pros and cons, and hidden assumptions. Cover only this part."),
            Triple("الأفكار والزوايا الإبداعية", 0, "Suggest creative ideas, fresh angles and unexpected approaches. Cover only this part."),
            Triple("ملخص مبسط للمبتدئين", 4, "Explain it simply for a complete beginner, with a short everyday example. Cover only this part."),
            Triple("خطة عمل من النتائج", 0, "Turn the findings into a practical step-by-step action plan with priorities. Cover only this part.")
        )
        "كتابة" -> listOf(
            Triple("الهيكل والمسودة الرئيسية", 3, "Write the main draft with a clear structure: introduction, body sections and conclusion. Cover only this part."),
            Triple("تحسين الأسلوب والصياغة", 0, "Rewrite and polish the style: make it vivid, fluent and engaging, keeping the same meaning. Cover only this part."),
            Triple("تدقيق الحقائق والأرقام", 2, "Check the facts and figures carefully, correct any error, and flag anything uncertain. Cover only this part."),
            Triple("أمثلة وقصص حديثة", 1, "Add fresh, recent real examples and short stories that support the text. Cover only this part."),
            Triple("نسخة مختصرة للنشر", 4, "Produce a short punchy version suitable for posting, keeping the key points. Cover only this part."),
            Triple("المراجعة النهائية والتدقيق", 3, "Do a final review: fix language, grammar and flow, and list what you changed. Cover only this part.")
        )
        "برمجة" -> listOf(
            Triple("تحليل المتطلبات والتصميم", 3, "Analyse the requirements and design the solution: components, data flow and key decisions. No code yet. Cover only this part."),
            Triple("كتابة الكود الأساسي", 0, "Write the main working code, clean and commented, in the most suitable language. Cover only this part."),
            Triple("المكتبات والبدائل", 2, "List the best libraries and alternative approaches, with pros and cons of each. Cover only this part."),
            Triple("الأخطاء الشائعة وأحدث الممارسات", 1, "List the common pitfalls and the latest best practices for this task. Cover only this part."),
            Triple("شرح الكود ببساطة", 4, "Explain the code simply, step by step, as if teaching a beginner. Cover only this part."),
            Triple("التنفيذ والاختبار كوكيل", 5, "Act as a coding agent: give the full implementation plan, the files to create, and the tests to run to verify it works. Cover only this part.")
        )
        else -> listOf( // تحليل عام
            Triple("جمع المعلومات الأساسية", 2, "Gather the essential facts and figures about this topic, organised with headings. Cover only this part."),
            Triple("التحليل المنطقي", 3, "Analyse logically: causes, effects, strengths, weaknesses and risks. Cover only this part."),
            Triple("الرأي العام والاتجاهات", 1, "Summarise public opinion and current trends around this topic. Cover only this part."),
            Triple("الحلول المقترحة", 0, "Propose practical solutions, ranked by impact and ease. Cover only this part."),
            Triple("الملخص التنفيذي", 4, "Write a short executive summary a busy person can read in one minute. Cover only this part."),
            Triple("خطة العمل", 0, "Turn everything into a concrete action plan with steps, order and priorities. Cover only this part.")
        )
    }
    return roles.map { (role, model, instruction) ->
        SubTask(
            role = role,
            modelIndex = model,
            instruction = instruction,
            prompt = "$instruction\n\nMain task: $mainTask\n\nYour part only: $role.\nAnswer in Arabic, with clear headings."
        )
    }
}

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
    var screen by remember { mutableStateOf("home") } // home | split | browser
    var returnToSplit by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // حالة مقسّم المهام
    var mainTask by remember { mutableStateOf("") }
    var taskType by remember { mutableStateOf("بحث") }
    val subTasks = remember { mutableStateListOf<SubTask>() }
    var mergedReport by remember { mutableStateOf("") }

    fun copyText(text: String, message: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("aihub", text))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun copyPrompt() {
        if (prompt.isBlank()) {
            Toast.makeText(context, "اكتب سؤالك أولاً", Toast.LENGTH_SHORT).show()
            return
        }
        copyText(prompt, "تم نسخ السؤال — الصقه في صندوق المحادثة")
    }

    fun openService(index: Int, fromSplit: Boolean = false) {
        selected = index
        returnToSplit = fromSplit
        screen = "browser"
    }

    fun goBackFromBrowser() {
        screen = if (returnToSplit) "split" else "home"
        returnToSplit = false
    }

    BackHandler(enabled = screen == "browser") {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            goBackFromBrowser()
        }
    }

    BackHandler(enabled = screen == "split") {
        screen = "home"
    }

    if (screen == "home") {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("AI Hub", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    "مركز الذكاء الموحد — ستة مساعدات في تطبيق واحد",
                    fontSize = 15.sp,
                    color = Color(0xFF555555)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("🎯 قسّم مهمة على النماذج", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "اكتب مهمتك الرئيسية، وسيقسّمها التطبيق إلى 6 مهام فرعية — كل نموذج يأخذ مهمة منفصلة حسب قوته — ثم ترسلها من هنا وتجمع النتائج في تقرير واحد.",
                            fontSize = 13.sp,
                            color = Color(0xFF444444)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = mainTask,
                            onValueChange = { mainTask = it },
                            label = { Text("المهمة الرئيسية… مثال: ابحث عن مستقبل السيارات الكهربائية") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("بحث", "كتابة", "برمجة", "تحليل").forEach { type ->
                                OutlinedButton(
                                    onClick = { taskType = type },
                                    colors = if (taskType == type) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF7C4DFF), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors()
                                ) { Text(type, fontSize = 13.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (mainTask.isBlank()) {
                                    Toast.makeText(context, "اكتب المهمة الرئيسية أولاً", Toast.LENGTH_SHORT).show()
                                } else {
                                    subTasks.clear()
                                    subTasks.addAll(splitTask(mainTask, taskType))
                                    mergedReport = ""
                                    screen = "split"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("✂️ قسّم المهمة على النماذج") }
                        if (subTasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "split" },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("↩ العودة إلى التقسيم الحالي (${subTasks.count { it.result.isNotBlank() }}/6 اكتمل)") }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("أو اكتب سؤالاً سريعاً مرة واحدة هنا…") },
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
                Button(onClick = { copyPrompt() }, modifier = Modifier.fillMaxWidth()) {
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
                                Text(service.initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
                            ) { Text("فتح ${service.name}") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    copyPrompt()
                                    openService(index)
                                }
                            ) { Text("إرسال السؤال إليه") }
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
    } else if (screen == "split") {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { screen = "home" }) { Text("◀ الرئيسية") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("🎯 تقسيم المهمة", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("المهمة: $mainTask", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("النوع: $taskType — اكتمل ${subTasks.count { it.result.isNotBlank() }} من 6", fontSize = 13.sp, color = Color(0xFF666666))
                Text(
                    "الخطوات: 1) اضغط «إرسال إلى النموذج» فيُنسخ سؤاله المجهّز ويُفتح تبويبه 2) الصق السؤال في صندوق المحادثة 3) انسخ إجابة النموذج 4) ارجع هنا واضغط «لصق النتيجة» في بطاقته 5) بعد اكتمال الكل اضغط «دمج النتائج».",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
            }
            itemsIndexed(subTasks) { index, task ->
                val model = services[task.modelIndex]
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (task.result.isNotBlank()) Color(0xFFE8F5E9) else Color(0xFFF5F5F5))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(40.dp).background(model.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(model.initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.role, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("النموذج: ${model.name} — ${task.status}", fontSize = 13.sp, color = Color(0xFF666666))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(task.instruction, fontSize = 13.sp, color = Color(0xFF555555))
                        if (task.result.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                task.result.take(300) + if (task.result.length > 300) "…" else "",
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row {
                            Button(
                                onClick = {
                                    copyText(task.prompt, "تم نسخ سؤال «${task.role}» — الصقه في ${model.name}")
                                    subTasks[index] = task.copy(status = "أُرسل — بانتظار النتيجة")
                                    openService(task.modelIndex, fromSplit = true)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = model.color),
                                modifier = Modifier.weight(1f)
                            ) { Text("📤 إرسال إلى ${model.name}", fontSize = 13.sp) }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    if (text.isBlank()) {
                                        Toast.makeText(context, "الحافظة فارغة — انسخ إجابة النموذج أولاً", Toast.LENGTH_SHORT).show()
                                    } else {
                                        subTasks[index] = task.copy(result = text, status = "اكتمل ✓")
                                        Toast.makeText(context, "تم لصق نتيجة «${task.role}»", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("📥 لصق النتيجة", fontSize = 13.sp) }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            OutlinedButton(
                                onClick = { copyText(task.prompt, "تم نسخ سؤال «${task.role}»") },
                                modifier = Modifier.weight(1f)
                            ) { Text("نسخ السؤال فقط", fontSize = 13.sp) }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    if (task.result.isNotBlank()) {
                                        subTasks[index] = task.copy(result = "", status = "لم يُرسل")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("مسح النتيجة", fontSize = 13.sp) }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val report = buildString {
                            append("التقرير النهائي\n")
                            append("المهمة: $mainTask\n")
                            append("النوع: $taskType\n\n")
                            subTasks.forEach { task ->
                                val model = services[task.modelIndex]
                                append("## ${task.role} — ${model.name}\n")
                                append(if (task.result.isBlank()) "(لا نتيجة بعد — لم تُرسل أو لم تُلصق)\n" else task.result + "\n")
                                append("\n")
                            }
                        }
                        mergedReport = report
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("📄 دمج النتائج في تقرير واحد") }
                if (mergedReport.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(mergedReport, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { copyText(mergedReport, "تم نسخ التقرير الكامل") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("📋 نسخ التقرير الكامل") }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    } else {
        val service = services[selected]
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp) {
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
                OutlinedButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.weight(1f)) { Text("◀ رجوع") }
                OutlinedButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.weight(1f)) { Text("تقدم ▶") }
                OutlinedButton(onClick = { webViewRef?.reload() }, modifier = Modifier.weight(1f)) { Text("↻ تحديث") }
                OutlinedButton(onClick = { goBackFromBrowser() }, modifier = Modifier.weight(1f)) { Text(if (returnToSplit) "↩ التقسيم" else "🏠 الرئيسية") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { copyPrompt() }, modifier = Modifier.weight(1f)) { Text("📋 نسخ سؤالي") }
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
