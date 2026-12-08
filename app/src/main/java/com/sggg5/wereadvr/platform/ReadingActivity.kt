package com.sggg5.wereadvr.platform

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.sggg5.wereadvr.content.EpubSource
import com.sggg5.wereadvr.content.TextPaginator
import com.sggg5.wereadvr.content.TxtSource
import java.util.concurrent.Executors

/** Android planar fallback. The official reader owns login, entitlement and pagination. */
class ReadingActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private var web: WebView? = null
    private lateinit var body: LinearLayout
    private var active = true
    private val official = "https://weread.qq.com/web/reader/ce032b305a9bc1ce0b0dd2a"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setContentView(body)
        if (intent.getStringExtra("mode") == "web") showWeb() else chooseFile()
    }
    private fun button(label: String, action: () -> Unit) = Button(this).apply { text = label; setOnClickListener { action() } }
    private fun showWeb() {
        val bar = LinearLayout(this)
        bar.addView(button("返回") { finish() })
        bar.addView(button("上一页") { sendPageKey(KeyEvent.KEYCODE_DPAD_LEFT) })
        bar.addView(button("下一页") { sendPageKey(KeyEvent.KEYCODE_DPAD_RIGHT) })
        bar.addView(button("浏览器打开") { openExternal(Uri.parse(official)) })
        body.addView(bar)
        web = WebView(this).also { view ->
            view.settings.javaScriptEnabled = true
            view.settings.domStorageEnabled = true
            view.settings.allowFileAccess = false
            view.settings.allowContentAccess = false
            view.settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
            view.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(v: WebView, request: android.webkit.WebResourceRequest): Boolean {
                    val uri = request.url
                    if (uri.scheme == "https" && (uri.host == "weread.qq.com" || uri.host?.endsWith(".weread.qq.com") == true)) return false
                    if (uri.scheme == "https") openExternal(uri)
                    return true
                }
            }
            body.addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            view.loadUrl(official)
        }
    }
    private fun openExternal(uri: Uri) {
        try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) { Toast.makeText(this, "没有可用浏览器", Toast.LENGTH_LONG).show() }
    }
    private fun sendPageKey(code: Int) {
        web?.apply { requestFocus(); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code)) }
    }
    @Suppress("DEPRECATION")
    private fun chooseFile() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        picker.putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/epub+zip"))
        try { startActivityForResult(picker, 10) } catch (_: Exception) { Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_LONG).show(); finish() }
    }
    @Deprecated("Android Activity result callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 10) return
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) { finish(); return }
        body.removeAllViews(); body.addView(TextView(this).apply { text = "正在打开文件…"; textSize = 20f })
        worker.execute {
            try {
                val stream = contentResolver.openInputStream(uri) ?: error("无法读取文件")
                // EPUB is a ZIP archive; all other files are UTF-8 text.
                val buffered = stream.buffered(); buffered.mark(4)
                val zip = buffered.read() == 0x50 && buffered.read() == 0x4b; buffered.reset()
                val text = if (zip) EpubSource(buffered).read() else TxtSource(buffered).read()
                val pages = TextPaginator(text).pages
                runOnUiThread { if (active) showPages(uri, pages) }
            } catch (e: Exception) {
                runOnUiThread { if (active) { Toast.makeText(this, "无法打开：${e.message}", Toast.LENGTH_LONG).show(); finish() } }
            }
        }
    }
    private fun showPages(uri: Uri, pages: List<String>) {
        body.removeAllViews()
        val prefs = getSharedPreferences("local_reader", MODE_PRIVATE)
        val key = "page_" + android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray()), android.util.Base64.NO_WRAP)
        var index = prefs.getInt(key, 0).coerceIn(0, pages.lastIndex)
        val info = TextView(this).apply { textSize = 18f; setPadding(24, 12, 24, 12) }
        val text = TextView(this).apply { textSize = 22f; setTextColor(0xff34271f.toInt()); setPadding(32, 24, 32, 24) }
        val controls = LinearLayout(this)
        fun render() { info.text = "本地文件 · ${index + 1} / ${pages.size}"; text.text = pages[index]; prefs.edit().putInt(key, index).apply() }
        controls.addView(button("返回") { finish() })
        controls.addView(button("上一页") { index = (index - 1).coerceAtLeast(0); render() })
        controls.addView(button("下一页") { index = (index + 1).coerceAtMost(pages.lastIndex); render() })
        body.setBackgroundColor(0xfff5ebd7.toInt()); body.addView(controls); body.addView(info)
        val scroll = ScrollView(this).apply { addView(text) }
        body.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)); render()
    }
    override fun onDestroy() {
        active = false; worker.shutdownNow(); web?.let { CookieManager.getInstance().flush(); it.destroy() }; web = null
        super.onDestroy()
    }
}

