package com.prsocial.companion

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val DEFAULT_URL = "https://pr.social"

class MainActivity : ComponentActivity() {
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("prsocial_prefs", MODE_PRIVATE)
        val initialUrl = prefs.getString("target_url", DEFAULT_URL) ?: DEFAULT_URL

        setContent {
            var currentUrl by remember { mutableStateOf(initialUrl) }
            var progress by remember { mutableIntStateOf(0) }
            var canGoBack by remember { mutableStateOf(false) }
            var hasError by remember { mutableStateOf(false) }
            var showUrlDialog by remember { mutableStateOf(false) }
            var draftUrl by remember { mutableStateOf(currentUrl) }
            var webViewRef by remember { mutableStateOf<WebView?>(null) }

            BackHandler(enabled = canGoBack) {
                webViewRef?.goBack()
            }

            MaterialTheme {
                Scaffold(
                    topBar = {
                        Surface(tonalElevation = 2.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("PR.SOCIAL Companion", style = MaterialTheme.typography.titleMedium)
                                    Text(currentUrl, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                                TextButton(onClick = { webViewRef?.reload() }) { Text("Reload") }
                                TextButton(onClick = { draftUrl = currentUrl; showUrlDialog = true }) { Text("URL") }
                            }
                        }
                    }
                ) { inner ->
                    Column(modifier = Modifier.fillMaxSize().padding(inner)) {
                        if (progress in 1..99) {
                            LinearProgressIndicator(
                                progress = { progress / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (hasError) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Gagal memuat halaman", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                Text(currentUrl, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { hasError = false; webViewRef?.reload() }) { Text("Coba Lagi") }
                                    OutlinedButton(onClick = {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                                    }) { Text("Buka Browser") }
                                }
                            }
                        } else {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                progress = newProgress
                                            }
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                canGoBack = view?.canGoBack() == true
                                                if (!url.isNullOrBlank()) {
                                                    currentUrl = url
                                                    prefs.edit().putString("target_url", url).apply()
                                                }
                                            }
                                            override fun onReceivedError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                error: WebResourceError?
                                            ) {
                                                if (request?.isForMainFrame == true) hasError = true
                                            }
                                        }
                                        webViewRef = this
                                        loadUrl(currentUrl)
                                    }
                                },
                                update = { view -> webViewRef = view }
                            )
                        }
                    }
                }

                if (showUrlDialog) {
                    AlertDialog(
                        onDismissRequest = { showUrlDialog = false },
                        title = { Text("URL PR.SOCIAL") },
                        text = {
                            OutlinedTextField(
                                value = draftUrl,
                                onValueChange = { draftUrl = it },
                                singleLine = true
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val clean = draftUrl.trim().let {
                                    if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
                                }
                                currentUrl = clean
                                prefs.edit().putString("target_url", clean).apply()
                                hasError = false
                                showUrlDialog = false
                                webViewRef?.loadUrl(clean)
                            }) { Text("Simpan") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showUrlDialog = false }) { Text("Batal") }
                        }
                    )
                }
            }
        }
    }
}
