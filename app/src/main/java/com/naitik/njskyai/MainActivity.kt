package com.naitik.njskyai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Ink = Color(0xFF080B14)
private val Panel = Color(0xFF141A29)
private val Accent = Color(0xFF9A8CFF)
private val Muted = Color(0xFF9BA6BC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SkyTheme { SkyHome() } }
    }
}

@Composable
private fun SkyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            secondary = Color(0xFF73DCC8),
            background = Ink,
            surface = Panel,
            onBackground = Color(0xFFF4F5FA),
            onSurface = Color(0xFFF4F5FA)
        ),
        content = content
    )
}

private data class ChatMessage(val text: String, val fromUser: Boolean)

@Composable
private fun SkyHome() {
    var input by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var endpoint by remember { mutableStateOf("https://openrouter.ai/api/v1/chat/completions") }
    var model by remember { mutableStateOf("openrouter/free") }
    var apiKey by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Add a free-compatible API key in Settings to enable cloud chat.") }
    val messages = remember { mutableStateListOf(ChatMessage("Hi! I'm NJ Sky AI. I can chat now once you connect an OpenAI-compatible model provider. Android automation is not enabled in this first build.", false)) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF11182A), Ink, Color(0xFF080A12))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(Accent.copy(alpha = .18f), CircleShape).border(1.dp, Accent.copy(alpha = .45f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Accent)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("NJ SKY", fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("PERSONAL AI AGENT  •  MVP 0.1", fontSize = 9.sp, color = Muted, letterSpacing = 1.sp)
                }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Settings", tint = Muted) }
            }

            Surface(color = Color.White.copy(alpha = .045f), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(22.dp))) {
                Column(Modifier.padding(17.dp)) {
                    Text("Your AI workspace", fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(5.dp))
                    Text("Tell Sky what you want to work on.", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(if (apiKey.isBlank()) Color(0xFFFFC36A) else Color(0xFF65D9B4), CircleShape))
                        Spacer(Modifier.width(7.dp))
                        Text(if (apiKey.isBlank()) "AI provider not connected" else "Provider configured for this session", color = Muted, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("CONVERSATION", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(messages) { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                        Surface(
                            color = if (message.fromUser) Accent.copy(alpha = .22f) else Color.White.copy(alpha = .07f),
                            shape = RoundedCornerShape(17.dp),
                            modifier = Modifier.widthIn(max = 310.dp).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(17.dp))
                        ) {
                            Text(message.text, Modifier.padding(horizontal = 14.dp, vertical = 11.dp), fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
                if (busy) item { Text("Sky is thinking…", color = Accent, fontSize = 12.sp) }
            }

            Text(status, color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(bottom = 7.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask NJ Sky anything…", color = Muted) },
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 4
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        val prompt = input.trim()
                        if (prompt.isNotEmpty() && !busy) {
                            input = ""
                            messages.add(ChatMessage(prompt, true))
                            if (apiKey.isBlank()) {
                                messages.add(ChatMessage("Connect an API key in Settings first. Choose a provider that offers a free tier; NJ Sky does not have a built-in paid fallback.", false))
                            } else {
                                busy = true
                                status = "Sending request to your configured provider…"
                                scope.launch {
                                    val result = runCatching { ChatApi.complete(endpoint, model, apiKey, messages.toList()) }
                                    result.onSuccess { messages.add(ChatMessage(it, false)); status = "Response received." }
                                        .onFailure { messages.add(ChatMessage("Request failed: ${it.message ?: "Unknown error"}", false)); status = "Check your connection and provider settings." }
                                    busy = false
                                }
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.size(52.dp)
                ) { Icon(Icons.Default.ArrowUpward, "Send") }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("AI provider") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Use a provider that offers a free tier. Your API key stays in memory and is cleared when the app process ends.", color = Muted, fontSize = 12.sp)
                    OutlinedTextField(endpoint, { endpoint = it }, label = { Text("API endpoint") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("Model ID") }, singleLine = true)
                    OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key (session only)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Close") } }
        )
    }
}

private object ChatApi {
    suspend fun complete(endpoint: String, model: String, key: String, history: List<ChatMessage>): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val connection = java.net.URL(endpoint).openConnection() as java.net.HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 45000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $key")
                val requestMessages = org.json.JSONArray()
                    .put(org.json.JSONObject().put("role", "system").put("content", "You are NJ Sky AI, a helpful assistant. Do not claim to control the phone or complete actions unless an enabled tool actually did so."))
                history.takeLast(12).forEach { message ->
                    requestMessages.put(
                        org.json.JSONObject()
                            .put("role", if (message.fromUser) "user" else "assistant")
                            .put("content", message.text)
                    )
                }
                val payload = org.json.JSONObject().apply {
                    put("model", model)
                    put("messages", requestMessages)
                }
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                if (code !in 200..299) error("HTTP $code: ${body.take(300)}")
                org.json.JSONObject(body).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            } finally {
                connection.disconnect()
            }
        }
}
