package com.abd.aihub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.concurrent.TimeUnit
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

// تطبيق أصلي بالكامل: كود جديد، وتصميم جديد، ولا ينسخ كود أي تطبيق آخر.
// الفكرة: مركز واحد يفتح المواقع الرسمية للمساعدات الثمانية داخل التطبيق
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
    ),
    AiService(
        "deepseek", "DeepSeek", "DeepSeek", "https://chat.deepseek.com",
        Color(0xFF4D6BFE), "De",
        "التفكير العميق والبرمجة بأرخص الأسعار — نموذج الاستدلال الصيني الأشهر.",
        "الأفضل للبرمجة والتفكير العميق بأقل تكلفة.",
        "مجاني على الموقع؛ الـ API مدفوع مسبقاً وأسعاره من الأرخص."
    ),
    AiService(
        "qwen", "Qwen", "Alibaba", "https://chat.qwen.ai",
        Color(0xFF615CED), "Qw",
        "نموذج علي بابا: سياق مليون رمز، وملفات طويلة وقدرات وكلاء.",
        "الأفضل للملفات الطويلة جداً والمهام متعددة الخطوات.",
        "مجاني على الموقع؛ الـ API بمليون رمز مجاني 90 يوماً (سنغافورة)."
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

// كل نوع مهمة يُقسَّم إلى 8 أدوار مهنية، وكل دور يُسند إلى النموذج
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
            Triple("خطة عمل من النتائج", 0, "Turn the findings into a practical step-by-step action plan with priorities. Cover only this part."),
            Triple("التدقيق المنطقي والاستدلال العميق", 6, "Reason deeply and verify the logic step by step: check every claim, expose gaps, and correct errors. Cover only this part."),
            Triple("الملفات الطويلة والمصادر", 7, "Handle long documents and sources: extract the key passages and organise them with references. Cover only this part.")
        )
        "كتابة" -> listOf(
            Triple("الهيكل والمسودة الرئيسية", 3, "Write the main draft with a clear structure: introduction, body sections and conclusion. Cover only this part."),
            Triple("تحسين الأسلوب والصياغة", 0, "Rewrite and polish the style: make it vivid, fluent and engaging, keeping the same meaning. Cover only this part."),
            Triple("تدقيق الحقائق والأرقام", 2, "Check the facts and figures carefully, correct any error, and flag anything uncertain. Cover only this part."),
            Triple("أمثلة وقصص حديثة", 1, "Add fresh, recent real examples and short stories that support the text. Cover only this part."),
            Triple("نسخة مختصرة للنشر", 4, "Produce a short punchy version suitable for posting, keeping the key points. Cover only this part."),
            Triple("المراجعة النهائية والتدقيق", 3, "Do a final review: fix language, grammar and flow, and list what you changed. Cover only this part."),
            Triple("الصياغة الإبداعية البديلة", 6, "Write a bold creative alternative version with a different voice and structure. Cover only this part."),
            Triple("النسخة الطويلة المفصلة", 7, "Write the full long detailed version, expanding every point with examples. Cover only this part.")
        )
        "برمجة" -> listOf(
            Triple("تحليل المتطلبات والتصميم", 3, "Analyse the requirements and design the solution: components, data flow and key decisions. No code yet. Cover only this part."),
            Triple("كتابة الكود الأساسي", 0, "Write the main working code, clean and commented, in the most suitable language. Cover only this part."),
            Triple("المكتبات والبدائل", 2, "List the best libraries and alternative approaches, with pros and cons of each. Cover only this part."),
            Triple("الأخطاء الشائعة وأحدث الممارسات", 1, "List the common pitfalls and the latest best practices for this task. Cover only this part."),
            Triple("شرح الكود ببساطة", 4, "Explain the code simply, step by step, as if teaching a beginner. Cover only this part."),
            Triple("التنفيذ والاختبار كوكيل", 5, "Act as a coding agent: give the full implementation plan, the files to create, and the tests to run to verify it works. Cover only this part."),
            Triple("مراجعة الكود واكتشاف الأخطاء", 6, "Review code critically: find bugs, edge cases, security issues and performance problems, with fixes. Cover only this part."),
            Triple("الحلول البديلة والمقارنة التقنية", 7, "Compare alternative technical solutions in depth: trade-offs, cost and when to choose each. Cover only this part.")
        )
        "بحث عميق" -> listOf(
            Triple("صياغة أسئلة البحث", 2, "Turn the main task into 3-5 precise research questions, each answerable from sources. List only the questions."),
            Triple("أحدث المصادر والأخبار", 1, "Report the very latest news and updates about this topic, with dates. Cover only this part."),
            Triple("الأرقام والإحصائيات", 2, "Find the key numbers and statistics, with their source and date for each. Cover only this part."),
            Triple("الآراء المختلفة والمتعارضة", 3, "Present the different and opposing viewpoints fairly, with the argument behind each. Cover only this part."),
            Triple("السياق والتاريخ", 0, "Explain the background and history that led to the current situation. Cover only this part."),
            Triple("التحقق من المصادر", 6, "Verify the claims rigorously: check consistency, spot weak or outdated sources, and state confidence. Cover only this part."),
            Triple("الملفات والمصادر الطويلة", 7, "Extract the key passages from long sources and organise them with references. Cover only this part."),
            Triple("الخلاصة الموثقة بالمصادر", 4, "Write a short conclusion where every fact carries its source. Cover only this part.")
        )
        else -> listOf( // تحليل عام
            Triple("جمع المعلومات الأساسية", 2, "Gather the essential facts and figures about this topic, organised with headings. Cover only this part."),
            Triple("التحليل المنطقي", 3, "Analyse logically: causes, effects, strengths, weaknesses and risks. Cover only this part."),
            Triple("الرأي العام والاتجاهات", 1, "Summarise public opinion and current trends around this topic. Cover only this part."),
            Triple("الحلول المقترحة", 0, "Propose practical solutions, ranked by impact and ease. Cover only this part."),
            Triple("الملخص التنفيذي", 4, "Write a short executive summary a busy person can read in one minute. Cover only this part."),
            Triple("خطة العمل", 0, "Turn everything into a concrete action plan with steps, order and priorities. Cover only this part."),
            Triple("التدقيق والتحقق من الاستنتاجات", 6, "Verify every conclusion rigorously: re-check the evidence, find counter-examples, and state confidence. Cover only this part."),
            Triple("السيناريوهات المستقبلية", 7, "Lay out future scenarios: best case, worst case and most likely, with early warning signs. Cover only this part.")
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

// ===== v1.10 — مكتبة المهارات (منهج ECC: المهارة وصفة منظمة) =====
// كل مهارة: متى تُستخدم + خطوات + قائمة تحقق + 8 أدوار جاهزة
// توزَّع على النماذج. محتوى أصلي مكتوب لهذا التطبيق.
data class HubSkill(
    val id: String,
    val name: String,
    val icon: String,
    val desc: String,
    val whenToUse: String,
    val steps: List<String>,
    val checklist: List<String>,
    val roles: List<Triple<String, Int, String>>
)

fun hubSkills(): List<HubSkill> = listOf(
    HubSkill(
        "deep-research", "بحث عميق", "🔍",
        "بحث موثق بالمصادر: أسئلة دقيقة، مصادر حديثة، أرقام بمصادرها، وآراء متعارضة.",
        "عندما تريد بحثاً موثوقاً لا إجابة سريعة — قرار، تقرير، أو فهم موضوع بعمق.",
        listOf(
            "حوّل المهمة إلى 3-5 أسئلة بحث دقيقة",
            "ابحث في مصادر متعددة وحديثة لكل سؤال",
            "سجّل كل رقم مع مصدره وتاريخه",
            "اعرض الآراء المتعارضة ولا تخفِ الخلاف",
            "تحقق من المصادر قبل اعتمادها",
            "ادمج في تقرير موثق بالمصادر"
        ),
        listOf("كل رقم له مصدر وتاريخ", "الآراء المتعارضة مذكورة", "لا حقائق مخترعة", "المصادر حديثة وموثوقة"),
        listOf(
            Triple("صياغة أسئلة البحث", 2, "Turn the main task into 3-5 precise research questions, each answerable from sources. List only the questions."),
            Triple("أحدث المصادر والأخبار", 1, "Report the very latest news and updates about this topic, with dates. Cover only this part."),
            Triple("الأرقام والإحصائيات", 2, "Find the key numbers and statistics, with their source and date for each. Cover only this part."),
            Triple("الآراء المختلفة والمتعارضة", 3, "Present the different and opposing viewpoints fairly, with the argument behind each. Cover only this part."),
            Triple("السياق والتاريخ", 0, "Explain the background and history that led to the current situation. Cover only this part."),
            Triple("التحقق من المصادر", 6, "Verify the claims rigorously: check consistency, spot weak or outdated sources, and state confidence. Cover only this part."),
            Triple("الملفات والمصادر الطويلة", 7, "Extract the key passages from long sources and organise them with references. Cover only this part."),
            Triple("الخلاصة الموثقة بالمصادر", 4, "Write a short conclusion where every fact carries its source. Cover only this part.")
        )
    ),
    HubSkill(
        "code-review", "مراجعة كود", "🧑‍💻",
        "مراجعة مهنية للكود: منطق، أمان، أداء، ثم خطة إصلاح مرتبة حسب الخطورة.",
        "عندما تريد مراجعة كود قبل نشره، أو فهم لماذا يفشل كود موجود.",
        listOf(
            "افهم ما يجب أن يفعله الكود أولاً",
            "راجع المنطق ثم الأمان ثم الأداء",
            "اقترح إصلاحاً ملموساً لكل ملاحظة",
            "رتّب الإصلاحات حسب الخطورة"
        ),
        listOf("كل ملاحظة لها إصلاح مقترح", "الأخطاء الحرجة أولاً", "لا اقتراحات مبهمة بلا مثال"),
        listOf(
            Triple("فهم المتطلبات", 3, "Analyse the requirements and design: what the code should do, components and data flow. No code yet."),
            Triple("مراجعة المنطق والأخطاء", 6, "Review the logic critically: find bugs, edge cases and wrong assumptions, with fixes."),
            Triple("مراجعة الأمان", 6, "Audit security: injection, leaked secrets, unsafe permissions and data exposure, with fixes."),
            Triple("الأداء والكفاءة", 0, "Find performance problems: slow loops, wasted work, memory leaks, with concrete improvements."),
            Triple("المكتبات والممارسات الحديثة", 2, "List the best libraries and latest best practices for this code, with pros and cons."),
            Triple("أحدث الأخطاء الشائعة", 1, "List the common pitfalls developers hit with this kind of code and how to avoid them."),
            Triple("شرح مبسط للكود", 4, "Explain the code simply, step by step, as if teaching a beginner."),
            Triple("خطة إصلاح مرتبة", 7, "Turn all findings into a prioritised fix plan: critical first, then improvements, with tests to verify.")
        )
    ),
    HubSkill(
        "comparison", "مقارنة منتجات", "⚖️",
        "مقارنة عادلة بين خيارات: مواصفات، أسعار، آراء مستخدمين، ثم توصية واحدة واضحة.",
        "عندما تتردد بين منتجين أو خدمتين أو أكثر وتريد قرار شراء.",
        listOf(
            "اجمع المواصفات الأساسية لكل خيار",
            "قارن السعر مقابل القيمة فعلاً",
            "اقرأ مراجعات وآراء مستخدمين حديثة",
            "تحقق من ادعاءات التسويق",
            "أنهِ بتوصية واحدة واضحة"
        ),
        listOf("كل خيار له مزايا وعيوب", "الأسعار بتاريخها", "توصية واحدة لا تردد"),
        listOf(
            Triple("جمع المواصفات الأساسية", 2, "Gather the key specifications of each option, organised in a table."),
            Triple("مقارنة الأسعار والقيمة", 0, "Compare prices and value for money: what you get per price, hidden costs, and total cost."),
            Triple("أحدث المراجعات وآراء المستخدمين", 1, "Summarise the latest reviews and real user opinions, with dates."),
            Triple("المزايا والعيوب", 3, "Analyse pros and cons of each option honestly, including hidden weaknesses."),
            Triple("أي خيار لأي شخص", 4, "Recommend which option fits which kind of user, in one short paragraph each."),
            Triple("التحقق من الادعاءات", 6, "Verify marketing claims against reviews and specs; flag exaggerations."),
            Triple("البدائل الأرخص", 7, "Find cheaper alternatives that cover the same needs, with trade-offs."),
            Triple("التوصية النهائية", 3, "Give one clear final recommendation with the reason, and when to choose otherwise.")
        )
    ),
    HubSkill(
        "business-plan", "خطة عمل", "📈",
        "خطة عمل كاملة لمشروع: سوق، نموذج إيراد، تكاليف، مخاطر، وخطة تنفيذ.",
        "عندما تفكر بمشروع صغير أو خدمة جديدة وتريد خطة قبل أن تبدأ.",
        listOf(
            "حلّل السوق والفرصة أولاً",
            "حدّد نموذج الإيراد بوضوح",
            "احسب التكاليف والميزانية",
            "سمِّ المخاطر وكيف تتجنبها",
            "أنهِ بخطة تنفيذ خطوة بخطوة"
        ),
        listOf("الأرقام واقعية لا متفائلة", "المخاطر مذكورة بصراحة", "الخطة قابلة للتنفيذ فوراً"),
        listOf(
            Triple("تحليل السوق والفرصة", 2, "Analyse the market and the opportunity: size, demand, trends and gaps. Cover only this part."),
            Triple("نموذج العمل والإيراد", 0, "Define the business model: what you sell, to whom, at what price, and how money flows."),
            Triple("خطة التسويق", 1, "Plan marketing: channels, first customers, and the latest tactics that work now."),
            Triple("التكاليف والميزانية", 3, "Estimate costs carefully: startup costs, monthly costs, and break-even point."),
            Triple("المخاطر والتحديات", 6, "List the real risks and challenges, verify each one, and state how to handle it."),
            Triple("خطة التنفيذ خطوة بخطوة", 0, "Turn everything into a concrete step-by-step execution plan with order and priorities."),
            Triple("البدائل والسيناريوهات", 7, "Lay out alternatives and scenarios: best case, worst case and most likely."),
            Triple("الملخص التنفيذي", 4, "Write a short executive summary a busy person can read in one minute.")
        )
    ),
    HubSkill(
        "article", "كتابة مقال", "✍️",
        "مقال مكتمل: مسودة منظمة، أسلوب محسّن، حقائق مدققة، وأمثلة حديثة.",
        "عندما تريد مقالاً أو منشوراً أو نصاً طويلاً جاهزاً للنشر.",
        listOf(
            "اكتب المسودة بهيكل واضح أولاً",
            "حسّن الأسلوب والصياغة",
            "دقّق الحقائق والأرقام",
            "أضف أمثلة وقصصاً حديثة",
            "اختم بمراجعة نهائية"
        ),
        listOf("الهيكل واضح من العناوين", "لا أخطاء لغوية", "الأمثلة حديثة وحقيقية"),
        listOf(
            Triple("الهيكل والمسودة الرئيسية", 3, "Write the main draft with a clear structure: introduction, body sections and conclusion. Cover only this part."),
            Triple("تحسين الأسلوب والصياغة", 0, "Rewrite and polish the style: make it vivid, fluent and engaging, keeping the same meaning. Cover only this part."),
            Triple("تدقيق الحقائق والأرقام", 2, "Check the facts and figures carefully, correct any error, and flag anything uncertain. Cover only this part."),
            Triple("أمثلة وقصص حديثة", 1, "Add fresh, recent real examples and short stories that support the text. Cover only this part."),
            Triple("نسخة مختصرة للنشر", 4, "Produce a short punchy version suitable for posting, keeping the key points. Cover only this part."),
            Triple("المراجعة النهائية والتدقيق", 3, "Do a final review: fix language, grammar and flow, and list what you changed. Cover only this part."),
            Triple("الصياغة الإبداعية البديلة", 6, "Write a bold creative alternative version with a different voice and structure. Cover only this part."),
            Triple("النسخة الطويلة المفصلة", 7, "Write the full long detailed version, expanding every point with examples. Cover only this part.")
        )
    ),
    HubSkill(
        "data-analysis", "تحليل بيانات", "📊",
        "تحليل أرقام: اتجاهات، مقارنات، أسباب جذرية، ثم توصيات عملية.",
        "عندما تملك أرقاماً (مبيعات، زيارات، نتائج) وتريد فهم ما تعنيه.",
        listOf(
            "اجمع الأرقام الأساسية ونظّمها",
            "ابحث عن الاتجاهات والأنماط",
            "قارن مع المنافسين والفترات السابقة",
            "ابحث عن الأسباب الجذرية",
            "أنهِ بتوصيات عملية مرتبة"
        ),
        listOf("كل استنتاج له رقم يدعمه", "السبب الجذري لا العرض فقط", "التوصيات قابلة للتنفيذ"),
        listOf(
            Triple("جمع الأرقام الأساسية", 2, "Gather the essential figures about this topic, organised with headings. Cover only this part."),
            Triple("الاتجاهات والأنماط", 3, "Analyse trends and patterns: what is rising, falling, and why. Cover only this part."),
            Triple("المقارنة مع المنافسين", 1, "Compare with competitors and current trends around this topic. Cover only this part."),
            Triple("الأسباب الجذرية", 6, "Find the root causes behind the numbers: verify every conclusion and state confidence. Cover only this part."),
            Triple("التوصيات العملية", 0, "Propose practical recommendations, ranked by impact and ease. Cover only this part."),
            Triple("الملخص التنفيذي", 4, "Write a short executive summary a busy person can read in one minute. Cover only this part."),
            Triple("السيناريوهات المستقبلية", 7, "Lay out future scenarios: best case, worst case and most likely, with early warning signs. Cover only this part."),
            Triple("خطة عمل من النتائج", 0, "Turn everything into a concrete action plan with steps, order and priorities. Cover only this part.")
        )
    ),
    HubSkill(
        "trip-plan", "تخطيط رحلة", "✈️",
        "رحلة منظمة: وجهة ووقت، برنامج أيام، ميزانية، وقائمة تحضير نهائية.",
        "عندما تخطط لسفر أو رحلة عائلية وتريد برنامجاً وميزانية واضحين.",
        listOf(
            "اختر الوجهة وأفضل وقت لها",
            "ضع برنامجاً يوماً بيوم",
            "احسب الميزانية كاملة",
            "تحقق من التفاصيل (تأشيرة، طقس، مواصلات)",
            "أنهِ بقائمة تحضير"
        ),
        listOf("الميزانية تشمل كل شيء", "البرنامج واقعي لا مزدحم", "تفاصيل السفر مذكورة"),
        listOf(
            Triple("الوجهة وأفضل وقت", 2, "Research the destination and the best time to visit it, with reasons. Cover only this part."),
            Triple("برنامج الأيام", 0, "Build a day-by-day itinerary: what to see and do each day, in a realistic order."),
            Triple("الميزانية والتكاليف", 3, "Estimate the full budget: flights, stay, food, transport and activities."),
            Triple("أحدث النصائح والتحديثات", 1, "Report the latest travel tips and updates for this destination. Cover only this part."),
            Triple("أماكن الإقامة والتنقل", 7, "Recommend where to stay and how to move around, with alternatives and prices."),
            Triple("نصائح مبسطة للعائلة", 4, "Give simple family-friendly advice: kids, food, rest and safety. Cover only this part."),
            Triple("التحقق من التفاصيل", 6, "Verify the practical details: visa, weather, opening hours and transport, and flag anything uncertain."),
            Triple("قائمة التحضير النهائية", 0, "Produce a final preparation checklist: documents, packing and bookings, in order.")
        )
    ),
    HubSkill(
        "feasibility", "دراسة جدوى", "💼",
        "جدوى فكرة قبل صرف المال: سوق، تكاليف، إيراد، مخاطر، وقرار واضح.",
        "عندما تفكر باستثمار أو مشروع وتريد جواباً: هل يستحق أم لا؟",
        listOf(
            "قِس حجم السوق والطلب الحقيقي",
            "احسب التكاليف كاملة",
            "قدّر الإيرادات بواقعية",
            "سمِّ المخاطر والمتطلبات القانونية",
            "أنهِ بقرار واضح: نعم/لا/بشروط"
        ),
        listOf("الأرقام من مصادر لا من التخمين", "القرار واضح في النهاية", "المخاطر مذكورة بصراحة"),
        listOf(
            Triple("حجم السوق والطلب", 2, "Estimate the market size and real demand for this idea, with figures. Cover only this part."),
            Triple("التكاليف التأسيسية", 3, "Estimate the startup and running costs carefully, with a breakdown."),
            Triple("الإيرادات المتوقعة", 0, "Estimate expected revenue realistically: price, volume and time to first income."),
            Triple("المنافسون", 1, "Summarise the competitors and what they do better or worse. Cover only this part."),
            Triple("المخاطر", 6, "List the real risks, verify each one, and state how likely and how serious it is."),
            Triple("المتطلبات القانونية", 7, "List the legal and practical requirements: licences, registration and rules."),
            Triple("البدائل", 4, "Suggest simpler or cheaper alternatives that reach a similar goal."),
            Triple("القرار النهائي", 3, "Give one clear verdict: go, no-go, or go with conditions — with the reasons.")
        )
    ),
    HubSkill(
        "troubleshoot", "حل مشكلة تقنية", "🔧",
        "تشخيص وإصلاح: أعراض، أسباب، خطوات مرتبة، ووقاية من التكرار.",
        "عندما يتعطل شيء (تطبيق، هاتف، موقع) وتريد إصلاحه خطوة بخطوة.",
        listOf(
            "صِف الأعراض بدقة أولاً",
            "رتّب الأسباب المحتملة من الأرجح للأبعد",
            "جرّب الإصلاحات بالترتيب الآمن",
            "تحقق أن المشكلة اختفت فعلاً",
            "سجّل كيف تمنع تكرارها"
        ),
        listOf("الإصلاحات مرتبة من الآمن للأعمق", "كل خطوة قابلة للتنفيذ", "الوقاية مذكورة"),
        listOf(
            Triple("تشخيص الأعراض", 6, "Analyse the symptoms precisely: what happens, when, and what changed before it. Cover only this part."),
            Triple("الأسباب المحتملة", 3, "List the possible causes, ranked from most to least likely, with reasons."),
            Triple("أحدث الحلول المعروفة", 1, "Report the latest known solutions for this problem from recent sources. Cover only this part."),
            Triple("خطوات الإصلاح مرتبة", 0, "Give ordered fix steps, from the safest and simplest to the deepest, with what to check after each."),
            Triple("شرح مبسط للمشكلة", 4, "Explain the problem simply, step by step, as if teaching a beginner."),
            Triple("الوقاية مستقبلاً", 2, "Explain how to prevent this problem from happening again. Cover only this part."),
            Triple("البدائل إن فشل الإصلاح", 7, "Give alternatives if the main fix fails: workarounds and other approaches."),
            Triple("الخلاصة والإجراء الفوري", 3, "Give a short summary and the single first action to take right now.")
        )
    ),
    HubSkill(
        "learn-topic", "تعلم موضوع جديد", "🎓",
        "خطة تعلم: خريطة الموضوع، شرح مبسط، تمارين، مصادر، وجدول أسبوعي.",
        "عندما تريد تعلم موضوع من الصفر بخطة واضحة لا بعشوائية.",
        listOf(
            "ارسم خريطة الموضوع كاملة أولاً",
            "ابدأ بالمفاهيم الأساسية قبل التفاصيل",
            "تعلّم بمثال وتمرين لا بحفظ",
            "تابع المصادر الموثوقة فقط",
            "أنهِ بجدول أسبوعي"
        ),
        listOf("الخطة تبدأ من الصفر", "كل مفهوم له مثال", "المصادر مذكورة"),
        listOf(
            Triple("الخريطة الكاملة للموضوع", 2, "Map the whole topic: main areas, how they connect, and what to learn first. Cover only this part."),
            Triple("شرح مبسط للمبتدئين", 4, "Explain it simply for a complete beginner, with a short everyday example. Cover only this part."),
            Triple("المفاهيم الأساسية بعمق", 3, "Explain the core concepts in depth, with causes and connections. Cover only this part."),
            Triple("أمثلة وتمارين", 0, "Give concrete examples and small exercises to practise each concept."),
            Triple("أحدث التطورات", 1, "Report the latest developments in this topic. Cover only this part."),
            Triple("الأخطاء الشائعة للمتعلمين", 6, "List the common mistakes learners make with this topic and how to avoid them."),
            Triple("مصادر للمتابعة", 7, "List the best sources to continue learning: books, courses and references."),
            Triple("خطة تعلم أسبوعية", 0, "Turn everything into a week-by-week learning plan with goals and exercises.")
        )
    )
)

fun splitTaskFromSkill(skill: HubSkill, mainTask: String): List<SubTask> {
    return skill.roles.map { (role, model, instruction) ->
        SubTask(
            role = role,
            modelIndex = model,
            instruction = instruction,
            prompt = "$instruction\n\nMain task: $mainTask\n\nYour part only: $role.\nAnswer in Arabic, with clear headings."
        )
    }
}

// v1.10 — جولة التحقق العدائية (منهج ECC: تحقق يحاول دحض التقرير
// قبل اعتماده، ويعلّم كل ادعاء: مؤكد / متنازع عليه / غير مؤكد).
fun verificationPrompt(mainTask: String, report: String): String = buildString {
    append("You are an adversarial verifier, not a fan of the report. Main task: $mainTask\n\n")
    append("Report to verify:\n$report\n\n")
    append("Re-read the report and check every key claim against the subtask answers inside it. Reply in Arabic with: ")
    append("1) a list of the key claims, each labelled ✅ مؤكدة (supported) or ⚠️ متنازع عليها (contradicted by another part) or ❓ غير مؤكدة (no evidence inside the report); ")
    append("2) any invented fact you can spot; ")
    append("3) one final verdict line: الحكم: موثوق or الحكم: يحتاج مراجعة. Be strict and brief.")
}

// ===== v1.5 — النموذج القائد =====
// القائد نموذج (عبر API الرسمي) يخطط التقسيم بنفسه بدل القوالب
// الثابتة: يستلم المهمة الرئيسية ويعيد 8 أسطر بصيغة صارمة
// "عنوان عربي قصير | ModelName | تعليمات إنجليزية مفصلة".
// التطبيق يحلل الأسطر إلى مهام فرعية، وإن تعذّر فهمها (أقل من
// سطرين صالحين) يعود إلى التقسيم المحلي splitTask.
fun conductorPlanPrompt(mainTask: String, type: String, skill: HubSkill? = null): String =
    "You are the lead coordinator of a team of AI models: ChatGPT, Grok, Gemini, Claude, DeepSeek and Qwen.\n" +
    "Main task: " + mainTask + "\nTask type: " + type + "\n" +
    (if (skill != null) "Follow this skill recipe: " + skill.name + ". Steps: " + skill.steps.joinToString("; ") + ". Checklist to satisfy: " + skill.checklist.joinToString("; ") + ".\n" else "") +
    "Split this task into exactly 8 subtasks, one per line, and assign each to the model best suited for it (use each model's strengths; you may reuse a model).\n" +
    "Reply with ONLY the 8 lines, no introduction, no markdown, no bold markers, no code fences.\n" +
    "Each line must have exactly this format:\n" +
    "Short Arabic role title | ModelName | Detailed English instruction for that subtask\n" +
    "Each instruction must end with: Answer in Arabic, with clear headings."

fun parseConductorPlan(text: String, mainTask: String): List<SubTask> {
    val models = mapOf("chatgpt" to 0, "gpt" to 0, "grok" to 1, "gemini" to 2, "claude" to 3, "deepseek" to 6, "qwen" to 7)
    val out = mutableListOf<SubTask>()
    for (raw in text.lines()) {
        var line = raw.trim()
        if (line.startsWith("```")) continue
        line = line.replace(Regex("^\\s*\\d+[.)\\-]\\s*"), "")
        val parts = line.split("|").map { it.trim() }
        if (parts.size < 3) continue
        val role = parts[0].trim().trimStart('#', '*', ' ').replace("**", "").trim()
        val modelKey = parts[1].lowercase()
        val modelIndex = models.entries.firstOrNull { (k, _) -> modelKey.contains(k) }?.value ?: continue
        val instruction = parts.subList(2, parts.size).joinToString(" | ").trim()
        if (role.isBlank() || instruction.isBlank()) continue
        out.add(
            SubTask(
                role = role,
                modelIndex = modelIndex,
                instruction = instruction,
                prompt = "$instruction\n\nMain task: $mainTask\n\nYour part only: $role.\nAnswer in Arabic, with clear headings."
            )
        )
        if (out.size >= 8) break
    }
    return out
}

// ===== الطريقة الشرعية للأتمتة: الـ API الرسمي =====
// الحقن في صفحات الويب (WebView.evaluateJavascript لملء صندوق المحادثة
// والضغط على زر الإرسال) موجود تقنياً، لكنه ليس شرعياً: شروط ChatGPT
// وClaude وGrok تمنع الوصول الآلي لمواقعها إلا عبر API الرسمي، والحقن
// يتكسر مع كل تغيير في الصفحة، وتكشفه فحوصات CAPTCHA، وقد يُحظر الحساب.
// لذلك لا يوجد حقن في هذا التطبيق أبداً. الطريقة الشرعية الوحيدة
// للأتمتة الكاملة هي API الرسمي بمفتاحك أنت — وهذا ما يفعله الكود أدناه.
// المفاتيح تُحفظ في التطبيق فقط على الهاتف، ولا تُرسل إلا إلى API
// الشركة صاحبة المفتاح نفسها.
fun prefs(context: Context) = context.getSharedPreferences("aihub_keys", Context.MODE_PRIVATE)
fun getKey(context: Context, name: String): String = prefs(context).getString(name, "").orEmpty()
// v1.6 — ترحيل أسماء نماذج تقاعدت عند أصحابها: الاسم المحفوظ
// القديم يُستبدل تلقائياً بالبديل الحالي، فلا يعود 404.
// v1.8.1: كلود سونيت 4.5 يتقاعد من API أنثروبيك في 30 تشرين الثاني 2026.
fun migratedModel(saved: String): String = when (saved.trim()) {
    "grok-4" -> "grok-4.3"
    "gemini-2.5-flash" -> "gemini-3.5-flash-lite"
    "gemini-2.5-pro" -> "gemini-3.8-flash"
    "claude-sonnet-4-5-20250929", "claude-sonnet-4-5" -> "claude-sonnet-5-5"
    else -> saved
}
fun getModel(context: Context, provider: String, default: String): String {
    val v = prefs(context).getString("model_$provider", "").orEmpty()
    return migratedModel(v).ifBlank { default }
}
fun providerFor(modelIndex: Int): String? = when (modelIndex) {
    0 -> "openai"
    1 -> "xai"
    2 -> "gemini"
    3 -> "anthropic"
    6 -> "deepseek"
    7 -> "qwen"
    else -> null // Meta AI وAntigravity: بلا API محادثة رسمي — يدوي فقط
}

// v1.9 — الوضع الاقتصادي: أرخص مزوّد صيني لديه مفتاح محفوظ، بالترتيب
// (Qwen Flash الأرخص، ثم Zhipu Flash، ثم DeepSeek Flash، ثم MiniMax Flash)
fun cheapProvider(context: Context): String? =
    listOf("qwen", "zhipu", "deepseek", "minimax").firstOrNull { getKey(context, "key_$it").isNotBlank() }

// ===== v1.10 — سقف الميزانية اليومي + التوجيه الذكي (منهج ECC) =====
// السقف بالرموز في اليوم (0 = بلا حد)، ويُحسب من استهلاك اليوم فقط.
fun todayStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun dailyBudget(context: Context): Long = prefs(context).getLong("budget_tokens_daily", 0L)

fun todayTokens(context: Context): Long {
    val p = prefs(context)
    val today = todayStr()
    if (p.getString("budget_date", "") != today) {
        p.edit().putString("budget_date", today).putLong("tokens_today", 0L).apply()
        return 0L
    }
    return p.getLong("tokens_today", 0L)
}

fun addTodayTokens(context: Context, n: Long) {
    if (n <= 0) return
    val p = prefs(context)
    val today = todayStr()
    if (p.getString("budget_date", "") != today) {
        p.edit().putString("budget_date", today).putLong("tokens_today", n).apply()
    } else {
        p.edit().putLong("tokens_today", p.getLong("tokens_today", 0L) + n).apply()
    }
}

// التوجيه: اقتصادي أولاً، ثم ذكي (المهمة القصيرة < 400 حرف تذهب
// لأرخص نموذج لديه مفتاح)، ثم النموذج الأصلي للدور.
fun routeProvider(context: Context, task: SubTask, economyMode: Boolean, smartMode: Boolean): String? {
    val assigned = providerFor(task.modelIndex)
    if (economyMode) return cheapProvider(context) ?: assigned
    if (smartMode && task.prompt.length < 400) return cheapProvider(context) ?: assigned
    return assigned
}

fun defaultModel(provider: String): String = when (provider) {
    "openai" -> "gpt-4o-mini"
    "xai" -> "grok-4.3"
    "gemini" -> "gemini-3.5-flash-lite"
    "anthropic" -> "claude-sonnet-5-5"
    "deepseek" -> "deepseek-flash"
    "qwen" -> "qwen3.7-flash"
    "kimi" -> "kimi-k3.1-pro"
    "zhipu" -> "glm-5.3-flash"
    "minimax" -> "minimax-m3.1-flash"
    else -> ""
}

suspend fun callApi(context: Context, provider: String, apiKey: String, model: String, prompt: String): String = withContext(Dispatchers.IO) {
    // v1.10 — سقف الميزانية اليومي: إن بُلغ، لا يُرسل شيء حتى الغد.
    val capNow = dailyBudget(context)
    if (capNow > 0 && todayTokens(context) >= capNow) return@withContext "خطأ: بلغت سقف الميزانية اليومي ($capNow رمز) — زد السقف من شاشة المفاتيح أو انتظر الغد."
    try {
        val urlStr: String
        val headers: Map<String, String>
        val body: String
        when (provider) {
            "anthropic" -> {
                urlStr = "https://api.anthropic.com/v1/messages"
                headers = mapOf("x-api-key" to apiKey, "anthropic-version" to "2023-06-01")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            "gemini" -> {
                urlStr = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
                headers = emptyMap()
                body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))).toString()
            }
            "xai" -> {
                urlStr = "https://api.x.ai/v1/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            // v1.9 — المزوّدون الصينيون: كلها متوافقة مع OpenAI
            // (نفس /v1/chat/completions ونفس شكل الطلب والرد)
            "deepseek" -> {
                urlStr = "https://api.deepseek.com/v1/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            "qwen" -> {
                urlStr = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            "kimi" -> {
                urlStr = "https://api.moonshot.ai/v1/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            "zhipu" -> {
                urlStr = "https://api.z.ai/api/paas/v4/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            "minimax" -> {
                urlStr = "https://api.minimax.io/v1/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
            else -> { // openai
                urlStr = "https://api.openai.com/v1/chat/completions"
                headers = mapOf("Authorization" to "Bearer $apiKey")
                body = JSONObject().put("model", model).put("max_tokens", 2000)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt))).toString()
            }
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            doOutput = true
            connectTimeout = 60000
            readTimeout = 120000
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
        if (code !in 200..299) return@withContext "خطأ API ($code): ${text.take(300)}"
        val json = JSONObject(text)
        // v1.8 — تسجيل الاستهلاك: كل مزوّد يردّ عدد الرموز المستعملة في ردّه
        try {
            val totalTokens = when (provider) {
                "anthropic" -> json.optJSONObject("usage")?.let { it.optInt("input_tokens", 0) + it.optInt("output_tokens", 0) } ?: 0
                "gemini" -> json.optJSONObject("usageMetadata")?.optInt("totalTokenCount", 0) ?: 0
                else -> json.optJSONObject("usage")?.optInt("total_tokens", 0) ?: 0
            }
            if (totalTokens > 0) {
                val p = context.getSharedPreferences("aihub_keys", Context.MODE_PRIVATE)
                p.edit().putLong("tokens_$provider", p.getLong("tokens_$provider", 0L) + totalTokens).apply()
                addTodayTokens(context, totalTokens.toLong())
            }
        } catch (e: Exception) { /* الاستهلاك معلومة إضافية — لا يوقف الإرسال */ }
        when (provider) {
            "anthropic" -> json.getJSONArray("content").getJSONObject(0).getString("text")
            "gemini" -> json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            else -> json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    } catch (e: Exception) {
        "خطأ في الاتصال: ${e.message}"
    }
}

// ===== v1.10 — إعادة محاولة ضيقة (منهج ECC) =====
// إعادة واحدة فقط، وللأخطاء العابرة فقط (انقطاع أو 5xx أو 429).
// أخطاء المفتاح والنموذج (400/401) لا تُعاد — فهي لن تنجح.
suspend fun callApiWithRetry(context: Context, provider: String, apiKey: String, model: String, prompt: String): String {
    val first = callApi(context, provider, apiKey, model, prompt)
    val transient = first.startsWith("خطأ في الاتصال") || first.contains("(500)") || first.contains("(502)") || first.contains("(503)") || first.contains("(429)")
    if (!transient) return first
    delay(1000)
    return callApi(context, provider, apiKey, model, prompt)
}

// ===== v1.10 — سجل التقارير (ذاكرة موحدة على طريقة ECC) =====
// كل تقرير مدمج يُحفظ تلقائياً (آخر 20) مع مهمته وتاريخه.
data class SavedReport(val id: Long, val date: String, val task: String, val type: String, val report: String)

fun loadReportHistory(context: Context): List<SavedReport> {
    val out = mutableListOf<SavedReport>()
    try {
        val arr = JSONArray(prefs(context).getString("reports_history", "[]").orEmpty())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(SavedReport(o.optLong("id", 0L), o.optString("date", ""), o.optString("task", ""), o.optString("type", ""), o.optString("report", "")))
        }
    } catch (e: Exception) { }
    return out.sortedByDescending { it.id }
}

fun saveReportToHistory(context: Context, task: String, type: String, report: String) {
    if (report.isBlank() || report.startsWith("⏳")) return
    try {
        val arr = JSONArray(prefs(context).getString("reports_history", "[]").orEmpty())
        val now = System.currentTimeMillis()
        val o = JSONObject().put("id", now).put("date", todayStr()).put("task", task).put("type", type).put("report", report)
        val fresh = JSONArray().put(o)
        for (i in 0 until minOf(arr.length(), 19)) fresh.put(arr.getJSONObject(i))
        prefs(context).edit().putString("reports_history", fresh.toString()).apply()
    } catch (e: Exception) { }
}

fun deleteReportFromHistory(context: Context, id: Long) {
    try {
        val arr = JSONArray(prefs(context).getString("reports_history", "[]").orEmpty())
        val fresh = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optLong("id", 0L) != id) fresh.put(o)
        }
        prefs(context).edit().putString("reports_history", fresh.toString()).apply()
    } catch (e: Exception) { }
}

fun clearReportHistory(context: Context) {
    prefs(context).edit().putString("reports_history", "[]").apply()
}

// ===== v1.10 — الطرفية المصغّرة =====
// أوامر فحص وقراءة فقط، بصلاحيات التطبيق وفي مساحته — بلا root
// وبلا apt أو git أو npm. المخرجات تُقرأ في خيط منفصل أثناء
// الانتظار، وإلا امتلأ الأنبوب وتجمدت العملية (درس كلاسيكي).
fun termBlocked(cmd: String): Boolean {
    val lower = cmd.trim().lowercase()
    if (lower == "su" || lower.startsWith("su ")) return true
    val banned = listOf("reboot", "shutdown", "rm -rf", "setprop", "mount ", "dd if=", "chmod 777", "> /system", " su ")
    return banned.any { lower.contains(it) }
}

fun runTermCommandSync(cmd: String): String {
    return try {
        val process = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
        val out = StringBuilder()
        val readerThread = Thread {
            try {
                process.inputStream.bufferedReader().forEachLine { out.appendLine(it) }
            } catch (e: Exception) { }
        }
        readerThread.start()
        val finished = process.waitFor(10, TimeUnit.SECONDS)
        readerThread.join(1000)
        if (!finished) {
            process.destroyForcibly()
            return "⏱ انتهت المهلة (10 ثوانٍ) — أُوقف الأمر.\n"
        }
        val text = out.toString().take(8000)
        (if (text.isBlank()) "(لا مخرجات)\n" else text + "\n") + "— رمز الخروج: " + process.exitValue() + "\n"
    } catch (e: Exception) {
        "❌ خطأ في التنفيذ: " + e.message + "\n"
    }
}

// v1.8 — النسخة الاحتياطية للمفاتيح: ملف JSON تختار مكانه بنفسك من
// منتقي ملفات النظام، ومفاتيحك فيه مشفّرة بكلمة سر تختارها
// (AES-256-GCM، والمفتاح مشتق من كلمة السر بـ PBKDF2-HMAC-SHA256
// بـ 600 ألف تكرار + ملح عشوائي). بلا كلمة سر يخرج الملف نصاً
// صريحاً — فقط بعد تأكيد صريح منك. إن نسيت كلمة السر لا يمكن
// استرجاع المفاتيح من النسخة أبداً — ولا حتى من التطبيق.
fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
fun unb64(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)

fun deriveBackupKey(password: String, salt: ByteArray): SecretKeySpec {
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    val spec = PBEKeySpec(password.toCharArray(), salt, 600_000, 256)
    return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
}

fun encryptBackupJson(plainJson: String, password: String): JSONObject {
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, deriveBackupKey(password, salt), GCMParameterSpec(128, iv))
    val ct = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
    return JSONObject().put("salt", b64(salt)).put("iv", b64(iv)).put("ciphertext", b64(ct))
}

fun decryptBackupJson(envelope: JSONObject, password: String): String {
    val salt = unb64(envelope.getString("salt"))
    val iv = unb64(envelope.getString("iv"))
    val ct = unb64(envelope.getString("ciphertext"))
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, deriveBackupKey(password, salt), GCMParameterSpec(128, iv))
    return String(cipher.doFinal(ct), Charsets.UTF_8)
}

fun backupInnerJson(context: Context): JSONObject {
    val inner = JSONObject()
    listOf("openai", "xai", "gemini", "anthropic", "deepseek", "qwen", "kimi", "zhipu", "minimax").forEach { p ->
        inner.put("key_$p", getKey(context, "key_$p"))
        inner.put("model_$p", getModel(context, p, defaultModel(p)))
    }
    return inner
}

fun buildBackupEnvelope(context: Context, password: String): JSONObject {
    val env = JSONObject()
        .put("formatVersion", 1)
        .put("app", "AI Hub")
        .put("exportedAt", System.currentTimeMillis())
    if (password.isNotBlank()) {
        val enc = encryptBackupJson(backupInnerJson(context).toString(), password)
        env.put("encrypted", true)
            .put("salt", enc.getString("salt"))
            .put("iv", enc.getString("iv"))
            .put("ciphertext", enc.getString("ciphertext"))
    } else {
        env.put("encrypted", false).put("data", backupInnerJson(context))
    }
    return env
}

// v1.7 — التحقق من صيغة المفتاح قبل الحفظ: كل شركة لها بداية مفتاح
// ثابتة، والخطأ الشائع هو لصق مفتاح شركة في حقل شركة أخرى
// (مثال: مفتاح Gemini الجديد من AI Studio يبدأ بـ AQ.،
// فإذا لُصق في حقل OpenAI يردّ OpenAI ‏401 Incorrect API key).
// لا نمنع الحفظ — فقد تظهر صيغ جديدة — لكن نحذّر بوضوح.
fun detectKeyOwner(key: String): String? {
    val k = key.trim()
    if (k.isEmpty()) return null
    if (k.startsWith("sk-ant-")) return "anthropic"
    if (k.startsWith("xai-")) return "xai"
    if (k.startsWith("AIza") || k.startsWith("AQ.")) return "gemini"
    if (k.startsWith("sk-")) return "openai"
    return null
}

fun providerArabicName(provider: String): String = when (provider) {
    "openai" -> "OpenAI"
    "xai" -> "Grok"
    "gemini" -> "Gemini"
    "anthropic" -> "Claude"
    "deepseek" -> "DeepSeek"
    "qwen" -> "Qwen"
    "kimi" -> "Kimi"
    "zhipu" -> "Zhipu"
    "minimax" -> "MiniMax"
    else -> provider
}

fun expectedKeyPrefix(provider: String): String = when (provider) {
    "openai" -> "sk-"
    "xai" -> "xai-"
    "gemini" -> "AIza أو AQ."
    "anthropic" -> "sk-ant-"
    "deepseek" -> "sk-"
    "qwen" -> "sk-"
    "kimi" -> "sk-"
    "zhipu" -> "مفتاح طويل فيه نقاط"
    "minimax" -> "مفتاح طويل (يبدأ بـ eyJ)"
    else -> ""
}

fun keyWarning(provider: String, key: String): String? {
    val k = key.trim()
    if (k.isEmpty()) return null
    val owner = detectKeyOwner(k)
    if (owner == provider) return null
    // v1.9 — مفاتيح sk- تعمل مع OpenAI وDeepSeek وQwen وKimi:
    // الصيغة واحدة، فلا تحذير بينها (لا يمكن تمييزها بالصيغة).
    if (owner == "openai" && provider in listOf("deepseek", "qwen", "kimi")) return null
    // v1.9 — مفاتيح Zhipu وMiniMax رموز طويلة فيها نقاط (JWT).
    if (provider in listOf("zhipu", "minimax") && k.contains(".") && k.length >= 20) return null
    if (owner != null) {
        return "⚠️ هذا مفتاح ${providerArabicName(owner)} — لصقته في حقل ${providerArabicName(provider)} بالخطأ. انقله إلى حقل ${providerArabicName(owner)}، وضع هنا مفتاح ${providerArabicName(provider)} (يبدأ بـ ${expectedKeyPrefix(provider)})."
    }
    return "⚠️ هذا المفتاح لا يبدو مفتاح ${providerArabicName(provider)} — المفتاح الصحيح يبدأ بـ ${expectedKeyPrefix(provider)}."
}

@Composable
fun KeyField(provider: String, title: String, where: String, key: String, onKey: (String) -> Unit, model: String, onModel: (String) -> Unit, tokensVersion: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("احصل على المفتاح من: $where", fontSize = 12.sp, color = Color(0xFF666666))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = key, onValueChange = onKey,
                label = { Text("المفتاح (API Key)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            val warning = keyWarning(provider, key)
            if (warning != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(warning, fontSize = 13.sp, color = Color(0xFFB00020), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = model, onValueChange = onModel,
                label = { Text("اسم النموذج") },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            // v1.8 — الاستهلاك الإجمالي (يُقرأ عند فتح الشاشة، ويُصفَّر من زر التصفير)
            val ctx = LocalContext.current
            val tokens = remember(tokensVersion) { prefs(ctx).getLong("tokens_$provider", 0L) }
            if (tokens > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("📊 الاستهلاك الإجمالي عبر API: $tokens رمز", fontSize = 12.sp, color = Color(0xFF555555))
            }
        }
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
    var screen by remember { mutableStateOf("home") } // home | split | browser | keys | history | terminal | skills
    var returnToSplit by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // ===== v1.3 — الصفحات المثبّتة =====
    // لكل نموذج WebView واحدة تُنشأ مرة واحدة عند أول زيارة، ثم تبقى
    // حيّة في الذاكرة: التبديل بين التبويبات لا يعيد تحميلها، والرجوع
    // إلى الرئيسية والعودة لا يعيد تحميلها، وتسجيل الدخول يبقى فيها.
    // التخزين المؤقت مفعّل (LOAD_CACHE_ELSE_NETWORK + DOM storage)
    // فالملفات الثابتة للصفحة تُقرأ من الجهاز لا من الإنترنت.
    // حدّ صادق: هذا يثبّت الواجهة والجلسة فقط — إرسال أي مهمة واستقبال
    // إجابتها يحتاجان إنترنت دائماً، لأن الإجابة تُحسب على خوادم الشركة.
    val webViewPool = remember { mutableMapOf<Int, WebView>() }
    val pinnedTabs = remember { mutableStateListOf<Int>() }
    val loadedTabs = remember { mutableStateMapOf<Int, Boolean>() }
    // v1.9.1 — حالة تحميل الصفحة الحالية: مؤشر تحميل + رسالة خطأ
    // مرئية بدل الشاشة البيضاء الصامتة عند فشل التحميل.
    var pageError by remember { mutableStateOf<String?>(null) }
    var pageLoading by remember { mutableStateOf(false) }

    fun getPinnedWebView(ctx: Context, index: Int): WebView =
        webViewPool.getOrPut(index) {
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                // v1.9.1 — LOAD_DEFAULT بدل LOAD_CACHE_ELSE_NETWORK:
                // الوضع القديم كان يقدّم نسخة مخزّنة قديمة من صفحة
                // تسجيل الدخول بعد إتمام الدخول، فتبقى الصفحة بيضاء.
                // الوضع العادي يحترم رؤوس التخزين: الملفات الثابتة
                // تُقرأ من الجهاز، وصفحة الدخول تُجلب طازجة دائماً.
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                // ملاحظة: setAppCacheEnabled/setAppCachePath أُزيلتا من
                // WebSettings في compileSdk الحديث، فلا تُستعملان —
                // وضع التخزين أعلاه + DOM storage هما البديل الحديث.
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                        pageLoading = true
                        pageError = null
                    }
                    override fun onPageFinished(view: WebView, url: String?) {
                        pageLoading = false
                        loadedTabs[index] = true
                    }
                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) {
                            pageLoading = false
                            pageError = "تعذّر تحميل الصفحة: ${error.description}"
                        }
                    }
                    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: android.webkit.WebResourceResponse) {
                        if (request.isForMainFrame && errorResponse.statusCode >= 400) {
                            pageLoading = false
                            pageError = "خطأ من الموقع (HTTP ${errorResponse.statusCode})"
                        }
                    }
                }
                webChromeClient = WebChromeClient()
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                loadUrl(services[index].url)
            }
        }

    fun ensureTab(index: Int) {
        if (index !in pinnedTabs) pinnedTabs.add(index)
    }
    val scope = rememberCoroutineScope()
    val sending = remember { mutableStateListOf<Int>() }
    var sendingAll by remember { mutableStateOf(false) }
    // v1.9 — الوضع الاقتصادي: الإرسال التلقائي يذهب لأرخص نموذج صيني لديه مفتاح
    var economyMode by remember { mutableStateOf(false) }

    // v1.10 — التوجيه الذكي + المهارة المختارة + جولة التحقق
    var smartMode by remember { mutableStateOf(false) }
    var selectedSkill by remember { mutableStateOf<HubSkill?>(null) }
    var verificationResult by remember { mutableStateOf("") }
    var verifying by remember { mutableStateOf(false) }
    // v1.10 — سجل التقارير
    var historyList by remember { mutableStateOf(loadReportHistory(context)) }
    var historyDetail by remember { mutableStateOf<SavedReport?>(null) }
    // v1.10 — سقف الميزانية اليومي (نص الحقل في شاشة المفاتيح)
    var budgetCapText by remember { mutableStateOf(prefs(context).getLong("budget_tokens_daily", 0L).let { if (it > 0) it.toString() else "" }) }
    // v1.10 — الطرفية المصغّرة
    var termOutput by remember { mutableStateOf("💻 طرفية AI Hub — أوامر فحص وقراءة داخل التطبيق.\nاكتب أمراً بالأسفل أو اضغط زراً جاهزاً.\n") }
    var termInput by remember { mutableStateOf("") }
    var termRunning by remember { mutableStateOf(false) }

    // مفاتيح API (تُقرأ مرة عند فتح التطبيق، وتُحفظ من شاشة المفاتيح)
    var keyOpenAi by remember { mutableStateOf(getKey(context, "key_openai")) }
    var keyXai by remember { mutableStateOf(getKey(context, "key_xai")) }
    var keyGemini by remember { mutableStateOf(getKey(context, "key_gemini")) }
    var keyAnthropic by remember { mutableStateOf(getKey(context, "key_anthropic")) }
    var keyDeepseek by remember { mutableStateOf(getKey(context, "key_deepseek")) }
    var keyQwen by remember { mutableStateOf(getKey(context, "key_qwen")) }
    var keyKimi by remember { mutableStateOf(getKey(context, "key_kimi")) }
    var keyZhipu by remember { mutableStateOf(getKey(context, "key_zhipu")) }
    var keyMinimax by remember { mutableStateOf(getKey(context, "key_minimax")) }
    var modelOpenAi by remember { mutableStateOf(getModel(context, "openai", defaultModel("openai"))) }
    var modelXai by remember { mutableStateOf(getModel(context, "xai", defaultModel("xai"))) }
    var modelGemini by remember { mutableStateOf(getModel(context, "gemini", defaultModel("gemini"))) }
    var modelAnthropic by remember { mutableStateOf(getModel(context, "anthropic", defaultModel("anthropic"))) }
    var modelDeepseek by remember { mutableStateOf(getModel(context, "deepseek", defaultModel("deepseek"))) }
    var modelQwen by remember { mutableStateOf(getModel(context, "qwen", defaultModel("qwen"))) }
    var modelKimi by remember { mutableStateOf(getModel(context, "kimi", defaultModel("kimi"))) }
    var modelZhipu by remember { mutableStateOf(getModel(context, "zhipu", defaultModel("zhipu"))) }
    var modelMinimax by remember { mutableStateOf(getModel(context, "minimax", defaultModel("minimax"))) }

    // v1.8 — النسخة الاحتياطية للمفاتيح
    var backupPassword by remember { mutableStateOf("") }
    var confirmPlainExport by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf("") }
    var pendingImport by remember { mutableStateOf<JSONObject?>(null) }
    var importPassword by remember { mutableStateOf("") }
    var tokenResetTick by remember { mutableStateOf(0) }

    fun exportBackupTo(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            try {
                val json = buildBackupEnvelope(context, backupPassword)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toString(2).toByteArray(Charsets.UTF_8)) }
                    ?: throw Exception("تعذّر فتح الملف للكتابة")
                withContext(Dispatchers.Main) {
                    confirmPlainExport = false
                    backupMessage = if (backupPassword.isBlank()) "✅ تم حفظ نسخة غير مشفّرة — احتفظ بالملف في مكان آمن، ففيه مفاتيحك." else "✅ تم حفظ النسخة الاحتياطية المشفّرة — احتفظ بكلمة السر، فبدونها لا تُسترجع."
                    Toast.makeText(context, "تم حفظ النسخة الاحتياطية", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    backupMessage = "❌ فشل التصدير: ${e.message}"
                    Toast.makeText(context, "فشل التصدير: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun applyImportData(data: JSONObject) {
        var imported = 0
        var skipped = 0
        val currentKeys = mapOf("openai" to keyOpenAi, "xai" to keyXai, "gemini" to keyGemini, "anthropic" to keyAnthropic, "deepseek" to keyDeepseek, "qwen" to keyQwen, "kimi" to keyKimi, "zhipu" to keyZhipu, "minimax" to keyMinimax)
        val currentModels = mapOf("openai" to modelOpenAi, "xai" to modelXai, "gemini" to modelGemini, "anthropic" to modelAnthropic, "deepseek" to modelDeepseek, "qwen" to modelQwen, "kimi" to modelKimi, "zhipu" to modelZhipu, "minimax" to modelMinimax)
        val newKeys = mutableMapOf<String, String>()
        val newModels = mutableMapOf<String, String>()
        listOf("openai", "xai", "gemini", "anthropic", "deepseek", "qwen", "kimi", "zhipu", "minimax").forEach { p ->
            val k = data.optString("key_$p", "")
            if (k.isNotBlank()) {
                if (currentKeys[p].isNullOrBlank()) { newKeys[p] = k; imported++ } else skipped++
            }
            val m = data.optString("model_$p", "")
            if (m.isNotBlank() && currentModels[p].isNullOrBlank()) newModels[p] = m
        }
        if (newKeys["openai"] != null) keyOpenAi = newKeys["openai"]!!
        if (newKeys["xai"] != null) keyXai = newKeys["xai"]!!
        if (newKeys["gemini"] != null) keyGemini = newKeys["gemini"]!!
        if (newKeys["anthropic"] != null) keyAnthropic = newKeys["anthropic"]!!
        if (newKeys["deepseek"] != null) keyDeepseek = newKeys["deepseek"]!!
        if (newKeys["qwen"] != null) keyQwen = newKeys["qwen"]!!
        if (newKeys["kimi"] != null) keyKimi = newKeys["kimi"]!!
        if (newKeys["zhipu"] != null) keyZhipu = newKeys["zhipu"]!!
        if (newKeys["minimax"] != null) keyMinimax = newKeys["minimax"]!!
        if (newModels["openai"] != null) modelOpenAi = newModels["openai"]!!
        if (newModels["xai"] != null) modelXai = newModels["xai"]!!
        if (newModels["gemini"] != null) modelGemini = newModels["gemini"]!!
        if (newModels["anthropic"] != null) modelAnthropic = newModels["anthropic"]!!
        if (newModels["deepseek"] != null) modelDeepseek = newModels["deepseek"]!!
        if (newModels["qwen"] != null) modelQwen = newModels["qwen"]!!
        if (newModels["kimi"] != null) modelKimi = newModels["kimi"]!!
        if (newModels["zhipu"] != null) modelZhipu = newModels["zhipu"]!!
        if (newModels["minimax"] != null) modelMinimax = newModels["minimax"]!!
        pendingImport = null
        backupMessage = if (imported == 0 && skipped == 0) "لم يوجد أي مفتاح في النسخة."
            else "✅ تم استرجاع $imported مفتاح جديد" + (if (skipped > 0) " — وتُرك $skipped مفتاح موجود (لم يُستبدل)." else ".") + " اضغط «💾 حفظ المفاتيح» لتثبيت الاسترجاع."
        Toast.makeText(context, backupMessage, Toast.LENGTH_LONG).show()
    }

    fun decryptPendingImport() {
        val env = pendingImport ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val plain = decryptBackupJson(env, importPassword)
                val data = JSONObject(plain)
                withContext(Dispatchers.Main) { applyImportData(data) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    backupMessage = "❌ كلمة السر خاطئة — لم يتغير شيء. حاول مجدداً."
                    Toast.makeText(context, "كلمة السر خاطئة", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun importBackupFrom(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                val env = JSONObject(text)
                if (env.optInt("formatVersion", -1) != 1 || env.optString("app") != "AI Hub") {
                    withContext(Dispatchers.Main) {
                        backupMessage = "❌ هذا ليس ملف نسخة AI Hub."
                        Toast.makeText(context, "هذا ليس ملف نسخة AI Hub", Toast.LENGTH_LONG).show()
                    }
                    return@launch
                }
                withContext(Dispatchers.Main) {
                    if (env.optBoolean("encrypted", false)) {
                        pendingImport = env
                        importPassword = ""
                        backupMessage = "🔒 هذه النسخة مشفّرة — أدخل كلمة سر النسخة ثم اضغط «فك التشفير واستيراد»."
                    } else {
                        applyImportData(env.optJSONObject("data") ?: JSONObject())
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    backupMessage = "❌ تعذّرت قراءة النسخة: ${e.message}"
                    Toast.makeText(context, "تعذّرت قراءة النسخة", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun resetTokenCounters() {
        prefs(context).edit()
            .putLong("tokens_openai", 0L).putLong("tokens_xai", 0L)
            .putLong("tokens_gemini", 0L).putLong("tokens_anthropic", 0L)
            .putLong("tokens_deepseek", 0L).putLong("tokens_qwen", 0L)
            .putLong("tokens_kimi", 0L).putLong("tokens_zhipu", 0L)
            .putLong("tokens_minimax", 0L).apply()
        tokenResetTick++
        Toast.makeText(context, "تم تصفير عداد الاستهلاك", Toast.LENGTH_SHORT).show()
    }

    // منتقي ملفات النظام (بعد تعريف الدوال التي يستدعيها)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) exportBackupTo(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importBackupFrom(uri)
    }

    fun exportBackupClicked() {
        if (backupPassword.isNotBlank() && backupPassword.length < 8) {
            Toast.makeText(context, "كلمة سر النسخة 8 أحرف على الأقل", Toast.LENGTH_LONG).show()
            return
        }
        if (backupPassword.isBlank() && !confirmPlainExport) {
            confirmPlainExport = true
            backupMessage = "⚠️ بدون كلمة سر ستكون النسخة غير مشفّرة — أي شخص يجد الملف يستطيع استعمال مفاتيحك. اضغط «تصدير بدون تشفير» للتأكيد، أو اكتب كلمة سر أولاً."
            return
        }
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        exportLauncher.launch("ai-hub-backup-$dateStr.json")
    }

    // حالة مقسّم المهام
    var mainTask by remember { mutableStateOf("") }
    var taskType by remember { mutableStateOf("بحث") }
    val subTasks = remember { mutableStateListOf<SubTask>() }
    var mergedReport by remember { mutableStateOf("") }

    // v1.9 — حفظ التقرير المدمج كملف Markdown (على طريقة Kimi: النتيجة ملف لا نص فقط)
    val reportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        if (uri != null) scope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(mergedReport.toByteArray(Charsets.UTF_8)) }
                    ?: throw Exception("تعذّر فتح الملف للكتابة")
                withContext(Dispatchers.Main) { Toast.makeText(context, "تم حفظ التقرير كملف", Toast.LENGTH_SHORT).show() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(context, "فشل حفظ التقرير", Toast.LENGTH_LONG).show() }
            }
        }
    }

    // v1.5 — النموذج القائد: نموذج (بمفتاح API) يخطط التقسيم بنفسه
    // ثم يدمج نتائج باقي النماذج في تقرير واحد. بلا قائد يبقى
    // التقسيم بالقوالب الثابتة والدمج بلصق النصوص.
    var conductorIndex by remember { mutableStateOf<Int?>(null) }
    var conductorPlanning by remember { mutableStateOf(false) }
    var conductorMerging by remember { mutableStateOf(false) }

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

    // v1.10 — الطرفية المصغّرة: تنفيذ أمر فحص داخل التطبيق
    // (الأوامر الحساسة محظورة، والمهلة 10 ثوانٍ).
    fun runTermCommand(cmd: String) {
        val c = cmd.trim()
        if (c.isEmpty()) return
        if (termBlocked(c)) {
            termOutput = termOutput + "\n$ " + c + "\n⛔ أمر محظور في طرفية التطبيق — استخدم Termux له.\n"
            return
        }
        termRunning = true
        termOutput = termOutput + "\n$ " + c + "\n"
        scope.launch(Dispatchers.IO) {
            val out = runTermCommandSync(c)
            withContext(Dispatchers.Main) {
                termOutput = termOutput + out
                termRunning = false
            }
        }
    }

    fun openService(index: Int, fromSplit: Boolean = false) {
        selected = index
        ensureTab(index)
        returnToSplit = fromSplit
        screen = "browser"
    }

    fun goBackFromBrowser() {
        screen = if (returnToSplit) "split" else "home"
        returnToSplit = false
    }

    fun buildReport(): String = buildString {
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

    fun conductorMergePrompt(): String = buildString {
        append("You are the lead coordinator of a team of AI models. Main task: $mainTask\nTask type: $taskType\n\n")
        append("Below are the answers from the specialist models. Write ONE final report in Arabic: merge them into a single coherent report, remove duplication, resolve contradictions (note any disagreement briefly), keep the strongest points, use clear headings. Do not invent new facts.\n\n")
        if (taskType == "بحث عميق") append("Keep every source cited next to its fact, with dates when available.\n")
        subTasks.forEach { task ->
            val model = services[task.modelIndex]
            append("### ${task.role} — ${model.name}\n")
            append(if (task.result.isBlank()) "(no result yet)\n" else task.result + "\n")
            append("\n")
        }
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

    BackHandler(enabled = screen == "keys") {
        screen = "home"
    }

    BackHandler(enabled = screen == "history") {
        if (historyDetail != null) historyDetail = null else screen = "home"
    }

    BackHandler(enabled = screen == "terminal") {
        screen = "home"
    }

    BackHandler(enabled = screen == "skills") {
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
                    "مركز الذكاء الموحد — ثمانية مساعدات في تطبيق واحد",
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
                            "اكتب مهمتك الرئيسية، وسيقسّمها التطبيق إلى 8 مهام فرعية — كل نموذج يأخذ مهمة منفصلة حسب قوته — ثم ترسلها من هنا وتجمع النتائج في تقرير واحد.",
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
                        if (mainTask.length > 2000) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("⚠️ المهمة طويلة (${mainTask.length} حرف) — ستستهلك رموزاً أكثر؛ اختصرها أو قسّمها على مهمتين.", fontSize = 12.sp, color = Color(0xFFC62828))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("بحث", "كتابة", "برمجة").forEach { type ->
                                OutlinedButton(
                                    onClick = { taskType = type; selectedSkill = null },
                                    colors = if (taskType == type) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF7C4DFF), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors(),
                                    modifier = Modifier.weight(1f)
                                ) { Text(type, fontSize = 13.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("تحليل", "بحث عميق").forEach { type ->
                                OutlinedButton(
                                    onClick = { taskType = type; selectedSkill = null },
                                    colors = if (taskType == type) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF7C4DFF), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors(),
                                    modifier = Modifier.weight(1f)
                                ) { Text(type, fontSize = 13.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("💡 جرّب مهمة جاهزة (اضغط فتُملأ):", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("قارن هاتفين", "قارن بين هاتفين ذكيين من الفئة المتوسطة من حيث الكاميرا والبطارية والسعر", "بحث"),
                                Triple("خطة عمل", "ضع خطة عمل كاملة لمشروع صغير برأس مال محدود", "تحليل"),
                                Triple("راجع كود", "راجع كود تطبيق أندرويد واكتشف الأخطاء واقترح تحسينات", "برمجة")
                            ).forEach { (label, task, ty) ->
                                OutlinedButton(
                                    onClick = { mainTask = task; taskType = ty },
                                    modifier = Modifier.weight(1f)
                                ) { Text(label, fontSize = 12.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Triple("خطط رحلة", "خطط لرحلة سياحية لمدة 3 أيام لعائلة بميزانية متوسطة", "تحليل"),
                                Triple("اكتب مقالاً", "اكتب مقالاً مبسطاً عن الذكاء الاصطناعي للمبتدئين", "كتابة"),
                                Triple("حلّل مبيعات", "حلّل بيانات مبيعات متجر إلكتروني واقترح كيف نزيدها", "تحليل")
                            ).forEach { (label, task, ty) ->
                                OutlinedButton(
                                    onClick = { mainTask = task; taskType = ty },
                                    modifier = Modifier.weight(1f)
                                ) { Text(label, fontSize = 12.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("📚 مكتبة المهارات (منهج ECC — وصفة منظمة بدل القالب):", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "كل مهارة خطوات وقائمة تحقق وأدوار جاهزة — اختر مهارة فيُقسَّم عملك بأدوارها، ويستخدمها القائد في خطته.",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hubSkills().take(2).forEach { skill ->
                                OutlinedButton(
                                    onClick = { selectedSkill = skill },
                                    colors = if (selectedSkill?.id == skill.id) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF7C4DFF), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors(),
                                    modifier = Modifier.weight(1f)
                                ) { Text("${skill.icon} ${skill.name}", fontSize = 12.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hubSkills().drop(2).take(2).forEach { skill ->
                                OutlinedButton(
                                    onClick = { selectedSkill = skill },
                                    colors = if (selectedSkill?.id == skill.id) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF7C4DFF), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors(),
                                    modifier = Modifier.weight(1f)
                                ) { Text("${skill.icon} ${skill.name}", fontSize = 12.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { screen = "skills" },
                                modifier = Modifier.weight(1f)
                            ) { Text("📚 كل المهارات (${hubSkills().size})", fontSize = 13.sp) }
                            if (selectedSkill != null) {
                                OutlinedButton(
                                    onClick = { selectedSkill = null },
                                    modifier = Modifier.weight(1f)
                                ) { Text("✕ إلغاء المهارة", fontSize = 13.sp) }
                            }
                        }
                        if (selectedSkill != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("المهارة: ${selectedSkill!!.name} — ${selectedSkill!!.whenToUse}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6A1B9A))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("👑 النموذج القائد (اختياري):", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "القائد يخطط التقسيم بنفسه ثم يدمج النتائج — بدل القوالب الثابتة. يحتاج مفتاح API؛ وبدون قائد يبقى التقسيم المحلي كما هو.",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { conductorIndex = null },
                                colors = if (conductorIndex == null) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF7C4DFF), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors()
                            ) { Text("بلا قائد", fontSize = 13.sp) }
                            listOf(0 to "ChatGPT", 1 to "Grok").forEach { (idx, name) ->
                                val p = providerFor(idx)
                                val hasKey = p != null && getKey(context, "key_$p").isNotBlank()
                                OutlinedButton(
                                    onClick = { conductorIndex = idx },
                                    colors = if (conductorIndex == idx) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF6A1B9A), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors()
                                ) { Text(name + if (hasKey) "" else " 🔒", fontSize = 13.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2 to "Gemini", 3 to "Claude").forEach { (idx, name) ->
                                val p = providerFor(idx)
                                val hasKey = p != null && getKey(context, "key_$p").isNotBlank()
                                OutlinedButton(
                                    onClick = { conductorIndex = idx },
                                    colors = if (conductorIndex == idx) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF6A1B9A), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors()
                                ) { Text(name + if (hasKey) "" else " 🔒", fontSize = 13.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(6 to "DeepSeek", 7 to "Qwen").forEach { (idx, name) ->
                                val p = providerFor(idx)
                                val hasKey = p != null && getKey(context, "key_$p").isNotBlank()
                                OutlinedButton(
                                    onClick = { conductorIndex = idx },
                                    colors = if (conductorIndex == idx) ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF6A1B9A), contentColor = Color.White) else ButtonDefaults.outlinedButtonColors()
                                ) { Text(name + if (hasKey) "" else " 🔒", fontSize = 13.sp) }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (mainTask.isBlank()) {
                                    Toast.makeText(context, "اكتب المهمة الرئيسية أولاً", Toast.LENGTH_SHORT).show()
                                } else {
                                    val cIdx = conductorIndex
                                    if (cIdx == null) {
                                        subTasks.clear()
                                        val skillNow = selectedSkill
                                        if (skillNow != null) subTasks.addAll(splitTaskFromSkill(skillNow, mainTask)) else subTasks.addAll(splitTask(mainTask, taskType))
                                        mergedReport = ""
                                        verificationResult = ""
                                        screen = "split"
                                    } else {
                                        val cProvider = providerFor(cIdx)
                                        val cKey = if (cProvider != null) getKey(context, "key_$cProvider") else ""
                                        if (cProvider == null || cKey.isBlank()) {
                                            Toast.makeText(context, "أضف مفتاح ${services[cIdx].name} أولاً من شاشة المفاتيح", Toast.LENGTH_LONG).show()
                                        } else {
                                            conductorPlanning = true
                                            scope.launch {
                                                val modelName = getModel(context, cProvider, defaultModel(cProvider))
                                                val plan = callApiWithRetry(context, cProvider, cKey, modelName, conductorPlanPrompt(mainTask, taskType, selectedSkill))
                                                conductorPlanning = false
                                                val parsed = parseConductorPlan(plan, mainTask)
                                                subTasks.clear()
                                                if (parsed.size < 2) {
                                                    val skillNow = selectedSkill
                                                    if (skillNow != null) subTasks.addAll(splitTaskFromSkill(skillNow, mainTask)) else subTasks.addAll(splitTask(mainTask, taskType))
                                                    Toast.makeText(context, "تعذّر فهم خطة القائد — استُخدم التقسيم المحلي", Toast.LENGTH_LONG).show()
                                                } else {
                                                    subTasks.addAll(parsed)
                                                }
                                                mergedReport = ""
                                                verificationResult = ""
                                                screen = "split"
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !conductorPlanning
                        ) { Text(if (conductorPlanning) "⏳ القائد يخطط التقسيم…" else "✂️ قسّم المهمة على النماذج") }
                        if (subTasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { screen = "split" },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("↩ العودة إلى التقسيم الحالي (${subTasks.count { it.result.isNotBlank() }}/8 اكتمل)") }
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
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { screen = "keys" }, modifier = Modifier.fillMaxWidth()) {
                    Text("🔑 مفاتيح API — للإرسال التلقائي الشرعي (بدل الحقن)")
                }
                Text(
                    "الإرسال التلقائي يعمل فقط عبر API الرسمي بمفتاحك أنت. بلا مفتاح، يبقى الإرسال اليدوي (نسخ ولصق) كما في v1.1.",
                    fontSize = 12.sp,
                    color = Color(0xFF777777)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { historyList = loadReportHistory(context); historyDetail = null; screen = "history" },
                        modifier = Modifier.weight(1f)
                    ) { Text("📚 سجل التقارير (${historyList.size})", fontSize = 13.sp) }
                    OutlinedButton(
                        onClick = { screen = "terminal" },
                        modifier = Modifier.weight(1f)
                    ) { Text("💻 الطرفية والأتمتة", fontSize = 13.sp) }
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
                Text("النوع: $taskType — اكتمل ${subTasks.count { it.result.isNotBlank() }} من 8", fontSize = 13.sp, color = Color(0xFF666666))
                if (selectedSkill != null) {
                    Text("📚 المهارة: ${selectedSkill!!.name} — ${selectedSkill!!.whenToUse}", fontSize = 13.sp, color = Color(0xFF6A1B9A), fontWeight = FontWeight.Bold)
                }
                val cIdxHeader = conductorIndex
                if (cIdxHeader != null) {
                    Text("👑 القائد: ${services[cIdxHeader].name} — يخطط التقسيم ويدمج النتائج", fontSize = 13.sp, color = Color(0xFF6A1B9A), fontWeight = FontWeight.Bold)
                }
                Text(
                    "الخطوات: 1) اضغط «إرسال إلى النموذج» فيُنسخ سؤاله المجهّز ويُفتح تبويبه 2) الصق السؤال في صندوق المحادثة 3) انسخ إجابة النموذج 4) ارجع هنا واضغط «لصق النتيجة» في بطاقته 5) بعد اكتمال الكل اضغط «دمج النتائج». أو اضغط «إرسال تلقائي للكل» في الأسفل فيرسل التطبيق المهام دفعة واحدة عبر API الرسمي (لمن أضفت مفتاحه) ويدمج النتائج تلقائياً.",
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
                        val provider = providerFor(task.modelIndex)
                        val sendProvider = routeProvider(context, task, economyMode, smartMode)
                        val hasKey = sendProvider != null && getKey(context, "key_$sendProvider").isNotBlank()
                        if (sendProvider == null) {
                            Text("⚡ ${model.name} بلا API محادثة رسمي — الإرسال يدوي فقط.", fontSize = 12.sp, color = Color(0xFF777777))
                        } else if (!hasKey) {
                            OutlinedButton(
                                onClick = { screen = "keys" },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("🔑 أضف مفتاح ${model.name} لتفعيل الإرسال التلقائي", fontSize = 13.sp) }
                        } else if (index in sending) {
                            Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("⏳ جارٍ إرسال «${task.role}» إلى ${model.name}…", fontSize = 13.sp) }
                        } else {
                            Button(
                                onClick = {
                                    sending.add(index)
                                    subTasks[index] = task.copy(status = "يُرسل تلقائياً عبر API…")
                                    scope.launch {
                                        val key = getKey(context, "key_$sendProvider")
                                        val modelName = getModel(context, sendProvider, defaultModel(sendProvider))
                                        val answer = callApiWithRetry(context, sendProvider, key, modelName, task.prompt)
                                        sending.remove(index)
                                        val current = subTasks[index]
                                        if (answer.startsWith("خطأ")) {
                                            subTasks[index] = current.copy(status = "فشل الإرسال — ${answer.take(110)}")
                                            Toast.makeText(context, answer.take(200), Toast.LENGTH_LONG).show()
                                        } else {
                                            val doneStatus = if (sendProvider != provider) "اكتمل ✓ (عبر ${providerArabicName(sendProvider)})" else "اكتمل ✓ (تلقائي عبر API)"
                                            subTasks[index] = current.copy(result = answer, status = doneStatus)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                            ) { Text(if (sendProvider != provider) "⚡ إرسال عبر ${providerArabicName(sendProvider)}" else "⚡ إرسال تلقائي إلى ${model.name} (API رسمي)", fontSize = 13.sp) }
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
                val ecoProvider = if (economyMode) cheapProvider(context) else null
                val keyedCount = if (ecoProvider != null) subTasks.count { it.result.isBlank() } else subTasks.count { task ->
                    val p = providerFor(task.modelIndex)
                    p != null && task.result.isBlank() && getKey(context, "key_$p").isNotBlank()
                }
                OutlinedButton(
                    onClick = { economyMode = !economyMode },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (economyMode) "💰 الوضع الاقتصادي: مفعّل — الإرسال لأرخص نموذج صيني لديه مفتاح" else "💰 الوضع الاقتصادي: متوقف — الإرسال لكل نموذج حسب دوره", fontSize = 13.sp) }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { smartMode = !smartMode },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (smartMode) "🧠 التوجيه الذكي: مفعّل — المهام القصيرة (أقل من 400 حرف) تذهب لأرخص نموذج لديه مفتاح" else "🧠 التوجيه الذكي: متوقف — كل مهمة تذهب لنموذجها الأصلي", fontSize = 13.sp) }
                Spacer(modifier = Modifier.height(8.dp))
                if (sendingAll) {
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                        Text("⏳ جارٍ الإرسال التلقائي إلى كل النماذج…", fontSize = 14.sp)
                    }
                } else if (keyedCount > 0) {
                    Button(
                        onClick = {
                            sendingAll = true
                            scope.launch {
                                val jobs = subTasks.mapIndexedNotNull { index, task ->
                                    val provider = routeProvider(context, task, economyMode, smartMode)
                                    if (provider == null || task.result.isNotBlank()) null
                                    else {
                                        val key = getKey(context, "key_$provider")
                                        if (key.isBlank()) null else {
                                            sending.add(index)
                                            subTasks[index] = task.copy(status = "يُرسل تلقائياً عبر API…")
                                            async {
                                                val modelName = getModel(context, provider, defaultModel(provider))
                                                val answer = callApiWithRetry(context, provider, key, modelName, task.prompt)
                                                Triple(index, answer, provider)
                                            }
                                        }
                                    }
                                }
                                val results = jobs.awaitAll()
                                results.forEach { (index, answer, usedProvider) ->
                                    sending.remove(index)
                                    val current = subTasks[index]
                                    if (answer.startsWith("خطأ")) {
                                        subTasks[index] = current.copy(status = "فشل الإرسال — ${answer.take(110)}")
                                    } else {
                                        val doneStatus = if (usedProvider != providerFor(subTasks[index].modelIndex)) "اكتمل ✓ (عبر ${providerArabicName(usedProvider)})" else "اكتمل ✓ (تلقائي عبر API)"
                                        subTasks[index] = current.copy(result = answer, status = doneStatus)
                                    }
                                }
                                sendingAll = false
                                val cIdxDone = conductorIndex
                                val cProviderDone = if (cIdxDone != null) providerFor(cIdxDone) else null
                                val cKeyDone = if (cProviderDone != null) getKey(context, "key_$cProviderDone") else ""
                                if (cIdxDone != null && cProviderDone != null && cKeyDone.isNotBlank() && subTasks.any { it.result.isNotBlank() }) {
                                    mergedReport = "⏳ القائد (${services[cIdxDone].name}) يدمج النتائج…"
                                    val cModelDone = getModel(context, cProviderDone, defaultModel(cProviderDone))
                                    val merged = callApiWithRetry(context, cProviderDone, cKeyDone, cModelDone, conductorMergePrompt())
                                    mergedReport = if (merged.startsWith("خطأ")) buildReport() else merged
                                    Toast.makeText(context, "اكتمل الإرسال التلقائي — والقائد دمج النتائج في التقرير", Toast.LENGTH_LONG).show()
                                } else {
                                    mergedReport = buildReport()
                                    Toast.makeText(context, "اكتمل الإرسال التلقائي — تم دمج النتائج في التقرير", Toast.LENGTH_LONG).show()
                                }
                                saveReportToHistory(context, mainTask, taskType, mergedReport)
                                historyList = loadReportHistory(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) { Text("⚡ إرسال تلقائي للكل ($keyedCount نماذج بمفاتيح)", fontSize = 14.sp) }
                    Text(
                        "يرسل فقط المهام التي بلا نتيجة بعد، إلى النماذج التي أضفت مفاتيحها — بالتوازي عبر API الرسمي — ثم يدمج النتائج تلقائياً في التقرير أدناه.",
                        fontSize = 12.sp,
                        color = Color(0xFF555555)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Text(
                        "⚡ الإرسال التلقائي للكل يحتاج مفاتيح API — أضف مفتاحاً واحداً على الأقل من شاشة المفاتيح (🔑) ليظهر الزر هنا.",
                        fontSize = 13.sp,
                        color = Color(0xFF777777)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                val cIdxMerge = conductorIndex
                if (cIdxMerge != null) {
                    val cProviderMerge = providerFor(cIdxMerge)
                    val cHasKeyMerge = cProviderMerge != null && getKey(context, "key_$cProviderMerge").isNotBlank()
                    val anyResultMerge = subTasks.any { it.result.isNotBlank() }
                    if (conductorMerging) {
                        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                            Text("⏳ القائد (${services[cIdxMerge].name}) يدمج النتائج…", fontSize = 14.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                val p = cProviderMerge
                                if (p == null || !cHasKeyMerge) {
                                    Toast.makeText(context, "أضف مفتاح ${services[cIdxMerge].name} أولاً من شاشة المفاتيح", Toast.LENGTH_LONG).show()
                                } else if (!anyResultMerge) {
                                    Toast.makeText(context, "لا نتائج بعد — أرسل المهام أولاً", Toast.LENGTH_SHORT).show()
                                } else {
                                    conductorMerging = true
                                    scope.launch {
                                        val key = getKey(context, "key_$p")
                                        val modelName = getModel(context, p, defaultModel(p))
                                        val answer = callApiWithRetry(context, p, key, modelName, conductorMergePrompt())
                                        conductorMerging = false
                                        if (answer.startsWith("خطأ")) {
                                            mergedReport = buildReport()
                                            Toast.makeText(context, "فشل الدمج الذكي — استُخدم الدمج العادي", Toast.LENGTH_LONG).show()
                                        } else {
                                            mergedReport = answer
                                            saveReportToHistory(context, mainTask, taskType, answer)
                                            historyList = loadReportHistory(context)
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A))
                        ) { Text("🧠 دمج ذكي بالقائد (${services[cIdxMerge].name})", fontSize = 14.sp) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Button(
                    onClick = {
                        mergedReport = buildReport()
                        saveReportToHistory(context, mainTask, taskType, mergedReport)
                        historyList = loadReportHistory(context)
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
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, mergedReport)
                                        putExtra(Intent.EXTRA_SUBJECT, "تقرير AI Hub")
                                    }
                                    context.startActivity(Intent.createChooser(intent, "مشاركة التقرير"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("📤 مشاركة التقرير") }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    reportLauncher.launch("ai-hub-report-$dateStr.md")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("💾 حفظ التقرير كملف (Markdown)") }
                        }
                    }
                }
                val cIdxVerify = conductorIndex
                if (mergedReport.isNotBlank() && !mergedReport.startsWith("⏳") && cIdxVerify != null) {
                    val cProviderVerify = providerFor(cIdxVerify)
                    val cHasKeyVerify = cProviderVerify != null && getKey(context, "key_$cProviderVerify").isNotBlank()
                    Spacer(modifier = Modifier.height(8.dp))
                    if (verifying) {
                        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                            Text("⏳ القائد (${services[cIdxVerify].name}) يتحقق من التقرير…", fontSize = 14.sp)
                        }
                    } else if (cHasKeyVerify) {
                        OutlinedButton(
                            onClick = {
                                verifying = true
                                scope.launch {
                                    val pVerify = cProviderVerify ?: return@launch
                                    val key = getKey(context, "key_$pVerify")
                                    val modelName = getModel(context, pVerify, defaultModel(pVerify))
                                    val answer = callApiWithRetry(context, pVerify, key, modelName, verificationPrompt(mainTask, mergedReport))
                                    verifying = false
                                    verificationResult = answer
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🔍 تحقق من التقرير — جولة تحقق عدائية بالقائد", fontSize = 14.sp) }
                    } else {
                        Text("🔍 التحقق يحتاج مفتاح ${services[cIdxVerify].name} — أضفه من شاشة المفاتيح.", fontSize = 13.sp, color = Color(0xFF777777))
                    }
                    if (verificationResult.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("🔍 نتيجة التحقق", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(verificationResult, fontSize = 14.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    } else if (screen == "keys") {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { screen = "home" }) { Text("◀ الرئيسية") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("🔑 مفاتيح API", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "هذه هي الطريقة الشرعية الوحيدة للأتمتة الكاملة: مفتاحك الرسمي لكل شركة، يُحفظ في التطبيق فقط على هاتفك، ولا يُرسل إلا إلى API تلك الشركة نفسها. لا تلصق أي مفتاح في المحادثة أبداً — أدخله هنا فقط.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
                Text(
                    "Gemini له فئة مجانية (من Google AI Studio). OpenAI وAnthropic وxAI مدفوعة وتُحاسَب بالاستخدام — راقب رصيدك في مواقعها. وإن تغيّر اسم نموذج مع الوقت، عدّل حقل «اسم النموذج» هنا.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
                Text(
                    "بداية كل مفتاح ثابتة: OpenAI يبدأ بـ sk-، وGrok يبدأ بـ xai-، وClaude يبدأ بـ sk-ant-، وGemini يبدأ بـ AIza أو AQ. (مفاتيح Gemini الجديدة من AI Studio تبدأ بـ AQ.). إن لصقت مفتاحاً في حقل شركة أخرى سيظهر تحذير أحمر تحت الحقل — صحّحه قبل الحفظ.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
                Text(
                    "Meta AI وAntigravity بلا API محادثة رسمي، لذلك لا حقل لهما هنا ويبقى إرسالهما يدوياً.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
            }
            item { KeyField("openai", "OpenAI — ChatGPT", "platform.openai.com/api-keys", keyOpenAi, { keyOpenAi = it }, modelOpenAi, { modelOpenAi = it }, tokenResetTick) }
            item { KeyField("xai", "xAI — Grok", "console.x.ai", keyXai, { keyXai = it }, modelXai, { modelXai = it }, tokenResetTick) }
            item { KeyField("gemini", "Google — Gemini", "aistudio.google.com/apikey", keyGemini, { keyGemini = it }, modelGemini, { modelGemini = it }, tokenResetTick) }
            item { KeyField("anthropic", "Anthropic — Claude", "console.anthropic.com", keyAnthropic, { keyAnthropic = it }, modelAnthropic, { modelAnthropic = it }, tokenResetTick) }
            item {
                Text("🇨🇳 النماذج الصينية — تفكير عميق بأسعار رخيصة جداً:", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "DeepSeek وQwen نموذجان كاملان في التطبيق (بطاقة ومتصفح وقائد). Kimi وZhipu وMiniMax مفاتيح API فقط — تُستخدم عبر «الوضع الاقتصادي» في شاشة التقسيم (أرخص نموذج لكل مهمة). Zhipu لديه نماذج مجانية تماماً (glm-4.7-flash). ملاحظة Qwen: مفتاح منطقة سنغافورة قد يحتاج رابط منطقته من الكونسول.",
                    fontSize = 12.sp,
                    color = Color(0xFF555555)
                )
            }
            item { KeyField("deepseek", "DeepSeek — ديب سيك", "platform.deepseek.com", keyDeepseek, { keyDeepseek = it }, modelDeepseek, { modelDeepseek = it }, tokenResetTick) }
            item { KeyField("qwen", "Qwen — تشيان ون (Alibaba)", "modelstudio.console.aliyun.com", keyQwen, { keyQwen = it }, modelQwen, { modelQwen = it }, tokenResetTick) }
            item { KeyField("kimi", "Kimi — كيمي (Moonshot)", "platform.kimi.ai", keyKimi, { keyKimi = it }, modelKimi, { modelKimi = it }, tokenResetTick) }
            item { KeyField("zhipu", "Zhipu GLM — تشي بو", "z.ai/manage-apikey/apikey-list", keyZhipu, { keyZhipu = it }, modelZhipu, { modelZhipu = it }, tokenResetTick) }
            item { KeyField("minimax", "MiniMax — ميني ماكس", "platform.minimax.io", keyMinimax, { keyMinimax = it }, modelMinimax, { modelMinimax = it }, tokenResetTick) }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("💰 سقف الميزانية اليومي (منهج ECC — التوجيه الواعي بالتكلفة)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "حدّ أقصى للرموز المستعملة عبر API كل يوم — عند بلوغه يتوقف الإرسال التلقائي حتى الغد. صفر أو فارغ = بلا حد. يشمل التخطيط والدمج والتحقق أيضاً.",
                            fontSize = 13.sp,
                            color = Color(0xFF444444)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("استهلاك اليوم: ${todayTokens(context)} رمز" + if (dailyBudget(context) > 0) " من ${dailyBudget(context)}" else "", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = budgetCapText, onValueChange = { budgetCapText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("السقف اليومي بالرموز — مثال: 100000") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val cap = budgetCapText.toLongOrNull() ?: 0L
                                prefs(context).edit().putLong("budget_tokens_daily", cap).apply()
                                Toast.makeText(context, if (cap > 0) "تم حفظ السقف: $cap رمز/يوم" else "تم إلغاء السقف — بلا حد", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("💾 حفظ سقف الميزانية") }
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("💾 نسخة احتياطية من المفاتيح", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "احفظ مفاتيحك وأسماء نماذجك في ملف على هاتفك، واسترجعها بعد إعادة التثبيت أو على هاتف آخر. اكتب كلمة سر وستُشفَّر النسخة بها (AES-256) — وإن نسيت كلمة السر لا يمكن استرجاع المفاتيح من النسخة أبداً.",
                            fontSize = 13.sp,
                            color = Color(0xFF444444)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = backupPassword, onValueChange = { backupPassword = it },
                            label = { Text("كلمة سر النسخة (8 أحرف على الأقل)") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { exportBackupClicked() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (confirmPlainExport) "⚠️ تصدير بدون تشفير — أفهم الخطر" else "💾 تصدير نسخة احتياطية") }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📥 استرجاع من نسخة") }
                        if (pendingImport != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = importPassword, onValueChange = { importPassword = it },
                                label = { Text("كلمة سر النسخة") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                visualTransformation = PasswordVisualTransformation()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { decryptPendingImport() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("🔓 فك التشفير واستيراد") }
                        }
                        if (backupMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(backupMessage, fontSize = 13.sp, color = Color(0xFF333333))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { resetTokenCounters() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📊 تصفير عداد الاستهلاك") }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        prefs(context).edit()
                            .putString("key_openai", keyOpenAi.trim()).putString("model_openai", modelOpenAi.trim())
                            .putString("key_xai", keyXai.trim()).putString("model_xai", modelXai.trim())
                            .putString("key_gemini", keyGemini.trim()).putString("model_gemini", modelGemini.trim())
                            .putString("key_anthropic", keyAnthropic.trim()).putString("model_anthropic", modelAnthropic.trim())
                            .putString("key_deepseek", keyDeepseek.trim()).putString("model_deepseek", modelDeepseek.trim())
                            .putString("key_qwen", keyQwen.trim()).putString("model_qwen", modelQwen.trim())
                            .putString("key_kimi", keyKimi.trim()).putString("model_kimi", modelKimi.trim())
                            .putString("key_zhipu", keyZhipu.trim()).putString("model_zhipu", modelZhipu.trim())
                            .putString("key_minimax", keyMinimax.trim()).putString("model_minimax", modelMinimax.trim())
                            .apply()
                        val badKey = listOf(
                            keyWarning("openai", keyOpenAi),
                            keyWarning("xai", keyXai),
                            keyWarning("gemini", keyGemini),
                            keyWarning("anthropic", keyAnthropic),
                            keyWarning("deepseek", keyDeepseek),
                            keyWarning("qwen", keyQwen),
                            keyWarning("kimi", keyKimi),
                            keyWarning("zhipu", keyZhipu),
                            keyWarning("minimax", keyMinimax)
                        ).firstOrNull { it != null }
                        if (badKey != null) {
                            Toast.makeText(context, "تم الحفظ — لكن انتبه: $badKey", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "تم حفظ المفاتيح في التطبيق فقط", Toast.LENGTH_SHORT).show()
                        }
                        screen = "home"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("💾 حفظ المفاتيح") }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        keyOpenAi = ""; keyXai = ""; keyGemini = ""; keyAnthropic = ""
                        keyDeepseek = ""; keyQwen = ""; keyKimi = ""; keyZhipu = ""; keyMinimax = ""
                        // v1.10 — مسح انتقائي: المفاتيح والنماذج والعدادات فقط،
                        // فيبقى سقف الميزانية وسجل التقارير كما هما.
                        val ed = prefs(context).edit()
                        listOf("openai", "xai", "gemini", "anthropic", "deepseek", "qwen", "kimi", "zhipu", "minimax").forEach { p ->
                            ed.remove("key_$p"); ed.remove("model_$p"); ed.remove("tokens_$p")
                        }
                        ed.apply()
                        Toast.makeText(context, "تم مسح كل المفاتيح", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🗑 مسح كل المفاتيح") }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    } else if (screen == "history") {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { screen = "home" }) { Text("◀ الرئيسية") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("📚 سجل التقارير", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "كل تقرير مدمج يُحفظ هنا تلقائياً (آخر 20 تقريراً) — مع مهمته الأصلية وتاريخه. اضغط أي تقرير لعرضه كاملاً.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
                if (historyList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { clearReportHistory(context); historyList = emptyList(); historyDetail = null },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("🗑 مسح السجل كاملاً", fontSize = 13.sp) }
                }
            }
            val detail = historyDetail
            if (detail != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(detail.task, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("${detail.date} — النوع: ${detail.type}", fontSize = 13.sp, color = Color(0xFF666666))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(detail.report, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { copyText(detail.report, "تم نسخ التقرير") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("📋 نسخ التقرير") }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { historyDetail = null },
                                    modifier = Modifier.weight(1f)
                                ) { Text("◀ رجوع للقائمة", fontSize = 13.sp) }
                                OutlinedButton(
                                    onClick = {
                                        deleteReportFromHistory(context, detail.id)
                                        historyList = loadReportHistory(context)
                                        historyDetail = null
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("🗑 حذف التقرير", fontSize = 13.sp) }
                            }
                        }
                    }
                }
            } else if (historyList.isEmpty()) {
                item {
                    Text("لا تقارير محفوظة بعد — ادمج نتائج مهمة من شاشة التقسيم وستظهر هنا تلقائياً.", fontSize = 14.sp, color = Color(0xFF777777))
                }
            } else {
                items(historyList) { saved ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(saved.task, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("${saved.date} — النوع: ${saved.type} — ${saved.report.length} حرف", fontSize = 13.sp, color = Color(0xFF666666))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(saved.report.take(150) + if (saved.report.length > 150) "…" else "", fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { historyDetail = saved },
                                    modifier = Modifier.weight(1f)
                                ) { Text("👁 عرض كامل", fontSize = 13.sp) }
                                OutlinedButton(
                                    onClick = {
                                        deleteReportFromHistory(context, saved.id)
                                        historyList = loadReportHistory(context)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("🗑 حذف", fontSize = 13.sp) }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    } else if (screen == "terminal") {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { screen = "home" }) { Text("◀ الرئيسية") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("💻 الطرفية والأتمتة", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "طرفية مصغّرة داخل التطبيق: أوامر فحص وقراءة فقط، تعمل بصلاحيات التطبيق وفي مساحته — بلا root، وبلا apt أو git أو npm أو node. هذه الأدوات الكاملة تعيش في Termux على هاتفك، وهنا زر لنسخ سكربت فحص جاهز وفتح Termux.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("🤖 الأتمتة المفعّلة (خطافات على طريقة ECC):", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("✓ إعادة محاولة تلقائية مرة واحدة عند خطأ عابر (انقطاع أو 5xx أو 429) — بلا إعادة للأخطاء 400/401", fontSize = 13.sp)
                        Text("✓ حفظ تلقائي لكل تقرير مدمج في «سجل التقارير»", fontSize = 13.sp)
                        Text("✓ تحذير عند المهمة الطويلة (أكثر من 2000 حرف) قبل التقسيم", fontSize = 13.sp)
                        Text("✓ سقف الميزانية اليومي: " + if (dailyBudget(context) > 0) "${dailyBudget(context)} رمز/يوم — استهلاك اليوم ${todayTokens(context)} رمز" else "غير مفعّل (بلا حد) — فعّله من شاشة المفاتيح", fontSize = 13.sp)
                    }
                }
            }
            item {
                Text("⚡ أوامر جاهزة (اضغط فتُنفَّذ):", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("date", "uname -a", "uptime").forEach { cmd ->
                        OutlinedButton(onClick = { runTermCommand(cmd) }, modifier = Modifier.weight(1f), enabled = !termRunning) { Text(cmd, fontSize = 11.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("getprop ro.product.model", "getprop ro.build.version.sdk").forEach { cmd ->
                        OutlinedButton(onClick = { runTermCommand(cmd) }, modifier = Modifier.weight(1f), enabled = !termRunning) { Text(cmd, fontSize = 11.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("df -h", "cat /proc/meminfo | head -5", "ping -c 3 8.8.8.8").forEach { cmd ->
                        OutlinedButton(onClick = { runTermCommand(cmd) }, modifier = Modifier.weight(1f), enabled = !termRunning) { Text(cmd, fontSize = 11.sp) }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = termInput,
                    onValueChange = { termInput = it },
                    label = { Text("أمر آخر… مثال: ls") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { val c = termInput; termInput = ""; runTermCommand(c) },
                        modifier = Modifier.weight(1f),
                        enabled = !termRunning
                    ) { Text(if (termRunning) "⏳ ينفَّذ…" else "▶ تنفيذ الأمر") }
                    OutlinedButton(
                        onClick = { termOutput = "" },
                        modifier = Modifier.weight(1f)
                    ) { Text("🧹 مسح المخرجات") }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111111))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(termOutput.ifBlank { "(لا مخرجات بعد)" }, fontSize = 13.sp, color = Color(0xFFFFFFFF))
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("🚀 الاستفادة الكاملة في Termux:", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "انسخ سكربت الفحص الجاهز، ثم افتح Termux والصقه — يطبع معلومات جهازك ويفحص الشبكة والتخزين.",
                            fontSize = 13.sp,
                            color = Color(0xFF444444)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                copyText("echo \"=== AI Hub check ===\"\nuname -a\ngetprop ro.product.model\ndf -h\nping -c 3 8.8.8.8\n", "تم نسخ سكربت الفحص — الصقه في Termux")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📋 نسخ سكربت فحص لـ Termux", fontSize = 13.sp) }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = context.packageManager.getLaunchIntentForPackage("com.termux")
                                if (intent != null) context.startActivity(intent)
                                else Toast.makeText(context, "Termux غير مثبّت على هذا الهاتف", Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🚀 فتح Termux", fontSize = 13.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    } else if (screen == "skills") {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { screen = "home" }) { Text("◀ الرئيسية") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("📚 مكتبة المهارات", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "كل مهارة وصفة منظمة (منهج ECC): متى تُستخدم، خطوات، قائمة تحقق، وأدوار جاهزة توزَّع على النماذج. اختر مهارة فتُستخدم في تقسيم مهمتك التالية.",
                    fontSize = 13.sp,
                    color = Color(0xFF555555)
                )
            }
            items(hubSkills()) { skill ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (selectedSkill?.id == skill.id) Color(0xFFEDE7F6) else Color(0xFFF5F5F5))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("${skill.icon} ${skill.name}", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(skill.desc, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("تُستخدم عندما: ${skill.whenToUse}", fontSize = 13.sp, color = Color(0xFF555555))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("الخطوات:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        skill.steps.forEach { step -> Text("• $step", fontSize = 13.sp) }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("قائمة التحقق:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        skill.checklist.forEach { check -> Text("☐ $check", fontSize = 13.sp) }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("الأدوار (8): ${skill.roles.joinToString("، ") { it.first }}", fontSize = 13.sp, color = Color(0xFF555555))
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { selectedSkill = skill; screen = "home" },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (selectedSkill?.id == skill.id) "✓ المهارة مختارة — اضغط للعودة" else "✅ استخدام هذه المهارة") }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    } else {
        val service = services[selected]
        LaunchedEffect(selected) { ensureTab(selected); pageError = null; pageLoading = false }
        Column(modifier = Modifier.fillMaxSize()) {
            ScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp) {
                services.forEachIndexed { index, item ->
                    Tab(
                        selected = selected == index,
                        onClick = { ensureTab(index); selected = index },
                        text = { Text(item.name + if (loadedTabs[index] == true) " ✓" else "", fontSize = 13.sp) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFFE8F5E9)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "📌 مثبّتة: ${pinnedTabs.size}/8 — الصفحة تبقى محمّلة كما تركتها، بلا إعادة تحميل ولا إعادة تسجيل دخول.",
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = { services.indices.forEach { ensureTab(it) } }) {
                    Text("تثبيت الكل", fontSize = 12.sp)
                }
            }
            if (service.id == "antigravity") {
                Text(
                    "تنبيه: Antigravity برنامج سطح مكتب فقط — بلا تطبيق أندرويد. من هنا تفتح موقعه الرسمي وتدير جلسة جهازك عن بعد.",
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFFFF3CD)).padding(10.dp),
                    fontSize = 13.sp
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                pinnedTabs.forEach { idx ->
                    AndroidView(
                        factory = { ctx -> getPinnedWebView(ctx, idx) },
                        update = { wv ->
                            if (idx == selected) {
                                webViewRef = wv
                                wv.onResume()
                                wv.resumeTimers()
                            }
                        },
                        // v1.9.1 — الصفحات غير المختارة تبقى بالحجم الكامل
                        // لكن شفافة: WebView بحجم صفر يتجمد رسمه وقد
                        // يبقى أبيض عند العودة إليه بعد التبديل.
                        modifier = if (idx == selected) Modifier.fillMaxSize().zIndex(1f) else Modifier.fillMaxSize().alpha(0f)
                    )
                }
                if (pageLoading) {
                    Text(
                        "⏳ جارٍ تحميل الصفحة…",
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.TopCenter).background(Color(0xFFFFFFFF)).padding(6.dp)
                    )
                }
                if (pageError != null) {
                    Column(
                        modifier = Modifier.fillMaxSize().background(Color(0xFFF5F5F5)).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(pageError ?: "", fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { pageError = null; webViewRef?.reload() }) { Text("↻ إعادة تحميل الصفحة") }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("إن بقيت بيضاء بعد التحديث، جرّب زر «تحديث» بالأسفل أو أعد فتح التبويب.", fontSize = 12.sp, color = Color(0xFF777777))
                    }
                }
                if (selected !in pinnedTabs) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("جارٍ تثبيت صفحة ${service.name}…", fontSize = 15.sp)
                    }
                }
            }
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
