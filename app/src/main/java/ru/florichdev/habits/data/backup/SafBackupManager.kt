package ru.florichdev.habits.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Lightweight Storage Access Framework (SAF) auto-backup manager.
 * Writes `habittrack_auto_YYYY-MM-DD.json` into a user-selected directory
 * and keeps only the 5 newest auto-backups without adding external libraries.
 */
object SafBackupManager {

    private const val PREFIX = "habittrack_auto_"
    private const val SUFFIX = ".json"
    private const val MAX_KEEP = 5

    suspend fun writeAutoBackup(
        context: Context,
        treeUriString: String,
        jsonContent: String,
        today: LocalDate
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val treeUri = Uri.parse(treeUriString)
            val cr = context.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val dirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)

            val fileName = "$PREFIX$today$SUFFIX"
            // Delete existing backup with today's name first to avoid "(1)" suffixes
            val existing = listAutoBackups(cr, treeUri, childrenUri)
            existing.filter { it.second == fileName }.forEach { (docId, _) ->
                runCatching {
                    DocumentsContract.deleteDocument(
                        cr,
                        DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    )
                }
            }

            val createdUri = DocumentsContract.createDocument(cr, dirUri, "application/json", fileName)
                ?: error("Failed to create SAF document")
            val out = cr.openOutputStream(createdUri) ?: error("Cannot open SAF output stream")
            out.use { it.write(jsonContent.toByteArray(Charsets.UTF_8)) }

            // Rotate: keep only newest MAX_KEEP auto-backup files
            val updated = listAutoBackups(cr, treeUri, childrenUri)
                .sortedByDescending { it.second }
            if (updated.size > MAX_KEEP) {
                updated.drop(MAX_KEEP).forEach { (docId, _) ->
                    runCatching {
                        DocumentsContract.deleteDocument(
                            cr,
                            DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        )
                    }
                }
            }
            fileName
        }
    }

    private fun listAutoBackups(
        cr: android.content.ContentResolver,
        treeUri: Uri,
        childrenUri: Uri
    ): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        cr.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (idCol >= 0 && nameCol >= 0) {
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idCol) ?: continue
                    val name = cursor.getString(nameCol) ?: continue
                    if (name.startsWith(PREFIX) && name.endsWith(SUFFIX)) {
                        result += docId to name
                    }
                }
            }
        }
        return result
    }
}
