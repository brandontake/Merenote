package com.ezpnix.writeon.data.repository
import androidx.room.withTransaction
import com.ezpnix.writeon.data.local.dao.compareAndSwapVaultFields
import com.ezpnix.writeon.data.local.database.NoteDatabaseProvider
import com.ezpnix.writeon.domain.model.Attachment
import com.ezpnix.writeon.domain.model.Note
import com.ezpnix.writeon.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
class NoteRepositoryImpl @Inject constructor(
    private val provider: NoteDatabaseProvider
) : NoteRepository {
    override fun getAllNotes(): Flow<List<Note>> {
        return provider.noteDao().getAllNotes()
    }
    override suspend fun getAllNotesSync(): List<Note> {
        return provider.noteDao().getAllNotesSync()
    }
    override suspend fun getActiveNotesPage(afterId: Int, limit: Int): List<Note> =
        provider.noteDao().getActiveNotesPage(afterId, limit)
    override suspend fun getTrashedNotesPage(afterId: Int, limit: Int): List<Note> =
        provider.noteDao().getTrashedNotesPage(afterId, limit)

    override fun observeNoteListMetadata() = provider.noteDao().observeNoteListMetadata()
    override suspend fun addNote(note: Note) {
        provider.noteDao().addNote(note)
    }
    override suspend fun updateNote(note: Note) {
        provider.noteDao().updateNote(note)
    }
    override suspend fun deleteNote(note: Note) {
        provider.noteDao().deleteNote(note)
    }
    override suspend fun updatePinned(id: Int, pinned: Boolean) {
        provider.noteDao().updatePinned(id, pinned)
    }
    override suspend fun updateTags(id: Int, tags: List<String>) {
        provider.noteDao().updateTags(id, tags)
    }
    override suspend fun updateTrashed(id: Int, trashed: Boolean) {
        provider.noteDao().updateTrashed(id, trashed)
    }
    override suspend fun updatePlainDescription(id: Int, description: String) {
        provider.noteDao().updatePlainDescription(id, description)
    }

    override suspend fun updateVaultFields(
        id: Int,
        previousName: String,
        previousDescription: String,
        name: String,
        description: String,
    ): Int {
        // DAT-01: the CAS lives on the live database rather than on the wrapped DAO so the
        // `previous*` predicates are part of the same statement as the write. The row is left
        // untouched when an editor save replaced it after the sweep read it.
        //
        // The statement is already atomic; the transaction wrapper is what tells Room's
        // invalidation tracker that the table changed. A raw write does not pass through the
        // generated DAO's transaction hooks, and without this the open list would keep showing
        // its pre-sweep emission until some other write happened to wake the tracker.
        val database = provider.instance()
        return database.withTransaction {
            database.compareAndSwapVaultFields(
                id = id,
                previousName = previousName,
                previousDescription = previousDescription,
                name = name,
                description = description,
            )
        }
    }

    override suspend fun saveNoteWithAttachments(
        note: Note,
        upsertAttachments: List<Attachment>,
        reviveAttachmentIds: List<String>,
        trashAttachmentIds: List<String>,
    ): Int = saveNoteWithAttachmentState(
        note, upsertAttachments, reviveAttachmentIds, trashAttachmentIds
    ).noteId

    override suspend fun saveNoteWithAttachmentState(
        note: Note,
        upsertAttachments: List<Attachment>,
        reviveAttachmentIds: List<String>,
        trashAttachmentIds: List<String>,
    ): NoteRepository.AttachmentSaveResult {
        // The body and its attachment states commit together. In particular, Undo may safely replay
        // against a partially changed disk only after this single transaction has completed.
        return provider.instance().withTransaction {
            val noteDao = provider.noteDao()
            val insertedId = if (note.id == 0) {
                noteDao.addNoteReturningId(note).toInt()
            } else {
                val changed = noteDao.updateNote(note)
                check(changed > 0) {
                    "Note ${note.id} no longer exists; refusing to save its attachments"
                }
                note.id
            }
            val attachmentDao = provider.attachmentDao()
            if (upsertAttachments.isNotEmpty()) {
                attachmentDao.upsert(upsertAttachments.map { it.copy(noteId = insertedId) })
            }
            if (reviveAttachmentIds.isNotEmpty()) {
                attachmentDao.setTrashedAt(reviveAttachmentIds, null)
            }
            val trashedAt = System.currentTimeMillis().takeIf { trashAttachmentIds.isNotEmpty() }
            if (trashedAt != null) attachmentDao.setTrashedAt(trashAttachmentIds, trashedAt)
            NoteRepository.AttachmentSaveResult(insertedId, trashedAt)
        }
    }

    override suspend fun restoreSavedAttachmentState(
        note: Note,
        trashedAttachmentIds: List<String>,
        revivedAttachmentIds: List<String>,
        expectedTrashedAt: Long?,
    ) {
        provider.instance().withTransaction {
            provider.noteDao().updateNote(note)
            val dao = provider.attachmentDao()
            if (expectedTrashedAt != null && trashedAttachmentIds.isNotEmpty()) {
                dao.restoreTrashedAt(trashedAttachmentIds, expectedTrashedAt)
            }
            if (revivedAttachmentIds.isNotEmpty()) {
                val timestamp = System.currentTimeMillis()
                dao.trashIfActive(revivedAttachmentIds, timestamp)
            }
        }
    }

    override suspend fun deleteNoteWithAttachments(note: Note): List<Attachment> {
        val attachmentDao = provider.attachmentDao()
        val attachments = attachmentDao.getByNoteId(note.id)
        provider.instance().withTransaction {
            attachmentDao.deleteByNoteId(note.id)
            provider.noteDao().deleteNote(note)
        }
        return attachments
    }

    override fun getNoteById(id: Int): Flow<Note> {
        return provider.noteDao().getNoteById(id)
    }
    override fun getTrashedNotes(): Flow<List<Note>> {
        return provider.noteDao().getTrashedNotes()
    }
    override fun getTrashedNoteCount(): Flow<Int> {
        return provider.noteDao().getTrashedNoteCount()
    }
    override fun getNotesByTag(tag: String): Flow<List<Note>> {
        // The old `WHERE :tag IN (tags)` SQL never matched (tags is one JSON text column), so the
        // tag screen always came up empty. Tags are decrypted here anyway, so filtering in memory
        // is both correct and no more expensive than the query it replaces.
        val wanted = tag.trim().lowercase()
        return provider.noteDao().getAllNotes()
            .map { notes -> notes.filter { note -> note.tags.any { it.lowercase() == wanted } } }
    }
    override suspend fun getAllTags(): List<String> {
        return provider.noteDao().getAllNotesSync().flatMap { it.tags }.distinct()
    }

    override suspend fun batchUpdateNotes(notes: List<Note>) {
        provider.noteDao().batchUpdateNotes(notes)
    }

    /**
     * SEC-5: only the failure count crosses into the domain layer.
     *
     * The sealed/already-sealed split is diagnostic and stays in the data layer's log; what the
     * startup job needs to decide "mark done or retry next launch" is whether anything was left
     * unsealed.
     */
    override suspend fun sealLegacyPlaintextRows(): Int =
        provider.sealLegacyPlaintextRows().failedRows

    /** SEC-4: the repository only forwards the failure count; success is "nothing left plain". */
    override suspend fun sealLegacyCaptions(): Int = provider.sealLegacyCaptions()

    override suspend fun getAllAttachments() = provider.attachmentDao().getAll()

    override suspend fun getAttachmentsForNote(noteId: Int) =
        provider.attachmentDao().getByNoteId(noteId)

    override suspend fun upsertAttachments(attachments: List<Attachment>) {
        if (attachments.isNotEmpty()) provider.attachmentDao().upsert(attachments)
    }

    override suspend fun assignAttachmentsToNote(noteId: Int, ids: List<String>) {
        if (ids.isNotEmpty()) provider.attachmentDao().assignNote(noteId, ids)
    }

    override suspend fun deleteAttachments(ids: List<String>) {
        if (ids.isNotEmpty()) provider.attachmentDao().deleteByIds(ids)
    }

    override suspend fun getAttachmentById(id: String): Attachment? =
        provider.attachmentDao().getById(id)

    override fun observeAttachmentsByType(type: String): Flow<List<Attachment>> =
        provider.attachmentDao().observeActiveByType(type)

    override fun observeTrashedAttachments(): Flow<List<Attachment>> =
        provider.attachmentDao().observeTrashed()

    override suspend fun setAttachmentTrashed(ids: List<String>, trashedAt: Long?) {
        if (ids.isNotEmpty()) provider.attachmentDao().setTrashedAt(ids, trashedAt)
    }

    override suspend fun setAttachmentTrashedAndUpdateNote(
        attachmentId: String,
        trashedAt: Long?,
        note: Note,
    ) {
        provider.instance().withTransaction {
            provider.attachmentDao().setTrashedAt(listOf(attachmentId), trashedAt)
            val changed = provider.noteDao().updateNote(note)
            check(changed > 0) {
                "Note ${note.id} no longer exists; refusing to move its attachment"
            }
        }
    }

    override suspend fun setAttachmentTrashedAndUpdatePlainDescription(
        attachmentId: String,
        trashedAt: Long?,
        noteId: Int,
        description: String,
    ) {
        provider.instance().withTransaction {
            provider.attachmentDao().setTrashedAt(listOf(attachmentId), trashedAt)
            provider.noteDao().updatePlainDescription(noteId, description)
        }
    }
}
