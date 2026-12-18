package com.serhiizbarazkyi.mutate.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkHelperTest {

    @Test
    fun extractHost_handlesSchemesPortsCredentialsAndIpv6() {
        assertEquals("192.168.1.10", LocalNetworkHelper.extractHost("http://user:pass@192.168.1.10:8123/lovelace"))
        assertEquals("fe80::1", LocalNetworkHelper.extractHost("http://[fe80::1%wlan0]:8080/status"))
        assertEquals("example.com", LocalNetworkHelper.extractHost("https://example.com:8443/path?a=1"))
    }

    @Test
    fun isLocalNetworkHost_detectsLanRangesAndLeavesPublicAndLoopbackUntouched() {
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://192.168.1.1"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://10.0.0.5:8080"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://172.16.0.1"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://172.31.255.254"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://169.254.1.1"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://[fe80::1]/"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://[fd12:3456:789a::1]/"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://printer.local"))
        assertTrue(LocalNetworkHelper.isLocalNetworkHost("http://homeassistant:8123"))

        assertFalse(LocalNetworkHelper.isLocalNetworkHost("https://example.com"))
        assertFalse(LocalNetworkHelper.isLocalNetworkHost("http://172.15.0.1"))
        assertFalse(LocalNetworkHelper.isLocalNetworkHost("http://172.32.0.1"))
        assertFalse(LocalNetworkHelper.isLocalNetworkHost("http://127.0.0.1:8080"))
        assertFalse(LocalNetworkHelper.isLocalNetworkHost("http://localhost:3000"))
    }
}