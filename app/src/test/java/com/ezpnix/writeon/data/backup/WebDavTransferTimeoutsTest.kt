package com.ezpnix.writeon.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavTransferTimeoutsTest {

    @Test
    fun `an empty known-size transfer gets the base budget`() {
        assertEquals(
            WebDavHttp.TRANSFER_BASE_SECONDS,
            WebDavTransferTimeouts.secondsFor(0),
        )
    }

    @Test
    fun `known-size budgets grow with the archive`() {
        val sizes = listOf(0L, 1L, 1024L, 1L shl 20, 1L shl 28, 1_073_741_824L)
        var previous = -1L

        sizes.forEach { size ->
            val budget = WebDavTransferTimeouts.secondsFor(size)
            assertTrue("budget must grow at $size bytes", budget >= previous)
            previous = budget
        }
    }

    @Test
    fun `unknown-size downloads have a finite whole-call timeout`() {
        assertTrue(WebDavHttp.UNKNOWN_SIZE_TRANSFER_TIMEOUT_SECONDS > WebDavHttp.READ_TIMEOUT_SECONDS)
        assertEquals(
            WebDavHttp.UNKNOWN_SIZE_TRANSFER_TIMEOUT_SECONDS * 1_000,
            WebDavHttp.clientForTransfer(expectedBytes = null).callTimeoutMillis.toLong(),
        )
    }

    @Test
    fun `a negative size is treated as empty`() {
        assertEquals(
            WebDavHttp.TRANSFER_BASE_SECONDS,
            WebDavTransferTimeouts.secondsFor(-1L),
        )
    }
}
