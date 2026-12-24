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
                    transform-origin: top center !important;
                    overflow: hidden !important;
                    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.55) !important;
                    will-change: transform, border-radius;
                }
                #mytube-mini-bar {
                    display: none;
                    position: fixed;
                    height: 74px;
                    background: #0f0f0f;
                    border: 1px solid rgba(255, 255, 255, 0.12);
                    border-radius: 12px;
                    box-shadow: 0 12px 32px rgba(0, 0, 0, 0.65);
                    z-index: 999998;
                    flex-direction: row;
                    align-items: center;
                    overflow: hidden;
                    touch-action: none;
                    user-select: none;
                    color: #fff;
                    font-family: system-ui, -apple-system, sans-serif;
                    will-change: transform, opacity;
                }
                body.mytube-mini-active #mytube-mini-bar {
                    display: flex;
                }
                #mytube-mini-slot {
                    width: 132px;
                    height: 74px;
                    flex-shrink: 0;
                    background: #000;
                }
                #mytube-mini-controls {
                    display: flex;
                    align-items: center;
                    gap: 4px;
                    padding: 0 8px 0 10px;
                    flex: 1;
                    min-width: 0;
                    height: 100%;
                }
                #mytube-mini-title {
                    font-size: 13px;
                    font-weight: 500;
                    line-height: 1.3;
                    color: #fff;
                    white-space: nowrap;
                    overflow: hidden;
                    text-overflow: ellipsis;
                    flex: 1;
                    min-width: 0;
                    padding: 0 4px;
                }
                .mytube-mini-btn {
                    background: transparent;
                    color: #fff;
                    border: 0;
                    width: 36px;
                    height: 36px;
                    border-radius: 50%;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    flex-shrink: 0;
                    padding: 0;
                    cursor: pointer;
                }
                .mytube-mini-btn:active {
                    background: rgba(255, 255, 255, 0.14);
                }
                .mytube-mini-player {
                    position: fixed !important;
                    width: 132px !important;
                    height: 74px !important;
                    min-width: 132px !important;
                    min-height: 74px !important;
                    max-width: 132px !important;
                    max-height: 74px !important;
                    right: auto !important;
                    bottom: auto !important;
                    padding: 0 !important;
                    margin: 0 !important;
                    z-index: 999999 !important;
                    overflow: hidden !important;
                    background: #000 !important;
                    touch-action: none !important;
                    will-change: transform, opacity;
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
                    width: 76px;
                    height: 22px;
                    z-index: 999998;
                    touch-action: none;
                    align-items: center;
                    justify-content: center;
                }
                #mytube-drag-handle::after {
                    content: '';
                    display: block;
                    width: 44px;
                    height: 4px;
                    border-radius: 999px;
                    background: rgba(255, 255, 255, 0.45);
                    box-shadow: 0 1px 4px rgba(0, 0, 0, 0.6);
                }
                body.mytube-watch-active:not(.mytube-mini-active) #mytube-drag-handle {
                    display: flex;
                }
                #mytube-player-spacer {
                    display: none;
                    width: 100%;
                    background: #000;
                }
            `;
            document.head.appendChild(style);

            const MINI_W = 340;
            const MINI_H = 74;
            const MARGIN = 12;
            const SPRING = 'transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.28s ease, border-radius 0.2s ease';

            const ICON_PLAY = '<svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>';
            const ICON_PAUSE = '<svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>';
            const ICON_CLOSE = '<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/></svg>';

            const dragHandle = document.createElement('div');
            dragHandle.id = 'mytube-drag-handle';
            dragHandle.setAttribute('aria-label', 'Minimize video');
            document.body.appendChild(dragHandle);

            const miniBar = document.createElement('div');
            miniBar.id = 'mytube-mini-bar';
            miniBar.setAttribute('dir', 'rtl');
            miniBar.innerHTML =
                '<div id="mytube-mini-slot"></div>' +
                '<div id="mytube-mini-controls">' +
                    '<div id="mytube-mini-title" dir="auto">MyTube</div>' +
                    '<button type="button" class="mytube-mini-btn" id="mytube-mini-play" aria-label="Play/Pause">' + ICON_PAUSE + '</button>' +
                    '<button type="button" class="mytube-mini-btn" id="mytube-mini-close" aria-label="Close">' + ICON_CLOSE + '</button>' +
                '</div>';
            document.body.appendChild(miniBar);

            const miniSlot = document.getElementById('mytube-mini-slot');
            const miniTitle = document.getElementById('mytube-mini-title');
            const playBtn = document.getElementById('mytube-mini-play');
            const closeBtn = document.getElementById('mytube-mini-close');

            const spacer = document.createElement('div');
            spacer.id = 'mytube-player-spacer';

            function getPlayerBox() {
                return document.querySelector('#player-container-id')
                    || document.querySelector('ytm-player')
                    || document.querySelector('#movie_player');
            }

            function getDetailsEl() {
                return document.querySelector('ytm-single-column-watch-next-results-renderer')
                    || document.querySelector('ytm-watch-next-results-renderer')
                    || document.querySelector('ytm-item-section-renderer');
            }

            function resetDetailsOpacity() {
                const det = getDetailsEl();
                if (det) {
                    det.style.removeProperty('opacity');
                    det.style.removeProperty('transition');
                }
            }

            function syncMiniMeta() {
                const titleEl = document.querySelector(
                    'h2.slim-video-information-title, .slim-video-information-title, ytm-slim-video-metadata-section-renderer h2, #title h1'
                );
                const rawTitle = (titleEl && titleEl.textContent ? titleEl.textContent.trim() : '')
                    || document.title.replace(/\s*-\s*YouTube$/i, '').trim()
                    || 'MyTube';
                if (miniTitle.textContent !== rawTitle) {
                    miniTitle.textContent = rawTitle;
                }
                const video = document.querySelector('video');
                const targetIcon = (video && video.paused) ? ICON_PLAY : ICON_PAUSE;
                if (playBtn.getAttribute('data-state') !== (video && video.paused ? 'paused' : 'playing')) {
                    playBtn.setAttribute('data-state', video && video.paused ? 'paused' : 'playing');
                    playBtn.innerHTML = targetIcon;
                }
            }

            function clearInlinePosition(box) {
                ['top', 'left', 'right', 'bottom', 'transform', 'transition', 'opacity', 'border-radius'].forEach((p) => {
                    box.style.removeProperty(p);
                });
            }

            function layoutMiniBar(offsetX, animate) {
                const w = Math.min(MINI_W, Math.max(240, window.innerWidth - MARGIN * 2));
                const left = Math.round((window.innerWidth - w) / 2);
                const top = Math.max(MARGIN, window.innerHeight - MINI_H - MARGIN);
                const opacity = offsetX ? String(Math.max(0.18, 1 - Math.abs(offsetX) / 180)) : '1';
                const trans = animate ? SPRING : 'none';

                miniBar.style.setProperty('left', left + 'px', 'important');
                miniBar.style.setProperty('top', top + 'px', 'important');
                miniBar.style.setProperty('width', w + 'px', 'important');
                miniBar.style.setProperty('height', MINI_H + 'px', 'important');
                miniBar.style.setProperty('transition', trans, 'important');
                miniBar.style.setProperty('transform', 'translate3d(' + offsetX + 'px, 0, 0)', 'important');
                miniBar.style.setProperty('opacity', opacity, 'important');

                const box = getPlayerBox();
                if (!box || !box.classList.contains('mytube-mini-player')) return;
                const slotW = 132;
                const isRtl = getComputedStyle(miniBar).direction === 'rtl';
                const slotLeft = isRtl ? (left + w - slotW) : left;
                const slotTop = top;

                box.style.setProperty('left', slotLeft + 'px', 'important');
                box.style.setProperty('top', slotTop + 'px', 'important');
                box.style.setProperty('border-radius', isRtl ? '0 12px 12px 0' : '12px 0 0 12px', 'important');
                box.style.setProperty('transition', trans, 'important');
                box.style.setProperty('transform', 'translate3d(' + offsetX + 'px, 0, 0)', 'important');
                box.style.setProperty('opacity', opacity, 'important');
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

            function dismissMiniAndPause() {
                const video = document.querySelector('video');
                if (video) video.pause();
                setMiniPlayer(false);
                if (location.pathname.startsWith('/watch') && window.history.length > 1 && document.referrer.includes('youtube.com')) {
                    window.history.back();
                }
            }

            function setMiniPlayer(enable) {
                const box = getPlayerBox();
                const isActive = document.body.classList.contains('mytube-mini-active');
                resetDetailsOpacity();
                if (!box) {
                    hideSpacer();
                    if (!enable && isActive) {
                        document.body.classList.remove('mytube-mini-active');
                    }
                    return;
                }
                box.classList.remove('mytube-dragging');
                hideSpacer();

                if (enable) {
                    box.classList.add('mytube-mini-player');
                    document.body.classList.add('mytube-mini-active');
                    syncMiniMeta();
                    layoutMiniBar(0, true);
                    requestAnimationFrame(() => layoutMiniBar(0, true));
                } else {
                    clearInlinePosition(box);
                    box.classList.remove('mytube-mini-player');
                    document.body.classList.remove('mytube-mini-active');
                    miniBar.style.removeProperty('transform');
                    miniBar.style.removeProperty('opacity');
                    miniBar.style.removeProperty('transition');
                }
            }

            dragHandle.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                if (location.pathname.startsWith('/watch') && !document.fullscreenElement) {
                    setMiniPlayer(true);
                }
            }, true);

            playBtn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                const video = document.querySelector('video');
                if (!video) return;
                if (video.paused) {
                    video.play().catch(() => {});
                } else {
                    video.pause();
                }
                syncMiniMeta();
            }, true);

            closeBtn.addEventListener('click', (e) => {
                e.preventDefault();
                e.stopPropagation();
                dismissMiniAndPause();
            }, true);

            let tracking = false;
            let mode = null; // 'minimize' | 'mini-swipe'
            let startY = 0;
            let startX = 0;
            let startTime = 0;
            let dragging = false;
            let dismissTimer = null;
            let suppressNextClick = false;
            let dragBoxHeight = 0;

            function isScrubTarget(target) {
                return Boolean(target && target.closest && target.closest('.progress-bar, .ytp-progress-bar-container, ytm-progress-bar, input[type="range"], [role="slider"]'));
            }

            function isMiniButton(target) {
                return Boolean(target && target.closest && target.closest('#mytube-mini-play, #mytube-mini-close'));
            }

            document.addEventListener('touchstart', (e) => {
                tracking = false;
                dragging = false;
                mode = null;
                if (e.touches.length !== 1) return;
                if (document.fullscreenElement) return;
                if (isMiniButton(e.target)) return;

                const box = getPlayerBox();
                const t = e.touches[0];

                if (document.body.classList.contains('mytube-mini-active')) {
                    const barRect = miniBar.getBoundingClientRect();
                    const boxRect = box ? box.getBoundingClientRect() : null;
                    const inBar = t.clientX >= barRect.left && t.clientX <= barRect.right && t.clientY >= barRect.top && t.clientY <= barRect.bottom;
                    const inBox = boxRect && t.clientX >= boxRect.left && t.clientX <= boxRect.right && t.clientY >= boxRect.top && t.clientY <= boxRect.bottom;
                    if (inBar || inBox) {
                        if (dismissTimer) {
                            clearTimeout(dismissTimer);
                            dismissTimer = null;
                        }
                        tracking = true;
                        mode = 'mini-swipe';
                        startX = t.clientX;
                        startY = t.clientY;
                        startTime = Date.now();
                    }
                    return;
                }

                if (!box || !location.pathname.startsWith('/watch')) return;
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

                if (mode === 'mini-swipe') {
                    if (!dragging && Math.hypot(dx, dy) > 8) {
                        dragging = true;
                    }
                    if (dragging) {
                        if (e.cancelable) e.preventDefault();
                        e.stopImmediatePropagation();
                        layoutMiniBar(dx, false);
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
                        const progress = Math.min(1, moveY / 260);
                        box.style.setProperty('transition', 'none', 'important');
                        box.style.setProperty('transform', 'translate3d(' + (dx * 0.25 * progress) + 'px, ' + moveY + 'px, 0)', 'important');
                        box.style.setProperty('border-radius', (progress * 16) + 'px', 'important');
                        const det = getDetailsEl();
                        if (det) {
                            det.style.setProperty('transition', 'none');
                            det.style.setProperty('opacity', String(Math.max(0, 1 - progress * 1.4)));
                        }
                    }
                }
            }, { capture: true, passive: false });

            function endDrag(e) {
                if (!tracking) return;
                const box = getPlayerBox();
                const endTouch = e.changedTouches && e.changedTouches[0];
                const dx = (endTouch ? endTouch.clientX : startX) - startX;
                const dy = (endTouch ? endTouch.clientY : startY) - startY;
                const velocity = dy / Math.max(1, Date.now() - startTime);

                if (mode === 'mini-swipe') {
                    if (Math.abs(dx) > 100) {
                        const outX = dx > 0 ? window.innerWidth : -window.innerWidth;
                        layoutMiniBar(outX, true);
                        suppressNextClick = true;
                        setTimeout(() => { suppressNextClick = false; }, 300);
                        dismissTimer = setTimeout(() => {
                            dismissTimer = null;
                            dismissMiniAndPause();
                        }, 220);
                    } else if (dy < -60) {
                        suppressNextClick = true;
                        setTimeout(() => { suppressNextClick = false; }, 250);
                        setMiniPlayer(false);
                    } else if (Math.abs(dx) < 8 && Math.abs(dy) < 8) {
                        setMiniPlayer(false);
                    } else {
                        suppressNextClick = true;
                        setTimeout(() => { suppressNextClick = false; }, 250);
                        layoutMiniBar(0, true);
                    }
                } else if (mode === 'minimize' && box && dragging) {
                    box.classList.remove('mytube-dragging');
                    clearInlinePosition(box);
                    hideSpacer();
                    resetDetailsOpacity();

                    if (dy > 110 || (dy > 40 && velocity > 0.45)) {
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
                    layoutMiniBar(0, false);
                }
            });

            document.addEventListener('click', (e) => {
                if (suppressNextClick) {
                    e.preventDefault();
                    e.stopPropagation();
                    suppressNextClick = false;
                    return;
                }
                if (isMiniButton(e.target) || e.target === dragHandle) return;
                if (e.target && e.target.closest && e.target.closest('button, .ytp-play-button')) return;
                if (document.body.classList.contains('mytube-mini-active')) {
                    const barRect = miniBar.getBoundingClientRect();
                    const box = getPlayerBox();
                    const boxRect = box ? box.getBoundingClientRect() : null;
                    const inBar = e.clientX >= barRect.left && e.clientX <= barRect.right && e.clientY >= barRect.top && e.clientY <= barRect.bottom;
                    const inBox = boxRect && e.clientX >= boxRect.left && e.clientX <= boxRect.right && e.clientY >= boxRect.top && e.clientY <= boxRect.bottom;
                    if (inBar || inBox) {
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

                if (document.body.classList.contains('mytube-mini-active')) {
                    if (!location.pathname.startsWith('/watch')) {
                        setMiniPlayer(false);
                    } else {
                        syncMiniMeta();
                    }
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
                "(function() { document.querySelectorAll('.mytube-mini-player, .mytube-dragging').forEach(el => { ['top','left','right','bottom','transition','transform','opacity','border-radius'].forEach(p => el.style.removeProperty(p)); el.classList.remove('mytube-mini-player', 'mytube-dragging'); }); const bar = document.getElementById('mytube-mini-bar'); if (bar) { ['transition','transform','opacity'].forEach(p => bar.style.removeProperty(p)); } const det = document.querySelector('ytm-single-column-watch-next-results-renderer, ytm-watch-next-results-renderer, ytm-item-section-renderer'); if (det) { det.style.removeProperty('opacity'); det.style.removeProperty('transition'); } const sp = document.getElementById('mytube-player-spacer'); if (sp && sp.parentNode) sp.parentNode.removeChild(sp); document.body?.classList.remove('mytube-mini-active'); document.querySelector('video')?.scrollIntoView({block: 'center'}); })();",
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
