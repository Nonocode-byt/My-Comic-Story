package com.mycomicstory.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.IOException
import java.util.UUID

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
        val appRoot = findOrCreateDirectory(context, treeUri, APP_FOLDER)
        val storyName = storyFolderName(project)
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
            val encodedCover = CoverImageUtils.encodeForEpub(context, Uri.parse(project.coverImageUri))
            writeBytes(context, destination, "Cover.${encodedCover.extension}", encodedCover.mimeType, encodedCover.bytes)
            deleteObsoleteCoverFiles(context, destination, "Cover.${encodedCover.extension}")
        } else {
            deleteObsoleteCoverFiles(context, destination)
        }
    }

    data class ExportTarget(
        val parent: Uri,
        val temporaryUri: Uri,
        val fileName: String
    )

    fun createPdf(context: Context, treeUri: Uri, project: StoryProject): ExportTarget =
        createExportTarget(context, treeUri, project, "pdf", "application/pdf")

    fun createEpub(context: Context, treeUri: Uri, project: StoryProject): ExportTarget =
        createExportTarget(context, treeUri, project, "epub", "application/epub+zip")

    fun createDocx(context: Context, treeUri: Uri, project: StoryProject): ExportTarget =
        createExportTarget(
            context, treeUri, project, "docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )

    private fun createExportTarget(
        context: Context,
        treeUri: Uri,
        project: StoryProject,
        extension: String,
        mime: String
    ): ExportTarget {
        val appRoot = findOrCreateDirectory(context, treeUri, APP_FOLDER)
        val storyName = storyFolderName(project)
        val storyFolder = findOrCreateDirectory(context, appRoot, storyName)
        val destination = if (project.isSeries) {
            findOrCreateDirectory(context, storyFolder, "Part " + safeName(project.seriesPart.ifBlank { "1" }))
        } else storyFolder
        val fileName = if (project.isSeries) {
            "Part ${safeName(project.seriesPart.ifBlank { "1" })}.$extension"
        } else "Story.$extension"
        return createStagedFile(context, destination, fileName, mime)
    }

    /**
     * Replaces an existing export only after the new temporary file has been
     * completely written. The old file is renamed to a backup and restored
     * if publishing the new file fails.
     */
    fun commitExport(context: Context, target: ExportTarget) {
        val resolver = context.contentResolver
        val oldUri = findDocument(context, target.parent, target.fileName)
        var backupUri: Uri? = null
        try {
            if (oldUri != null) {
                backupUri = DocumentsContract.renameDocument(
                    resolver, oldUri, ".${target.fileName}.backup-${UUID.randomUUID()}"
                ) ?: throw IOException("Unable to protect the previous export")
            }
            DocumentsContract.renameDocument(resolver, target.temporaryUri, target.fileName)
                ?: throw IOException("Unable to publish the new export")
            backupUri?.let { DocumentsContract.deleteDocument(resolver, it) }
        } catch (error: Exception) {
            if (backupUri != null) {
                try {
                    val current = findDocument(context, target.parent, target.fileName)
                    if (current != null) DocumentsContract.deleteDocument(resolver, current)
                    DocumentsContract.renameDocument(resolver, backupUri, target.fileName)
                } catch (_: Exception) {
                    // Keep the backup rather than deleting the only previous copy.
                }
            }
            throw error
        }
    }

    fun discardExport(context: Context, target: ExportTarget) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, target.temporaryUri)
        } catch (_: Exception) {
            // Best-effort cleanup; a failed temporary cleanup must not mask the export error.
        }
    }

    private fun findDocument(context: Context, parent: Uri, name: String): Uri? {
        val resolver = context.contentResolver
        val parentId = DocumentsContract.getDocumentId(parent)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(parent, parentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameCol) == name) {
                    return DocumentsContract.buildDocumentUriUsingTree(parent, cursor.getString(idCol))
                }
            }
        }
        return null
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

    private fun storyFolderName(project: StoryProject): String {
        val displayName = project.title.ifBlank { project.idea.take(50) }.ifBlank { "Untitled Story" }.take(35)
        val stableId = project.publicationId.ifBlank { "project-${project.id}" }
        return safeName("$displayName [$stableId]")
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

    private fun writeFile(context: Context, parent: Uri, name: String, mime: String, content: String) =
        writeBytes(context, parent, name, mime, content.toByteArray(Charsets.UTF_8))

    private fun writeBytes(context: Context, parent: Uri, name: String, mime: String, bytes: ByteArray) {
        val target = createStagedFile(context, parent, name, mime)
        try {
            context.contentResolver.openOutputStream(target.temporaryUri, "wt")?.use { output ->
                output.write(bytes)
            } ?: throw IOException("Unable to write " + name)
            commitExport(context, target)
        } catch (error: Exception) {
            discardExport(context, target)
            throw error
        }
    }

    private fun createStagedFile(context: Context, parent: Uri, name: String, mime: String): ExportTarget {
        val temporaryName = ".$name.tmp-${UUID.randomUUID()}"
        val temporaryUri = DocumentsContract.createDocument(context.contentResolver, parent, mime, temporaryName)
            ?: throw IOException("Unable to create temporary file: " + name)
        return ExportTarget(parent, temporaryUri, name)
    }
}
