package com.cinesync.app

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * CineSync - Rave Tarzı Yerel Android Watch Party Uygulaması
 * Masaüstü (Desktop) Modu varsayılan olarak açıktır; bu sayede
 * Netflix ve diğer platformlar "Uygulamayı İndir" uyarısı vermez.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var chatPanel: LinearLayout
    private lateinit var settingsPanel: LinearLayout
    private lateinit var chatMessagesContainer: LinearLayout
    private lateinit var chatInput: EditText
    private lateinit var micButton: Button

    private var isChatOpen = false
    private var isSettingsOpen = false
    private var isMicOn = true
    private var isDesktopMode = true
    private var isKeepScreenOn = true
    private var isAutoPlay = true

    private val desktopUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0b0c10"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 1. Üst Platform Hızlı Geçiş Çubuğu (Netflix, Disney+, Prime, YouTube, Ayarlar, Sohbet)
        rootLayout.addView(createTopPlatformBar())

        // 2. Orta Alan: Tam Ekran WebView + Sağdan Açılan Sohbet ve Ayarlar Panelleri
        val contentFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setupWebView(this)
        }

        chatPanel = createChatOverlayPanel()
        settingsPanel = createSettingsOverlayPanel()

        contentFrame.addView(webView)
        contentFrame.addView(chatPanel)
        contentFrame.addView(settingsPanel)
        rootLayout.addView(contentFrame)

        setContentView(rootLayout)

        // Başlangıçta Netflix giriş sayfası ile açılış (Masaüstü Modunda)
        webView.loadUrl("https://www.netflix.com/tr/login")
        if (isKeepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView(wv: WebView) {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(wv, true)

        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = if (isDesktopMode) desktopUserAgent else mobileUserAgent
        }

        wv.webChromeClient = object : WebChromeClient() {
    override fun onPermissionRequest(request: android.webkit.PermissionRequest) {
        runOnUiThread {
            request.grant(request.resources)
        }
    }
}

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                return if (url.startsWith("http://") || url.startsWith("https://")) {
                    false
                } else {
                    true
                }
            }
        }

        wv.webChromeClient = WebChromeClient()
    }

    private fun createTopPlatformBar(): View {
        val barContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#12141a"))
            setPadding(16, 14, 16, 14)
            gravity = Gravity.CENTER_VERTICAL
        }

        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val buttonsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        buttonsRow.addView(createPlatformChip("N  Netflix", "#E50914") {
            webView.loadUrl("https://www.netflix.com/tr/login")
        })
        buttonsRow.addView(createPlatformChip("D+  Disney+", "#113CCF") {
            webView.loadUrl("https://www.disneyplus.com/tr-tr/login")
        })
        buttonsRow.addView(createPlatformChip("Prime", "#00A8E1") {
            webView.loadUrl("https://www.primevideo.com/")
        })
        buttonsRow.addView(createPlatformChip("MAX", "#6C2BD9") {
            webView.loadUrl("https://www.max.com/tr/tr")
        })
        buttonsRow.addView(createPlatformChip("YouTube", "#FF0000") {
            webView.loadUrl("https://m.youtube.com/")
        })

        scroll.addView(buttonsRow)

        val settingsBtn = Button(this).apply {
            text = "⚙️"
            textSize = 14f
            setTextColor(Color.WHITE)
            background = createRoundedBg("#2A2F40", 24f)
            setPadding(18, 10, 18, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 10, 0)
            }
            setOnClickListener {
                isSettingsOpen = !isSettingsOpen
                if (isSettingsOpen) {
                    isChatOpen = false
                    chatPanel.visibility = View.GONE
                }
                settingsPanel.visibility = if (isSettingsOpen) View.VISIBLE else View.GONE
            }
        }

        val toggleChatBtn = Button(this).apply {
            text = "💬 Sohbet"
            textSize = 12f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = createRoundedBg("#E11D48", 24f)
            setPadding(24, 10, 24, 10)
            setOnClickListener {
                isChatOpen = !isChatOpen
                if (isChatOpen) {
                    isSettingsOpen = false
                    settingsPanel.visibility = View.GONE
                }
                chatPanel.visibility = if (isChatOpen) View.VISIBLE else View.GONE
            }
        }

        barContainer.addView(scroll)
        barContainer.addView(settingsBtn)
        barContainer.addView(toggleChatBtn)
        return barContainer
    }

    private fun createSettingsOverlayPanel(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F50D0F14"))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.82).toInt(),
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.END
            )
            setPadding(28, 32, 28, 28)
        }

        // Üst Başlık ve Kapat Butonu
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 24)
        }

        val title = TextView(this).apply {
            text = "⚙️ CineSync Ayarlar"
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val closeBtn = Button(this).apply {
            text = "✕"
            textSize = 14f
            setTextColor(Color.WHITE)
            background = createRoundedBg("#2A2F40", 20f)
            layoutParams = LinearLayout.LayoutParams(80, 80)
            setOnClickListener {
                isSettingsOpen = false
                settingsPanel.visibility = View.GONE
            }
        }
        headerRow.addView(title)
        headerRow.addView(closeBtn)
        panel.addView(headerRow)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            isVerticalScrollBarEnabled = false
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // BÖLÜM 1: OYNATICI & TARAYICI
        content.addView(createSectionHeader("OYNATICI VE TARAYICI"))

        content.addView(
            createSettingSwitchRow(
                "🖥️ Masaüstü Modu",
                "Netflix ve Disney+ mobil uygulama uyarısını engeller",
                isDesktopMode
            ) { checked ->
                isDesktopMode = checked
                webView.settings.userAgentString = if (checked) desktopUserAgent else mobileUserAgent
                webView.reload()
                Toast.makeText(
                    this@MainActivity,
                    if (checked) "Masaüstü modu aktif" else "Mobil moda geçildi",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        content.addView(
            createSettingSwitchRow(
                "💡 Ekranı Açık Tut",
                "Film izlerken telefon ekranı kilitlenmez",
                isKeepScreenOn
            ) { checked ->
                isKeepScreenOn = checked
                if (checked) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        )

        content.addView(
            createSettingSwitchRow(
                "▶️ Otomatik Oynatma",
                "Videoların dokunmadan başlamasına izin verir",
                isAutoPlay
            ) { checked ->
                isAutoPlay = checked
                webView.settings.mediaPlaybackRequiresUserGesture = !checked
            }
        )

        // BÖLÜM 2: VERİ VE OTURUM
        content.addView(createSectionHeader("VERİ VE OTURUM"))

        content.addView(createActionCard("🔄 Sayfayı Yenile", "Mevcut platformu tekrar yükler", "#2563EB") {
            webView.reload()
            isSettingsOpen = false
            settingsPanel.visibility = View.GONE
        })

        content.addView(createActionCard("🧹 Önbelleği ve Çerezleri Temizle", "Tüm platform oturumlarını sıfırlar", "#DC2626") {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            webView.clearCache(true)
            webView.reload()
            Toast.makeText(this@MainActivity, "Çerezler ve önbellek temizlendi", Toast.LENGTH_SHORT).show()
        })

        // Alt Bilgi
        val footer = TextView(this).apply {
            text = "CineSync v1.0 • Uzak Mesafe Sinema Keyfi"
            setTextColor(Color.parseColor("#6B7280"))
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 12)
        }
        content.addView(footer)

        scroll.addView(content)
        panel.addView(scroll)

        return panel
    }

    private fun createSectionHeader(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#E11D48"))
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setPadding(8, 24, 0, 12)
        }
    }

    private fun createSettingSwitchRow(
        title: String,
        subtitle: String,
        initialState: Boolean,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg("#1A1D27", 22f)
            setPadding(24, 20, 24, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 14)
            }
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val titleView = TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
        }

        val subtitleView = TextView(this).apply {
            text = subtitle
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = 11f
            setPadding(0, 4, 0, 0)
        }

        textCol.addView(titleView)
        textCol.addView(subtitleView)

        val toggle = Switch(this).apply {
            isChecked = initialState
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }

        card.addView(textCol)
        card.addView(toggle)
        return card
    }

    private fun createActionCard(
        title: String,
        subtitle: String,
        accentHex: String,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createRoundedBg("#1A1D27", 22f)
            setPadding(24, 20, 24, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 14)
            }
            setOnClickListener { onClick() }

            val titleView = TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.parseColor(accentHex))
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
            }
            val subtitleView = TextView(this@MainActivity).apply {
                text = subtitle
                setTextColor(Color.parseColor("#9CA3AF"))
                textSize = 11f
                setPadding(0, 4, 0, 0)
            }
            addView(titleView)
            addView(subtitleView)
        }
    }

    private fun createChatOverlayPanel(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E612141A"))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.72).toInt(),
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.END
            )
            setPadding(20, 20, 20, 20)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 16)
        }

        val title = TextView(this).apply {
            text = "Sesli Oda (2/2)"
            setTextColor(Color.WHITE)
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        micButton = Button(this).apply {
            text = "🎙️ Açık"
            textSize = 11f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = createRoundedBg("#10B981", 18f)
            setOnClickListener {
                isMicOn = !isMicOn
                text = if (isMicOn) "🎙️ Açık" else "🔇 Kapalı"
                background = createRoundedBg(if (isMicOn) "#10B981" else "#EF4444", 18f)
            }
        }

        header.addView(title)
        header.addView(micButton)
        panel.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        chatMessagesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        addChatMessage("Sevgilim", "Patlamış mısırım hazır! İstediğin platformu aç aşkım 🍿❤️", false)
        scroll.addView(chatMessagesContainer)
        panel.addView(scroll)

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 12, 0, 0)
        }

        chatInput = EditText(this).apply {
            hint = "Mesaj yaz..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 13f
            background = createRoundedBg("#1F222D", 20f)
            setPadding(24, 16, 24, 16)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val sendBtn = Button(this).apply {
            text = "Gönder"
            textSize = 12f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = createRoundedBg("#E11D48", 20f)
            setPadding(20, 12, 20, 12)
            setOnClickListener {
                val msg = chatInput.text.toString().trim()
                if (msg.isNotEmpty()) {
                    addChatMessage("Sen", msg, true)
                    chatInput.text.clear()
                }
            }
        }

        inputRow.addView(chatInput)
        inputRow.addView(sendBtn)
        panel.addView(inputRow)

        return panel
    }

    private fun addChatMessage(sender: String, message: String, isMe: Boolean) {
        val bubble = TextView(this).apply {
            text = "$sender: $message"
            setTextColor(Color.WHITE)
            textSize = 13f
            background = createRoundedBg(if (isMe) "#E11D48" else "#232736", 20f)
            setPadding(22, 14, 22, 14)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 8, 0, 8)
                gravity = if (isMe) Gravity.END else Gravity.START
            }
        }
        chatMessagesContainer.addView(bubble)
    }

    private fun createPlatformChip(label: String, colorHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = createRoundedBg(colorHex, 20f)
            setPadding(24, 10, 24, 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 12, 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createRoundedBg(colorHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = radius
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            isSettingsOpen -> {
                isSettingsOpen = false
                settingsPanel.visibility = View.GONE
            }
            isChatOpen -> {
                isChatOpen = false
                chatPanel.visibility = View.GONE
            }
            webView.canGoBack() -> webView.goBack()
            else -> super.onBackPressed()
        }
    }
}
