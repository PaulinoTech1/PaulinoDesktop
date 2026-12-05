package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import javax.net.ssl.SSLSocketFactory

/** A silent USB tunnel is found out in a moment, not after a request's whole read timeout. */
class UsbProbeTest {
    private val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
    private val loopback = InetAddress.getLoopbackAddress()

    @Test fun aPortNobodyListensOnIsRefused() {
        val port = ServerSocket(0, 1, loopback).use { it.localPort }
        assertEquals(UsbProbe.Result.REFUSED, UsbProbe.check(factory, loopback.hostAddress!!, port))
        assertEquals(UsbProbe.Result.REFUSED, UsbProbe.tcp(loopback.hostAddress!!, port))
    }

    @Test fun aTunnelThatAcceptsAndStaysSilentIsStalledWithinTheHandshakeTime() {
        ServerSocket(0, 1, loopback).use { server ->
            val started = System.nanoTime()
            val result = UsbProbe.check(factory, loopback.hostAddress!!, server.localPort, handshakeMs = 300)
            val tookMs = (System.nanoTime() - started) / 1_000_000
            assertEquals(UsbProbe.Result.STALLED, result)
            assertTrue("took $tookMs ms", tookMs < 3000)
        }
    }

    @Test fun aTunnelThatClosesAtOnceIsStalled() {
        ServerSocket(0, 1, loopback).use { server ->
            val closer = Thread { try { server.accept().close() } catch (_: Exception) {} }.apply { start() }
            assertEquals(UsbProbe.Result.STALLED, UsbProbe.check(factory, loopback.hostAddress!!, server.localPort, handshakeMs = 2000))
            closer.join(2000)
        }
    }

    @Test fun anOpenTcpPortIsReachableAndABadPinDoesNotHandshake() {
        ServerSocket(0, 1, loopback).use { server ->
            val accepter = Thread { try { server.accept().close() } catch (_: Exception) {} }.apply { start() }
            assertEquals(UsbProbe.Result.OPEN, UsbProbe.tcp(loopback.hostAddress!!, server.localPort))
            accepter.join(2000)
        }
        assertEquals(UsbProbe.Result.STALLED, UsbProbe.checkPinned(loopback.hostAddress!!, 1, "not-a-pin"))
    }
}
