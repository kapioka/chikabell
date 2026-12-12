@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.chikabell.app.ui.locations

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.chikabell.app.R
import com.chikabell.app.domain.model.SavedLocation
import com.chikabell.app.maps.canShowOnPlacesMap
import com.chikabell.app.maps.savedPlacesMapJson
import java.io.ByteArrayInputStream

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
                PlacesMapWebView(payload, Modifier.weight(1f).fillMaxSize())
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PlacesMapWebView(payload: String, modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                tag = payload
                settings.javaScriptEnabled = true // Bundled map code only; there is no JavaScript interface.
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.domStorageEnabled = false
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        // Never navigate this WebView off the local document.
                        if (request.isForMainFrame && request.hasGesture() && request.url.toString() == ATTRIBUTION) {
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
                            return WebResourceResponse(mime, "UTF-8", context.assets.open("places-map/$localFile"))
                        }
                        if (!request.isForMainFrame && tileUrl.matches(url)) return null
                        return blocked()
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        if (url == MAP_PAGE) showPins(view)
                    }
                }
                loadUrl(MAP_PAGE)
            }
        },
        update = { view ->
            if (view.tag != payload) {
                view.tag = payload
                if (view.url == MAP_PAGE) showPins(view)
            }
        },
        onRelease = { view ->
            view.stopLoading()
            view.destroy()
        },
    )
}

private fun showPins(view: WebView) {
    val payload = view.tag as? String ?: return
    // Base64 has no JS delimiters. Untrusted names are decoded and inserted as DOM text.
    view.evaluateJavascript("window.showSavedPlaces && window.showSavedPlaces('$payload')", null)
}

private fun blocked(): WebResourceResponse = WebResourceResponse(
    "text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)),
)
