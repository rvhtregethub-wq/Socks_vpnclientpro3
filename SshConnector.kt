package com.npv.sshclient

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.SocketFactory
import java.net.Socket
import java.net.InetSocketAddress
import java.io.InputStream
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class SshConnector {

    private var session: Session? = null

    fun connect(profile: SshProfile) {

        require(profile.host.isNotBlank()) {
            "Server address required"
        }

        require(profile.username.isNotBlank()) {
            "Username required"
        }

        require(profile.password.isNotEmpty()) {
            "Password required"
        }

        val jsch = JSch()

        val ssh = jsch.getSession(
            profile.username,
            profile.host,
            profile.port
        )

        ssh.setPassword(profile.password)

        // Prototype only: replace with host-key fingerprint verification.
        ssh.setConfig("StrictHostKeyChecking", "no")

        ssh.setServerAliveInterval(15000)
        ssh.setServerAliveCountMax(3)

        when (profile.mode) {

            SshMode.DIRECT -> {
                // Direct SSH connection
            }

            SshMode.TLS -> {

                ssh.setSocketFactory(object : SocketFactory {

                    override fun createSocket(
                        host: String,
                        port: Int
                    ): Socket {
                        val socket =
                            SSLSocketFactory.getDefault()
                                .createSocket(host, port) as SSLSocket

                        socket.startHandshake()
                        return socket
                    }

                    override fun getInputStream(
                        socket: Socket
                    ): InputStream {
                        return socket.getInputStream()
                    }

                    override fun getOutputStream(
                        socket: Socket
                    ): java.io.OutputStream {
                        return socket.getOutputStream()
                    }
                })
            }

            SshMode.HTTP_PAYLOAD -> {

                require(profile.proxyHost.isNotBlank()) {
                    "HTTP proxy address required"
                }

                ssh.setSocketFactory(object : SocketFactory {

                    override fun createSocket(
                        host: String,
                        port: Int
                    ): Socket {

                        val socket = Socket()

                        socket.connect(
                            InetSocketAddress(
                                profile.proxyHost,
                                profile.proxyPort
                            ),
                            15000
                        )

                        socket.soTimeout = 15000

                        val request = profile.payload
                            .replace("[host]", host)
                            .replace("[port]", port.toString())
                            .replace("\\r", "\r")
                            .replace("\\n", "\n")

                        val output = socket.getOutputStream()

                        output.write(
                            request.toByteArray(
                                Charsets.ISO_8859_1
                            )
                        )

                        output.flush()

                        val input = socket.getInputStream()
                        val response = StringBuilder()

                        var state = 0

                        while (
                            response.length < 8192 &&
                            state < 4
                        ) {
                            val b = input.read()

                            if (b == -1) {
                                error("Proxy closed connection")
                            }

                            response.append(b.toChar())

                            state = when {
                                state == 0 && b == 13 -> 1
                                state == 1 && b == 10 -> 2
                                state == 2 && b == 13 -> 3
                                state == 3 && b == 10 -> 4
                                b == 13 -> 1
                                else -> 0
                            }
                        }

                        val header = response.toString()

                        check(
                            header.startsWith("HTTP/1.1 200") ||
                            header.startsWith("HTTP/1.0 200")
                        ) {
                            "HTTP proxy rejected connection"
                        }

                        socket.soTimeout = 0

                        return socket
                    }

                    override fun getInputStream(
                        socket: Socket
                    ): InputStream {
                        return socket.getInputStream()
                    }

                    override fun getOutputStream(
                        socket: Socket
                    ): java.io.OutputStream {
                        return socket.getOutputStream()
                    }
                })
            }
        }

        ssh.connect(20000)

        ssh.setPortForwardingD(1080)

        session = ssh
    }

    fun disconnect() {

        session?.let {
            try {
                it.delPortForwardingD(1080)
            } catch (_: Exception) {
            }

            it.disconnect()
        }

        session = null
    }

    fun isConnected(): Boolean {
        return session?.isConnected == true
    }
}
