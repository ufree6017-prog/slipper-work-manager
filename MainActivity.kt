package com.example.workmanager

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.io.IOException

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var pendingExport: ByteArray? = null
    private var pendingExportMime: String = "application/octet-stream"

    companion object {
        private const val REQUEST_IMPORT = 4101
        private const val REQUEST_EXPORT = 4102
        private const val MAX_EXPORT_BYTES = 10 * 1024 * 1024
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(20, 42, 66)
        window.navigationBarColor = android.graphics.Color.rgb(20, 42, 66)
        window.decorView.systemUiVisibility = 0

        webView = WebView(this)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true // Required for bundled app assets.
            allowContentAccess = true // Required for the Android document picker.
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }
        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return true
                // The app is fully local. Block navigation to websites and unknown schemes.
                return !url.startsWith("file:///android_asset/www/") &&
                    !url.startsWith("file:///android_res/") &&
                    url != "about:blank"
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.fileChooserCallback?.onReceiveValue(null)
                this@MainActivity.fileChooserCallback = filePathCallback
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                return try {
                    startActivityForResult(intent, REQUEST_IMPORT)
                    true
                } catch (_: Exception) {
                    this@MainActivity.fileChooserCallback?.onReceiveValue(null)
                    this@MainActivity.fileChooserCallback = null
                    false
                }
            }
        }
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        setContentView(webView)
        webView.loadUrl("file:///android_asset/www/index.html")
    }

    private inner class AndroidBridge {
        @JavascriptInterface
        fun saveFile(base64Data: String, fileName: String, mimeType: String) {
            runOnUiThread {
                try {
                    if (base64Data.length > (MAX_EXPORT_BYTES * 4 / 3) + 16) {
                        Toast.makeText(this@MainActivity, "Backup is too large to export.", Toast.LENGTH_LONG).show()
                        return@runOnUiThread
                    }
                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                    if (bytes.size > MAX_EXPORT_BYTES) {
                        Toast.makeText(this@MainActivity, "Backup is too large to export.", Toast.LENGTH_LONG).show()
                        return@runOnUiThread
                    }
                    pendingExport = bytes
                    pendingExportMime = mimeType.take(100).ifBlank { "application/octet-stream" }
                    val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "work-manager-backup.json" }
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = pendingExportMime
                        putExtra(Intent.EXTRA_TITLE, safeName)
                    }
                    startActivityForResult(intent, REQUEST_EXPORT)
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not prepare the export file.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    @Deprecated("Deprecated Android activity result API retained for broad compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_IMPORT) {
            val callback = fileChooserCallback
            fileChooserCallback = null
            if (resultCode == RESULT_OK && data?.data != null) callback?.onReceiveValue(arrayOf(data.data!!))
            else callback?.onReceiveValue(null)
            return
        }
        if (requestCode == REQUEST_EXPORT) {
            val uri = data?.data
            val bytes = pendingExport
            pendingExport = null
            if (resultCode == RESULT_OK && uri != null && bytes != null) {
                try {
                    contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                        ?: throw IOException("Unable to open destination")
                    Toast.makeText(this, "File exported successfully.", Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(this, "Export failed. Please try again.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    @Deprecated("Deprecated Android API retained for broad compatibility")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
