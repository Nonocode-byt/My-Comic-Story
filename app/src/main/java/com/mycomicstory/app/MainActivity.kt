package com.mycomicstory.app

import android.os.Bundle
import android.net.Uri
import android.graphics.Bitmap
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import java.util.UUID
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val MAX_PROJECT_TEXT_CHARS = 500_000
private const val MAX_FIELD_CHARS = 200_000
private const val MAX_CHAPTERS = 50
private const val MAX_CHARACTERS = 100
private const val MAX_LIBRARY_ITEMS = 100
private const val MAX_EDITOR_PROJECT_ITEMS = 20
private const val ACTIVE_DRAFT_ID_KEY = "active_draft_id"

private data class ProjectDraftSnapshot(
    val projectId: Long?,
    val project: StoryProject,
    val chapters: List<StoryChapter>,
    val characters: List<StoryCharacter>,
    val seriesBible: SeriesBible
)

private val draftDatabaseMutex = Mutex()
@Volatile private var pendingLifecycleSave: Deferred<Long>? = null

private fun persistDraftToDatabase(database: StoryDatabase, draft: ProjectDraftSnapshot): Long =
    database.saveDraft(draft.project, draft.projectId, draft.chapters, draft.characters, draft.seriesBible)

private fun scheduleLifecycleSave(
    database: StoryDatabase,
    preferences: android.content.SharedPreferences,
    draft: ProjectDraftSnapshot
) {
    val previous = pendingLifecycleSave
    val job = CoroutineScope(SupervisorJob() + Dispatchers.IO).async(start = CoroutineStart.LAZY) {
        runCatching { previous?.await() }
        val id = draftDatabaseMutex.withLock { persistDraftToDatabase(database, draft) }
        preferences.edit().putLong(ACTIVE_DRAFT_ID_KEY, id).commit()
        id
    }
    pendingLifecycleSave = job
    job.start()
}

private suspend fun awaitLifecycleSave(): Long? {
    val pending = pendingLifecycleSave ?: return null
    try {
        return pending.await()
    } finally {
        if (pendingLifecycleSave === pending) pendingLifecycleSave = null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = scheme) {
                CompositionLocalProviderRtl {
                    Surface(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) { StorySetupScreen() }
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

    var idea by rememberSaveable { mutableStateOf("") }
    var storyTitle by rememberSaveable { mutableStateOf("") }
    var storyText by remember { mutableStateOf("") }
    var coverImageUri by rememberSaveable { mutableStateOf("") }
    var coverStyle by rememberSaveable { mutableStateOf("Classic") }
    var saveStatus by remember { mutableStateOf("الحفظ المحلي مفعّل") }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                coverImageUri = uri.toString()
                saveStatus = "تم اختيار صورة الغلاف"
            } catch (error: Exception) {
                saveStatus = "تعذر حفظ صلاحية صورة الغلاف: ${error.localizedMessage ?: "خطأ"}"
            }
        }
    }
    var chapters by remember { mutableStateOf(listOf<StoryChapter>()) }
    var characters by remember { mutableStateOf(listOf<StoryCharacter>()) }
    var seriesBible by remember { mutableStateOf(SeriesBible()) }
    var author by rememberSaveable { mutableStateOf(preferences.getString("default_author", "") ?: "") }
    var age by rememberSaveable { mutableStateOf("9–12 سنة") }
    var format by rememberSaveable { mutableStateOf("قصة مصوّرة") }
    var length by rememberSaveable { mutableStateOf("متوسطة") }
    var isSeries by rememberSaveable { mutableStateOf(false) }
    var seriesPart by rememberSaveable { mutableStateOf("1") }
    var folderTreeUri by rememberSaveable { mutableStateOf(preferences.getString("story_folder_tree_uri", null) ?: "") }
    var narration by rememberSaveable { mutableStateOf(true) }
    var narrator by rememberSaveable { mutableStateOf("صوت رجل") }
    var speed by rememberSaveable { mutableStateOf("عادي") }
    val genreSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })
    var selectedGenres by rememberSaveable(stateSaver = genreSaver) { mutableStateOf(setOf("مغامرات", "فانتازيا")) }
    var currentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var publicationId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var editorStateReady by rememberSaveable { mutableStateOf(false) }
    var projectGeneration by remember { mutableStateOf(0) }
    var initialLoadComplete by remember { mutableStateOf(false) }
    var initialLoadError by remember { mutableStateOf<String?>(null) }
    var loadAttempt by remember { mutableStateOf(0) }
    var projectTransitionInProgress by remember { mutableStateOf(false) }
    var showLibrary by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteProject by remember { mutableStateOf<StoryProject?>(null) }
    var chapterCounts by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var projects by remember { mutableStateOf(emptyList<StoryProject>()) }
    var validationReport by remember { mutableStateOf<StoryValidationReport?>(null) }
    var chapterValidationReport by remember { mutableStateOf<Pair<Int, StoryValidationReport>?>(null) }
    var storyPrompt by remember { mutableStateOf("") }
    var chapterPrompt by remember { mutableStateOf("") }
    var watermarkEnabled by remember { mutableStateOf(preferences.getBoolean("watermark_enabled", true)) }
    var watermarkPosition by remember { mutableStateOf(preferences.getString("watermark_position", "أسفل اليمين") ?: "أسفل اليمين") }
    var watermarkSize by remember { mutableStateOf(preferences.getString("watermark_size", "متوسط") ?: "متوسط") }
    var watermarkOpacity by remember { mutableStateOf(preferences.getString("watermark_opacity", "40%") ?: "40%") }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                folderTreeUri = uri.toString()
                preferences.edit().putString("story_folder_tree_uri", folderTreeUri).apply()
                saveStatus = "تم اختيار مجلد الحفظ الرئيسي"
            } catch (error: Exception) {
                saveStatus = "تعذر حفظ صلاحية المجلد: ${error.localizedMessage}"
            }
        }
    }

    fun draftTextCharacterCount(): Long =
        idea.length.toLong() + storyTitle.length + author.length + storyText.length +
            chapters.sumOf { it.title.length.toLong() + it.content.length } +
            characters.sumOf { it.name.length.toLong() + it.description.length } +
            listOf(
                seriesBible.worldSetting, seriesBible.worldRules, seriesBible.timeline,
                seriesBible.characterRelationships, seriesBible.establishedEvents,
                seriesBible.unresolvedThreads, seriesBible.terminology
            ).sumOf { it.length.toLong() }

    fun updateDraftText(oldValue: String, newValue: String, maxFieldChars: Int, fieldName: String, update: (String) -> Unit) {
        val proposedTotal = draftTextCharacterCount() - oldValue.length + newValue.length
        if (newValue.length <= maxFieldChars && proposedTotal <= MAX_PROJECT_TEXT_CHARS) {
            update(newValue)
        } else {
            saveStatus = "تجاوز حد النص الآمن في $fieldName. احذف جزءًا قبل إضافة المزيد."
        }
    }

    val genres = listOf(
        "مغامرات", "فانتازيا", "خيال علمي", "غموض", "تحقيق", "كوميديا",
        "تاريخ", "أبطال خارقون", "تعليمية", "حيوانات وطبيعة", "أساطير",
        "دراما", "سفر واستكشاف", "رعب خفيف", "رومانسية مناسبة للعمر"
    )

    fun draftSnapshot() = ProjectDraftSnapshot(
        projectId = currentId,
        project = StoryProject(
            idea = idea, author = author, age = age, format = format, length = length,
            isSeries = isSeries, narration = narration, narrator = narrator, speed = speed,
            genres = selectedGenres.toList(), title = storyTitle, storyText = storyText,
            coverImageUri = coverImageUri, coverStyle = coverStyle, seriesPart = seriesPart,
            publicationId = publicationId
        ),
        chapters = chapters.toList(),
        characters = characters.toList(),
        seriesBible = seriesBible
    )
    val latestDraft = rememberUpdatedState(draftSnapshot())

    suspend fun persistCurrentDraft(force: Boolean = false): Long? {
        if (currentId == null && !showLibrary) {
            val savedId = awaitLifecycleSave()
                ?: preferences.getLong(ACTIVE_DRAFT_ID_KEY, 0L).takeIf { it > 0 }
            if (savedId != null) currentId = savedId
        }
        val hasContent = idea.isNotBlank() || storyTitle.isNotBlank() || storyText.isNotBlank() ||
            coverImageUri.isNotBlank() || chapters.isNotEmpty() || characters.isNotEmpty() ||
            seriesBible.toPromptContext().isNotBlank()
        if (!force && currentId == null && (idea.isBlank() || author.isBlank())) return currentId
        if (force && currentId == null && !hasContent) return null

        val snapshot = draftSnapshot()
        val selectedFolder = folderTreeUri
        val (savedId, folderError) = draftDatabaseMutex.withLock {
            withContext(Dispatchers.IO) {
                val id = persistDraftToDatabase(database, snapshot)
                val error = if (selectedFolder.isNotBlank()) {
                    try {
                        StoryFolderStorage.saveProject(
                            context, Uri.parse(selectedFolder), snapshot.project.copy(id = id),
                            snapshot.chapters, snapshot.characters
                        )
                        null
                    } catch (failure: Exception) {
                        failure.localizedMessage ?: "خطأ"
                    }
                } else null
                id to error
            }
        }
        currentId = savedId
        projects = withContext(Dispatchers.IO) { database.getAllSummaries() }
        chapterCounts = withContext(Dispatchers.IO) { database.getChapterCounts() }
        saveStatus = when {
            folderError != null -> "تم الحفظ داخل التطبيق، وتعذر تحديث مجلد الملفات: $folderError"
            selectedFolder.isNotBlank() -> "تم الحفظ تلقائيًا داخل مجلد القصة"
            else -> "تم الحفظ تلقائيًا داخل التطبيق — اختر مجلدًا للحفظ الخارجي"
        }
        return savedId
    }

    fun applyProject(
        project: StoryProject,
        loadedChapters: List<StoryChapter>,
        loadedCharacters: List<StoryCharacter>,
        loadedBible: SeriesBible
    ) {
        showLibrary = false
        editorStateReady = true
        projectGeneration++
        currentId = project.id
        publicationId = project.publicationId
        preferences.edit().putLong(ACTIVE_DRAFT_ID_KEY, project.id).apply()
        chapters = loadedChapters
        characters = loadedCharacters
        seriesBible = loadedBible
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
        validationReport = null
        chapterValidationReport = null
        storyPrompt = ""
        chapterPrompt = ""
        saveStatus = "تم فتح المشروع"
    }

    fun resetEditor(returnToLibrary: Boolean = false) {
        showLibrary = returnToLibrary
        editorStateReady = true
        projectGeneration++
        currentId = null
        publicationId = UUID.randomUUID().toString()
        preferences.edit().remove(ACTIVE_DRAFT_ID_KEY).apply()
        idea = ""
        storyTitle = ""
        storyText = ""
        coverImageUri = ""
        coverStyle = "Classic"
        chapters = emptyList()
        characters = emptyList()
        seriesBible = SeriesBible()
        age = "9–12 سنة"
        format = "قصة مصوّرة"
        length = "متوسطة"
        isSeries = false
        narration = true
        narrator = "صوت رجل"
        speed = "عادي"
        selectedGenres = setOf("مغامرات", "فانتازيا")
        validationReport = null
        chapterValidationReport = null
        storyPrompt = ""
        chapterPrompt = ""
        saveStatus = "مشروع جديد"
    }

    fun startNewProject() {
        if (projectTransitionInProgress) return
        projectTransitionInProgress = true
        scope.launch {
            try {
                persistCurrentDraft(force = true)
                resetEditor()
            } catch (error: Exception) {
                saveStatus = "تعذر حفظ المشروع الحالي: ${error.localizedMessage ?: "خطأ"}"
            } finally {
                projectTransitionInProgress = false
            }
        }
    }

    fun openProject(project: StoryProject) {
        if (projectTransitionInProgress) return
        projectTransitionInProgress = true
        scope.launch {
            try {
                persistCurrentDraft(force = true)
                val details = withContext(Dispatchers.IO) {
                    val fullProject = database.getProject(project.id)
                        ?: throw IllegalStateException("المشروع غير موجود في قاعدة البيانات.")
                    fullProject to Triple(
                        database.getChapters(project.id),
                        database.getCharacters(project.id),
                        database.getSeriesBible(project.id)
                    )
                }
                applyProject(details.first, details.second.first, details.second.second, details.second.third)
            } catch (error: Exception) {
                saveStatus = "تعذر فتح المشروع: ${error.localizedMessage ?: "خطأ"}"
            } finally {
                projectTransitionInProgress = false
            }
        }
    }

    fun deleteProject(project: StoryProject) {
        pendingDeleteProject = null
        val deletingCurrent = currentId == project.id
        if (deletingCurrent) projectTransitionInProgress = true
        scope.launch {
            try {
                draftDatabaseMutex.withLock {
                    withContext(Dispatchers.IO) { database.delete(project.id) }
                }
                if (deletingCurrent) resetEditor(returnToLibrary = showLibrary)
                projects = withContext(Dispatchers.IO) { database.getAllSummaries() }
                chapterCounts = withContext(Dispatchers.IO) { database.getChapterCounts() }
                saveStatus = "تم حذف المشروع من التطبيق. أي ملفات صُدّرت إلى المجلد الخارجي لم تُحذف."
            } catch (error: Exception) {
                saveStatus = "تعذر حذف المشروع: ${error.localizedMessage ?: "خطأ"}"
            } finally {
                if (deletingCurrent) projectTransitionInProgress = false
            }
        }
    }

    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val snapshot = latestDraft.value
                val hasContent = snapshot.project.idea.isNotBlank() || snapshot.project.title.isNotBlank() ||
                    snapshot.project.storyText.isNotBlank() || snapshot.project.coverImageUri.isNotBlank() ||
                    snapshot.chapters.isNotEmpty() || snapshot.characters.isNotEmpty() ||
                    snapshot.seriesBible.toPromptContext().isNotBlank()
                if (hasContent || snapshot.projectId != null) {
                    scheduleLifecycleSave(database, preferences, snapshot)
                }
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(loadAttempt) {
        initialLoadError = null
        try {
            val lifecycleSavedId = awaitLifecycleSave()
            val restoreId = currentId.takeIf { !showLibrary }
                ?: if (!showLibrary) {
                    (lifecycleSavedId ?: preferences.getLong(ACTIVE_DRAFT_ID_KEY, 0L)).takeIf { it > 0 }
                } else null
            val loaded = draftDatabaseMutex.withLock {
                withContext(Dispatchers.IO) {
                    val loadedProjects = database.getAllSummaries()
                    val loadedCounts = database.getChapterCounts()
                    val activeProject = restoreId?.let { id ->
                        database.getProject(id)?.let { project ->
                            project to Triple(
                                database.getChapters(id),
                                database.getCharacters(id),
                                database.getSeriesBible(id)
                            )
                        }
                    }
                    Triple(loadedProjects, loadedCounts, activeProject)
                }
            }
            projects = loaded.first
            chapterCounts = loaded.second
            val active = loaded.third
            if (active != null) {
                if (editorStateReady) {
                    currentId = active.first.id
                    publicationId = active.first.publicationId
                    preferences.edit().putLong(ACTIVE_DRAFT_ID_KEY, active.first.id).apply()
                    chapters = active.second.first
                    characters = active.second.second
                    seriesBible = active.second.third
                } else {
                    applyProject(active.first, active.second.first, active.second.second, active.second.third)
                }
            } else if (restoreId != null) {
                currentId = null
                preferences.edit().remove(ACTIVE_DRAFT_ID_KEY).apply()
                showLibrary = true
                saveStatus = "المشروع المحفوظ غير موجود في قاعدة البيانات."
            }
            initialLoadComplete = true
        } catch (error: Exception) {
            initialLoadError = error.localizedMessage ?: "خطأ غير معروف"
            saveStatus = "تعذر تحميل المشروعات: $initialLoadError"
        }
    }
    LaunchedEffect(author) {
        preferences.edit().putString("default_author", author).apply()
    }
    LaunchedEffect(watermarkEnabled, watermarkPosition, watermarkSize, watermarkOpacity) {
        preferences.edit().putBoolean("watermark_enabled", watermarkEnabled).putString("watermark_position", watermarkPosition).putString("watermark_size", watermarkSize).putString("watermark_opacity", watermarkOpacity).apply()
    }

    LaunchedEffect(idea, storyTitle, age, format, length, selectedGenres, isSeries, seriesPart, storyText, chapters, characters, seriesBible) {
        projectGeneration++
        storyPrompt = ""
        chapterPrompt = ""
        validationReport = null
        chapterValidationReport = null
    }

    LaunchedEffect(initialLoadComplete, projectTransitionInProgress, idea, storyTitle, storyText, coverImageUri, coverStyle, author, age, format, length, isSeries, seriesPart, narration, narrator, speed, selectedGenres, currentId, chapters, characters, seriesBible, folderTreeUri) {
        if (!initialLoadComplete || projectTransitionInProgress) return@LaunchedEffect
        if ((idea.isNotBlank() && author.isNotBlank()) || currentId != null) {
            delay(800)
            try {
                persistCurrentDraft()
            } catch (error: Exception) {
                saveStatus = "تعذر الحفظ التلقائي: ${error.localizedMessage ?: "خطأ"}"
            }
        } else {
            saveStatus = "اكتب فكرة القصة واسم المؤلف لتفعيل الحفظ التلقائي"
        }
    }

    if (projectTransitionInProgress) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            title = { Text("جاري حفظ المشروع") },
            text = { Text("انتظر لحظة قبل تبديل المشروع.") },
            confirmButton = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        )
    }

    if (!initialLoadComplete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            title = { Text(if (initialLoadError == null) "جاري تحميل المشروعات" else "تعذر تحميل المشروعات") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (initialLoadError == null) CircularProgressIndicator()
                    Text(initialLoadError ?: "لن يتم تفعيل الحفظ حتى تنتهي القراءة بأمان.")
                }
            },
            confirmButton = {
                if (initialLoadError != null) {
                    TextButton(onClick = { loadAttempt++ }) { Text("إعادة المحاولة") }
                }
            },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        )
    }
    pendingDeleteProject?.let { project ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            title = { Text("تأكيد حذف المشروع") },
            text = {
                Text("هل أنت متأكد من حذف «${project.title.ifBlank { project.idea.take(50) }}» من التطبيق؟ سيُحذف محتوى المشروع المحفوظ محليًا، أما الملفات المصدّرة إلى المجلد الخارجي فستبقى.")
            },
            confirmButton = {
                TextButton(onClick = { deleteProject(project) }) { Text("حذف المشروع") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProject = null }) { Text("إلغاء") }
            }
        )
    }

    BackHandler(enabled = !showLibrary && initialLoadComplete && !projectTransitionInProgress) {
        projectTransitionInProgress = true
        scope.launch {
            try {
                persistCurrentDraft(force = true)
                projects = withContext(Dispatchers.IO) { database.getAllSummaries() }
                chapterCounts = withContext(Dispatchers.IO) { database.getChapterCounts() }
                showLibrary = true
            } catch (error: Exception) {
                saveStatus = "تعذر حفظ المشروع قبل العودة للمكتبة: ${error.localizedMessage ?: "خطأ"}"
            } finally {
                projectTransitionInProgress = false
            }
        }
    }

    if (showLibrary) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("My Comic Story", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("مكتبة مشاريعك — كل قصصك ورواياتك في مكان واحد")
            Button(onClick = { startNewProject() }, modifier = Modifier.fillMaxWidth()) {
                Text("+ إنشاء مشروع جديد")
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(100) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("ابحث باسم القصة أو الفكرة أو المؤلف") }
            )
            Text("المشاريع المحفوظة: ${projects.size}", fontWeight = FontWeight.SemiBold)
            val visibleProjects = projects.filter { project ->
                val query = searchQuery.trim()
                query.isBlank() || listOf(project.title, project.idea, project.author, project.format)
                    .any { it.contains(query, ignoreCase = true) }
            }
            if (visibleProjects.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (projects.isEmpty()) "لسه مفيش مشاريع محفوظة" else "مفيش نتائج مطابقة للبحث")
                        Text(if (projects.isEmpty()) "ابدأ أول قصة ليك من زر إنشاء مشروع جديد." else "جرّب كلمة بحث مختلفة.")
                    }
                }
            } else {
                visibleProjects.take(MAX_LIBRARY_ITEMS).forEach { project ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (project.coverImageUri.isNotBlank()) {
                                Text("يوجد غلاف محفوظ")
                            }
                            Text(
                                project.title.ifBlank { project.idea.replace("\\n", " ").take(72).ifBlank { "مشروع بدون عنوان" } },
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("المؤلف: ${project.author.ifBlank { "غير محدد" }}")
                            Text("${project.format} • ${project.age} • ${project.length}")
                            Text(if (project.isSeries) "سلسلة — الجزء ${project.seriesPart}" else "قصة مستقلة")
                            Text("آخر تعديل: " + java.text.SimpleDateFormat("yyyy/MM/dd  HH:mm", java.util.Locale.getDefault()).format(java.util.Date(project.updatedAt)))
                            Text("عدد الفصول: ${chapterCounts[project.id] ?: 0}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { openProject(project) }) { Text("فتح المشروع") }
                                TextButton(onClick = { pendingDeleteProject = project }) { Text("حذف") }
                            }
                        }
                    }
                }
                if (visibleProjects.size > MAX_LIBRARY_ITEMS) {
                    Text("يظهر أول ${MAX_LIBRARY_ITEMS} مشروعًا فقط. استخدم البحث لتضييق النتائج.")
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تحرير المشروع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = {
                if (!projectTransitionInProgress) {
                    projectTransitionInProgress = true
                    scope.launch {
                        try {
                            persistCurrentDraft(force = true)
                            projects = withContext(Dispatchers.IO) { database.getAllSummaries() }
                            chapterCounts = withContext(Dispatchers.IO) { database.getChapterCounts() }
                            showLibrary = true
                        } catch (error: Exception) {
                            saveStatus = "تعذر حفظ المشروع قبل فتح المكتبة: ${error.localizedMessage ?: "خطأ"}"
                        } finally {
                            projectTransitionInProgress = false
                        }
                    }
                }
            }) { Text("المكتبة") }
        }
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
            projects.take(MAX_EDITOR_PROJECT_ITEMS).forEach { project ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(project.idea.replace("\n", " ").take(90), fontWeight = FontWeight.SemiBold)
                        Text("المؤلف: ${project.author}  •  ${project.age}  •  ${project.format}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openProject(project) }) { Text("فتح") }
                            TextButton(onClick = { pendingDeleteProject = project }) { Text("حذف") }
                        }
                    }
                }
            }
            if (projects.size > MAX_EDITOR_PROJECT_ITEMS) {
                Text("المشروعات المعروضة هنا محدودة. افتح المكتبة واستخدم البحث للوصول للباقي.")
            }
        }

        Text("حالة الحفظ: $saveStatus", color = MaterialTheme.colorScheme.primary)
        SectionTitle("بيانات القصة")
        OutlinedTextField(
            value = idea, onValueChange = { value -> updateDraftText(idea, value, 20_000, "فكرة القصة") { idea = it } },
            modifier = Modifier.fillMaxWidth(), minLines = 4,
            label = { Text("فكرة القصة (اكتبها بالعربي أو الإنجليزي)") },
            supportingText = { Text("سيتم إعداد المحتوى النهائي باللغة الإنجليزية. ${idea.length}/20000") }
        )
        OutlinedTextField(
            value = storyTitle,
            onValueChange = { value -> updateDraftText(storyTitle, value, 300, "العنوان") { storyTitle = it } },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
            label = { Text("عنوان القصة (بالإنجليزية)") }
        )
        OutlinedTextField(
            value = author,
            onValueChange = { value -> updateDraftText(author, value, 120, "اسم المؤلف") { author = it } },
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

        SectionTitle("مجلد حفظ القصص")
        Text("اختار المجلد الرئيسي مرة واحدة. التطبيق هيعمل داخله مجلد My Comic Story وينظم القصص والأجزاء تلقائيًا.")
        OutlinedButton(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (folderTreeUri.isBlank()) "اختيار مكان المجلد الرئيسي" else "تغيير مكان مجلد الحفظ")
        }
        Text(if (folderTreeUri.isBlank()) "لم يتم اختيار مجلد خارجي بعد." else "تم تحديد مكان الحفظ التلقائي.")

        SectionTitle("تصدير القصة")
        Text("يتم حفظ نص القصة والغلاف تلقائيًا داخل مجلدها، ويمكن تصدير PDF إلى نفس المكان.")
        if (isSeries) {
            OutlinedTextField(
                value = seriesPart,
                onValueChange = { seriesPart = it.filter { ch -> ch.isDigit() }.take(3) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("رقم الجزء في السلسلة") }
            )
        }
        OutlinedButton(
            onClick = {
                val tree = folderTreeUri
                if (tree.isNotBlank()) {
                    val project = StoryProject(
                        id = currentId ?: 0L, idea = idea, author = author, age = age, format = format, length = length,
                        isSeries = isSeries, narration = narration, narrator = narrator, speed = speed,
                        genres = selectedGenres.toList(), title = storyTitle, storyText = storyText,
                        coverImageUri = coverImageUri, coverStyle = coverStyle, seriesPart = seriesPart
                    )
                    val chapterSnapshot = chapters.toList()
                    scope.launch {
                        saveStatus = "جاري إنشاء ملف PDF داخل مجلد القصة..."
                        try {
                            val savedId = persistCurrentDraft(force = true)
                                ?: throw IllegalStateException("احفظ المشروع أولًا قبل التصدير.")
                            val exportProject = withContext(Dispatchers.IO) { database.getProject(savedId) }
                                ?: throw IllegalStateException("تعذر قراءة المشروع المحفوظ للتصدير.")
                            withContext(Dispatchers.IO) {
                                val target = StoryFolderStorage.createPdf(context, Uri.parse(tree), exportProject)
                                try {
                                    PdfExporter.write(context, target.temporaryUri, exportProject, chapterSnapshot, watermarkEnabled, watermarkPosition, watermarkSize, watermarkOpacity.removeSuffix("%").toIntOrNull() ?: 40)
                                    StoryFolderStorage.commitExport(context, target)
                                } catch (error: Exception) {
                                    StoryFolderStorage.discardExport(context, target)
                                    throw error
                                }
                            }
                            saveStatus = "تم تصدير PDF داخل مجلد القصة بنجاح"
                        } catch (error: Exception) {
                            saveStatus = "تعذر تصدير PDF: ${error.localizedMessage ?: "خطأ غير معروف"}"
                        }
                    }
                } else saveStatus = "اختار مجلد الحفظ الرئيسي أولًا"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null && folderTreeUri.isNotBlank() && (storyText.isNotBlank() || chapters.isNotEmpty())
        ) { Text("تصدير PDF داخل مجلد القصة") }
        OutlinedButton(
            onClick = {
                val tree = folderTreeUri
                if (tree.isNotBlank()) {
                    val project = StoryProject(
                        id = currentId ?: 0L, idea = idea, author = author, age = age, format = format, length = length,
                        isSeries = isSeries, narration = narration, narrator = narrator, speed = speed,
                        genres = selectedGenres.toList(), title = storyTitle, storyText = storyText,
                        coverImageUri = coverImageUri, coverStyle = coverStyle, seriesPart = seriesPart
                    )
                    val chapterSnapshot = chapters.toList()
                    scope.launch {
                        saveStatus = "جاري إنشاء ملف EPUB..."
                        try {
                            val savedId = persistCurrentDraft(force = true)
                                ?: throw IllegalStateException("احفظ المشروع أولًا قبل التصدير.")
                            val exportProject = withContext(Dispatchers.IO) { database.getProject(savedId) }
                                ?: throw IllegalStateException("تعذر قراءة المشروع المحفوظ للتصدير.")
                            withContext(Dispatchers.IO) {
                                val target = StoryFolderStorage.createEpub(context, Uri.parse(tree), exportProject)
                                try {
                                    EpubExporter.write(context, target.temporaryUri, exportProject, chapterSnapshot)
                                    StoryFolderStorage.commitExport(context, target)
                                } catch (error: Exception) {
                                    StoryFolderStorage.discardExport(context, target)
                                    throw error
                                }
                            }
                            saveStatus = "تم تصدير EPUB بنجاح — الكتاب قابل لإعادة تدفق النص حسب حجم الشاشة"
                        } catch (error: Exception) {
                            saveStatus = "تعذر تصدير EPUB: ${error.localizedMessage ?: "خطأ غير معروف"}"
                        }
                    }
                } else saveStatus = "اختار مجلد الحفظ الرئيسي أولًا"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null && folderTreeUri.isNotBlank() && (storyText.isNotBlank() || chapters.isNotEmpty())
        ) { Text("تصدير EPUB داخل مجلد القصة") }
        OutlinedButton(
            onClick = {
                val tree = folderTreeUri
                if (tree.isNotBlank()) {
                    val project = StoryProject(
                        id = currentId ?: 0L, idea = idea, author = author, age = age, format = format, length = length,
                        isSeries = isSeries, narration = narration, narrator = narrator, speed = speed,
                        genres = selectedGenres.toList(), title = storyTitle, storyText = storyText,
                        coverImageUri = coverImageUri, coverStyle = coverStyle, seriesPart = seriesPart
                    )
                    val chapterSnapshot = chapters.toList()
                    scope.launch {
                        saveStatus = "جاري إنشاء ملف DOCX..."
                        try {
                            val savedId = persistCurrentDraft(force = true)
                                ?: throw IllegalStateException("احفظ المشروع أولًا قبل التصدير.")
                            val exportProject = withContext(Dispatchers.IO) { database.getProject(savedId) }
                                ?: throw IllegalStateException("تعذر قراءة المشروع المحفوظ للتصدير.")
                            withContext(Dispatchers.IO) {
                                val target = StoryFolderStorage.createDocx(context, Uri.parse(tree), exportProject)
                                try {
                                    DocxExporter.write(context, target.temporaryUri, exportProject, chapterSnapshot)
                                    StoryFolderStorage.commitExport(context, target)
                                } catch (error: Exception) {
                                    StoryFolderStorage.discardExport(context, target)
                                    throw error
                                }
                            }
                            saveStatus = "تم تصدير DOCX بنجاح — الملف قابل للتحرير في Word"
                        } catch (error: Exception) {
                            saveStatus = "تعذر تصدير DOCX: ${error.localizedMessage ?: "خطأ غير معروف"}"
                        }
                    }
                } else saveStatus = "اختار مجلد الحفظ الرئيسي أولًا"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null && folderTreeUri.isNotBlank() && (storyText.isNotBlank() || chapters.isNotEmpty())
        ) { Text("تصدير DOCX قابل للتحرير") }
        if (currentId == null) Text("احفظ المشروع أولًا لتفعيل التصدير.")

        SectionTitle("محرر القصة")
        Text("اكتب أو الصق نص القصة باللغة الإنجليزية. المحرر يحفظ النص تلقائيًا؛ إنشاء النص بالذكاء الاصطناعي لم يُفعّل بعد.")
        OutlinedTextField(
            value = storyText,
            onValueChange = { value -> updateDraftText(storyText, value, MAX_FIELD_CHARS, "نص القصة") { storyText = it } },
            modifier = Modifier.fillMaxWidth(), minLines = 12,
            textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
            label = { Text("Story manuscript (English)") },
            supportingText = { Text("النص محفوظ داخل المشروع ويمكنك الرجوع إليه من مكتبة القصص. ${storyText.length}/${MAX_FIELD_CHARS}") }
        )

        SectionTitle("الفصول")
        Text("قسّم الرواية إلى فصول مستقلة. كل فصل يُحفظ تلقائيًا داخل المشروع.")
        OutlinedButton(
            onClick = {
                chapters = StoryOutlineBuilder.build(
                    projectId = currentId ?: 0L,
                    idea = idea,
                    title = storyTitle,
                    age = age,
                    length = length,
                    format = format,
                    genres = selectedGenres.toList(),
                    isSeries = isSeries,
                    seriesPart = seriesPart,
                    characters = characters
                )
                saveStatus = "تم إنشاء مخطط فصول مبدئي قابل للتعديل — راجعه قبل كتابة المسودة"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null && idea.isNotBlank() && chapters.isEmpty() && draftTextCharacterCount() <= MAX_PROJECT_TEXT_CHARS
        ) { Text("إنشاء مخطط فصول مبدئي") }
        if (chapters.isEmpty()) {
            Text("المخطط أداة تنظيم مبدئية بقوالب قابلة للتعديل، وليس نصًا مولّدًا بالذكاء الاصطناعي.")
        } else if (chapters.all { it.content.startsWith("OUTLINE — not finished prose.") }) {
            Text("ده مخطط مبدئي منظم. عدّل عناوين الفصول وأهدافها، وبعدها اكتب المسودة لكل فصل.")
        }
        chapters.forEachIndexed { index, chapter ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chapter.title,
                        onValueChange = { value ->
                            chapterValidationReport = null
                            updateDraftText(chapter.title, value, 300, "عنوان الفصل") { newTitle ->
                                chapters = chapters.toMutableList().also { it[index] = it[index].copy(title = newTitle) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                        label = { Text("عنوان الفصل ${index + 1} (English)") }
                    )
                    OutlinedTextField(
                        value = chapter.content,
                        onValueChange = { value ->
                            chapterValidationReport = null
                            updateDraftText(chapter.content, value, 100_000, "محتوى الفصل") { newContent ->
                                chapters = chapters.toMutableList().also { it[index] = it[index].copy(content = newContent) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                        label = { Text("Chapter text (English)") }
                    )
                    OutlinedButton(
                        onClick = {
                            if (draftTextCharacterCount() > MAX_PROJECT_TEXT_CHARS) {
                                saveStatus = "المشروع أكبر من الحد الآمن لفحص النص وتجهيز Prompt. قلل النص أولًا."
                            } else {
                                val chapterSnapshot = chapters.toList()
                                val characterSnapshot = characters.toList()
                                val bibleSnapshot = if (isSeries) seriesBible else null
                                val generation = projectGeneration
                                scope.launch {
                                    try {
                                        val result = withContext(Dispatchers.Default) {
                                            ChapterDraftPromptBuilder.build(
                                                chapterIndex = index,
                                                chapters = chapterSnapshot,
                                                title = storyTitle,
                                                idea = idea,
                                                age = age,
                                                format = format,
                                                genres = selectedGenres.toList(),
                                                isSeries = isSeries,
                                                seriesPart = seriesPart,
                                                characters = characterSnapshot,
                                                existingManuscript = storyText,
                                                seriesBible = bibleSnapshot
                                            )
                                        }
                                        if (generation == projectGeneration) {
                                            chapterPrompt = result
                                            saveStatus = "تم تجهيز Prompt للفصل ${index + 1} — لم يتم توليد النص داخل التطبيق"
                                        }
                                    } catch (error: Exception) {
                                        if (generation == projectGeneration) saveStatus = "تعذر تجهيز Prompt الفصل: ${error.localizedMessage ?: "خطأ"}"
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تجهيز Prompt لكتابة الفصل ده") }
                    OutlinedButton(
                        onClick = {
                            if (draftTextCharacterCount() > MAX_PROJECT_TEXT_CHARS) {
                                saveStatus = "المشروع أكبر من الحد الآمن للفحص. قلل النص أولًا."
                            } else {
                                val chapterSnapshot = chapter
                                val previousSnapshot = chapters.take(index)
                                val nextSnapshot = chapters.drop(index + 1)
                                val generation = projectGeneration
                                scope.launch {
                                    try {
                                        val report = withContext(Dispatchers.Default) {
                                            StoryValidator.validateChapter(index, chapterSnapshot, previousSnapshot, nextSnapshot)
                                        }
                                        if (generation == projectGeneration) chapterValidationReport = index to report
                                    } catch (error: Exception) {
                                        if (generation == projectGeneration) saveStatus = "تعذر فحص الفصل: ${error.localizedMessage ?: "خطأ"}"
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("فحص جودة الفصل ده") }
                    if (chapterValidationReport?.first == index) {
                        val report = chapterValidationReport!!.second
                        Text("نتيجة فحص الفصل: ${report.wordCount} كلمة | ${report.blockerCount} مشكلات أساسية | ${report.warningCount} ملاحظات")
                        report.issues.forEach { issue ->
                            Text("[${issue.severity.label}] ${issue.category}: ${issue.message}")
                            if (issue.suggestion.isNotBlank()) {
                                Text("الاقتراح: ${issue.suggestion}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    TextButton(onClick = {
                        chapterValidationReport = null
                        chapters = chapters.filterIndexed { i, _ -> i != index }
                    }) {
                        Text("حذف الفصل")
                    }
                }
            }
        }
        if (chapterPrompt.isNotBlank()) {
            SectionTitle("Prompt الفصل المحدد")
            Text("التعليمات دي بتجهّز كتابة فصل واحد مع سياق الفصول السابقة واللاحقة والشخصيات. لازم تستخدمها مع أداة كتابة خارجية؛ التطبيق لا يولّد النص تلقائيًا.")
            OutlinedTextField(
                value = chapterPrompt,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                minLines = 6,
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                label = { Text("Chapter draft prompt (English)") }
            )
            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Chapter Draft Prompt", chapterPrompt))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("نسخ Prompt الفصل") }
            OutlinedButton(
                onClick = { sharePrompt(context, "Chapter Draft Prompt", chapterPrompt) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("مشاركة Prompt الفصل مع أداة AI") }
        }
        OutlinedButton(
            onClick = { chapters = chapters + StoryChapter(projectId = currentId ?: 0L, title = "Chapter ${chapters.size + 1}", content = "", position = chapters.size) },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentId != null && chapters.size < MAX_CHAPTERS
        ) { Text("إضافة فصل") }
        if (currentId == null) Text("احفظ فكرة القصة واسم المؤلف أولًا لإضافة الفصول.")

        if (chapters.size >= MAX_CHAPTERS) Text("وصلت للحد الأقصى لعدد الفصول ($MAX_CHAPTERS).")

        SectionTitle("الشخصيات")
        Text("سجّل أسماء الشخصيات ووصفها للحفاظ على ثباتها أثناء كتابة القصة.")
        characters.forEachIndexed { index, character ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = character.name,
                        onValueChange = { value ->
                            updateDraftText(character.name, value, 120, "اسم الشخصية") { newName ->
                                characters = characters.toMutableList().also { it[index] = it[index].copy(name = newName) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                        label = { Text("Character name (English)") }
                    )
                    OutlinedTextField(
                        value = character.description,
                        onValueChange = { value ->
                            updateDraftText(character.description, value, 20_000, "وصف الشخصية") { newDescription ->
                                characters = characters.toMutableList().also { it[index] = it[index].copy(description = newDescription) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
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
            enabled = currentId != null && characters.size < MAX_CHARACTERS
        ) { Text("إضافة شخصية") }
        if (currentId == null) Text("احفظ المشروع أولًا لتفعيل سجل الشخصيات والفصول.")

        if (isSeries) {
            SectionTitle("Series Bible — مرجع استمرارية السلسلة")
            Text("سجّل الحقائق المعتمدة بنفسك. التطبيق يحفظها محليًا ويضيفها كسياق مرجعي عند تجهيز Prompt كل فصل؛ لا ينشئ حقائق تلقائيًا ولا يفحص التناقضات الدلالية.")
            OutlinedTextField(
                value = seriesBible.worldSetting,
                onValueChange = { value -> updateDraftText(seriesBible.worldSetting, value, 20_000, "وصف العالم") { seriesBible = seriesBible.copy(worldSetting = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("العالم والمكان (World setting)") }
            )
            OutlinedTextField(
                value = seriesBible.worldRules,
                onValueChange = { value -> updateDraftText(seriesBible.worldRules, value, 20_000, "قواعد العالم") { seriesBible = seriesBible.copy(worldRules = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("قواعد العالم والحدود (World rules)") }
            )
            OutlinedTextField(
                value = seriesBible.timeline,
                onValueChange = { value -> updateDraftText(seriesBible.timeline, value, 20_000, "الخط الزمني") { seriesBible = seriesBible.copy(timeline = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("الخط الزمني (Timeline)") }
            )
            OutlinedTextField(
                value = seriesBible.characterRelationships,
                onValueChange = { value -> updateDraftText(seriesBible.characterRelationships, value, 20_000, "العلاقات") { seriesBible = seriesBible.copy(characterRelationships = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("العلاقات بين الشخصيات (Relationships)") }
            )
            OutlinedTextField(
                value = seriesBible.establishedEvents,
                onValueChange = { value -> updateDraftText(seriesBible.establishedEvents, value, 20_000, "الأحداث") { seriesBible = seriesBible.copy(establishedEvents = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("الأحداث والحقائق الثابتة (Established events)") }
            )
            OutlinedTextField(
                value = seriesBible.unresolvedThreads,
                onValueChange = { value -> updateDraftText(seriesBible.unresolvedThreads, value, 20_000, "الخيوط المفتوحة") { seriesBible = seriesBible.copy(unresolvedThreads = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("الألغاز والخيوط المفتوحة (Unresolved threads)") }
            )
            OutlinedTextField(
                value = seriesBible.terminology,
                onValueChange = { value -> updateDraftText(seriesBible.terminology, value, 20_000, "المصطلحات") { seriesBible = seriesBible.copy(terminology = it) } },
                modifier = Modifier.fillMaxWidth(), minLines = 3,
                label = { Text("المصطلحات والأسماء الموحدة (Terminology)") }
            )
            if (currentId == null) Text("احفظ المشروع أولًا لتفعيل الحفظ التلقائي لمرجع السلسلة.")
        }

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

        Button(
            onClick = {
                if (draftTextCharacterCount() > MAX_PROJECT_TEXT_CHARS) {
                    saveStatus = "المشروع أكبر من الحد الآمن للفحص. قلل النص أولًا."
                } else {
                    val titleSnapshot = storyTitle
                    val manuscriptSnapshot = storyText
                    val chaptersSnapshot = chapters.toList()
                    val charactersSnapshot = characters.toList()
                    val generation = projectGeneration
                    scope.launch {
                        try {
                            val report = withContext(Dispatchers.Default) {
                                StoryValidator.validate(titleSnapshot, manuscriptSnapshot, chaptersSnapshot, charactersSnapshot)
                            }
                            if (generation == projectGeneration) validationReport = report
                        } catch (error: Exception) {
                            if (generation == projectGeneration) saveStatus = "تعذر فحص القصة: ${error.localizedMessage ?: "خطأ"}"
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("فحص جودة القصة الآن")
        }
        validationReport?.let { report ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نتيجة الفحص الأولي", fontWeight = FontWeight.Bold)
                    Text("عدد الكلمات: " + report.wordCount)
                    Text("مشكلات تحتاج إصلاح: " + report.blockerCount)
                    Text("ملاحظات للمراجعة: " + report.warningCount)
                    report.issues.forEach { issue ->
                        Text("[" + issue.severity.label + "] " + issue.category + ": " + issue.message)
                        if (issue.suggestion.isNotBlank()) {
                            Text("الاقتراح: " + issue.suggestion, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("مهم: ده فحص محلي أولي، مش بديل عن التدقيق الأدبي واللغوي النهائي أو فحص التشابه العالمي.")
                }
            }
        }

        SectionTitle("تجهيز إنشاء القصة")
        Text("جهّز Prompt احترافي باللغة الإنجليزية بناءً على الفكرة والفئة العمرية والنوع والشخصيات والفصول. ده بيجهّز تعليمات الإبداع؛ مش بيولّد القصة داخل التطبيق لحد ما نربط خدمة توليد مناسبة.")
        Button(
            onClick = {
                if (draftTextCharacterCount() > MAX_PROJECT_TEXT_CHARS) {
                    saveStatus = "المشروع أكبر من الحد الآمن لتجهيز Prompt. قلل النص أولًا."
                } else {
                    val snapshot = draftSnapshot()
                    val generation = projectGeneration
                    scope.launch {
                        try {
                            val prompt = withContext(Dispatchers.Default) {
                                StoryPromptBuilder.build(
                                    idea = snapshot.project.idea,
                                    title = snapshot.project.title,
                                    age = snapshot.project.age,
                                    format = snapshot.project.format,
                                    length = snapshot.project.length,
                                    genres = snapshot.project.genres,
                                    isSeries = snapshot.project.isSeries,
                                    seriesPart = snapshot.project.seriesPart,
                                    existingManuscript = snapshot.project.storyText,
                                    chapters = snapshot.chapters,
                                    characters = snapshot.characters
                                )
                            }
                            if (generation == projectGeneration) storyPrompt = prompt
                        } catch (error: Exception) {
                            if (generation == projectGeneration) saveStatus = "تعذر تجهيز Prompt القصة: ${error.localizedMessage ?: "خطأ"}"
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("تجهيز Prompt القصة")
        }
        if (storyPrompt.isNotBlank()) {
            OutlinedTextField(
                value = storyPrompt,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                label = { Text("Prompt باللغة الإنجليزية") }
            )
            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("My Comic Story Prompt", storyPrompt))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("نسخ Prompt")
            }
            OutlinedButton(
                onClick = { sharePrompt(context, "My Comic Story Prompt", storyPrompt) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("مشاركة Prompt مع أداة AI")
            }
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
}


private fun sharePrompt(context: android.content.Context, subject: String, prompt: String) {
    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
        putExtra(android.content.Intent.EXTRA_TEXT, prompt)
    }
    try {
        context.startActivity(
            android.content.Intent.createChooser(sendIntent, "اختار أداة الذكاء الاصطناعي")
        )
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "لا يوجد تطبيق لمشاركة النص.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun rememberCoverPreviewBitmap(imageUri: String, maxDimension: Int): Pair<Bitmap?, Boolean> {
    val context = LocalContext.current
    var bitmap by remember(imageUri, maxDimension) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(imageUri, maxDimension) { mutableStateOf(false) }
    LaunchedEffect(imageUri, maxDimension) {
        if (imageUri.isNotBlank()) {
            try {
                bitmap = withContext(Dispatchers.IO) {
                    CoverImageUtils.decode(context, Uri.parse(imageUri), maxDimension)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            }
        }
    }
    DisposableEffect(bitmap) {
        val loadedBitmap = bitmap
        onDispose { loadedBitmap?.recycle() }
    }
    return bitmap to failed
}

@Composable
private fun CoverPreview(title: String, author: String, imageUri: String, style: String) {
    val (coverBitmap, coverReadFailed) = rememberCoverPreviewBitmap(imageUri, 900)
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
        if (imageUri.isNotBlank() && coverBitmap != null) {
            AndroidView(
                factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                update = { view -> view.setImageBitmap(coverBitmap) },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (coverReadFailed) {
            Text("تعذر قراءة صورة الغلاف. اختر صورة أخرى.", color = Color.White)
        } else if (imageUri.isNotBlank() && coverBitmap == null) {
            CircularProgressIndicator(color = Color.White)
        }
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0x88000000)).padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("A STORY", color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text(
                title.ifBlank { "YOUR STORY TITLE" },
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text("by " + author.ifBlank { "AUTHOR NAME" }, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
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
