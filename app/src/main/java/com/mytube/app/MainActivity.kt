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
                #player-container-id,
                ytm-player {
                    touch-action: pan-x !important;
                }
                .mytube-dragging {
                    position: fixed !important;
                    top: 0 !important;
                    left: 0 !important;
                    right: 0 !important;
                    bottom: auto !important;
                    z-index: 999999 !important;
                    transform-origin: center top !important;
                    border-radius: 12px !important;
                    overflow: hidden !important;
                    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.85) !important;
                    will-change: transform;
                }
                .mytube-mini-player {
                    position: fixed !important;
                    top: auto !important;
                    left: auto !important;
                    bottom: 16px !important;
                    right: 16px !important;
                    width: 200px !important;
                    height: 112px !important;
                    min-width: 200px !important;
                    min-height: 112px !important;
                    max-width: 200px !important;
                    max-height: 112px !important;
                    padding: 0 !important;
                    margin: 0 !important;
                    z-index: 999999 !important;
                    border-radius: 12px !important;
                    overflow: hidden !important;
                    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.9) !important;
                    border: 1px solid rgba(255, 255, 255, 0.25) !important;
                    background: #000 !important;
                    touch-action: none !important;
                    transition: width 0.22s ease, height 0.22s ease, transform 0.22s ease, border-radius 0.22s ease;
                }
                .mytube-mini-player ytm-player,
                .mytube-mini-player #player,
                .mytube-mini-player #movie_player,
                .mytube-mini-player .html5-video-container,
                .mytube-mini-player video {
                    width: 100% !important;
                    height: 100% !important;
                    min-width: 0 !important;
                    min-height: 0 !important;
                    max-width: 100% !important;
                    max-height: 100% !important;
                    top: 0 !important;
                    left: 0 !important;
                    padding: 0 !important;
                    margin: 0 !important;
                    object-fit: cover !important;
                }
                .mytube-mini-player .player-controls-content,
                .mytube-mini-player .ytp-chrome-top,
                .mytube-mini-player .ytp-chrome-bottom,
                .mytube-mini-player ytm-custom-control .player-controls-middle,
                .mytube-mini-player ytm-custom-control .player-controls-bottom,
                .mytube-mini-player ytm-custom-control .player-controls-top {
                    display: none !important;
                }
                #mytube-drag-handle {
                    display: none;
                    position: fixed;
                    top: 0;
                    left: 50%;
                    transform: translateX(-50%);
                    width: 72px;
                    height: 22px;
                    z-index: 999998;
                    touch-action: none;
                    align-items: center;
                    justify-content: center;
                }
                #mytube-drag-handle::after {
                    content: '';
                    display: block;
                    width: 38px;
                    height: 4px;
                    border-radius: 2px;
                    background: rgba(255, 255, 255, 0.55);
                    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.6);
                }
                body.mytube-watch-active:not(.mytube-mini-active) #mytube-drag-handle {
                    display: flex;
                }
                #mytube-mini-close {
                    display: none;
                    position: fixed;
                    width: 28px;
                    height: 28px;
                    border-radius: 50%;
                    background: rgba(0, 0, 0, 0.88);
                    color: #fff;
                    font-size: 14px;
                    font-weight: bold;
                    line-height: 28px;
                    text-align: center;
                    z-index: 1000001;
                    border: 1px solid rgba(255,255,255,0.4);
                    box-shadow: 0 2px 8px rgba(0,0,0,0.6);
                    touch-action: none;
                }
                body.mytube-mini-active #mytube-mini-close {
                    display: block;
                }
                #mytube-player-spacer {
                    display: none;
                    width: 100%;
                    background: #000;
                }
            `;
            document.head.appendChild(style);

            const dragHandle = document.createElement('div');
            dragHandle.id = 'mytube-drag-handle';
            dragHandle.setAttribute('aria-label', 'Minimize video');
            document.body.appendChild(dragHandle);

            const closeBtn = document.createElement('div');
            closeBtn.id = 'mytube-mini-close';
            closeBtn.innerText = '✕';
            document.body.appendChild(closeBtn);

            const spacer = document.createElement('div');
            spacer.id = 'mytube-player-spacer';

            function getPlayerBox() {
                return document.querySelector('#player-container-id')
                    || document.querySelector('ytm-player')
                    || document.querySelector('#movie_player');
            }

            function clearInlinePosition(box) {
                box.style.removeProperty('top');
                box.style.removeProperty('left');
                box.style.removeProperty('right');
                box.style.removeProperty('bottom');
                box.style.removeProperty('transform');
                box.style.removeProperty('transition');
            }

            function positionCloseBtn() {
                const box = getPlayerBox();
                if (!box || !box.classList.contains('mytube-mini-player')) return;
                const rect = box.getBoundingClientRect();
                const top = Math.max(8, rect.top - 10);
                const left = Math.min(window.innerWidth - 36, rect.right - 18);
                closeBtn.style.top = top + 'px';
                closeBtn.style.left = left + 'px';
                closeBtn.style.right = 'auto';
                closeBtn.style.bottom = 'auto';
            }

            function showSpacerFor(box, height) {
                if (!box || !box.parentNode) return;
                spacer.style.height = Math.max(180, height) + 'px';
                spacer.style.display = 'block';
                if (spacer.parentNode !== box.parentNode || spacer.nextSibling !== box) {
                    box.parentNode.insertBefore(spacer, box);
                }
            }

            function hideSpacer() {
                spacer.style.display = 'none';
                if (spacer.parentNode) {
                    spacer.parentNode.removeChild(spacer);
                }
            }

            function setMiniPlayer(enable) {
                const box = getPlayerBox();
                const isActive = document.body.classList.contains('mytube-mini-active');
                if (!box) {
                    hideSpacer();
                    if (!enable && isActive) {
                        document.body.classList.remove('mytube-mini-active');
                    }
                    return;
                }
                box.classList.remove('mytube-dragging');
                if (enable === isActive && box.classList.contains('mytube-mini-player') === enable) {
                    if (enable) positionCloseBtn();
                    return;
                }
                clearInlinePosition(box);
                hideSpacer();
                if (enable) {
                    box.classList.add('mytube-mini-player');
                    document.body.classList.add('mytube-mini-active');
                    requestAnimationFrame(positionCloseBtn);
                    setTimeout(positionCloseBtn, 240);
                } else {
                    box.classList.remove('mytube-mini-player');
                    document.body.classList.remove('mytube-mini-active');
                }
            }

            dragHandle.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                if (location.pathname.startsWith('/watch') && !document.fullscreenElement) {
                    setMiniPlayer(true);
                }
            }, true);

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
            let mode = null; // 'minimize' | 'move-mini'
            let startY = 0;
            let startX = 0;
            let startTime = 0;
            let dragging = false;
            let miniStartLeft = 0;
            let miniStartTop = 0;
            let miniMoved = false;
            let suppressNextClick = false;
            let dragBoxHeight = 0;

            function isScrubTarget(target) {
                return Boolean(target && target.closest && target.closest('.progress-bar, .ytp-progress-bar-container, ytm-progress-bar, input[type="range"], [role="slider"]'));
            }

            document.addEventListener('touchstart', (e) => {
                tracking = false;
                dragging = false;
                mode = null;
                miniMoved = false;
                if (e.touches.length !== 1) return;
                if (document.fullscreenElement) return;
                if (e.target === closeBtn) return;

                const box = getPlayerBox();
                if (!box) return;
                const t = e.touches[0];

                if (box.classList.contains('mytube-mini-player')) {
                    const rect = box.getBoundingClientRect();
                    if (t.clientX >= rect.left && t.clientX <= rect.right &&
                        t.clientY >= rect.top && t.clientY <= rect.bottom) {
                        tracking = true;
                        mode = 'move-mini';
                        startX = t.clientX;
                        startY = t.clientY;
                        startTime = Date.now();
                        miniStartLeft = rect.left;
                        miniStartTop = rect.top;
                    }
                    return;
                }

                if (!location.pathname.startsWith('/watch')) return;
                if (isScrubTarget(e.target)) return;

                const rect = box.getBoundingClientRect();
                if (rect.height === 0) return;

                const onHandle = e.target === dragHandle || (dragHandle.contains && dragHandle.contains(e.target));
                if (onHandle || (t.clientY >= rect.top && t.clientY <= rect.bottom + 12)) {
                    tracking = true;
                    mode = 'minimize';
                    startY = t.clientY;
                    startX = t.clientX;
                    startTime = Date.now();
                    dragBoxHeight = rect.height;
                }
            }, { capture: true, passive: true });

            document.addEventListener('touchmove', (e) => {
                if (!tracking || e.touches.length !== 1) return;
                const box = getPlayerBox();
                if (!box) return;

                const t = e.touches[0];
                const dy = t.clientY - startY;
                const dx = t.clientX - startX;

                if (mode === 'move-mini') {
                    if (!dragging && Math.hypot(dx, dy) > 8) {
                        dragging = true;
                        miniMoved = true;
                    }
                    if (dragging) {
                        if (e.cancelable) e.preventDefault();
                        e.stopImmediatePropagation();
                        const w = box.offsetWidth || 200;
                        const h = box.offsetHeight || 112;
                        const maxLeft = Math.max(8, window.innerWidth - w - 8);
                        const maxTop = Math.max(8, window.innerHeight - h - 8);
                        const newLeft = Math.min(maxLeft, Math.max(8, miniStartLeft + dx));
                        const newTop = Math.min(maxTop, Math.max(8, miniStartTop + dy));
                        box.style.setProperty('transition', 'none', 'important');
                        box.style.setProperty('left', newLeft + 'px', 'important');
                        box.style.setProperty('top', newTop + 'px', 'important');
                        box.style.setProperty('right', 'auto', 'important');
                        box.style.setProperty('bottom', 'auto', 'important');
                        positionCloseBtn();
                    }
                    return;
                }

                if (mode === 'minimize') {
                    if (box.classList.contains('mytube-mini-player')) return;
                    if (!dragging) {
                        if (dy > 12 && Math.abs(dy) > Math.abs(dx) * 1.1) {
                            dragging = true;
                            showSpacerFor(box, dragBoxHeight);
                            box.classList.add('mytube-dragging');
                        } else if (Math.abs(dx) > 20 || dy < -18) {
                            tracking = false;
                            return;
                        }
                    }

                    if (dragging) {
                        if (e.cancelable) e.preventDefault();
                        e.stopImmediatePropagation();
                        const moveY = Math.max(0, dy);
                        const moveX = dx * 0.25;
                        const scale = Math.max(0.52, 1 - moveY / 720);
                        box.style.setProperty('transition', 'none', 'important');
                        box.style.setProperty('transform', 'translate(' + moveX + 'px, ' + moveY + 'px) scale(' + scale + ')', 'important');
                    }
                }
            }, { capture: true, passive: false });

            function endDrag(e) {
                if (!tracking) return;
                const box = getPlayerBox();
                if (mode === 'move-mini') {
                    if (box && miniMoved) {
                        box.style.removeProperty('transition');
                        positionCloseBtn();
                        suppressNextClick = true;
                        setTimeout(() => { suppressNextClick = false; }, 250);
                    }
                } else if (mode === 'minimize' && box && dragging) {
                    const endY = e.changedTouches && e.changedTouches[0] ? e.changedTouches[0].clientY : startY;
                    const dy = endY - startY;
                    const velocity = dy / Math.max(1, Date.now() - startTime);

                    box.classList.remove('mytube-dragging');
                    clearInlinePosition(box);
                    hideSpacer();

                    if (dy > 90 || (dy > 35 && velocity > 0.45)) {
                        setMiniPlayer(true);
                    }
                }
                tracking = false;
                dragging = false;
                mode = null;
            }

            document.addEventListener('touchend', endDrag, true);
            document.addEventListener('touchcancel', endDrag, true);

            window.addEventListener('resize', () => {
                if (document.body.classList.contains('mytube-mini-active')) {
                    positionCloseBtn();
                }
            });

            document.addEventListener('click', (e) => {
                if (suppressNextClick) {
                    e.preventDefault();
                    e.stopPropagation();
                    suppressNextClick = false;
                    return;
                }
                if (e.target === closeBtn || e.target === dragHandle) return;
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
                const isWatch = location.pathname.startsWith('/watch') && !document.fullscreenElement;
                document.body.classList.toggle('mytube-watch-active', isWatch);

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
                "(function() { document.querySelectorAll('.mytube-mini-player, .mytube-dragging').forEach(el => { ['top','left','right','bottom','transition','transform'].forEach(p => el.style.removeProperty(p)); el.classList.remove('mytube-mini-player', 'mytube-dragging'); }); const sp = document.getElementById('mytube-player-spacer'); if (sp && sp.parentNode) sp.parentNode.removeChild(sp); document.body?.classList.remove('mytube-mini-active'); document.querySelector('video')?.scrollIntoView({block: 'center'}); })();",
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
