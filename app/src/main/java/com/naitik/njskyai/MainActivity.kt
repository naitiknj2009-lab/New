package com.naitik.njskyai

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Ink = Color(0xFF080B14)
private val Accent = Color(0xFF9A8CFF)
private val Muted = Color(0xFF9BA6BC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SkyTheme { SkyHome(applicationContext, intent?.getStringExtra("nj_sky_prompt").orEmpty()) } }
    }
}

@Composable
private fun SkyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = Accent, secondary = Color(0xFF73DCC8), background = Ink, surface = Color(0xFF141A29), onBackground = Color(0xFFF4F5FA), onSurface = Color(0xFFF4F5FA)),
        content = content
    )
}

private data class ChatMessage(val text: String, val fromUser: Boolean)

@Composable
private fun SkyHome(context: Context, initialPrompt: String) {
    val prefs = remember { context.getSharedPreferences("nj_sky_preferences", Context.MODE_PRIVATE) }
    var input by remember { mutableStateOf(initialPrompt) }
    var browserAddress by remember { mutableStateOf("https://www.google.com") }
    var showSettings by remember { mutableStateOf(false) }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "https://openrouter.ai/api/v1/chat/completions") ?: "") }
    var model by remember { mutableStateOf(prefs.getString("model", "openrouter/free") ?: "") }
    var apiKey by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("chat") }
    var status by remember { mutableStateOf("Connect an AI provider in Settings to start chatting.") }
    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            val stored = prefs.getString("chat_history", null)
            if (!stored.isNullOrBlank()) runCatching {
                val array = JSONArray(stored)
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(ChatMessage(item.getString("text"), item.getBoolean("user")))
                }
            }
            if (isEmpty()) add(ChatMessage("Hi! I'm NJ Sky AI. Connect an AI provider in Settings to begin. Use the Browser tab to browse websites inside the app.", false))
        }
    }
    val scope = rememberCoroutineScope()
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = spoken
        }
    }
    val microphonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to NJ Sky")
            }
            speechLauncher.launch(intent)
        } else status = "Microphone permission was not granted."
    }
    val textToSpeech = remember { TextToSpeech(context, null) }
    DisposableEffect(textToSpeech) {
        onDispose { textToSpeech.stop(); textToSpeech.shutdown() }
    }

    fun saveHistory() {
        val array = JSONArray()
        messages.takeLast(100).forEach { array.put(JSONObject().put("text", it.text).put("user", it.fromUser)) }
        prefs.edit().putString("chat_history", array.toString()).apply()
    }
    fun sendMessage() {
        val prompt = input.trim()
        if (prompt.isEmpty() || busy) return
        input = ""
        messages.add(ChatMessage(prompt, true))
        saveHistory()
        if (apiKey.isBlank()) {
            messages.add(ChatMessage("Open Settings and add an API key from a provider you trust. The key is kept only in memory and is not saved.", false))
            saveHistory()
            return
        }
        busy = true
        status = "Waiting for your configured AI provider…"
        scope.launch {
            val result = runCatching { ChatApi.complete(endpoint, model, apiKey, messages.toList()) }
            result.onSuccess { messages.add(ChatMessage(it, false)); status = "Reply received." }
                .onFailure { messages.add(ChatMessage("I couldn't get a reply. " + (it.message?.take(240) ?: "Unknown network or provider error"), false)); status = "Request failed. Check endpoint, model, key, and connection." }
            saveHistory()
            busy = false
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF11182A), Ink, Color(0xFF080A12))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(Accent.copy(alpha = .18f), CircleShape).border(1.dp, Accent.copy(alpha = .45f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Accent)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("NJ SKY", fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("PERSONAL AI WORKSPACE", fontSize = 9.sp, color = Muted, letterSpacing = 1.sp)
                }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Settings", tint = Muted) }
                TextButton(onClick = {
                    if (Settings.canDrawOverlays(context)) {
                        context.startService(Intent(context, FloatingAssistantService::class.java))
                        status = "Floating assistant started. Drag the bubble; tap it to expand."
                    } else {
                        val permissionIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(permissionIntent)
                        status = "Allow NJ Sky AI to display over other apps, then tap Float again."
                    }
                }) { Text("Float", color = Accent, fontSize = 12.sp) }
            }
            Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .05f), RoundedCornerShape(16.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                NavigationButton("Chat", activeTab == "chat", Modifier.weight(1f), { activeTab = "chat" }) { Icon(Icons.Default.Chat, null, modifier = Modifier.size(16.dp)) }
                NavigationButton("Browser", activeTab == "browser", Modifier.weight(1f), { activeTab = "browser" }) { Icon(Icons.Default.Language, null, modifier = Modifier.size(16.dp)) }
            }
            Spacer(Modifier.height(12.dp))
            if (activeTab == "chat") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Your AI workspace", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (apiKey.isBlank()) "Provider not connected" else "Provider configured for this session", color = Muted, fontSize = 11.sp)
                    }
                    IconButton(onClick = {
                        messages.lastOrNull { !it.fromUser }?.text?.let { reply ->
                            textToSpeech.language = Locale.getDefault()
                            textToSpeech.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "nj-sky-reply")
                        }
                    }) { Icon(Icons.Default.VolumeUp, "Read latest reply aloud", tint = Muted) }
                    IconButton(onClick = {
                        messages.clear()
                        messages.add(ChatMessage("Conversation cleared. What would you like to work on?", false))
                        saveHistory()
                    }) { Icon(Icons.Default.DeleteOutline, "Clear conversation", tint = Muted) }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(messages) { message ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                            Surface(color = if (message.fromUser) Accent.copy(alpha = .22f) else Color.White.copy(alpha = .07f), shape = RoundedCornerShape(17.dp), modifier = Modifier.widthIn(max = 320.dp).border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(17.dp))) {
                                Text(message.text, Modifier.padding(horizontal = 14.dp, vertical = 11.dp), fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                    if (busy) item { Text("Sky is thinking…", color = Accent, fontSize = 12.sp) }
                }
                Text(status, color = Muted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(bottom = 6.dp))
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("Ask NJ Sky anything…", color = Muted) }, shape = RoundedCornerShape(18.dp), maxLines = 4)
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { microphonePermission.launch(Manifest.permission.RECORD_AUDIO) }) {
                        Icon(Icons.Default.Mic, "Speak", tint = Accent)
                    }
                    FilledIconButton(onClick = { sendMessage() }, enabled = !busy && input.isNotBlank(), modifier = Modifier.size(52.dp)) { Icon(Icons.Default.ArrowUpward, "Send") }
                }
            } else {
                BrowserPanel(address = browserAddress, onAddressChange = { browserAddress = it }, onStatus = { status = it })
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("AI provider settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Use an OpenAI-compatible provider. Free-tier availability and limits are set by the provider. Your API key is never stored by this app.", color = Muted, fontSize = 12.sp)
                    OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Chat completions endpoint") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("Model ID") }, singleLine = true)
                    OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key (session only)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                }
            },
            confirmButton = { TextButton(onClick = {
                prefs.edit().putString("endpoint", endpoint.trim()).putString("model", model.trim()).apply()
                showSettings = false
                status = "Provider settings saved on this device. API key remains session-only."
            }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun NavigationButton(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier, colors = ButtonDefaults.textButtonColors(containerColor = if (selected) Accent.copy(alpha = .2f) else Color.Transparent, contentColor = if (selected) Color.White else Muted)) {
        icon()
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
}

@Composable
private fun BrowserPanel(address: String, onAddressChange: (String) -> Unit, onStatus: (String) -> Unit) {
    var pageTitle by remember { mutableStateOf("Ready to browse") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    Column(Modifier.fillMaxSize()) {
        Text("In-app browser", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Text("Browse public websites. Sign-ins and sensitive actions remain under your control.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = address, onValueChange = onAddressChange, modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("https://example.com") }, shape = RoundedCornerShape(14.dp))
            IconButton(onClick = {
                val target = normalizeWebAddress(address)
                if (target == null) onStatus("Enter a valid HTTP or HTTPS website address.")
                else { webView?.loadUrl(target); onStatus("Opening $target") }
            }) { Icon(Icons.Default.ArrowUpward, "Open website") }
            IconButton(onClick = { webView?.reload() }) { Icon(Icons.Default.Refresh, "Refresh") }
        }
        Text(pageTitle, color = Muted, fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        AndroidView(
            modifier = Modifier.fillMaxSize().background(Color.White, RoundedCornerShape(12.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = false
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String) {
                            pageTitle = view.title?.take(100) ?: url
                            onStatus("Page loaded.")
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadUrl("https://www.google.com")
                    webView = this
                }
            },
            update = { webView = it }
        )
    }
}

private fun normalizeWebAddress(raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    val candidate = if (value.contains("://")) value else "https://$value"
    val parsed = runCatching { URL(candidate) }.getOrNull() ?: return null
    if (parsed.protocol !in setOf("http", "https") || parsed.host.isBlank()) return null
    return parsed.toString()
}

private object ChatApi {
    suspend fun complete(endpoint: String, model: String, key: String, history: List<ChatMessage>): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            require(endpoint.startsWith("https://", ignoreCase = true)) { "Use a secure HTTPS endpoint." }
            require(model.isNotBlank()) { "Model ID is empty." }
            val connection = URL(endpoint).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 60000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Authorization", "Bearer $key")
                val requestMessages = JSONArray().put(JSONObject().put("role", "system").put("content", "You are NJ Sky AI, a helpful assistant. You can answer and plan tasks, but cannot control the phone, inspect its screen, or perform external actions unless a real enabled tool does so. Never claim an action was completed when it was not. Ask for clear user confirmation before consequential actions."))
                history.takeLast(20).forEach { message ->
                    requestMessages.put(JSONObject().put("role", if (message.fromUser) "user" else "assistant").put("content", message.text))
                }
                val payload = JSONObject().put("model", model).put("messages", requestMessages)
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error("Provider returned HTTP $code: " + body.take(250))
                val content = JSONObject(body).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                if (content.isNullOrBlank()) error("Provider response did not contain message content.")
                content
            } finally { connection.disconnect() }
        }
}
