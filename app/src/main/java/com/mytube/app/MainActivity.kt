package com.mytube.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

class MainActivity : Activity() {

    private lateinit var webView: CustomWebView
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private lateinit var fullScreenContainer: FrameLayout
    private lateinit var rootLayout: FrameLayout
    private var backInvokedCallback: OnBackInvokedCallback? = null

    private val myTubeScript = """
        (function() {
            if (!document.head || !document.body) return;
            if (window.myTubeInjected) return;
            window.myTubeInjected = true;

            const style = document.createElement('style');
            style.innerHTML = `
                ytm-promoted-sparkles-web-renderer,
                ytm-promoted-video-renderer,
                .ad-showing .video-ads,
                ytm-companion-ad-renderer,
                #player-ads,
                .ytp-ad-overlay-container {
                    display: none !important;
                }
                video {
                    background-color: #000 !important;
                }
                .mytube-mini-player {
                    position: fixed !important;
                    top: auto !important;
                    left: auto !important;
                    bottom: 16px !important;
                    right: 16px !important;
                    width: 192px !important;
                    height: 108px !important;
                    min-width: 192px !important;
                    min-height: 108px !important;
                    max-width: 192px !important;
                    max-height: 108px !important;
                    z-index: 999999 !important;
                    border-radius: 12px !important;
                    overflow: hidden !important;
                    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.9) !important;
                    border: 1px solid rgba(255, 255, 255, 0.25) !important;
                    background: #000 !important;
                    transition: width 0.25s ease, height 0.25s ease, transform 0.25s ease;
                }
                .mytube-mini-player video,
                .mytube-mini-player #movie_player,
                .mytube-mini-player .html5-video-container {
                    width: 192px !important;
                    height: 108px !important;
                    top: 0 !important;
                    left: 0 !important;
                }
                #mytube-mini-close {
                    display: none;
                    position: fixed;
                    bottom: 102px;
                    right: 20px;
                    width: 26px;
                    height: 26px;
                    border-radius: 50%;
                    background: rgba(0, 0, 0, 0.85);
                    color: #fff;
                    font-size: 14px;
                    font-weight: bold;
                    line-height: 26px;
                    text-align: center;
                    z-index: 1000001;
                    border: 1px solid rgba(255,255,255,0.35);
                }
                body.mytube-mini-active #mytube-mini-close {
                    display: block;
                }
            `;
            document.head.appendChild(style);

            const closeBtn = document.createElement('div');
            closeBtn.id = 'mytube-mini-close';
            closeBtn.innerText = '✕';
            document.body.appendChild(closeBtn);

            function getPlayerBox() {
                return document.querySelector('ytm-player')
                    || document.querySelector('#movie_player')
                    || document.querySelector('#player-container-id');
            }

            function setMiniPlayer(enable) {
                const box = getPlayerBox();
                const isActive = document.body.classList.contains('mytube-mini-active');
                if (!box) {
                    if (!enable && isActive) {
                        document.body.classList.remove('mytube-mini-active');
                    }
                    return;
                }
                if (enable === isActive && box.classList.contains('mytube-mini-player') === enable) {
                    return;
                }
                box.style.transition = 'width 0.25s ease, height 0.25s ease, transform 0.25s ease';
                box.style.transform = '';
                if (enable) {
                    box.classList.add('mytube-mini-player');
                    document.body.classList.add('mytube-mini-active');
                } else {
                    box.classList.remove('mytube-mini-player');
                    document.body.classList.remove('mytube-mini-active');
                }
            }

            closeBtn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                const video = document.querySelector('video');
                if (video) video.pause();
                setMiniPlayer(false);
                if (location.pathname.startsWith('/watch') && window.history.length > 1 && document.referrer.includes('youtube.com')) {
                    window.history.back();
                }
            }, true);

            let tracking = false;
            let startY = 0;
            let startX = 0;
            let startTime = 0;
            let draggingPlayer = false;

            document.addEventListener('touchstart', (e) => {
                tracking = false;
                draggingPlayer = false;
                if (!location.pathname.startsWith('/watch')) return;
                if (e.touches.length !== 1) return;

                const box = getPlayerBox();
                if (!box || box.classList.contains('mytube-mini-player')) return;

                const rect = box.getBoundingClientRect();
                if (rect.height === 0) return;

                const t = e.touches[0];
                if (t.clientY >= rect.top && t.clientY <= rect.bottom + 15) {
                    tracking = true;
                    startY = t.clientY;
                    startX = t.clientX;
                    startTime = Date.now();
                }
            }, { capture: true, passive: true });

            document.addEventListener('touchmove', (e) => {
                if (!tracking || e.touches.length !== 1) return;
                const box = getPlayerBox();
                if (!box || box.classList.contains('mytube-mini-player')) return;

                const t = e.touches[0];
                const dy = t.clientY - startY;
                const dx = t.clientX - startX;

                if (!draggingPlayer) {
                    if (dy > 18 && Math.abs(dy) > Math.abs(dx) * 1.2) {
                        draggingPlayer = true;
                    } else if (Math.abs(dx) > 18 || dy < -18) {
                        tracking = false;
                        return;
                    }
                }

                if (draggingPlayer) {
                    if (e.cancelable) e.preventDefault();
                    const moveY = Math.max(0, dy);
                    const scale = Math.max(0.6, 1 - moveY / 800);
                    box.style.transition = 'none';
                    box.style.transform = 'translateY(' + moveY + 'px) scale(' + scale + ')';
                }
            }, { capture: true, passive: false });

            function endDrag(e) {
                if (!tracking) return;
                const box = getPlayerBox();
                if (box && draggingPlayer) {
                    const endY = e.changedTouches && e.changedTouches[0] ? e.changedTouches[0].clientY : startY;
                    const dy = endY - startY;
                    const velocity = dy / Math.max(1, Date.now() - startTime);

                    box.style.transition = 'width 0.25s ease, height 0.25s ease, transform 0.25s ease';
                    box.style.transform = '';

                    if (dy > 120 || (dy > 40 && velocity > 0.6)) {
                        setMiniPlayer(true);
                    }
                }
                tracking = false;
                draggingPlayer = false;
            }

            document.addEventListener('touchend', endDrag, true);
            document.addEventListener('touchcancel', endDrag, true);

            document.addEventListener('click', (e) => {
                if (e.target === closeBtn) return;
                if (e.target && e.target.closest && e.target.closest('button, .ytp-play-button')) return;
                const box = getPlayerBox();
                if (box && box.classList.contains('mytube-mini-player')) {
                    const rect = box.getBoundingClientRect();
                    if (e.clientX >= rect.left && e.clientX <= rect.right &&
                        e.clientY >= rect.top && e.clientY <= rect.bottom) {
                        e.preventDefault();
                        e.stopPropagation();
                        setMiniPlayer(false);
                    }
                }
            }, true);

            let adActive = false;
            let prevMuted = false;
            let prevPlaybackRate = 1.0;

            if (window.myTubeInterval) {
                clearInterval(window.myTubeInterval);
            }
            window.myTubeInterval = setInterval(() => {
                const player = document.querySelector('#movie_player');
                const video = document.querySelector('video');
                const isAd = Boolean(player && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting')));

                if (isAd) {
                    if (video) {
                        if (!adActive) {
                            prevMuted = video.muted;
                            prevPlaybackRate = video.playbackRate || 1.0;
                            adActive = true;
                        }
                        video.muted = true;
                        if (isFinite(video.duration) && video.duration > 0.1) {
                            video.currentTime = video.duration - 0.1;
                        }
                        video.playbackRate = 16.0;
                    }
                } else if (adActive) {
                    if (video) {
                        video.muted = prevMuted;
                        video.playbackRate = prevPlaybackRate;
                    }
                    adActive = false;
                }

                const skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
                if (skipBtn) {
                    skipBtn.click();
                }

                if (!location.pathname.startsWith('/watch') && document.body.classList.contains('mytube-mini-active')) {
                    setMiniPlayer(false);
                }
            }, 300);

            try {
                Object.defineProperty(document, 'hidden', { get: () => false, configurable: true });
                Object.defineProperty(document, 'visibilityState', { get: () => 'visible', configurable: true });
            } catch (_) {}
            document.addEventListener('visibilitychange', (e) => {
                e.stopImmediatePropagation();
            }, true);
        })();
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        rootLayout = FrameLayout(this)
        rootLayout.setBackgroundColor(Color.BLACK)

        fullScreenContainer = FrameLayout(this)
        fullScreenContainer.setBackgroundColor(Color.BLACK)
        fullScreenContainer.visibility = View.GONE

        webView = CustomWebView(this)
        webView.setBackgroundColor(Color.BLACK)
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val ws = webView.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.mediaPlaybackRequiresUserGesture = false
        ws.cacheMode = WebSettings.LOAD_DEFAULT
        ws.useWideViewPort = true
        ws.loadWithOverviewMode = true
        ws.userAgentString = ws.userAgentString
            .replace("; wv", "")
            .replace(Regex("""\sVersion/\d+(\.\d+)*"""), "")

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(myTubeScript, null)
                updatePipParams(url)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                view?.evaluateJavascript(myTubeScript, null)
                updatePipParams(url)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun getDefaultVideoPoster(): Bitmap {
                val bmp = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.BLACK)
                return bmp
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                fullScreenContainer.addView(view)
                fullScreenContainer.visibility = View.VISIBLE
                webView.visibility = View.GONE

                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                setSystemBarsVisible(false)
            }

            override fun onHideCustomView() {
                if (customView == null) return
                fullScreenContainer.removeView(customView)
                fullScreenContainer.visibility = View.GONE
                customView = null
                customViewCallback?.onCustomViewHidden()
                customViewCallback = null
                webView.visibility = View.VISIBLE

                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                setSystemBarsVisible(true)
            }
        }

        rootLayout.addView(webView)
        rootLayout.addView(fullScreenContainer)
        setContentView(rootLayout)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback { handleBackNavigation() }
            backInvokedCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback
            )
        }

        webView.loadUrl("https://m.youtube.com")
    }

    private fun setSystemBarsVisible(visible: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window.insetsController ?: return
            if (visible) {
                controller.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            } else {
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (visible) {
                View.SYSTEM_UI_FLAG_VISIBLE
            } else {
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }
        }
    }

    private fun updatePipParams(url: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val isWatchPage = url?.contains("/watch") == true
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .setAutoEnterEnabled(isWatchPage)
                    .build()
                setPictureInPictureParams(params)
            } catch (_: Exception) {
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!::webView.isInitialized) return
        val currentUrl = webView.url ?: ""
        if (currentUrl.contains("/watch") && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Exception) {
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode && ::webView.isInitialized) {
            webView.evaluateJavascript(
                "const mini = document.querySelector('.mytube-mini-player'); if (mini) { mini.style.transition = ''; mini.style.transform = ''; mini.classList.remove('mytube-mini-player'); } document.body?.classList.remove('mytube-mini-active'); document.querySelector('video')?.scrollIntoView({block: 'center'});",
                null
            )
        }
    }

    private fun handleBackNavigation() {
        if (customView != null && ::webView.isInitialized) {
            webView.webChromeClient?.onHideCustomView()
        } else if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (customView != null && ::webView.isInitialized) {
            webView.webChromeClient?.onHideCustomView()
        } else if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            webView.onResume()
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backInvokedCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            backInvokedCallback = null
        }
        if (customView != null) {
            fullScreenContainer.removeView(customView)
            customViewCallback?.onCustomViewHidden()
            customView = null
            customViewCallback = null
        }
        if (::webView.isInitialized) {
            webView.stopLoading()
            rootLayout.removeView(webView)
            webView.destroy()
        }
        super.onDestroy()
    }

    class CustomWebView(context: Context) : WebView(context) {
        override fun onWindowVisibilityChanged(visibility: Int) {
            if (visibility != View.GONE) {
                super.onWindowVisibilityChanged(View.VISIBLE)
            }
        }
    }
}
