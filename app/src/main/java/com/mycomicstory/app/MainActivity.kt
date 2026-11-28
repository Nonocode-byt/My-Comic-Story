package com.mycomicstory.app

import android.os.Bundle
import android.net.Uri
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CompositionLocalProviderRtl {
                    Surface(modifier = Modifier.fillMaxSize()) { StorySetupScreen() }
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
    val context = LocalContext.current
    val database = remember { StoryDatabase(context.applicationContext) }
    val preferences = remember {
        context.getSharedPreferences("story_preferences", android.content.Context.MODE_PRIVATE)
    }
    val scope = rememberCoroutineScope()

    var idea by remember { mutableStateOf("") }
    var storyTitle by remember { mutableStateOf("") }
    var storyText by remember { mutableStateOf("") }
    var coverImageUri by remember { mutableStateOf("") }
    var coverStyle by remember { mutableStateOf("Classic") }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            coverImageUri = uri.toString()
        }
    }
    var chapters by remember { mutableStateOf(listOf<StoryChapter>()) }
    var characters by remember { mutableStateOf(listOf<StoryCharacter>()) }
    var author by remember { mutableStateOf(preferences.getString("default_author", "") ?: "") }
    var age by remember { mutableStateOf("9–12 سنة") }
    var format by remember { mutableStateOf("قصة مصوّرة") }
    var length by remember { mutableStateOf("متوسطة") }
    var isSeries by remember { mutableStateOf(false) }
    var narration by remember { mutableStateOf(true) }
    var narrator by remember { mutableStateOf("صوت رجل") }
    var speed by remember { mutableStateOf("عادي") }
    var selectedGenres by remember { mutableStateOf(setOf("مغامرات", "فانتازيا")) }
    var currentId by remember { mutableStateOf<Long?>(null) }
    var projects by remember { mutableStateOf(emptyList<StoryProject>()) }
    var saveStatus by remember { mutableStateOf("الحفظ المحلي مفعّل") }
    var watermarkEnabled by remember { mutableStateOf(preferences.getBoolean("watermark_enabled", true)) }
    var watermarkPosition by remember { mutableStateOf(preferences.getString("watermark_position", "أسفل اليمين") ?: "أسفل اليمين") }
    var watermarkSize by remember { mutableStateOf(preferences.getString("watermark_size", "متوسط") ?: "متوسط") }
    var watermarkOpacity by remember { mutableStateOf(preferences.getString("watermark_opacity", "40%") ?: "40%") }

    val pdfExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            val exportProject = StoryProject(
                idea = idea, author = author, age = age, format = format, length = length,
                isSeries = isSeries, narration = narration, narrator = narrator, speed = speed,
                genres = selectedGenres.toList(), title = storyTitle, storyText = storyText,
                coverImageUri = coverImageUri, coverStyle = coverStyle
            )
            scope.launch {
                saveStatus = "جاري تجهيز ملف PDF..."
                try {
                    withContext(Dispatchers.IO) { PdfExporter.write(context, uri, exportProject, chapters, watermarkEnabled, watermarkPosition, watermarkSize, watermarkOpacity.removeSuffix("%").toIntOrNull() ?: 40) }
                    saveStatus = "تم تصدير ملف PDF بنجاح"
                } catch (error: Exception) {
                    saveStatus = "تعذر تصدير PDF: ${error.localizedMessage ?: "خطأ غير معروف"}"
                }
            }
        }
    }

    val genres = listOf(
        "مغامرات", "فانتازيا", "خيال علمي", "غموض", "تحقيق", "كوميديا",
        "تاريخ", "أبطال خارقون", "تعليمية", "حيوانات وطبيعة", "أساطير",
        "دراما", "سفر واستكشاف", "رعب خفيف", "رومانسية مناسبة للعمر"
    )

    LaunchedEffect(Unit) {
        projects = withContext(Dispatchers.IO) { database.getAll() }
    }
    LaunchedEffect(currentId, chapters) {
        val projectId = currentId
        if (projectId != null) {
            delay(600)
            withContext(Dispatchers.IO) { database.replaceChapters(projectId, chapters) }
            saveStatus = "تم حفظ الفصول تلقائيًا"
        }
    }
    LaunchedEffect(currentId, characters) {
        val projectId = currentId
        if (projectId != null) {
            delay(600)
            withContext(Dispatchers.IO) { database.replaceCharacters(projectId, characters) }
            saveStatus = "تم حفظ الشخصيات تلقائيًا"
        }
    }
    LaunchedEffect(author) {
        preferences.edit().putString("default_author", author).apply()
    }
    LaunchedEffect(watermarkEnabled, watermarkPosition, watermarkSize, watermarkOpacity) {
        preferences.edit().putBoolean("watermark_enabled", watermarkEnabled).putString("watermark_position", watermarkPosition).putString("watermark_size", watermarkSize).putString("watermark_opacity", watermarkOpacity).apply()
    }

    LaunchedEffect(idea, storyTitle, storyText, coverImageUri, coverStyle, author, age, format, length, isSeries, narration, narrator, speed, selectedGenres, currentId) {
        if (idea.isNotBlank() && author.isNotBlank() && selectedGenres.isNotEmpty()) {
            delay(800)
            val project = StoryProject(
                idea = idea, author = author, age = age, format = format, length = length,
                isSeries = isSeries, narration = narration, narrator = narrator,
                speed = speed, genres = selectedGenres.toList(),
                title = storyTitle, storyText = storyText, coverImageUri = coverImageUri, coverStyle = coverStyle
            )
            val savedId = withContext(Dispatchers.IO) { database.save(project, currentId) }
            currentId = savedId
            projects = withContext(Dispatchers.IO) { database.getAll() }
            saveStatus = "تم الحفظ تلقائيًا على الجهاز"
        } else {
            saveStatus = "اكتب فكرة القصة واسم المؤلف لتفعيل الحفظ التلقائي"
        }
    }

    fun startNewProject() {
        currentId = null
        idea = ""
        storyTitle = ""
        storyText = ""
        coverImageUri = ""
        coverStyle = "Classic"
        chapters = emptyList()
        characters = emptyList()
        age = "9–12 سنة"
        format = "قصة مصوّرة"
        length = "متوسطة"
        isSeries = false
        narration = true
        narrator = "صوت رجل"
        speed = "عادي"
        selectedGenres = setOf("مغامرات", "فانتازيا")
        saveStatus = "مشروع جديد"
    }

    fun openProject(project: StoryProject) {
        chapters = database.getChapters(project.id)
        characters = database.getCharacters(project.id)
        currentId = project.id
        idea = project.idea
        storyTitle = project.title
        storyText = project.storyText
        coverImageUri = project.coverImageUri
        coverStyle = project.coverStyle
        author = project.author
        age = project.age
        format = project.format
        length = project.length
        isSeries = project.isSeries
        narration = project.narration
        narrator = project.narrator
        speed = project.speed
        selectedGenres = project.genres.toSet()
        saveStatus = "تم فتح المشروع"
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("My Comic Story", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("استوديو إنشاء القصص والروايات وتجهيزها للنشر", style = MaterialTheme.typography.bodyLarge)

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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("مكتبة القصص (${projects.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { startNewProject() }) { Text("مشروع جديد") }
        }
        if (projects.isEmpty()) {
            Text("لسه مفيش مشروعات محفوظة. أول مشروع تكتبه هيتحفظ تلقائيًا هنا.")
        } else {
            projects.forEach { project ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(project.idea.replace("\n", " ").take(90), fontWeight = FontWeight.SemiBold)
                        Text("المؤلف: ${project.author}  •  ${project.age}  •  ${project.format}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openProject(project) }) { Text("فتح") }
                            TextButton(onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { database.delete(project.id) }
                                    projects = withContext(Dispatchers.IO) { database.getAll() }
                                    if (currentId == project.id) startNewProject()
                                }
                            }) { Text("حذف") }
                        }
                    }
                }
            }
        }

        Text("حالة الحفظ: $saveStatus", color = MaterialTheme.colorScheme.primary)
        SectionTitle("بيانات القصة")
        OutlinedTextField(
            value = idea, onValueChange = { idea = it },
            modifier = Modifier.fillMaxWidth(), minLines = 4,
            label = { Text("فكرة القصة (اكتبها بالعربي أو الإنجليزي)") },
            supportingText = { Text("سيتم إعداد المحتوى النهائي باللغة الإنجليزية.") }
        )
        OutlinedTextField(
            value = storyTitle, onValueChange = { storyTitle = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("عنوان القصة (بالإنجليزية)") }
        )
        OutlinedTextField(
            value = author, onValueChange = { author = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("اسم المؤلف") },
            supportingText = { Text("يتم حفظه كاسم افتراضي للمشروعات القادمة.") }
        )

        SectionTitle("تصميم غلاف القصة")
        Text("اختار صورة من جهازك، وحدد شكل الغلاف. العنوان واسم المؤلف يظهران في المعاينة.")
        OutlinedButton(onClick = { coverPicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (coverImageUri.isBlank()) "اختيار صورة الغلاف" else "تغيير صورة الغلاف")
        }
        if (coverImageUri.isNotBlank()) {
            TextButton(onClick = { coverImageUri = "" }) { Text("إزالة صورة الغلاف") }
        }
        ChoiceField("نمط الغلاف", coverStyle, listOf("Classic", "Fantasy", "Adventure", "Mystery")) { coverStyle = it }
        CoverPreview(title = storyTitle, author = author, imageUri = coverImageUri, style = coverStyle)

        SectionTitle("العلامة المائية باسم المؤلف")
        Text("تظهر العلامة المائية داخل صفحات ملف PDF، ويمكنك التحكم في شكلها.")
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("تفعيل العلامة المائية")
            Switch(checked = watermarkEnabled, onCheckedChange = { watermarkEnabled = it })
        }
        if (watermarkEnabled) {
            ChoiceField("مكان العلامة", watermarkPosition, listOf("أسفل اليمين", "أسفل اليسار", "أعلى اليمين", "أعلى اليسار")) { watermarkPosition = it }
            ChoiceField("حجم العلامة", watermarkSize, listOf("صغير", "متوسط", "كبير")) { watermarkSize = it }
            ChoiceField("شفافية العلامة", watermarkOpacity, listOf("20%", "40%", "60%", "80%")) { watermarkOpacity = it }
            Text("النص المستخدم: " + author.ifBlank { "اسم المؤلف" })
        }

        SectionTitle("تصدير القصة")
        Text("يمكنك حفظ الغلاف والقصة والفصول في ملف PDF واحد على جهازك.")
        OutlinedButton(
            onClick = {
                val fileName = (storyTitle.ifBlank { "My-Story" })
                    .replace(Regex("[^A-Za-z0-9_-]"), "_") + ".pdf"
                pdfExporter.launch(fileName)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null && (storyText.isNotBlank() || chapters.isNotEmpty())
        ) { Text("تصدير PDF") }
        if (currentId == null) Text("احفظ المشروع أولًا لتفعيل التصدير.")

        SectionTitle("محرر القصة")
        Text("اكتب أو الصق نص القصة باللغة الإنجليزية. المحرر يحفظ النص تلقائيًا؛ إنشاء النص بالذكاء الاصطناعي لم يُفعّل بعد.")
        OutlinedTextField(
            value = storyText, onValueChange = { storyText = it },
            modifier = Modifier.fillMaxWidth(), minLines = 12,
            label = { Text("Story manuscript (English)") },
            supportingText = { Text("النص محفوظ داخل المشروع ويمكنك الرجوع إليه من مكتبة القصص.") }
        )

        SectionTitle("الفصول")
        Text("قسّم الرواية إلى فصول مستقلة. كل فصل يُحفظ تلقائيًا داخل المشروع.")
        chapters.forEachIndexed { index, chapter ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chapter.title,
                        onValueChange = { value ->
                            chapters = chapters.toMutableList().also { it[index] = it[index].copy(title = value) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("عنوان الفصل ${index + 1} (English)") }
                    )
                    OutlinedTextField(
                        value = chapter.content,
                        onValueChange = { value ->
                            chapters = chapters.toMutableList().also { it[index] = it[index].copy(content = value) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        label = { Text("Chapter text (English)") }
                    )
                    TextButton(onClick = { chapters = chapters.filterIndexed { i, _ -> i != index } }) {
                        Text("حذف الفصل")
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { chapters = chapters + StoryChapter(projectId = currentId ?: 0L, title = "Chapter ${chapters.size + 1}", content = "", position = chapters.size) },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null
        ) { Text("إضافة فصل") }
        if (currentId == null) Text("احفظ فكرة القصة واسم المؤلف أولًا لإضافة الفصول.")

        SectionTitle("الشخصيات")
        Text("سجّل أسماء الشخصيات ووصفها للحفاظ على ثباتها أثناء كتابة القصة.")
        characters.forEachIndexed { index, character ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = character.name,
                        onValueChange = { value ->
                            characters = characters.toMutableList().also { it[index] = it[index].copy(name = value) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Character name (English)") }
                    )
                    OutlinedTextField(
                        value = character.description,
                        onValueChange = { value ->
                            characters = characters.toMutableList().also { it[index] = it[index].copy(description = value) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        label = { Text("Character description (English)") }
                    )
                    TextButton(onClick = { characters = characters.filterIndexed { i, _ -> i != index } }) {
                        Text("حذف الشخصية")
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { characters = characters + StoryCharacter(projectId = currentId ?: 0L, name = "", description = "") },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null
        ) { Text("إضافة شخصية") }
        if (currentId == null) Text("احفظ المشروع أولًا لتفعيل سجل الشخصيات والفصول.")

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
        Button(onClick = { startNewProject() }, modifier = Modifier.fillMaxWidth()) {
            Text("بدء مشروع جديد")
        }
        Spacer(Modifier.height(8.dp))
    }
}


@Composable
private fun CoverPreview(title: String, author: String, imageUri: String, style: String) {
    val background = when (style) {
        "Fantasy" -> Color(0xFF26345D)
        "Adventure" -> Color(0xFF8A4B24)
        "Mystery" -> Color(0xFF292929)
        else -> Color(0xFF315B58)
    }
    Box(
        modifier = Modifier.fillMaxWidth().height(420.dp).background(background).padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (imageUri.isNotBlank()) {
            AndroidView(
                factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP; setImageURI(Uri.parse(imageUri)) } },
                update = { view -> view.setImageURI(Uri.parse(imageUri)) },
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0x88000000)).padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("A STORY", color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text(title.ifBlank { "YOUR STORY TITLE" }, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("by " + author.ifBlank { "AUTHOR NAME" }, color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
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
                        onClick = { onSelected(option); expanded = false }
                    )
                }
            }
        }
    }
}
