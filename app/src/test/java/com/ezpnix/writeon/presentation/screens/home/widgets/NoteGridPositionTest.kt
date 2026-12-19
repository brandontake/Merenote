package com.ezpnix.writeon.presentation.screens.home.widgets

import com.ezpnix.writeon.domain.model.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteGridPositionTest {
    private val feed = listOf(
        note(7, pinned = true), note(12), note(8, pinned = true), note(13), note(11),
    )

    private fun note(id: Int, pinned: Boolean = false) =
        Note(id = id, name = "Note $id", description = "", pinned = pinned)

    @Test
    fun `no reveal preserves order inside the regular sections`() {
        val (pinned, regular) = partitionNoteGrid(feed, leadingId = null)
        assertEquals(listOf(7, 8), pinned.map { it.id })
        assertEquals(listOf(12, 13, 11), regular.map { it.id })
    }

    @Test
    fun `leading note is not repeated in either regular section`() {
        val (pinned, regular) = partitionNoteGrid(feed, leadingId = 8)
        assertEquals(listOf(7), pinned.map { it.id })
        assertEquals(listOf(12, 13, 11), regular.map { it.id })
        assertEquals(listOf(12, 11), partitionNoteGrid(feed, leadingId = 13).second.map { it.id })
    }

    @Test
    fun `leading note outside the loaded or filtered feed does not alter the regular sections`() {
        assertEquals(partitionNoteGrid(feed, null), partitionNoteGrid(feed, 99))
    }
}
