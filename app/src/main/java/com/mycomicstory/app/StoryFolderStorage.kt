package com.mycomicstory.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.database.Cursor
import java.io.IOException

object StoryFolderStorage {
    private const val APP_FOLDER = "My Comic Story"
    private const val MIME_DIR = "vnd.android.document/directory"

    fun saveProject(
        context: Context,
        treeUri: Uri,
        project: StoryProject,
        chapters: List<StoryChapter>,
        characters: List<StoryCharacter>
    ) {
        val resolver = context.contentResolver
        val appRoot = findOrCreateDirectory(context, treeUri, APP_FOLDER)
        val storyName = safeName(project.title.ifBlank { project.idea.take(50) }.ifBlank { "Untitled Story" })
        val storyFolder = findOrCreateDirectory(context, appRoot, storyName)
        val destination = if (project.isSeries) {
            findOrCreateDirectory(context, storyFolder, "Part " + safeName(project.seriesPart.ifBlank { "1" }))
        } else storyFolder

        val manuscript = buildString {
            appendLine(project.title)
            appendLine("by " + project.author)
            appendLine()
            if (project.storyText.isNotBlank()) {
                appendLine("MANUSCRIPT")
                appendLine(project.storyText)
            }
            chapters.forEachIndexed { index, chapter ->
                appendLine()
                appendLine(chapter.title.ifBlank { "Chapter ${index + 1}" })
                appendLine(chapter.content)
            }
            if (characters.isNotEmpty()) {
                appendLine()
                appendLine("CHARACTERS")
                characters.forEach { appendLine(it.name + ": " + it.description) }
            }
        }
        writeFile(context, destination, "Story.txt", "text/plain", manuscript)
        if (project.coverImageUri.isNotBlank()) {
            val coverUri = Uri.parse(project.coverImageUri)
            val detectedMime = resolver.getType(coverUri)?.substringBefore(';')
            val extension = when (detectedMime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                "image/jpeg", "image/jpg" -> "jpg"
                else -> when (coverUri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()) {
                    "png" -> "png"
                    "webp" -> "webp"
                    "gif" -> "gif"
                    else -> "jpg"
                }
            }
            val coverMime = when (extension) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                else -> "image/jpeg"
            }
            copyFile(context, coverUri, destination, "Cover.$extension", coverMime)
            deleteObsoleteCoverFiles(context, destination, "Cover.$extension")
        } else {
            deleteObsoleteCoverFiles(context, destination)
        }
    }

    fun createPdf(context: Context, treeUri: Uri, project: StoryProject): Uri {
        val appRoot = findOrCreateDirectory(context, treeUri, APP_FOLDER)
        val storyName = safeName(project.title.ifBlank { project.idea.take(50) }.ifBlank { "Untitled Story" })
        val storyFolder = findOrCreateDirectory(context, appRoot, storyName)
        val destination = if (project.isSeries) {
            findOrCreateDirectory(context, storyFolder, "Part " + safeName(project.seriesPart.ifBlank { "1" }))
        } else storyFolder
        val fileName = if (project.isSeries) "Part ${safeName(project.seriesPart)}.pdf" else "Story.pdf"
        return createOrReplaceFile(context, destination, fileName, "application/pdf")
    }

    fun createEpub(context: Context, treeUri: Uri, project: StoryProject): Uri {
        val appRoot = findOrCreateDirectory(context, treeUri, APP_FOLDER)
        val storyName = safeName(project.title.ifBlank { project.idea.take(50) }.ifBlank { "Untitled Story" })
        val storyFolder = findOrCreateDirectory(context, appRoot, storyName)
        val destination = if (project.isSeries) {
            findOrCreateDirectory(context, storyFolder, "Part " + safeName(project.seriesPart.ifBlank { "1" }))
        } else storyFolder
        val fileName = if (project.isSeries) "Part ${safeName(project.seriesPart)}.epub" else "Story.epub"
        return createOrReplaceFile(context, destination, fileName, "application/epub+zip")
    }

    fun createDocx(context: Context, treeUri: Uri, project: StoryProject): Uri {
        val appRoot = findOrCreateDirectory(context, treeUri, APP_FOLDER)
        val storyName = safeName(project.title.ifBlank { project.idea.take(50) }.ifBlank { "Untitled Story" })
        val storyFolder = findOrCreateDirectory(context, appRoot, storyName)
        val destination = if (project.isSeries) {
            findOrCreateDirectory(context, storyFolder, "Part " + safeName(project.seriesPart.ifBlank { "1" }))
        } else storyFolder
        val fileName = if (project.isSeries) "Part ${safeName(project.seriesPart)}.docx" else "Story.docx"
        return createOrReplaceFile(context, destination, fileName, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    }

    private fun deleteObsoleteCoverFiles(context: Context, parent: Uri, keepName: String? = null) {
        val resolver = context.contentResolver
        val parentId = DocumentsContract.getDocumentId(parent)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(parent, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        val coverNames = setOf("Cover.jpg", "Cover.png", "Cover.webp", "Cover.gif")
        val obsolete = mutableListOf<Uri>()
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameCol)
                if (name in coverNames && name != keepName) {
                    obsolete += DocumentsContract.buildDocumentUriUsingTree(parent, cursor.getString(idCol))
                }
            }
        }
        obsolete.forEach { DocumentsContract.deleteDocument(resolver, it) }
    }

    private fun safeName(value: String): String =
        value.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80).ifBlank { "Untitled" }

    private fun findOrCreateDirectory(context: Context, parent: Uri, name: String): Uri {
        val resolver = context.contentResolver
        val parentId = DocumentsContract.getDocumentId(parent)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(parent, parentId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE)
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameCol) == name && cursor.getString(mimeCol) == MIME_DIR) {
                    return DocumentsContract.buildDocumentUriUsingTree(parent, cursor.getString(idCol))
                }
            }
        }
        return DocumentsContract.createDocument(resolver, parent, MIME_DIR, name)
            ?: throw IOException("Unable to create folder: " + name)
    }

    private fun createOrReplaceFile(context: Context, parent: Uri, name: String, mime: String): Uri {
        val resolver = context.contentResolver
        val parentId = DocumentsContract.getDocumentId(parent)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(parent, parentId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameCol) == name) {
                    val oldUri = DocumentsContract.buildDocumentUriUsingTree(parent, cursor.getString(idCol))
                    DocumentsContract.deleteDocument(resolver, oldUri)
                    break
                }
            }
        }
        return DocumentsContract.createDocument(resolver, parent, mime, name)
            ?: throw IOException("Unable to create file: " + name)
    }

    private fun writeFile(context: Context, parent: Uri, name: String, mime: String, content: String) {
        val uri = createOrReplaceFile(context, parent, name, mime)
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(content) }
            ?: throw IOException("Unable to write " + name)
    }

    private fun copyFile(context: Context, source: Uri, parent: Uri, name: String, mime: String) {
        val target = createOrReplaceFile(context, parent, name, mime)
        context.contentResolver.openInputStream(source)?.use { input ->
            context.contentResolver.openOutputStream(target, "wt")?.use { output -> input.copyTo(output) }
                ?: throw IOException("Unable to write cover image")
        } ?: throw IOException("Unable to read cover image")
    }
}
