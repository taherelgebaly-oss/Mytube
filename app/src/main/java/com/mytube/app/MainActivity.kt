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
import android.webkit.JavascriptInterface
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
    private var isWatchPage: Boolean = false
    private var isVideoPlaying: Boolean = false

    private val myTubeScript = """
        (function() {
            if (!document.head || !document.body) return;
            if (window.myTubeInjected && document.getElementById('mytube-style')) return;

            try {
                // Clean up partial nodes if a previous injection exited unexpectedly
                ['mytube-style', 'mytube-drag-handle', 'mytube-mini-bar', 'mytube-player-spacer'].forEach(function(id) {
                    const old = document.getElementById(id);
                    if (old && old.parentNode) old.parentNode.removeChild(old);
                });

                const MINI_MAX_W = 368;
                const MINI_H = 68;
                const SLOT_W = 112;
                const MARGIN = 12;
                const SPRING = 'transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), left 0.28s cubic-bezier(0.22, 1, 0.36, 1), top 0.28s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.25s ease, border-radius 0.2s ease';

                // IMPORTANT: Use textContent (NOT innerHTML) because m.youtube.com enforces
                // CSP "require-trusted-types-for 'script'", which throws TypeError on innerHTML.
                const style = document.createElement('style');
                style.id = 'mytube-style';
                style.textContent = `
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
                    body.mytube-watch-active:not(.mytube-mini-active) #player-container-id,
                    body.mytube-watch-active:not(.mytube-mini-active) ytm-player {
                        touch-action: pan-x !important;
                    }
                    body.mytube-mini-active .player-container,
                    body.mytube-mini-active .sticky-player,
                    body.mytube-dragging-active .player-container,
                    body.mytube-dragging-active .sticky-player {
                        overflow: visible !important;
                        contain: none !important;
                        transform: none !important;
                        filter: none !important;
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
                        box-shadow: 0 12px 32px rgba(0, 0, 0, 0.6) !important;
                        will-change: transform, border-radius;
                        touch-action: none !important;
                    }
                    #mytube-mini-bar {
                        display: none;
                        position: fixed;
                        height: ${'$'}{MINI_H}px;
                        background: #0f0f0f;
                        border: 1px solid rgba(255, 255, 255, 0.14);
                        border-radius: 12px;
                        box-shadow: 0 12px 32px rgba(0, 0, 0, 0.7);
                        z-index: 999998;
                        flex-direction: row;
                        align-items: center;
                        overflow: hidden;
                        touch-action: none !important;
                        user-select: none;
                        color: #fff;
                        font-family: system-ui, -apple-system, sans-serif;
                        will-change: transform, left, top, opacity;
                    }
                    body.mytube-mini-active #mytube-mini-bar {
                        display: flex;
                    }
                    #mytube-mini-slot {
                        width: ${'$'}{SLOT_W}px;
                        height: ${'$'}{MINI_H}px;
                        flex-shrink: 0;
                        background: #000;
                    }
                    #mytube-mini-controls {
                        display: flex;
                        align-items: center;
                        gap: 2px;
                        padding: 0 4px 0 6px;
                        flex: 1;
                        min-width: 0;
                        height: 100%;
                    }
                    #mytube-mini-title {
                        font-size: 12.5px;
                        font-weight: 500;
                        line-height: 1.25;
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
                        width: 30px;
                        height: 30px;
                        border-radius: 50%;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        flex-shrink: 0;
                        padding: 0;
                        cursor: pointer;
                        touch-action: manipulation;
                    }
                    .mytube-mini-btn:active {
                        background: rgba(255, 255, 255, 0.16);
                    }
                    .mytube-mini-player {
                        position: fixed !important;
                        width: ${'$'}{SLOT_W}px !important;
                        height: ${'$'}{MINI_H}px !important;
                        min-width: ${'$'}{SLOT_W}px !important;
                        min-height: ${'$'}{MINI_H}px !important;
                        max-width: ${'$'}{SLOT_W}px !important;
                        max-height: ${'$'}{MINI_H}px !important;
                        right: auto !important;
                        bottom: auto !important;
                        padding: 0 !important;
                        margin: 0 !important;
                        z-index: 999999 !important;
                        overflow: hidden !important;
                        background: #000 !important;
                        touch-action: none !important;
                        will-change: transform, left, top, opacity;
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
                        width: 96px;
                        height: 26px;
                        z-index: 1000000;
                        touch-action: none !important;
                        align-items: center;
                        justify-content: center;
                        cursor: grab;
                    }
                    #mytube-drag-handle::after {
                        content: '';
                        display: block;
                        width: 44px;
                        height: 4px;
                        border-radius: 999px;
                        background: rgba(255, 255, 255, 0.72);
                        box-shadow: 0 1px 6px rgba(0, 0, 0, 0.85);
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

                // Safe SVG builder (Trusted Types compliant - zero innerHTML)
                function createSvgIcon(pathD, size) {
                    const ns = 'http://www.w3.org/2000/svg';
                    const svg = document.createElementNS(ns, 'svg');
                    svg.setAttribute('viewBox', '0 0 24 24');
                    svg.setAttribute('width', String(size));
                    svg.setAttribute('height', String(size));
                    svg.setAttribute('fill', 'currentColor');
                    const path = document.createElementNS(ns, 'path');
                    path.setAttribute('d', pathD);
                    svg.appendChild(path);
                    return svg;
                }

                const PATH_PLAY = 'M8 5v14l11-7z';
                const PATH_PAUSE = 'M6 19h4V5H6v14zm8-14v14h4V5h-4z';
                const PATH_EXPAND = 'M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z';
                const PATH_PIP = 'M19 7h-8v6h8V7zm2-4H3c-1.1 0-2 .9-2 2v14c0 1.1.9 1.98 2 1.98h18c1.1 0 2-.88 2-1.98V5c0-1.1-.9-2-2-2zm0 16.01H3V4.98h18v14.03z';
                const PATH_CLOSE = 'M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z';

                function setBtnIcon(btn, pathD, size) {
                    while (btn.firstChild) btn.removeChild(btn.firstChild);
                    btn.appendChild(createSvgIcon(pathD, size));
                }

                function makeMiniBtn(id, label, pathD, size) {
                    const btn = document.createElement('button');
                    btn.type = 'button';
                    btn.className = 'mytube-mini-btn';
                    btn.id = id;
                    btn.setAttribute('aria-label', label);
                    btn.appendChild(createSvgIcon(pathD, size));
                    return btn;
                }

                const dragHandle = document.createElement('div');
                dragHandle.id = 'mytube-drag-handle';
                dragHandle.setAttribute('aria-label', 'Minimize video');
                document.body.appendChild(dragHandle);

                const miniBar = document.createElement('div');
                miniBar.id = 'mytube-mini-bar';
                miniBar.setAttribute('dir', 'rtl');

                const miniSlot = document.createElement('div');
                miniSlot.id = 'mytube-mini-slot';

                const miniControls = document.createElement('div');
                miniControls.id = 'mytube-mini-controls';

                const miniTitle = document.createElement('div');
                miniTitle.id = 'mytube-mini-title';
                miniTitle.setAttribute('dir', 'auto');
                miniTitle.textContent = 'MyTube';

                const playBtn = makeMiniBtn('mytube-mini-play', 'Play/Pause', PATH_PAUSE, 20);
                const expandBtn = makeMiniBtn('mytube-mini-expand', 'Expand', PATH_EXPAND, 18);
                const pipBtn = makeMiniBtn('mytube-mini-pip', 'Picture in Picture', PATH_PIP, 18);
                const closeBtn = makeMiniBtn('mytube-mini-close', 'Close', PATH_CLOSE, 18);

                miniControls.appendChild(miniTitle);
                miniControls.appendChild(playBtn);
                miniControls.appendChild(expandBtn);
                if (window.MyTubeNative && typeof window.MyTubeNative.enterPiP === 'function') {
                    miniControls.appendChild(pipBtn);
                }
                miniControls.appendChild(closeBtn);

                miniBar.appendChild(miniSlot);
                miniBar.appendChild(miniControls);
                document.body.appendChild(miniBar);

                const spacer = document.createElement('div');
                spacer.id = 'mytube-player-spacer';

                // Persistent mini-player anchor (null = default bottom-center)
                let miniLeft = null;
                let miniTop = null;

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

                function isWatchUrl() {
                    return location.pathname.startsWith('/watch');
                }

                function reportNativePlayback() {
                    if (!window.MyTubeNative || typeof window.MyTubeNative.setPlaybackState !== 'function') return;
                    const video = document.querySelector('video');
                    const playing = Boolean(video && !video.paused && !video.ended);
                    try {
                        window.MyTubeNative.setPlaybackState(isWatchUrl(), playing);
                    } catch (_) {}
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
                    const isPaused = Boolean(video && video.paused);
                    const state = isPaused ? 'paused' : 'playing';
                    if (playBtn.getAttribute('data-state') !== state) {
                        playBtn.setAttribute('data-state', state);
                        setBtnIcon(playBtn, isPaused ? PATH_PLAY : PATH_PAUSE, 20);
                    }
                }

                function getMiniWidth() {
                    return Math.min(MINI_MAX_W, Math.max(240, window.innerWidth - MARGIN * 2));
                }

                function clampMiniCoords(x, y, w) {
                    const maxX = Math.max(MARGIN, window.innerWidth - w - MARGIN);
                    const maxY = Math.max(MARGIN, window.innerHeight - MINI_H - MARGIN);
                    return {
                        left: Math.round(Math.min(maxX, Math.max(MARGIN, x))),
                        top: Math.round(Math.min(maxY, Math.max(MARGIN, y)))
                    };
                }

                function clearInlinePosition(box) {
                    ['top', 'left', 'right', 'bottom', 'transform', 'transition', 'opacity', 'border-radius'].forEach(function(p) {
                        box.style.removeProperty(p);
                    });
                }

                function layoutMiniBar(leftPos, topPos, offsetX, opacityVal, animate) {
                    const w = getMiniWidth();
                    const pos = clampMiniCoords(leftPos, topPos, w);
                    const opacity = (typeof opacityVal === 'number') ? String(opacityVal) : '1';
                    const trans = animate ? SPRING : 'none';

                    miniBar.style.setProperty('left', pos.left + 'px', 'important');
                    miniBar.style.setProperty('top', pos.top + 'px', 'important');
                    miniBar.style.setProperty('width', w + 'px', 'important');
                    miniBar.style.setProperty('height', MINI_H + 'px', 'important');
                    miniBar.style.setProperty('transition', trans, 'important');
                    miniBar.style.setProperty('transform', 'translate3d(' + offsetX + 'px, 0, 0)', 'important');
                    miniBar.style.setProperty('opacity', opacity, 'important');

                    const box = getPlayerBox();
                    if (!box || !box.classList.contains('mytube-mini-player')) return;
                    const isRtl = getComputedStyle(miniBar).direction === 'rtl';
                    const slotLeft = isRtl ? (pos.left + w - SLOT_W) : pos.left;

                    box.style.setProperty('left', slotLeft + 'px', 'important');
                    box.style.setProperty('top', pos.top + 'px', 'important');
                    box.style.setProperty('border-radius', isRtl ? '0 12px 12px 0' : '12px 0 0 12px', 'important');
                    box.style.setProperty('transition', trans, 'important');
                    box.style.setProperty('transform', 'translate3d(' + offsetX + 'px, 0, 0)', 'important');
                    box.style.setProperty('opacity', opacity, 'important');
                }

                function getCurrentMiniAnchor() {
                    const w = getMiniWidth();
                    if (miniLeft === null || miniTop === null) {
                        miniLeft = Math.round((window.innerWidth - w) / 2);
                        miniTop = Math.max(MARGIN, window.innerHeight - MINI_H - MARGIN);
                    }
                    const clamped = clampMiniCoords(miniLeft, miniTop, w);
                    miniLeft = clamped.left;
                    miniTop = clamped.top;
                    return clamped;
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
                    reportNativePlayback();
                    if (isWatchUrl() && window.history.length > 1 && document.referrer.includes('youtube.com')) {
                        window.history.back();
                    }
                }

                function setMiniPlayer(enable) {
                    const box = getPlayerBox();
                    const isActive = document.body.classList.contains('mytube-mini-active');
                    document.body.classList.remove('mytube-dragging-active');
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
                        const anchor = getCurrentMiniAnchor();
                        layoutMiniBar(anchor.left, anchor.top, 0, 1, true);
                        requestAnimationFrame(function() {
                            const a = getCurrentMiniAnchor();
                            layoutMiniBar(a.left, a.top, 0, 1, true);
                        });
                    } else {
                        clearInlinePosition(box);
                        box.classList.remove('mytube-mini-player');
                        document.body.classList.remove('mytube-mini-active');
                        ['transform', 'opacity', 'transition', 'left', 'top'].forEach(function(p) {
                            miniBar.style.removeProperty(p);
                        });
                    }
                }

                dragHandle.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    if (isWatchUrl() && !document.fullscreenElement) {
                        setMiniPlayer(true);
                    }
                }, true);

                playBtn.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    const video = document.querySelector('video');
                    if (!video) return;
                    if (video.paused) {
                        video.play().catch(function() {});
                    } else {
                        video.pause();
                    }
                    syncMiniMeta();
                    reportNativePlayback();
                }, true);

                expandBtn.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    setMiniPlayer(false);
                }, true);

                pipBtn.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    if (window.MyTubeNative && typeof window.MyTubeNative.enterPiP === 'function') {
                        window.MyTubeNative.enterPiP();
                    }
                }, true);

                closeBtn.addEventListener('click', function(e) {
                    e.preventDefault();
                    e.stopPropagation();
                    dismissMiniAndPause();
                }, true);

                let tracking = false;
                let mode = null; // 'minimize' | 'mini-drag'
                let miniSubMode = null; // null | 'dismiss' | 'move'
                let startY = 0;
                let startX = 0;
                let startTime = 0;
                let startAnchorLeft = 0;
                let startAnchorTop = 0;
                let dragging = false;
                let dismissTimer = null;
                let suppressNextClick = false;
                let dragBoxHeight = 0;

                function isInteractivePlayerControl(target) {
                    if (!target || !target.closest) return false;
                    return Boolean(target.closest(
                        '.progress-bar, .ytp-progress-bar-container, ytm-progress-bar, ' +
                        'input[type="range"], [role="slider"], .player-controls-bottom, .ytp-chrome-bottom'
                    ));
                }

                function isMiniButton(target) {
                    return Boolean(target && target.closest && target.closest('.mytube-mini-btn'));
                }

                function hitMini(x, y) {
                    const barRect = miniBar.getBoundingClientRect();
                    const box = getPlayerBox();
                    const boxRect = box ? box.getBoundingClientRect() : null;
                    const inBar = x >= barRect.left && x <= barRect.right && y >= barRect.top && y <= barRect.bottom;
                    const inBox = boxRect && x >= boxRect.left && x <= boxRect.right && y >= boxRect.top && y <= boxRect.bottom;
                    return inBar || inBox;
                }

                function onDragStart(e) {
                    tracking = false;
                    dragging = false;
                    mode = null;
                    miniSubMode = null;
                    if (!e.touches || e.touches.length !== 1) return;
                    if (document.fullscreenElement) return;
                    if (isMiniButton(e.target)) return;

                    const box = getPlayerBox();
                    const t = e.touches[0];

                    if (document.body.classList.contains('mytube-mini-active')) {
                        if (hitMini(t.clientX, t.clientY)) {
                            if (dismissTimer) {
                                clearTimeout(dismissTimer);
                                dismissTimer = null;
                            }
                            const anchor = getCurrentMiniAnchor();
                            tracking = true;
                            mode = 'mini-drag';
                            startX = t.clientX;
                            startY = t.clientY;
                            startTime = Date.now();
                            startAnchorLeft = anchor.left;
                            startAnchorTop = anchor.top;
                        }
                        return;
                    }

                    if (!box || !isWatchUrl()) return;

                    const onHandle = e.target === dragHandle || (dragHandle.contains && dragHandle.contains(e.target));
                    if (!onHandle && isInteractivePlayerControl(e.target)) return;

                    const rect = box.getBoundingClientRect();
                    if (rect.height === 0) return;

                    if (onHandle || (t.clientY >= rect.top && t.clientY <= rect.bottom + 14)) {
                        tracking = true;
                        mode = 'minimize';
                        startY = t.clientY;
                        startX = t.clientX;
                        startTime = Date.now();
                        dragBoxHeight = rect.height;
                    }
                }

                function onDragMove(e) {
                    if (!tracking || !e.touches || e.touches.length !== 1) return;
                    const box = getPlayerBox();
                    if (!box) return;

                    const t = e.touches[0];
                    const dy = t.clientY - startY;
                    const dx = t.clientX - startX;

                    if (mode === 'mini-drag') {
                        if (!dragging && Math.hypot(dx, dy) > 8) {
                            dragging = true;
                            // Lock horizontal swipe to dismiss, vertical/diagonal to free repositioning
                            miniSubMode = (Math.abs(dx) > Math.abs(dy) * 1.4 && Math.abs(dy) < 28) ? 'dismiss' : 'move';
                        }
                        if (dragging) {
                            if (e.cancelable) e.preventDefault();
                            e.stopImmediatePropagation();
                            if (miniSubMode === 'dismiss') {
                                const opacity = Math.max(0.18, 1 - Math.abs(dx) / 180);
                                layoutMiniBar(startAnchorLeft, startAnchorTop, dx, opacity, false);
                            } else {
                                layoutMiniBar(startAnchorLeft + dx, startAnchorTop + dy, 0, 1, false);
                            }
                        }
                        return;
                    }

                    if (mode === 'minimize') {
                        if (box.classList.contains('mytube-mini-player')) return;
                        if (!dragging) {
                            if (dy > 10 && Math.abs(dy) > Math.abs(dx) * 1.05) {
                                dragging = true;
                                showSpacerFor(box, dragBoxHeight);
                                document.body.classList.add('mytube-dragging-active');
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
                            const scale = 1 - progress * 0.14;
                            box.style.setProperty('transition', 'none', 'important');
                            box.style.setProperty('transform', 'translate3d(' + (dx * 0.25 * progress) + 'px, ' + moveY + 'px, 0) scale(' + scale + ')', 'important');
                            box.style.setProperty('border-radius', (progress * 16) + 'px', 'important');
                            const det = getDetailsEl();
                            if (det) {
                                det.style.setProperty('transition', 'none');
                                det.style.setProperty('opacity', String(Math.max(0, 1 - progress * 1.4)));
                            }
                        }
                    }
                }

                function onDragEnd(e) {
                    if (!tracking) return;
                    const box = getPlayerBox();
                    const endTouch = e.changedTouches && e.changedTouches[0];
                    const dx = (endTouch ? endTouch.clientX : startX) - startX;
                    const dy = (endTouch ? endTouch.clientY : startY) - startY;
                    const velocity = dy / Math.max(1, Date.now() - startTime);

                    if (mode === 'mini-drag') {
                        if (!dragging || (Math.abs(dx) < 8 && Math.abs(dy) < 8)) {
                            // Simple tap -> expand to full player
                            setMiniPlayer(false);
                        } else if (miniSubMode === 'dismiss') {
                            suppressNextClick = true;
                            setTimeout(function() { suppressNextClick = false; }, 300);
                            if (Math.abs(dx) > 105) {
                                const outX = dx > 0 ? window.innerWidth : -window.innerWidth;
                                layoutMiniBar(startAnchorLeft, startAnchorTop, outX, 0, true);
                                dismissTimer = setTimeout(function() {
                                    dismissTimer = null;
                                    dismissMiniAndPause();
                                }, 220);
                            } else {
                                layoutMiniBar(startAnchorLeft, startAnchorTop, 0, 1, true);
                            }
                        } else {
                            // Move to bottom/top/corner with clean edge snap
                            suppressNextClick = true;
                            setTimeout(function() { suppressNextClick = false; }, 250);
                            const w = getMiniWidth();
                            const rawLeft = startAnchorLeft + dx;
                            const rawTop = startAnchorTop + dy;
                            const maxY = Math.max(MARGIN, window.innerHeight - MINI_H - MARGIN);
                            const midY = (MARGIN + maxY) / 2;
                            // Snap near top or bottom edges, keep exact horizontal spot clamped
                            const snappedTop = (rawTop > midY) ? maxY : Math.max(MARGIN, rawTop < 110 ? MARGIN : rawTop);
                            const snapped = clampMiniCoords(rawLeft, snappedTop, w);
                            miniLeft = snapped.left;
                            miniTop = snapped.top;
                            layoutMiniBar(miniLeft, miniTop, 0, 1, true);
                        }
                    } else if (mode === 'minimize' && box && dragging) {
                        suppressNextClick = true;
                        setTimeout(function() { suppressNextClick = false; }, 250);
                        document.body.classList.remove('mytube-dragging-active');
                        box.classList.remove('mytube-dragging');
                        clearInlinePosition(box);
                        hideSpacer();
                        resetDetailsOpacity();

                        if (dy > 95 || (dy > 35 && velocity > 0.4)) {
                            setMiniPlayer(true);
                        }
                    }

                    tracking = false;
                    dragging = false;
                    mode = null;
                    miniSubMode = null;
                }

                document.addEventListener('touchstart', onDragStart, { capture: true, passive: true });
                document.addEventListener('touchmove', onDragMove, { capture: true, passive: false });
                document.addEventListener('touchend', onDragEnd, true);
                document.addEventListener('touchcancel', onDragEnd, true);

                window.addEventListener('resize', function() {
                    if (document.body.classList.contains('mytube-mini-active')) {
                        const anchor = getCurrentMiniAnchor();
                        layoutMiniBar(anchor.left, anchor.top, 0, 1, false);
                    }
                });

                document.addEventListener('fullscreenchange', function() {
                    if (document.fullscreenElement && document.body.classList.contains('mytube-mini-active')) {
                        setMiniPlayer(false);
                    }
                });

                document.addEventListener('click', function(e) {
                    if (suppressNextClick) {
                        e.preventDefault();
                        e.stopPropagation();
                        suppressNextClick = false;
                        return;
                    }
                    if (isMiniButton(e.target) || e.target === dragHandle) return;
                    if (document.body.classList.contains('mytube-mini-active')) {
                        if (hitMini(e.clientX, e.clientY)) {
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
                window.myTubeInterval = setInterval(function() {
                    const isWatch = isWatchUrl() && !document.fullscreenElement;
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
                        if (!isWatchUrl()) {
                            setMiniPlayer(false);
                        } else {
                            syncMiniMeta();
                        }
                    }

                    reportNativePlayback();
                }, 300);

                try {
                    Object.defineProperty(document, 'hidden', { get: function() { return false; }, configurable: true });
                    Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; }, configurable: true });
                } catch (_) {}
                document.addEventListener('visibilitychange', function(e) {
                    e.stopImmediatePropagation();
                }, true);

                window.myTubeInjected = true;
            } catch (err) {
                window.myTubeInjected = false;
                console.error('[MyTube] inject failed:', err);
            }
        })();
    """.trimIndent()

    inner class MyTubeBridge {
        @JavascriptInterface
        fun setPlaybackState(isWatch: Boolean, isPlaying: Boolean) {
            runOnUiThread {
                if (isWatchPage != isWatch || isVideoPlaying != isPlaying) {
                    isWatchPage = isWatch
                    isVideoPlaying = isPlaying
                    updatePipParams()
                }
            }
        }

        @JavascriptInterface
        fun enterPiP() {
            runOnUiThread {
                enterPipIfSupported()
            }
        }
    }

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

        webView.addJavascriptInterface(MyTubeBridge(), "MyTubeNative")

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                view?.evaluateJavascript(myTubeScript, null)
                isWatchPage = url?.contains("/watch") == true
                updatePipParams()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                view?.evaluateJavascript(myTubeScript, null)
                isWatchPage = url?.contains("/watch") == true
                updatePipParams()
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                view?.evaluateJavascript(myTubeScript, null)
                isWatchPage = url?.contains("/watch") == true
                updatePipParams()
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

    private fun buildPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(isWatchPage && isVideoPlaying)
            builder.setSeamlessResizeEnabled(false)
        }
        return builder.build()
    }

    private fun updatePipParams() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                setPictureInPictureParams(buildPipParams())
            } catch (_: Exception) {
            }
        }
    }

    private fun enterPipIfSupported() {
        if (isInPictureInPictureMode || !::webView.isInitialized) return
        val onWatch = isWatchPage || (webView.url?.contains("/watch") == true)
        if (!onWatch) return
        try {
            enterPictureInPictureMode(buildPipParams())
        } catch (_: Exception) {
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!::webView.isInitialized) return
        if (isWatchPage && isVideoPlaying) {
            enterPipIfSupported()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (!::webView.isInitialized) return
        if (isInPictureInPictureMode) {
            webView.evaluateJavascript(
                "(function() { document.querySelectorAll('.mytube-mini-player, .mytube-dragging').forEach(function(el) { ['top','left','right','bottom','transition','transform','opacity','border-radius'].forEach(function(p) { el.style.removeProperty(p); }); el.classList.remove('mytube-mini-player', 'mytube-dragging'); }); const bar = document.getElementById('mytube-mini-bar'); if (bar) { ['transition','transform','opacity','left','top'].forEach(function(p) { bar.style.removeProperty(p); }); } const det = document.querySelector('ytm-single-column-watch-next-results-renderer, ytm-watch-next-results-renderer, ytm-item-section-renderer'); if (det) { det.style.removeProperty('opacity'); det.style.removeProperty('transition'); } const sp = document.getElementById('mytube-player-spacer'); if (sp && sp.parentNode) sp.parentNode.removeChild(sp); document.body?.classList.remove('mytube-mini-active', 'mytube-dragging-active'); document.querySelector('video')?.scrollIntoView({block: 'center'}); })();",
                null
            )
        } else if (customView == null) {
            setSystemBarsVisible(true)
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
