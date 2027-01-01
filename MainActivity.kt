package com.npv.sshclient

enum class SshMode(val title: String) {
    DIRECT("SSH Direct"),
    HTTP_PAYLOAD("SSH HTTP Proxy + Payload"),
    TLS("SSH TLS")
}

data class SshProfile(
    val name: String = "My SSH Server",
    val host: String,
    val port: Int = 22,
    val username: String,
    val password: String,
    val mode: SshMode = SshMode.DIRECT,
    val proxyHost: String = "",
    val proxyPort: Int = 8080,
    val payload: String =
        "CONNECT [host]:[port] HTTP/1.1\\r\\nHost: [host]:[port]\\r\\n\\r\\n"
)
