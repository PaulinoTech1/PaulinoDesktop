package com.paulinotech.paulinodesktop

import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

/**
 * Whether the USB tunnel answers. With the cable out, adb on some phones keeps accepting on the
 * reverse port and then says nothing, so a request used to wait out its whole read timeout.
 *
 * Adapted from PhoneBox `UsbProbe` (https://github.com/ersinkoc/phonebox, MIT).
 */
internal object UsbProbe {
    enum class Result {
        /** The pinned certificate answered. */
        REACHABLE,
        /** Something accepted the port, but no saved certificate was checked. Not the computer. */
        OPEN,
        /** Nothing listens. Cheap to try again. */
        REFUSED,
        /** Accepted, then silent, closed, or not the pinned certificate. */
        STALLED,
    }

    /** TCP connect only. An open port without a saved certificate is [Result.OPEN], not the computer. */
    fun tcp(host: String, port: Int, connectMs: Int = 400): Result {
        val raw = Socket()
        try {
            raw.connect(InetSocketAddress(host, port), connectMs)
            return Result.OPEN
        } catch (_: SocketTimeoutException) {
            return Result.STALLED
        } catch (_: Exception) {
            return Result.REFUSED
        } finally {
            try { raw.close() } catch (_: Exception) {}
        }
    }

    /**
     * TLS handshake with [factory], before a request is sent. A silent accept is [Result.STALLED]
     * once [handshakeMs] runs out, not after the caller's full read timeout.
     */
    fun check(factory: SSLSocketFactory, host: String, port: Int, connectMs: Int = 400, handshakeMs: Int = 1500): Result {
        val raw = Socket()
        try {
            try {
                raw.connect(InetSocketAddress(host, port), connectMs)
            } catch (_: SocketTimeoutException) {
                return Result.STALLED
            } catch (_: Exception) {
                return Result.REFUSED
            }
            return try {
                raw.soTimeout = handshakeMs
                (factory.createSocket(raw, host, port, false) as SSLSocket).use { it.startHandshake() }
                Result.REACHABLE
            } catch (_: Exception) {
                Result.STALLED
            }
        } finally {
            try { raw.close() } catch (_: Exception) {}
        }
    }

    /**
     * Handshake that trusts the certificate only when its SHA-256 matches [pin]. The pin replaces
     * hostname checks: the tunnel is loopback, and the computer wrote the pin over adb.
     */
    fun checkPinned(host: String, port: Int, pin: String, connectMs: Int = 400, handshakeMs: Int = 1500): Result {
        if (!UsbKeyPolicy.isPin(pin)) return Result.STALLED
        val raw = Socket()
        try {
            try {
                raw.connect(InetSocketAddress(host, port), connectMs)
            } catch (_: SocketTimeoutException) {
                return Result.STALLED
            } catch (_: Exception) {
                return Result.REFUSED
            }
            val seen = arrayOfNulls<String>(1)
            val context = SSLContext.getInstance("TLS")
            context.init(null, arrayOf(pinningTrust(seen, pin)), SecureRandom())
            return try {
                raw.soTimeout = handshakeMs
                val ssl = context.socketFactory.createSocket(raw, host, port, false) as SSLSocket
                ssl.use {
                    val params = it.sslParameters
                    params.endpointIdentificationAlgorithm = null
                    it.sslParameters = params
                    it.startHandshake()
                }
                if (seen[0] == pin) Result.REACHABLE else Result.STALLED
            } catch (_: Exception) {
                Result.STALLED
            }
        } finally {
            try { raw.close() } catch (_: Exception) {}
        }
    }

    private fun pinningTrust(seen: Array<String?>, pin: String): X509TrustManager = object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
            val leaf = chain.firstOrNull() ?: throw CertificateException("empty certificate")
            val fingerprint = UsbPins.sha256(leaf.encoded)
            seen[0] = fingerprint
            if (fingerprint != pin) throw CertificateException("certificate does not match the saved pin")
        }
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }
}

internal object UsbPins {
    fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
