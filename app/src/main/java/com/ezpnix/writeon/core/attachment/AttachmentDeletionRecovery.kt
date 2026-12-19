package com.ezpnix.writeon.core.attachment

import android.content.Context
import android.util.Log
import com.ezpnix.writeon.domain.model.Attachment
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.json.JSONArray
import org.json.JSONObject

/** Durable intent for note deletion: DB rows commit first; file cleanup is replayed after restart. */
object AttachmentDeletionRecovery {
    private const val TAG = "AttachmentDeleteJournal"
    private const val DIRECTORY = "attachment-deletions"

    data class Entry(
        val operationId: String,
        val noteId: Int?,
        val attachments: List<Attachment>,
        val legacyAudioPaths: List<String> = emptyList(),
    )

    fun root(context: Context): File = File(context.noBackupFilesDir, DIRECTORY)

    fun write(context: Context, entry: Entry): File? = runCatching {
        require(entry.operationId.matches(Regex("[A-Za-z0-9_-]{1,80}")))
        val root = root(context).apply { mkdirs() }
        require(root.isDirectory)
        require(entry.attachments.all { isAllowedFile(context, it.path, it.type) })
        require(entry.legacyAudioPaths.all { isAllowedFile(context, it, "legacy-audio") })
        val target = File(root, "delete-${entry.operationId}.json")
        val temp = File(target.path + ".tmp")
        val json = JSONObject().put("version", 1).put("operationId", entry.operationId)
            .put("noteId", entry.noteId ?: JSONObject.NULL)
            .put("attachments", JSONArray().apply {
                entry.attachments.forEach { attachment ->
                    put(JSONObject().put("id", attachment.id).put("path", attachment.path)
                        .put("type", attachment.type))
                }
            })
            .put("legacyAudioPaths", JSONArray(entry.legacyAudioPaths))
        FileOutputStream(temp).use { out ->
            out.write(json.toString().toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        target
    }.getOrElse {
        runCatching { Log.w(TAG, "Could not persist attachment deletion", it) }
        null
    }

    fun pending(context: Context): Sequence<Pair<File, Entry>> = root(context).listFiles()
        .orEmpty().asSequence()
        .filter { it.isFile && it.name.startsWith("delete-") && it.extension == "json" }
        .mapNotNull { file -> read(context, file)?.let { file to it } }

    private fun read(context: Context, file: File): Entry? = runCatching {
        val json = JSONObject(file.readText(Charsets.UTF_8))
        require(json.getInt("version") == 1)
        val noteId = if (json.isNull("noteId")) null else json.getInt("noteId")
        val rows = json.getJSONArray("attachments")
        val attachments = (0 until rows.length()).map { index ->
            val item = rows.getJSONObject(index)
            Attachment(
                id = item.getString("id"), noteId = noteId ?: 0,
                path = item.getString("path"), type = item.getString("type"),
            )
        }
        val legacyAudioPaths = json.optJSONArray("legacyAudioPaths")?.let { paths ->
            (0 until paths.length()).map { paths.getString(it) }
        }.orEmpty()
        Entry(json.getString("operationId"), noteId, attachments, legacyAudioPaths)
    }.getOrNull()?.takeIf { entry ->
        entry.attachments.all { isAllowedFile(context, it.path, it.type) } &&
            entry.legacyAudioPaths.all { isAllowedFile(context, it, "legacy-audio") }
    }

    private fun isAllowedFile(context: Context, path: String, type: String): Boolean = runCatching {
        val candidate = File(path).canonicalFile
        val roots = when (type) {
            Attachment.TYPE_AUDIO -> listOf(
                File(context.filesDir, AttachmentFiles.AUDIO_DIRECTORY),
                File(context.filesDir, AttachmentArchive.DIRECTORY),
            )
            "legacy-audio" -> listOf(File(context.filesDir, AttachmentFiles.AUDIO_DIRECTORY))
            Attachment.TYPE_IMAGE -> listOf(
                File(context.filesDir, AttachmentArchive.DIRECTORY),
                context.getExternalFilesDir(null),
            ).filterNotNull()
            else -> return false
        }.map { it.canonicalFile }
        roots.any { root -> candidate.path.startsWith(root.path + File.separator) }
    }.getOrDefault(false)

    fun clear(file: File) {
        runCatching { file.delete() }
        runCatching { File(file.path + ".tmp").delete() }
    }
}
