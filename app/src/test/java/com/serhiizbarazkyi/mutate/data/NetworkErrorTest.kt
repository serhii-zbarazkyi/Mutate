package com.serhiizbarazkyi.mutate.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class NetworkErrorTest {

    @Test
    fun httpErrorWithoutReason_doesNotDuplicateStatusCode() {
        val err = NetworkError.fromThrowable(IOException("HTTP 501: "), "https://example.com")
        assertTrue(err is NetworkError.HttpError)
        assertEquals("HTTP server error (501)", err.userMessage)
    }

    @Test
    fun httpErrorWithRedundantCodeAsReason_doesNotDuplicateStatusCode() {
        val err = NetworkError.fromThrowable(IOException("HTTP 501: 501"), "https://example.com")
        assertTrue(err is NetworkError.HttpError)
        assertEquals("HTTP server error (501)", err.userMessage)
    }

    @Test
    fun httpErrorWithReason_stripsLeadingCodeAndPreservesReason() {
        val err = NetworkError.fromThrowable(IOException("HTTP 501: 501 Not Implemented"), "https://example.com")
        assertTrue(err is NetworkError.HttpError)
        assertEquals("HTTP server error 501: Not Implemented", err.userMessage)
    }

    @Test
    fun http504And408WithTimeoutReason_preserveHttpStatus() {
        val err504 = NetworkError.fromThrowable(IOException("HTTP 504: Gateway Timeout"), "https://example.com")
        assertTrue(err504 is NetworkError.HttpError)
        assertEquals(504, (err504 as NetworkError.HttpError).statusCode)

        val err408 = NetworkError.fromThrowable(IOException("HTTP 408: Request Timeout"), "https://example.com")
        assertTrue(err408 is NetworkError.HttpError)
        assertEquals(408, (err408 as NetworkError.HttpError).statusCode)
    }

    @Test
    fun connectException_andTransientTlsSocketReset_areMappedSeparatelyFromDnsAndCertErrors() {
        val connectErr = NetworkError.fromThrowable(
            java.net.ConnectException("Failed to connect to example.com/93.184.216.34:443"),
            "https://example.com"
        )
        assertTrue(connectErr is NetworkError.General)
        assertFalse(connectErr is NetworkError.DnsFailure)

        val transientTls = NetworkError.fromThrowable(
            javax.net.ssl.SSLProtocolException("Read error: ssl=0x1: I/O error during system call, Connection reset by peer"),
            "https://example.com"
        )
        assertTrue(transientTls is NetworkError.General)
        assertFalse(transientTls is NetworkError.SslFailure)

        val certFailure = NetworkError.fromThrowable(
            javax.net.ssl.SSLPeerUnverifiedException("Hostname not verified"),
            "https://example.com"
        )
        assertTrue(certFailure is NetworkError.SslFailure)
    }
}