package com.cinesync.app

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * CineSync - Rave Tarzı Yerel Android Watch Party Uygulaması
 */
class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var chatPanel: LinearLayout
    private lateinit var chatMessagesContainer: LinearLayout
    private lateinit var chatInput: EditText
    private lateinit var micButton: Button

    private var isChatOpen = false
    private var isMicOn = true

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ana Kök Yerleşim (Karanlık Sinema Modu)
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0b0c10"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 1. Üst Platform Hızlı Geçiş Çubuğu (Netflix, Disney+, Prime, YouTube, Sohbet)
        rootLayout.addView(createTopPlatformBar())

        // 2. Orta Alan: Tam Ekran WebView + Sağdan Açılan Sohbet Paneli
        val contentFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        // Yerel WebView (Uygulama İçi Tarayıcı)
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setupWebView(this)
        }

        // Sağdan Açılır/Kapanır Sohbet & Sesli Oda Paneli
        chatPanel = createChatOverlayPanel()

        contentFrame.addView(webView)
        contentFrame.addView(chatPanel)
        rootLayout.addView(contentFrame)

        setContentView(rootLayout)

        // Başlangıçta Netflix giriş sayfası ile açılış
        webView.loadUrl("https://www.netflix.com/tr/login")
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
            userAgentString = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                return if (url.startsWith("http://") || url.startsWith("https://")) {
                    false // WebView içinde kal, dışarı atma!
                } else {
                    true // intent:// gibi harici uygulama yönlendirmelerini engelle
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

        val toggleChatBtn = Button(this).apply {
            text = "💬 Sohbet"
            textSize = 12f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = createRoundedBg("#E11D48", 24f)
            setPadding(24, 10, 24, 10)
            setOnClickListener {
                isChatOpen = !isChatOpen
                chatPanel.visibility = if (isChatOpen) View.VISIBLE else View.GONE
            }
        }

        barContainer.addView(scroll)
        barContainer.addView(toggleChatBtn)
        return barContainer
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
        if (isChatOpen) {
            isChatOpen = false
            chatPanel.visibility = View.GONE
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
