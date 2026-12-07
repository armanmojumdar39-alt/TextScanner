package com.arman.ocrscanner

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import androidx.webkit.WebViewAssetLoader

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var pendingReq: PermissionRequest? = null
    private var fileCb: ValueCallback<Array<Uri>>? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        web = WebView(this); setContentView(web)
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        web.settings.apply { javaScriptEnabled = true; domStorageEnabled = true; mediaPlaybackRequiresUserGesture = false; allowFileAccess = false }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest) = loader.shouldInterceptRequest(r.url)
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(r: PermissionRequest) = runOnUiThread {
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) r.grant(r.resources)
                else { pendingReq = r; requestPermissions(arrayOf(Manifest.permission.CAMERA), 1) }
            }
            override fun onShowFileChooser(w: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null); fileCb = cb
                return try { startActivityForResult(p.createIntent(), 2); true } catch (e: Exception) { fileCb = null; false }
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        pendingReq?.let { if (r.isNotEmpty() && r[0] == PackageManager.PERMISSION_GRANTED) it.grant(it.resources) else it.deny() }
        pendingReq = null
    }
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        if (req == 2) { fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); fileCb = null }
    }
    @Deprecated("back")
    override fun onBackPressed() {
        web.evaluateJavascript("window.onBack&&window.onBack()") { if (it != "true") super.onBackPressed() }
    }

    inner class Bridge {
        private fun toast(s: String) = runOnUiThread { Toast.makeText(this@MainActivity, s, Toast.LENGTH_SHORT).show() }
        private fun clip(t: String, h: String? = null) {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(if (h != null) ClipData.newHtmlText("OCR", t, h) else ClipData.newPlainText("OCR", t))
        }
        @JavascriptInterface fun copy(t: String, h: String) { clip(t, h); toast("Copied") }
        @JavascriptInterface fun share(t: String) = runOnUiThread {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "Share text"))
        }
        @JavascriptInterface fun send(app: String, t: String) = runOnUiThread {
            clip(t)
            val apps = mapOf(
                "chatgpt" to ("com.openai.chatgpt" to "https://chatgpt.com/"),
                "deepseek" to ("com.deepseek.chat" to "https://chat.deepseek.com/"),
                "gemini" to ("com.google.android.apps.bard" to "https://gemini.google.com/app"),
                "claude" to ("com.anthropic.claude" to "https://claude.ai/new"))
            val a = apps[app]
            if (a == null) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(t.take(1800)))))
                return@runOnUiThread
            }
            try {
                startActivity(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t).setPackage(a.first))
            } catch (e: Exception) {
                toast("App not found - opening website. Text is copied, paste it.")
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.second)))
            }
        }
    }
}
