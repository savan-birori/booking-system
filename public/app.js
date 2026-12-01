const app = document.querySelector('.app-shell');
const userId = app.dataset.userId;
const username = app.dataset.username;
const messagesList = document.querySelector('#messages');
const emptyState = document.querySelector('#emptyState');
const form = document.querySelector('#messageForm');
const messageInput = document.querySelector('#messageInput');
const statusEl = document.querySelector('#connectionStatus');
const peopleList = document.querySelector('#peopleList');
const liveList = document.querySelector('#liveList');
const myStats = document.querySelector('#myStats');
const localVideo = document.querySelector('#localVideo');
const remoteVideo = document.querySelector('#remoteVideo');
const videoTitle = document.querySelector('#videoTitle');
const videoHint = document.querySelector('#videoHint');
const goLiveBtn = document.querySelector('#goLiveBtn');
const stopLiveBtn = document.querySelector('#stopLiveBtn');
const hangupBtn = document.querySelector('#hangupBtn');
const acceptCallBtn = document.querySelector('#acceptCallBtn');

const rtcConfig = { iceServers: [{ urls: 'stun:stun.l.google.com:19302' }] };
let lastMessageId = 0;
let eventSource = null;
let pollTimer = null;
let localStream = null;
let peer = null;
let activeCall = null;
let incomingCall = null;
let activeLive = null;
let liveHostPeers = {};
let currentLiveViewerId = null;
let seenIce = new Set();

function setStatus(text, live) {
    statusEl.lastChild.textContent = ` ${text}`;
    statusEl.classList.toggle('is-live', live);
}

async function api(url, options = {}) {
    const headers = {
        Accept: 'application/json',
        ...(options.headers || {})
    };

    if (options.body) {
        headers['Content-Type'] = 'application/json';
    }

    const response = await fetch(url, {
        ...options,
        headers
    });
    const payload = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new Error(payload.error || 'Request failed');
    }
    return payload;
}

function escapeHtml(value) {
    const div = document.createElement('div');
    div.textContent = value;
    return div.innerHTML;
}

function formatTime(isoDate) {
    return new Intl.DateTimeFormat([], { hour: '2-digit', minute: '2-digit' }).format(new Date(isoDate));
}

function appendMessages(messages) {
    if (!messages.length) return;

    const wasNearBottom = messagesList.scrollHeight - messagesList.scrollTop - messagesList.clientHeight < 80;

    for (const message of messages) {
        if (message.id <= lastMessageId) continue;

        const item = document.createElement('li');
        item.className = `message${message.user_id === userId ? ' is-mine' : ''}`;
        item.innerHTML = `
            <div class="message-meta">
                <strong>${escapeHtml(message.name)}</strong>
                <span>${formatTime(message.created_at)}</span>
            </div>
            <div class="message-bubble">${escapeHtml(message.message)}</div>
        `;
        messagesList.appendChild(item);
        lastMessageId = Math.max(lastMessageId, message.id);
    }

    emptyState.hidden = messagesList.children.length > 0;
    if (wasNearBottom) messagesList.scrollTop = messagesList.scrollHeight;
}

async function fetchMessages() {
    const payload = await api(`api/messages.php?after=${lastMessageId}`);
    appendMessages(payload.messages || []);
}

function startPolling() {
    clearInterval(pollTimer);
    setStatus('Polling', false);
    pollTimer = setInterval(() => fetchMessages().catch(() => setStatus('Offline', false)), 1600);
}

function startStream() {
    if (!window.EventSource) {
        startPolling();
        return;
    }

    eventSource = new EventSource(`api/stream.php?after=${lastMessageId}`);
    eventSource.addEventListener('open', () => setStatus('Live', true));
    eventSource.addEventListener('messages', (event) => appendMessages(JSON.parse(event.data).messages || []));
    eventSource.addEventListener('error', () => {
        if (eventSource) eventSource.close();
        startPolling();
    });
}

async function refreshSocial() {
    const [{ users }, { lives }] = await Promise.all([
        api('api/users.php'),
        api('api/live.php?action=list')
    ]);

    const me = users.find((user) => user.is_me);
    if (me) {
        myStats.innerHTML = `
            <span><strong>${me.following_count}</strong> following</span>
            <span><strong>${me.followers_count}</strong> followers</span>
        `;
    }

    peopleList.innerHTML = users
        .filter((user) => !user.is_me)
        .map((user) => `
            <article class="person">
                <div>
                    <strong>@${escapeHtml(user.username)}</strong>
                    <span>${user.followers_count} followers</span>
                </div>
                <div class="person-actions">
                    <button data-follow="${user.id}">${user.is_following ? 'Following' : 'Follow'}</button>
                    <button data-call="${user.id}">Call</button>
                </div>
            </article>
        `).join('') || '<p class="muted">No other users yet. Open another browser and log in with a different name.</p>';

    liveList.innerHTML = lives
        .filter((live) => live.host_id !== userId)
        .map((live) => `
            <article class="live-item">
                <div>
                    <strong>@${escapeHtml(live.host_name)}</strong>
                    <span>Live now</span>
                </div>
                <button data-watch="${live.id}">Watch</button>
            </article>
        `).join('') || '<p class="muted">Nobody is live yet.</p>';
}

async function getCamera() {
    if (!localStream) {
        localStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
        localVideo.srcObject = localStream;
    }
    return localStream;
}

function makePeer(onIce) {
    const pc = new RTCPeerConnection(rtcConfig);
    pc.onicecandidate = (event) => {
        if (event.candidate) onIce(event.candidate);
    };
    pc.ontrack = (event) => {
        remoteVideo.srcObject = event.streams[0];
    };
    return pc;
}

function addLocalTracks(pc) {
    localStream.getTracks().forEach((track) => pc.addTrack(track, localStream));
}

async function startCall(targetId) {
    await getCamera();
    seenIce.clear();
    const pendingIce = [];
    peer = makePeer((candidate) => {
        if (!activeCall) {
            pendingIce.push(candidate);
            return;
        }
        api('api/calls.php', {
            method: 'POST',
            body: JSON.stringify({ action: 'ice', call_id: activeCall.id, candidate })
        });
    });
    addLocalTracks(peer);
    const offer = await peer.createOffer();
    await peer.setLocalDescription(offer);
    const payload = await api('api/calls.php', {
        method: 'POST',
        body: JSON.stringify({ action: 'offer', to_id: targetId, offer })
    });
    activeCall = payload.call;
    pendingIce.forEach((candidate) => api('api/calls.php', {
        method: 'POST',
        body: JSON.stringify({ action: 'ice', call_id: activeCall.id, candidate })
    }));
    videoTitle.textContent = 'Calling...';
    videoHint.textContent = 'Waiting for the other user to accept.';
    hangupBtn.hidden = false;
}

async function acceptCall() {
    if (!incomingCall) return;

    await getCamera();
    activeCall = incomingCall;
    incomingCall = null;
    acceptCallBtn.hidden = true;
    seenIce.clear();
    peer = makePeer((candidate) => api('api/calls.php', {
        method: 'POST',
        body: JSON.stringify({ action: 'ice', call_id: activeCall.id, candidate })
    }));
    addLocalTracks(peer);
    await peer.setRemoteDescription(activeCall.offer);
    const answer = await peer.createAnswer();
    await peer.setLocalDescription(answer);
    await api('api/calls.php', {
        method: 'POST',
        body: JSON.stringify({ action: 'answer', call_id: activeCall.id, answer })
    });
    videoTitle.textContent = `In call with @${activeCall.from_name}`;
    videoHint.textContent = 'Connected.';
    hangupBtn.hidden = false;
}

async function pollCalls() {
    const { calls } = await api('api/calls.php?action=poll');
    const current = activeCall ? calls.find((call) => call.id === activeCall.id) : null;

    if (!activeCall) {
        incomingCall = calls.find((call) => call.to_id === userId && !call.answer);
        if (incomingCall) {
            videoTitle.textContent = `Call from @${incomingCall.from_name}`;
            videoHint.textContent = 'Accept the incoming video call.';
            acceptCallBtn.hidden = false;
        }
    }

    if (peer && current) {
        if (current.answer && !peer.currentRemoteDescription) {
            await peer.setRemoteDescription(current.answer);
            videoTitle.textContent = 'Video call';
            videoHint.textContent = 'Connected.';
        }

        const ice = current.from_id === userId ? current.callee_ice : current.caller_ice;
        for (const candidate of ice || []) {
            const key = candidate.candidate;
            if (!seenIce.has(key)) {
                seenIce.add(key);
                await peer.addIceCandidate(candidate);
            }
        }
    }
}

async function hangup() {
    if (activeCall) {
        await api('api/calls.php', { method: 'POST', body: JSON.stringify({ action: 'end', call_id: activeCall.id }) });
    }
    if (peer) peer.close();
    peer = null;
    activeCall = null;
    incomingCall = null;
    acceptCallBtn.hidden = true;
    hangupBtn.hidden = true;
    remoteVideo.srcObject = null;
    videoTitle.textContent = 'Ready';
    videoHint.textContent = 'Start a call from the People list or go live.';
}

async function goLive() {
    await getCamera();
    const { live } = await api('api/live.php', { method: 'POST', body: JSON.stringify({ action: 'start' }) });
    activeLive = live;
    liveHostPeers = {};
    goLiveBtn.hidden = true;
    stopLiveBtn.hidden = false;
    videoTitle.textContent = 'You are live';
    videoHint.textContent = 'Viewers can now join from the Live Now list.';
}

async function hostLiveTick() {
    if (!activeLive) return;

    const { live } = await api(`api/live.php?action=get&live_id=${activeLive.id}`);
    for (const viewer of Object.values(live.viewers || {})) {
        if (!liveHostPeers[viewer.viewer_id]) {
            const pc = makePeer((candidate) => api('api/live.php', {
                method: 'POST',
                body: JSON.stringify({ action: 'signal', live_id: activeLive.id, viewer_id: viewer.viewer_id, type: 'ice', value: candidate })
            }));
            addLocalTracks(pc);
            const offer = await pc.createOffer();
            await pc.setLocalDescription(offer);
            liveHostPeers[viewer.viewer_id] = { pc, ice: new Set() };
            await api('api/live.php', {
                method: 'POST',
                body: JSON.stringify({ action: 'signal', live_id: activeLive.id, viewer_id: viewer.viewer_id, type: 'offer', value: offer })
            });
        }

        const slot = liveHostPeers[viewer.viewer_id];
        if (viewer.answer && !slot.pc.currentRemoteDescription) {
            await slot.pc.setRemoteDescription(viewer.answer);
        }
        for (const candidate of viewer.viewer_ice || []) {
            if (!slot.ice.has(candidate.candidate)) {
                slot.ice.add(candidate.candidate);
                await slot.pc.addIceCandidate(candidate);
            }
        }
    }
}

async function watchLive(liveId) {
    const join = await api('api/live.php', { method: 'POST', body: JSON.stringify({ action: 'join', live_id: liveId }) });
    currentLiveViewerId = join.viewer.viewer_id;
    seenIce.clear();
    peer = makePeer((candidate) => api('api/live.php', {
        method: 'POST',
        body: JSON.stringify({ action: 'signal', live_id: liveId, type: 'ice', value: candidate })
    }));
    videoTitle.textContent = 'Watching live';
    videoHint.textContent = 'Connecting to the live stream...';
    hangupBtn.hidden = false;

    const timer = setInterval(async () => {
        const { live } = await api(`api/live.php?action=get&live_id=${liveId}`);
        const viewer = live.viewers?.[currentLiveViewerId];
        if (!viewer || !live.active) {
            clearInterval(timer);
            await hangup();
            return;
        }
        if (viewer.offer && !peer.currentRemoteDescription) {
            await peer.setRemoteDescription(viewer.offer);
            const answer = await peer.createAnswer();
            await peer.setLocalDescription(answer);
            await api('api/live.php', {
                method: 'POST',
                body: JSON.stringify({ action: 'signal', live_id: liveId, type: 'answer', value: answer })
            });
            videoHint.textContent = 'Live stream connected.';
        }
        for (const candidate of viewer.host_ice || []) {
            if (!seenIce.has(candidate.candidate)) {
                seenIce.add(candidate.candidate);
                await peer.addIceCandidate(candidate);
            }
        }
    }, 1200);
}

async function stopLive() {
    if (activeLive) {
        await api('api/live.php', { method: 'POST', body: JSON.stringify({ action: 'stop', live_id: activeLive.id }) });
    }
    Object.values(liveHostPeers).forEach(({ pc }) => pc.close());
    activeLive = null;
    liveHostPeers = {};
    goLiveBtn.hidden = false;
    stopLiveBtn.hidden = true;
    videoTitle.textContent = 'Ready';
    videoHint.textContent = 'Live ended.';
}

form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const message = messageInput.value.trim();
    if (!message) return;

    const button = form.querySelector('button');
    button.disabled = true;
    try {
        const payload = await api('api/messages.php', { method: 'POST', body: JSON.stringify({ message }) });
        appendMessages(payload.messages || []);
        messageInput.value = '';
        messageInput.focus();
    } catch (error) {
        setStatus('Offline', false);
        alert(error.message);
    } finally {
        button.disabled = false;
    }
});

peopleList.addEventListener('click', async (event) => {
    const followId = event.target.dataset.follow;
    const callId = event.target.dataset.call;

    if (followId) {
        await api('api/follow.php', { method: 'POST', body: JSON.stringify({ user_id: followId }) });
        await refreshSocial();
    }
    if (callId) {
        await startCall(callId).catch((error) => alert(error.message));
    }
});

liveList.addEventListener('click', (event) => {
    if (event.target.dataset.watch) {
        watchLive(event.target.dataset.watch).catch((error) => alert(error.message));
    }
});

acceptCallBtn.addEventListener('click', () => acceptCall().catch((error) => alert(error.message)));
hangupBtn.addEventListener('click', () => hangup().catch((error) => alert(error.message)));
goLiveBtn.addEventListener('click', () => goLive().catch((error) => alert(error.message)));
stopLiveBtn.addEventListener('click', () => stopLive().catch((error) => alert(error.message)));

fetchMessages().catch(() => setStatus('Offline', false)).finally(startStream);
refreshSocial().catch(console.error);
setInterval(() => refreshSocial().catch(console.error), 4000);
setInterval(() => pollCalls().catch(console.error), 1500);
setInterval(() => hostLiveTick().catch(console.error), 1200);
