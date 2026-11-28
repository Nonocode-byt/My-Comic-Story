package com.mycomicstory.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CompositionLocalProviderRtl {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        StorySetupScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun CompositionLocalProviderRtl(content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        content = content
    )
}

@Composable
private fun StorySetupScreen() {
    var idea by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("9–12 سنة") }
    var format by remember { mutableStateOf("قصة مصوّرة") }
    var length by remember { mutableStateOf("متوسطة") }
    var isSeries by remember { mutableStateOf(false) }
    var narration by remember { mutableStateOf(true) }
    var narrator by remember { mutableStateOf("صوت رجل") }
    var speed by remember { mutableStateOf("عادي") }
    var selectedGenres by remember { mutableStateOf(setOf("مغامرات", "فانتازيا")) }

    val genres = listOf(
        "مغامرات", "فانتازيا", "خيال علمي", "غموض", "تحقيق",
        "كوميديا", "تاريخ", "أبطال خارقون", "تعليمية", "حيوانات وطبيعة",
        "أساطير", "دراما", "سفر واستكشاف", "رعب خفيف", "رومانسية مناسبة للعمر"
    )

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "My Comic Story",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "استوديو إنشاء القصص والروايات وتجهيزها للنشر",
            style = MaterialTheme.typography.bodyLarge
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("لغة التطبيق: العربية", fontWeight = FontWeight.SemiBold)
                Text("لغة إنشاء القصص والروايات: الإنجليزية فقط")
                Text("الاستخدام: شخصي — وحفظ المشروعات على جهازك")
            }
        }

        SectionTitle("بيانات القصة")
        OutlinedTextField(
            value = idea,
            onValueChange = { idea = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            label = { Text("فكرة القصة (اكتبها بالعربي أو الإنجليزي)") },
            supportingText = { Text("سيتم إعداد المحتوى النهائي باللغة الإنجليزية.") }
        )
        OutlinedTextField(
            value = author,
            onValueChange = { author = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("اسم المؤلف") },
            supportingText = { Text("سيُستخدم افتراضيًا على الغلاف والعلامة المائية.") }
        )

        SectionTitle("إعدادات الإنشاء")
        ChoiceField("الفئة العمرية", age, listOf("3–5 سنوات", "6–8 سنوات", "9–12 سنة", "13–17 سنة", "18 سنة فأكثر")) { age = it }
        ChoiceField("نوع العمل", format, listOf("قصة مصوّرة", "رواية نصية")) { format = it }
        ChoiceField("طول القصة", length, listOf("قصيرة", "متوسطة", "طويلة", "مخصص لاحقًا")) { length = it }

        Text("أنواع القصص (يمكن اختيار أكثر من نوع)", fontWeight = FontWeight.SemiBold)
        genres.forEach { genre ->
            FilterChip(
                selected = genre in selectedGenres,
                onClick = {
                    selectedGenres = if (genre in selectedGenres) selectedGenres - genre
                    else selectedGenres + genre
                },
                label = { Text(genre) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("إنشاء سلسلة قصص مترابطة", fontWeight = FontWeight.SemiBold)
            Switch(checked = isSeries, onCheckedChange = { isSeries = it })
        }
        Text("السلسلة تحتفظ بالشخصيات والعالم والأحداث السابقة لتقليل التناقضات.")

        SectionTitle("النسخة الصوتية")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("تفعيل إعدادات الراوي")
            Switch(checked = narration, onCheckedChange = { narration = it })
        }
        if (narration) {
            ChoiceField("نوع الصوت", narrator, listOf("صوت رجل", "صوت امرأة")) { narrator = it }
            ChoiceField("سرعة القراءة", speed, listOf("بطيئة", "عادي", "سريعة")) { speed = it }
            Text("توافر الأصوات وتصدير ملف صوتي يعتمد على محرك النطق المثبت على الجهاز.")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("مراجعة الجودة قبل النشر", fontWeight = FontWeight.SemiBold)
                Text("• تدقيق Spelling وGrammar وPunctuation.")
                Text("• مراجعة منطق الأحداث واتساق الشخصيات.")
                Text("• مراجعة نهائية للنص والغلاف والحوار.")
                Text("لن تُعتبر القصة جاهزة قبل مراجعتك واعتمادك.")
            }
        }

        Button(
            onClick = { },
            modifier = Modifier.fillMaxWidth(),
            enabled = idea.isNotBlank() && author.isNotBlank() && selectedGenres.isNotEmpty()
        ) {
            Text("حفظ إعدادات المشروع — قيد التطوير")
        }
        Text(
            "تنبيه: شاشة الإعدادات دي بداية التنفيذ؛ إنشاء المحتوى والحفظ والتصدير الفعلي هيتنفذوا في المراحل التالية.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun ChoiceField(
    label: String,
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(selected)
                    Text("⌄")
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
