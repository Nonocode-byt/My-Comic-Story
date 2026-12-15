package com.mycomicstory.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class StoryProject(
    val id: Long = 0,
    val idea: String,
    val author: String,
    val age: String,
    val format: String,
    val length: String,
    val isSeries: Boolean,
    val narration: Boolean,
    val narrator: String,
    val speed: String,
    val genres: List<String>,
    val title: String = "",
    val storyText: String = "",
    val coverImageUri: String = "",
    val coverStyle: String = "Classic",
    val seriesPart: String = "1",
    val updatedAt: Long = System.currentTimeMillis()
)

data class StoryChapter(val id: Long = 0, val projectId: Long, val title: String, val content: String, val position: Int)
data class StoryCharacter(val id: Long = 0, val projectId: Long, val name: String, val description: String)

class StoryDatabase(context: Context) :
    SQLiteOpenHelper(context, "my_comic_story.db", null, 6) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE stories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                idea TEXT NOT NULL, author TEXT NOT NULL, age TEXT NOT NULL,
                format TEXT NOT NULL, length TEXT NOT NULL, is_series INTEGER NOT NULL,
                narration INTEGER NOT NULL, narrator TEXT NOT NULL, speed TEXT NOT NULL,
                genres TEXT NOT NULL, title TEXT NOT NULL DEFAULT '',
                story_text TEXT NOT NULL DEFAULT '', cover_image_uri TEXT NOT NULL DEFAULT '',
                cover_style TEXT NOT NULL DEFAULT 'Classic', series_part TEXT NOT NULL DEFAULT '1', updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createRelatedTables(db)
        createSeriesBibleTable(db)
    }

    private fun createRelatedTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS chapters (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                project_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL DEFAULT '',
                position INTEGER NOT NULL,
                FOREIGN KEY(project_id) REFERENCES stories(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS characters (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                project_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(project_id) REFERENCES stories(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }

    private fun createSeriesBibleTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS series_bible (
                project_id INTEGER PRIMARY KEY,
                world_setting TEXT NOT NULL DEFAULT '',
                world_rules TEXT NOT NULL DEFAULT '',
                timeline TEXT NOT NULL DEFAULT '',
                character_relationships TEXT NOT NULL DEFAULT '',
                established_events TEXT NOT NULL DEFAULT '',
                unresolved_threads TEXT NOT NULL DEFAULT '',
                terminology TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(project_id) REFERENCES stories(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE stories ADD COLUMN title TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE stories ADD COLUMN story_text TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 3) createRelatedTables(db)
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE stories ADD COLUMN cover_image_uri TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE stories ADD COLUMN cover_style TEXT NOT NULL DEFAULT 'Classic'")
        }
        if (oldVersion < 5) db.execSQL("ALTER TABLE stories ADD COLUMN series_part TEXT NOT NULL DEFAULT '1'")
        if (oldVersion < 6) createSeriesBibleTable(db)
    }

    fun save(project: StoryProject, projectId: Long?): Long {
        val values = ContentValues().apply {
            put("idea", project.idea); put("author", project.author); put("age", project.age)
            put("format", project.format); put("length", project.length)
            put("is_series", if (project.isSeries) 1 else 0)
            put("narration", if (project.narration) 1 else 0)
            put("narrator", project.narrator); put("speed", project.speed)
            put("genres", project.genres.joinToString("\u001F"))
            put("title", project.title); put("story_text", project.storyText)
            put("cover_image_uri", project.coverImageUri); put("cover_style", project.coverStyle)
            put("series_part", project.seriesPart)
            put("updated_at", System.currentTimeMillis())
        }
        if (projectId != null && projectId > 0) {
            val changed = writableDatabase.update("stories", values, "id = ?", arrayOf(projectId.toString()))
            if (changed > 0) return projectId
        }
        return writableDatabase.insert("stories", null, values)
    }

    fun getAll(): List<StoryProject> {
        val projects = mutableListOf<StoryProject>()
        readableDatabase.query("stories", null, null, null, null, null, "updated_at DESC").use { cursor ->
            while (cursor.moveToNext()) {
                projects += StoryProject(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    idea = cursor.getString(cursor.getColumnIndexOrThrow("idea")) ?: "",
                    author = cursor.getString(cursor.getColumnIndexOrThrow("author")) ?: "",
                    age = cursor.getString(cursor.getColumnIndexOrThrow("age")) ?: "9–12 سنة",
                    format = cursor.getString(cursor.getColumnIndexOrThrow("format")) ?: "قصة مصوّرة",
                    length = cursor.getString(cursor.getColumnIndexOrThrow("length")) ?: "متوسطة",
                    isSeries = cursor.getInt(cursor.getColumnIndexOrThrow("is_series")) == 1,
                    narration = cursor.getInt(cursor.getColumnIndexOrThrow("narration")) == 1,
                    narrator = cursor.getString(cursor.getColumnIndexOrThrow("narrator")) ?: "صوت رجل",
                    speed = cursor.getString(cursor.getColumnIndexOrThrow("speed")) ?: "عادي",
                    genres = (cursor.getString(cursor.getColumnIndexOrThrow("genres")) ?: "").split("\u001F").filter { it.isNotBlank() },
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")) ?: "",
                    storyText = cursor.getString(cursor.getColumnIndexOrThrow("story_text")) ?: "",
                    coverImageUri = cursor.getString(cursor.getColumnIndexOrThrow("cover_image_uri")) ?: "",
                    coverStyle = cursor.getString(cursor.getColumnIndexOrThrow("cover_style")) ?: "Classic",
                    seriesPart = cursor.getString(cursor.getColumnIndexOrThrow("series_part")) ?: "1",
                    updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
                )
            }
        }
        return projects
    }

    fun getChapterCounts(): Map<Long, Int> {
        val counts = mutableMapOf<Long, Int>()
        readableDatabase.rawQuery(
            "SELECT project_id, COUNT(*) FROM chapters GROUP BY project_id", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                counts[cursor.getLong(0)] = cursor.getInt(1)
            }
        }
        return counts
    }

    fun getChapters(projectId: Long): List<StoryChapter> {
        val result = mutableListOf<StoryChapter>()
        readableDatabase.query("chapters", null, "project_id = ?", arrayOf(projectId.toString()), null, null, "position ASC").use { c ->
            while (c.moveToNext()) result += StoryChapter(
                c.getLong(c.getColumnIndexOrThrow("id")), projectId,
                c.getString(c.getColumnIndexOrThrow("title")) ?: "",
                c.getString(c.getColumnIndexOrThrow("content")) ?: "",
                c.getInt(c.getColumnIndexOrThrow("position"))
            )
        }
        return result
    }

    fun getCharacters(projectId: Long): List<StoryCharacter> {
        val result = mutableListOf<StoryCharacter>()
        readableDatabase.query("characters", null, "project_id = ?", arrayOf(projectId.toString()), null, null, "id ASC").use { c ->
            while (c.moveToNext()) result += StoryCharacter(
                c.getLong(c.getColumnIndexOrThrow("id")), projectId,
                c.getString(c.getColumnIndexOrThrow("name")) ?: "",
                c.getString(c.getColumnIndexOrThrow("description")) ?: ""
            )
        }
        return result
    }

    fun replaceChapters(projectId: Long, chapters: List<StoryChapter>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("chapters", "project_id = ?", arrayOf(projectId.toString()))
            chapters.forEachIndexed { index, chapter ->
                db.insert("chapters", null, ContentValues().apply {
                    put("project_id", projectId); put("title", chapter.title)
                    put("content", chapter.content); put("position", index)
                })
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun replaceCharacters(projectId: Long, characters: List<StoryCharacter>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("characters", "project_id = ?", arrayOf(projectId.toString()))
            characters.forEach { character ->
                db.insert("characters", null, ContentValues().apply {
                    put("project_id", projectId); put("name", character.name)
                    put("description", character.description)
                })
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun getSeriesBible(projectId: Long): SeriesBible {
        readableDatabase.query(
            "series_bible", null, "project_id = ?", arrayOf(projectId.toString()),
            null, null, null
        ).use { c ->
            if (c.moveToFirst()) return SeriesBible(
                worldSetting = c.getString(c.getColumnIndexOrThrow("world_setting")) ?: "",
                worldRules = c.getString(c.getColumnIndexOrThrow("world_rules")) ?: "",
                timeline = c.getString(c.getColumnIndexOrThrow("timeline")) ?: "",
                characterRelationships = c.getString(c.getColumnIndexOrThrow("character_relationships")) ?: "",
                establishedEvents = c.getString(c.getColumnIndexOrThrow("established_events")) ?: "",
                unresolvedThreads = c.getString(c.getColumnIndexOrThrow("unresolved_threads")) ?: "",
                terminology = c.getString(c.getColumnIndexOrThrow("terminology")) ?: ""
            )
        }
        return SeriesBible()
    }

    fun saveSeriesBible(projectId: Long, bible: SeriesBible) {
        val values = ContentValues().apply {
            put("project_id", projectId)
            put("world_setting", bible.worldSetting)
            put("world_rules", bible.worldRules)
            put("timeline", bible.timeline)
            put("character_relationships", bible.characterRelationships)
            put("established_events", bible.establishedEvents)
            put("unresolved_threads", bible.unresolvedThreads)
            put("terminology", bible.terminology)
        }
        writableDatabase.insertWithOnConflict(
            "series_bible", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }
    fun delete(projectId: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("chapters", "project_id = ?", arrayOf(projectId.toString()))
            db.delete("characters", "project_id = ?", arrayOf(projectId.toString()))
            db.delete("series_bible", "project_id = ?", arrayOf(projectId.toString()))
            db.delete("stories", "id = ?", arrayOf(projectId.toString()))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}
