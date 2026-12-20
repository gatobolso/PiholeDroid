package com.gatobolso.piholedroid.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlNormalizerTest {

    @Test
    fun `adds http scheme when missing`() {
        val result = UrlNormalizer.normalize("192.168.1.50")
        assertEquals("http://192.168.1.50", result.getOrThrow())
    }

    @Test
    fun `strips admin suffix and trailing slash`() {
        val result = UrlNormalizer.normalize("http://pi.hole/admin/login/")
        assertEquals("http://pi.hole", result.getOrThrow())
    }

    @Test
    fun `strips api suffix and preserves custom port`() {
        val result = UrlNormalizer.normalize("https://dns.local:8443/api/docs")
        assertEquals("https://dns.local:8443", result.getOrThrow())
        assertTrue(UrlNormalizer.isHttps(result.getOrThrow()))
    }

    @Test
    fun `preserves reverse proxy subpath`() {
        val result = UrlNormalizer.normalize("https://home.example.com/pihole/admin")
        assertEquals("https://home.example.com/pihole", result.getOrThrow())
    }

    @Test
    fun `rejects empty or invalid scheme`() {
        assertTrue(UrlNormalizer.normalize("   ").isFailure)
        assertTrue(UrlNormalizer.normalize("ftp://192.168.1.50").isFailure)
        assertFalse(UrlNormalizer.isHttps("http://192.168.1.50"))
    }
}
