package dideteksi.app

import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import kotlin.concurrent.thread
import android.os.Bundle
import android.webkit.*
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader

class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    private val bridge by lazy { Bridge(this) }
    val ledger by lazy { DiamondLedger(this) }
    private val rewardAds by lazy { RewardAdManager(this, ledger) }

    /** Dipanggil dari Bridge.watchAd() (JS). Menampilkan rewarded ad; hasil dikirim balik ke JS lewat send(). */
    fun watchAd() {
        rewardAds.showAd { ok, diamonds, message ->
            send(JSONObject().put("op", "reward").put("ok", ok).put("diamonds", diamonds).put("message", message))
        }
    }
    private val saver = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val dest = r.data?.data
        val f = bridge.out
        if (dest != null && f != null) thread {
            val ok = runCatching { contentResolver.openOutputStream(dest)!!.use { o -> f.inputStream().use { it.copyTo(o) } } }.isSuccess
            send(JSONObject().put("op", "export").put("ok", ok))
        }
    }
    fun save(name: String, mime: String) = saver.launch(Intent(Intent.ACTION_CREATE_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name))
    fun send(j: JSONObject) = runOnUiThread { web.evaluateJavascript("onNative($j)", null) }

    private val picker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { bridge.uri = uri; bridge.out = null }
        fileCallback?.onReceiveValue(uri?.let { arrayOf(it) })
        fileCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        WebView.setWebContentsDebuggingEnabled(false)
        web = WebView(this)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = true // needed to read the picked file
        }
        web.addJavascriptInterface(bridge, "Native")
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest) =
                loader.shouldInterceptRequest(r.url)

            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val url = r.url
                if (url.host == "appassets.androidplatform.net") return false
                if (url.scheme == "https" && url.host == "kopedigitaltechnology.my.id") {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
                }
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                v: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return runCatching {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }.onFailure { fileCallback = null }.isSuccess
            }
        }
        val root = FrameLayout(this)
        root.addView(web)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) web.goBack() else finish()
            }
        })
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
        // Consent (UMP) -> inisialisasi Mobile Ads SDK -> preload rewarded ad, di luar jalur render media.
        rewardAds.init {}
    }

    override fun onPause() { web.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }
}
