package com.npv.sshclient

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val NPVBackground = Color(0xFF071326)
private val NPVPanel = Color(0xFF10223D)
private val NPVBlue = Color(0xFF00BFFF)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NPVApp()
        }
    }
}

@Composable
fun NPVApp() {

    val connector = remember { SshConnector() }
    val scope = rememberCoroutineScope()

    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var proxyHost by remember { mutableStateOf("") }
    var proxyPort by remember { mutableStateOf("8080") }

    var payload by remember {
        mutableStateOf(
            "CONNECT [host]:[port] HTTP/1.1\\r\\nHost: [host]:[port]\\r\\n\\r\\n"
        )
    }

    var mode by remember {
        mutableStateOf(SshMode.DIRECT)
    }

    var status by remember {
        mutableStateOf("Not connected")
    }

    var connected by remember {
        mutableStateOf(false)
    }

    var busy by remember {
        mutableStateOf(false)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = NPVBlue,
            background = NPVBackground,
            surface = NPVPanel
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NPVBackground)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),

            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                "NPV VPN",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                "SSH CLIENT PRO",
                color = NPVBlue,
                fontSize = 14.sp
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = NPVPanel
                )
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {

                    Text(
                        if (connected) "CONNECTED" else "DISCONNECTED",
                        color = if (connected)
                            Color(0xFF45E58A)
                        else
                            Color(0xFFFFB74D),
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        status,
                        color = Color.LightGray
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(
                        modifier = Modifier.fillMaxWidth(),

                        enabled = !busy && (
                            connected ||
                            (
                                host.isNotBlank() &&
                                username.isNotBlank() &&
                                password.isNotEmpty()
                            )
                        ),

                        onClick = {

                            if (connected) {

                                connector.disconnect()

                                connected = false
                                status = "Disconnected"

                            } else {

                                scope.launch {

                                    busy = true
                                    status = "Connecting..."

                                    val result = withContext(
                                        Dispatchers.IO
                                    ) {
                                        runCatching {

                                            connector.connect(
                                                SshProfile(
                                                    host = host.trim(),
                                                    port = port.toIntOrNull() ?: 22,
                                                    username = username,
                                                    password = password,
                                                    mode = mode,
                                                    proxyHost = proxyHost.trim(),
                                                    proxyPort = proxyPort.toIntOrNull() ?: 8080,
                                                    payload = payload
                                                )
                                            )
                                        }
                                    }

                                    connected =
                                        result.isSuccess &&
                                        connector.isConnected()

                                    status =
                                        result.exceptionOrNull()?.message
                                            ?: "SOCKS5: 127.0.0.1:1080"

                                    busy = false
                                }
                            }
                        },

                        colors = ButtonDefaults.buttonColors(
                            containerColor = NPVBlue,
                            contentColor = NPVBackground
                        )
                    ) {

                        Text(
                            when {
                                busy -> "CONNECTING..."
                                connected -> "DISCONNECT"
                                else -> "CONNECT"
                            }
                        )
                    }
                }
            }

            Text(
                "CONNECTION MODE",
                color = NPVBlue,
                fontWeight = FontWeight.Bold
            )

            SshMode.entries.forEach { item ->

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    RadioButton(
                        selected = mode == item,
                        onClick = { mode = item }
                    )

                    Text(
                        item.title,
                        color = Color.White
                    )
                }
            }

            Text(
                "SSH SERVER",
                color = NPVBlue,
                fontWeight = FontWeight.Bold
            )

            NPVField("Server / Host", host) {
                host = it
            }

            NPVField("SSH Port", port) {
                port = it
            }

            NPVField("Username", username) {
                username = it
            }

            NPVField(
                "Password",
                password,
                secret = true
            ) {
                password = it
            }

            if (mode == SshMode.HTTP_PAYLOAD) {

                Text(
                    "HTTP PROXY",
                    color = NPVBlue,
                    fontWeight = FontWeight.Bold
                )

                NPVField("Proxy Host", proxyHost) {
                    proxyHost = it
                }

                NPVField("Proxy Port", proxyPort) {
                    proxyPort = it
                }

                NPVField("Payload", payload) {
                    payload = it
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = NPVPanel
                )
            ) {

                Column(
                    Modifier.padding(14.dp)
                ) {

                    Text(
                        "NPV SSH CLIENT",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Version 1.0.0",
                        color = Color.LightGray
                    )

                    Text(
                        "Local SOCKS5: 127.0.0.1:1080",
                        color = NPVBlue
                    )
                }
            }
        }
    }
}

@Composable
fun NPVField(
    label: String,
    value: String,
    secret: Boolean = false,
    onValue: (String) -> Unit
) {

    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,

        visualTransformation =
            if (secret) PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,

        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NPVBlue,
            focusedLabelColor = NPVBlue,
            cursorColor = NPVBlue,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}
