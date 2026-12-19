package com.example.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.webkit.DownloadListener
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R

private const val BACK_EXIT_WINDOW_MS = 2000L

private val ObsidianBlack = Color(0xFF060608)
private val CardCharcoal = Color(0xFF141419)
private val RoyalGold = Color(0xFFD4AF37)
private val ChampagneGold = Color(0xFFF7E38C)
private val IvoryText = Color(0xFFF6F0E1)
private val MutedGoldText = Color(0xFFA79D86)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MyStyleWebViewScreen() {
    val context = LocalContext.current
    val activity = context as? Activity
    val startUrl = stringResource(R.string.website_url)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var showSplash by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    var retryCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(retryCount) {
        delay(1800L)
        showSplash = false
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val callback = filePathCallback
        filePathCallback = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        val callback = filePathCallback
        filePathCallback = null
        callback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    val genericFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            callback?.onReceiveValue(null)
            return@rememberLauncherForActivityResult
        }
        val data = result.data
        val uris = buildList {
            data?.data?.let(::add)
            val clipData = data?.clipData
            if (clipData != null) {
                for (i in 0 until clipData.itemCount) {
                    clipData.getItemAt(i).uri?.let(::add)
                }
            }
        }
        callback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
    }

    BackHandler(enabled = true) {
        val webView = webViewRef
        if (webView != null && webView.canGoBack()) {
            webView.goBack()
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs < BACK_EXIT_WINDOW_MS) {
                activity?.finish()
            } else {
                lastBackPressMs = now
                Toast.makeText(context, R.string.press_back_again, Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mystyle_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#060608"))
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    overScrollMode = WebView.OVER_SCROLL_NEVER

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = false
                        displayZoomControls = false
                        setSupportZoom(true)
                        mediaPlaybackRequiresUserGesture = false
                        allowFileAccess = false
                        allowContentAccess = true
                        javaScriptCanOpenWindowsAutomatically = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        userAgentString = userAgentString.replace("; wv", "")
                    }

                    addJavascriptInterface(
                        MyStyleJsBridge(ctx),
                        "AndroidBridge",
                    )

                    setDownloadListener(
                        DownloadListener { url, userAgent, _, mimeType, _ ->
                            when {
                                url.startsWith("data:") -> {
                                    MyStyleDownloadHelper.saveBase64File(
                                        context = ctx,
                                        base64Data = url,
                                        rawFileName = null,
                                        mimeType = mimeType,
                                    )
                                }
                                url.startsWith("blob:") -> {
                                    val safeMime = mimeType?.replace("'", "") ?: "image/png"
                                    evaluateJavascript(
                                        """
                                        (function(){
                                          fetch('$url').then(function(r){return r.blob();}).then(function(b){
                                            var fr=new FileReader();
                                            fr.onloadend=function(){
                                              if(window.AndroidBridge){
                                                window.AndroidBridge.saveBase64File(fr.result, 'mystyle_photo.png', '$safeMime');
                                              }
                                            };
                                            fr.readAsDataURL(b);
                                          }).catch(function(){});
                                        })();
                                        """.trimIndent(),
                                        null,
                                    )
                                }
                                else -> {
                                    MyStyleDownloadHelper.enqueueHttpDownload(
                                        context = ctx,
                                        url = url,
                                        mimeType = mimeType,
                                        userAgent = userAgent,
                                    )
                                }
                            }
                        },
                    )

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase().orEmpty()

                            if (scheme == "file" && uri.path?.startsWith("/android_asset/") == true) {
                                return false
                            }
                            if (scheme == "about" || scheme == "data" || scheme == "blob") {
                                return false
                            }

                            openExternalUri(ctx, uri)
                            return true
                        }

                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: Bitmap?,
                        ) {
                            hasError = false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            progress = 100
                            showSplash = false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            val failingUrl = request?.url?.toString().orEmpty()
                            if (request?.isForMainFrame == true && failingUrl.startsWith("file:///android_asset/")) {
                                hasError = true
                                showSplash = false
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                            if (newProgress >= 60 && !hasError) {
                                showSplash = false
                            }
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            callback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?,
                        ): Boolean {
                            filePathCallback?.onReceiveValue(null)
                            filePathCallback = callback ?: return false

                            val acceptTypes = fileChooserParams?.acceptTypes.orEmpty()
                                .filter { it.isNotBlank() }
                            val isImageOnly = acceptTypes.isEmpty() ||
                                acceptTypes.all { it.startsWith("image/") }
                            val allowMultiple =
                                fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE

                            return try {
                                if (isImageOnly) {
                                    val req = PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    )
                                    if (allowMultiple) {
                                        multiPhotoPicker.launch(req)
                                    } else {
                                        singlePhotoPicker.launch(req)
                                    }
                                } else {
                                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = if (acceptTypes.size == 1) acceptTypes[0] else "*/*"
                                        if (allowMultiple) {
                                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                        }
                                    }
                                    genericFilePicker.launch(intent)
                                }
                                true
                            } catch (_: Exception) {
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = null
                                false
                            }
                        }
                    }

                    loadUrl(startUrl)
                    webViewRef = this
                }
            },
        )

        if (progress in 1..99 && !showSplash && !hasError) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter),
                color = ChampagneGold,
                trackColor = Color.Transparent,
            )
        }

        if (hasError) {
            OfflineRetryOverlay(
                onRetry = {
                    hasError = false
                    showSplash = true
                    retryCount += 1
                    webViewRef?.loadUrl(startUrl)
                },
            )
        }

        AnimatedVisibility(
            visible = showSplash && !hasError,
            exit = fadeOut(),
        ) {
            LuxurySplashOverlay()
        }
    }
}

@Composable
private fun LuxurySplashOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141108), ObsidianBlack, ObsidianBlack),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(2.dp, RoyalGold, CircleShape)
                    .background(ObsidianBlack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mystyle_m_foreground),
                    contentDescription = stringResource(R.string.app_logo_desc),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "MY STYLE",
                color = ChampagneGold,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 3.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.loading_shop),
                color = MutedGoldText,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(20.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50)),
                color = RoyalGold,
                trackColor = Color(0xFF231F14),
            )
        }
    }
}

@Composable
private fun OfflineRetryOverlay(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardCharcoal)
                .border(1.dp, RoyalGold, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.offline_title),
                color = IvoryText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.offline_message),
                color = MutedGoldText,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("retry_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = Color(0xFF110D02),
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.retry_button),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun openExternalUri(context: android.content.Context, uri: Uri) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.no_external_app, Toast.LENGTH_SHORT).show()
    }
}

private class MyStyleJsBridge(private val context: android.content.Context) {
    @JavascriptInterface
    fun saveBase64File(base64Data: String, fileName: String, mimeType: String) {
        val activity = context as? Activity
        if (activity != null) {
            activity.runOnUiThread {
                MyStyleDownloadHelper.saveBase64File(context, base64Data, fileName, mimeType)
            }
        }
    }
}
