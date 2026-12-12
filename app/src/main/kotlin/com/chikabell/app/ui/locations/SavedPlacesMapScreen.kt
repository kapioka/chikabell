@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.chikabell.app.ui.locations

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.chikabell.app.R
import com.chikabell.app.domain.model.SavedLocation
import com.chikabell.app.maps.canShowOnPlacesMap
import com.chikabell.app.maps.savedPlacesMapJson
import java.io.ByteArrayInputStream
import kotlinx.coroutines.delay

private const val MAP_ROOT = "https://appassets.androidplatform.net/places-map/"
private const val MAP_PAGE = MAP_ROOT + "index.html"
private const val ATTRIBUTION = "https://maps.gsi.go.jp/development/ichiran.html"
private val tileUrl = Regex("""https://cyberjapandata\.gsi\.go\.jp/xyz/std/[0-9]+/[0-9]+/[0-9]+\.png""")
private val assets = mapOf(
    "index.html" to "text/html",
    "map.css" to "text/css",
    "places.js" to "text/javascript",
    "leaflet.js" to "text/javascript",
    "leaflet.css" to "text/css",
)

@Composable
internal fun SavedPlacesMapScreen(
    locations: List<SavedLocation>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = remember(locations) { locations.count(SavedLocation::canShowOnPlacesMap) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.saved_places_map_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.saved_places_map_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                stringResource(R.string.saved_places_map_count, count),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (count == 0) {
                Text(
                    stringResource(R.string.saved_places_map_empty),
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                if (count != locations.size) {
                    Text(
                        stringResource(R.string.saved_places_map_omitted, locations.size - count),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val payload = remember(locations) {
                    Base64.encodeToString(savedPlacesMapJson(locations).toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                }
                var attempt by remember(payload) { mutableIntStateOf(0) }
                var status by remember(payload, attempt) { mutableStateOf(MapStatus.LOADING) }
                LaunchedEffect(payload, attempt) {
                    delay(6_000)
                    if (status == MapStatus.LOADING) status = MapStatus.FAILED
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    if (status != MapStatus.FAILED) {
                        key(payload, attempt) {
                            PlacesMapWebView(payload, Modifier.fillMaxSize()) { status = it }
                        }
                    }
                    when (status) {
                        MapStatus.READY -> Unit
                        MapStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                        MapStatus.FAILED -> Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("登録地点の地図を開けませんでした。")
                            TextButton(onClick = { attempt++ }) { Text("もう一度読み込む") }
                        }
                    }
                }
            }
        }
    }
}

private enum class MapStatus { LOADING, READY, FAILED }
private const val PAYLOAD_MARKER = "CHIKABELL_MAP_PAYLOAD"

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PlacesMapWebView(payload: String, modifier: Modifier, onStatus: (MapStatus) -> Unit) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true // Bundled map code only; there is no JavaScript interface.
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.domStorageEnabled = false
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url.toString()
                        if (request.isForMainFrame && url == MAP_PAGE && request.method == "GET") return false
                        if (request.isForMainFrame && request.hasGesture() && url == ATTRIBUTION) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ATTRIBUTION))) }
                        }
                        return true
                    }

                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        if (request.method != "GET") return blocked()
                        val url = request.url.toString()
                        val localFile = url.removePrefix(MAP_ROOT)
                        val mime = assets[localFile]
                        if (url.startsWith(MAP_ROOT) && mime != null) {
                            if (request.isForMainFrame != (url == MAP_PAGE)) return blocked()
                            val stream = context.assets.open("places-map/$localFile")
                            val content = if (url == MAP_PAGE) {
                                // Base64 contains no HTML delimiters. The page reads the payload when its own scripts are ready.
                                val html = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                                ByteArrayInputStream(html.replace(PAYLOAD_MARKER, payload).toByteArray(Charsets.UTF_8))
                            } else stream
                            return WebResourceResponse(mime, "UTF-8", 200, "OK", mapOf(
                                "Cache-Control" to "no-store",
                                "Referrer-Policy" to "no-referrer",
                            ), content)
                        }
                        if (!request.isForMainFrame && tileUrl.matches(url)) return null
                        return blocked()
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        if (url != MAP_PAGE) return
                        view.evaluateJavascript("document.documentElement.dataset.mapReady === 'true'") { status ->
                            if (status == "true") onStatus(MapStatus.READY)
                            else onStatus(MapStatus.FAILED)
                        }
                    }

                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) onStatus(MapStatus.FAILED)
                    }

                    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                        onStatus(MapStatus.FAILED)
                        return true // Compose removes and destroys this WebView; it is never reused.
                    }
                }
                loadUrl(MAP_PAGE)
            }
        },
        onRelease = { view ->
            view.destroy()
        },
    )
}

private fun blocked(): WebResourceResponse = WebResourceResponse(
    "text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)),
)
