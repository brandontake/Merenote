package com.ezpnix.writeon.presentation.components.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarkdownUrlPolicyTest {

    @Test
    fun `allows supported web and mail links`() {
        assertEquals("https://example.com/path", sanitizeLinkUrl("https://example.com/path"))
        assertEquals("http://example.com", sanitizeLinkUrl("http://example.com"))
        assertEquals("mailto:notes@example.com", sanitizeLinkUrl("mailto:notes@example.com"))
    }

    @Test
    fun `rejects executable file and arbitrary intent schemes`() {
        assertNull(sanitizeLinkUrl("javascript:alert(1)"))
        assertNull(sanitizeLinkUrl("file:///etc/passwd"))
        assertNull(sanitizeLinkUrl("intent://example.com/#Intent;scheme=https;end"))
        assertNull(sanitizeLinkUrl("custom:value"))
    }

    @Test
    fun `rejects whitespace controls and oversized URLs`() {
        assertNull(sanitizeLinkUrl("java\nscript:alert(1)"))
        assertNull(sanitizeLinkUrl("https://example.com/with space"))
        assertNull(sanitizeLinkUrl("https://example.com/" + "a".repeat(MAX_LINK_URL_LENGTH)))
    }
}
