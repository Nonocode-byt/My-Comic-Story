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
    val updatedAt: Long = System.currentTimeMillis()
)

class StoryDatabase(context: Context) :
    SQLiteOpenHelper(context, "my_comic_story.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE stories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                idea TEXT NOT NULL,
                author TEXT NOT NULL,
                age TEXT NOT NULL,
                format TEXT NOT NULL,
                length TEXT NOT NULL,
                is_series INTEGER NOT NULL,
                narration INTEGER NOT NULL,
                narrator TEXT NOT NULL,
                speed TEXT NOT NULL,
                genres TEXT NOT NULL,
                title TEXT NOT NULL DEFAULT '',
                story_text TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE stories ADD COLUMN title TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE stories ADD COLUMN story_text TEXT NOT NULL DEFAULT ''")
        }
    }

    fun save(project: StoryProject, projectId: Long?): Long {
        val values = ContentValues().apply {
            put("idea", project.idea)
            put("author", project.author)
            put("age", project.age)
            put("format", project.format)
            put("length", project.length)
            put("is_series", if (project.isSeries) 1 else 0)
            put("narration", if (project.narration) 1 else 0)
            put("narrator", project.narrator)
            put("speed", project.speed)
            put("genres", project.genres.joinToString("\u001F"))
            put("title", project.title)
            put("story_text", project.storyText)
            put("updated_at", System.currentTimeMillis())
        }

        if (projectId != null && projectId > 0) {
            val changed = writableDatabase.update(
                "stories", values, "id = ?", arrayOf(projectId.toString())
            )
            if (changed > 0) return projectId
        }
        return writableDatabase.insert("stories", null, values)
    }

    fun getAll(): List<StoryProject> {
        val projects = mutableListOf<StoryProject>()
        readableDatabase.query(
            "stories", null, null, null, null, null, "updated_at DESC"
        ).use { cursor ->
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
                    genres = (cursor.getString(cursor.getColumnIndexOrThrow("genres")) ?: "")
                        .split("\u001F").filter { it.isNotBlank() },
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")) ?: "",
                    storyText = cursor.getString(cursor.getColumnIndexOrThrow("story_text")) ?: "",
                    updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at"))
                )
            }
        }
        return projects
    }

    fun delete(projectId: Long) {
        writableDatabase.delete("stories", "id = ?", arrayOf(projectId.toString()))
    }
}
