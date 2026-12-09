package com.mytube.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class MainActivity : Activity() {

    private lateinit var webView: CustomWebView
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private lateinit var fullScreenContainer: FrameLayout
    private lateinit var rootLayout: FrameLayout

    private val adBlockAndMiniPlayerScript = """
        (function() {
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
                #player-container-id.mytube-mini {
                    position: fixed !important;
                    top: auto !important;
                    left: auto !important;
                    bottom: 16px !important;
                    right: 16px !important;
                    width: 192px !important;
                    height: 108px !important;
                    z-index: 999999 !important;
                    border-radius: 12px !important;
                    overflow: hidden !important;
                    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.85) !important;
                    border: 1px solid rgba(255, 255, 255, 0.18) !important;
                    transition: all 0.22s ease !important;
                }
                #player-container-id.mytube-mini video,
                #player-container-id.mytube-mini #movie_player {
                    width: 192px !important;
                    height: 108px !important;
                }
                body.mytube-mini-active ytm-watch {
                    padding-top: 56px !important;
                }
                #mytube-mini-close {
                    display: none;
                    position: fixed;
                    bottom: 100px;
                    right: 22px;
                    width: 24px;
                    height: 24px;
                    border-radius: 50%;
                    background: rgba(0, 0, 0, 0.78);
                    color: #fff;
                    font-size: 14px;
                    font-weight: bold;
                    line-height: 24px;
                    text-align: center;
                    z-index: 1000000;
                    border: 1px solid rgba(255,255,255,0.3);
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

            function setMiniPlayer(enable) {
                const container = document.querySelector('#player-container-id');
                if (!container) return;
                if (enable) {
                    container.classList.add('mytube-mini');
                    document.body.classList.add('mytube-mini-active');
                } else {
                    container.classList.remove('mytube-mini');
                    document.body.classList.remove('mytube-mini-active');
                    container.style.transform = '';
                }
            }

            closeBtn.addEventListener('click', (e) => {
                e.stopPropagation();
                const video = document.querySelector('video');
                if (video) video.pause();
                setMiniPlayer(false);
                if (window.history.length > 1) {
                    window.history.back();
                }
            });

            let startY = 0;
            let startX = 0;
            let draggingPlayer = false;

            document.addEventListener('touchstart', (e) => {
                const container = document.querySelector('#player-container-id');
                if (!container || container.classList.contains('mytube-mini')) return;
                if (container.contains(e.target)) {
                    startY = e.touches[0].clientY;
                    startX = e.touches[0].clientX;
                    draggingPlayer = false;
                } else {
                    startY = 0;
                }
            }, { passive: true });

            document.addEventListener('touchmove', (e) => {
                if (!startY) return;
                const container = document.querySelector('#player-container-id');
                if (!container || container.classList.contains('mytube-mini')) return;

                const dy = e.touches[0].clientY - startY;
                const dx = e.touches[0].clientX - startX;

                if (dy > 20 && Math.abs(dy) > Math.abs(dx) * 1.4) {
                    draggingPlayer = true;
                    const scale = Math.max(0.55, 1 - dy / 700);
                    container.style.transition = 'none';
                    container.style.transform = `translateY(${'$'}{dy * 0.5}px) scale(${'$'}{scale})`;
                }
            }, { passive: true });

            document.addEventListener('touchend', (e) => {
                if (!startY) return;
                const container = document.querySelector('#player-container-id');
                if (container && draggingPlayer) {
                    const dy = (e.changedTouches[0]?.clientY || startY) - startY;
                    container.style.transition = 'all 0.22s ease';
                    container.style.transform = '';
                    if (dy > 95) {
                        setMiniPlayer(true);
                    }
                }
                startY = 0;
                draggingPlayer = false;
            });

            document.addEventListener('click', (e) => {
                const container = document.querySelector('#player-container-id');
                if (container && container.classList.contains('mytube-mini') && container.contains(e.target)) {
                    e.preventDefault();
                    e.stopPropagation();
                    setMiniPlayer(false);
                }
            }, true);

            setInterval(() => {
                const player = document.querySelector('#movie_player');
                const video = document.querySelector('video');
                
                if (player && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting'))) {
                    if (video) {
                        video.muted = true;
                        if (isFinite(video.duration) && video.duration > 0) {
                            video.currentTime = video.duration - 0.1;
                        }
                        video.playbackRate = 16.0;
                    }
                }

                const skipBtn = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
                if (skipBtn) {
                    skipBtn.click();
                }

                if (!location.pathname.startsWith('/watch')) {
                    setMiniPlayer(false);
                }
            }, 300);

            Object.defineProperty(document, 'hidden', { get: () => false });
            Object.defineProperty(document, 'visibilityState', { get: () => 'visible' });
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

        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        fullScreenContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        webView = CustomWebView(this).apply {
            setBackgroundColor(Color.BLACK)
            overScrollMode = View.OVER_SCROLL_NEVER
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                useWideViewPort = true
                loadWithOverviewMode = true
                userAgentString = "Mozilla/5.0 (Linux; Android 15; SM-S721B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            }
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(adBlockAndMiniPlayerScript, null)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                view?.evaluateJavascript(adBlockAndMiniPlayerScript, null)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun getDefaultVideoPoster(): Bitmap {
                return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(Color.BLACK)
                }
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
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM
