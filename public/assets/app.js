const csrf = document.querySelector('meta[name="csrf-token"]')?.content || window.CSRF_TOKEN;
const base = window.APP_BASE || '';

function body(data) {
    const fd = new FormData();
    fd.append('_csrf', csrf);
    Object.entries(data).forEach(([key, value]) => fd.append(key, value));
    return fd;
}

async function post(url, data) {
    const res = await fetch(base + url, { method: 'POST', body: body(data), headers: { Accept: 'application/json' } });
    const json = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(json.error || 'Request failed');
    return json;
}

const videos = [...document.querySelectorAll('.video-card video')];
const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
        const video = entry.target;
        if (entry.isIntersecting) {
            video.play().catch(() => {});
            const card = video.closest('.video-card');
            if (!card.dataset.viewed) {
                card.dataset.viewed = '1';
                post('/api/videos/view', { video_id: card.dataset.videoId }).catch(() => {});
            }
        } else {
            video.pause();
        }
    });
}, { threshold: 0.72 });
videos.forEach((video) => observer.observe(video));

document.addEventListener('click', async (event) => {
    const card = event.target.closest('.video-card');
    if (event.target.matches('[data-theme-toggle]')) {
        const root = document.documentElement;
        const next = root.dataset.theme === 'dark' ? 'light' : 'dark';
        root.dataset.theme = next;
        event.target.textContent = next === 'dark' ? 'Light' : 'Dark';
    }
    if (event.target.tagName === 'VIDEO') {
        event.target.paused ? event.target.play() : event.target.pause();
    }
    if (!card) return;
    const id = card.dataset.videoId;
    if (event.target.closest('[data-like]')) {
        const btn = event.target.closest('[data-like]');
        const result = await post('/api/videos/like', { video_id: id });
        btn.classList.toggle('active', result.liked);
    }
    if (event.target.closest('[data-save]')) {
        const btn = event.target.closest('[data-save]');
        const result = await post('/api/videos/save', { video_id: id });
        btn.classList.toggle('active', result.saved);
    }
    if (event.target.closest('[data-share]')) {
        navigator.share ? navigator.share({ url: location.href }) : navigator.clipboard.writeText(location.href);
    }
    if (event.target.closest('[data-report]')) {
        const reason = prompt('Why are you reporting this video?');
        if (reason) await post('/api/videos/report', { video_id: id, reason });
    }
});

document.addEventListener('dblclick', async (event) => {
    const card = event.target.closest('.video-card');
    if (card) {
        const btn = card.querySelector('[data-like]');
        const result = await post('/api/videos/like', { video_id: card.dataset.videoId });
        btn.classList.toggle('active', result.liked);
    }
});

const feed = document.querySelector('[data-feed]');
let loading = false;
if (feed) {
    feed.addEventListener('scroll', async () => {
        if (loading || feed.scrollTop + feed.clientHeight < feed.scrollHeight - 600) return;
        loading = true;
        const offset = document.querySelectorAll('.video-card').length;
        const res = await fetch(`${base}/api/feed?mode=${feed.dataset.mode}&offset=${offset}`);
        const { videos = [] } = await res.json();
        videos.forEach((v) => {
            const el = document.createElement('article');
            el.className = 'video-card';
            el.dataset.videoId = v.id;
            el.innerHTML = `<video src="${base}/${v.video_path}" poster="${base}/${v.thumbnail_path || 'public/assets/placeholder.svg'}" playsinline loop preload="metadata"></video><div class="video-overlay"><a class="creator" href="${base}/u?username=${v.username}">@${v.username}</a><p>${v.caption || ''}</p></div><div class="video-actions"><button data-like>♥<span>${v.likes_count}</span></button><button data-comment>☰<span>${v.comments_count}</span></button><button data-save>★</button><button data-share>↗</button><button data-report>!</button></div>`;
            feed.appendChild(el);
            observer.observe(el.querySelector('video'));
        });
        loading = false;
    });
}

const liveSearch = document.querySelector('[data-live-search]');
const liveResults = document.querySelector('[data-live-results]');
let searchTimer;
if (liveSearch && liveResults) {
    liveSearch.addEventListener('input', () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(async () => {
            const q = liveSearch.value.trim();
            if (q.length < 2) { liveResults.innerHTML = ''; return; }
            const res = await fetch(`${base}/api/search?q=${encodeURIComponent(q)}`);
            const data = await res.json();
            liveResults.innerHTML = `<div class="row">${data.users.length} users · ${data.videos.length} videos · ${data.hashtags.length} tags</div>`;
        }, 220);
    });
}
