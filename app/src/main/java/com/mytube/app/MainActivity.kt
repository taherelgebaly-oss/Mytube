let startY = 0;
let startX = 0;
let startTime = 0;
let draggingPlayer = false;

document.addEventListener('touchstart', (e) => {
    if (!location.pathname.startsWith('/watch')) return;
    if (window.scrollY > 0) return;
    const box = getPlayerBox();
    if (!box || box.classList.contains('mytube-mini-player')) return;

    const rect = box.getBoundingClientRect();
    const touch = e.touches[0];
    if (touch.clientY >= rect.top && touch.clientY <= rect.bottom + 15) {
        startY = touch.clientY;
        startX = touch.clientX;
        startTime = Date.now();
        draggingPlayer = false;
    } else {
        startY = 0;
    }
}, true);

document.addEventListener('touchmove', (e) => {
    if (!startY) return;
    const box = getPlayerBox();
    if (!box || box.classList.contains('mytube-mini-player')) return;

    const touch = e.touches[0];
    const dy = touch.clientY - startY;
    const dx = touch.clientX - startX;

    if (!draggingPlayer && dy > 18 && Math.abs(dy) > Math.abs(dx) * 1.2) {
        draggingPlayer = true;
    }

    if (draggingPlayer) {
        if (e.cancelable) e.preventDefault();
        const scale = Math.max(0.6, 1 - dy / 800);
        box.style.transition = 'none';
        box.style.transform = 'translateY(' + Math.max(0, dy) + 'px) scale(' + scale + ')';
    }
}, { capture: true, passive: false });

document.addEventListener('touchend', (e) => {
    if (!startY) return;
    const box = getPlayerBox();
    if (box && draggingPlayer) {
        const endY = e.changedTouches[0] ? e.changedTouches[0].clientY : startY;
        const dy = endY - startY;
        const velocity = dy / Math.max(1, Date.now() - startTime); // px لكل ms

        box.style.transition = 'transform 0.25s ease';
        box.style.transform = '';

        if (dy > 120 || (dy > 40 && velocity > 0.6)) {
            setMiniPlayer(true);
        }
    }
    startY = 0;
    draggingPlayer = false;
}, true);
