const root = document.querySelector('#root');
const expenseCategories = ['GROCERIES', 'BILLS', 'TRANSPORT', 'SHOPPING', 'FOOD', 'HEALTH', 'EDUCATION', 'ENTERTAINMENT', 'OTHER'];
const state = {
  token: localStorage.getItem('walletToken') || '', role: localStorage.getItem('walletRole') || 'CUSTOMER', adminOverview: null, authMode: 'login', wallets: [], transactions: [], notifications: [], summary: null,
  selected: '', busy: false, error: '', notice: '', paymentMethod: 'SIMULATED_SUCCESS', amount: '', fundingCategory: 'OTHER', transferCategory: 'OTHER',
  historyVisible: false, history: { items: [], limit: 10, offset: 0, total: 0, q: '', type: '', status: '', sortBy: 'createdAt', direction: 'DESC', loading: false }, receipt: null,
};

async function api(path, options = {}) {
  const headers = { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...(state.token ? { Authorization: `Bearer ${state.token}` } : {}), ...(options.headers || {}) };
  const response = await fetch(path, { ...options, headers });
  const text = await response.text();
  let data;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (!response.ok) throw new Error(data?.detail || data?.message || data?.error || `${response.status} ${response.statusText}`);
  return data;
}

function escapeHtml(value = '') {
  return String(value).replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
}
function toMinor(value) {
  const match = /^(\d+)(?:\.(\d{1,2}))?$/.exec(String(value).trim());
  const minor = match ? Number(match[1]) * 100 + Number((match[2] || '').padEnd(2, '0')) : NaN;
  return Number.isSafeInteger(minor) ? minor : null;
}
function formatKes(amountMinor) {
  return (Number(amountMinor || 0) / 100).toLocaleString('en-KE', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
function categorySelect(id, value) {
  return `<select id="${id}">${expenseCategories.map((category) => `<option value="${category}" ${value === category ? 'selected' : ''}>${category[0] + category.slice(1).toLowerCase()}</option>`).join('')}</select>`;
}

function message() {
  return `${state.error ? `<div class="message error page-message">${escapeHtml(state.error)}</div>` : ''}${state.notice ? `<div class="message success page-message">${escapeHtml(state.notice)}</div>` : ''}`;
}

function renderAuth() {
  const registering = state.authMode === 'register';
  root.innerHTML = `
    <main class="auth-shell">
      <section class="brand-panel"><div class="brand-mark">W</div><p class="eyebrow">YOUR MONEY, CLEARLY</p><h1>A calmer way to manage your wallet.</h1><p>Check your balance and try simulated deposits and withdrawals from one place.</p><div class="brand-foot">DIGITAL WALLET · KES</div></section>
      <section class="auth-panel"><div class="auth-card"><p class="eyebrow">DIGITAL WALLET</p><h2>${registering ? 'Create your account' : 'Welcome back'}</h2><p class="muted">${registering ? 'Your primary wallet is created after registration.' : 'Sign in to open your wallet.'}</p>
        <form id="auth-form">${registering ? `<div class="name-row"><label>First name<input name="firstName" required maxlength="80" /></label><label>Last name<input name="lastName" required maxlength="80" /></label></div>` : ''}
          <label>Email address<input name="email" required type="email" autocomplete="email" /></label>
          <label>Password<input name="password" required type="password" minlength="12" autocomplete="${registering ? 'new-password' : 'current-password'}" /><small>Use at least 12 characters.</small></label>
          ${message()}<button class="primary full" ${state.busy ? 'disabled' : ''}>${state.busy ? 'Please wait…' : registering ? 'Create account' : 'Sign in'}</button>
        </form><p class="switch-mode">${registering ? 'Already have an account?' : 'New here?'} <button id="switch-mode">${registering ? 'Sign in' : 'Create an account'}</button></p>
      </div></section>
    </main>`;
  root.querySelector('#switch-mode').addEventListener('click', () => { state.authMode = registering ? 'login' : 'register'; state.error = ''; state.notice = ''; renderAuth(); });
  root.querySelector('#auth-form').addEventListener('submit', submitAuth);
}

async function submitAuth(event) {
  event.preventDefault(); state.busy = true; state.error = ''; renderAuth();
  const form = new FormData(event.currentTarget);
  const payload = Object.fromEntries(form.entries());
  try {
    const action = state.authMode === 'register' ? 'register' : 'login';
    const result = await api(`/api/auth/${action}`, { method: 'POST', body: JSON.stringify(payload) });
    state.token = result.accessToken; localStorage.setItem('walletToken', state.token);
    state.role = result.role || 'CUSTOMER'; localStorage.setItem('walletRole', state.role);
    state.notice = action === 'register' ? 'Account created. Your wallet is ready.' : 'Welcome back.';
    await refresh();
  } catch (error) { state.error = error.message; }
  finally { state.busy = false; render(); }
}

async function refresh() {
  const [wallets, transactions, notifications, summary, adminOverview] = await Promise.all([
    api('/api/wallets'), api('/api/transactions?limit=20'), api('/api/notifications?limit=10'), api('/api/reports/summary'),
    state.role === 'ADMIN' ? api('/api/reports/admin/overview') : Promise.resolve(null),
  ]);
  state.wallets = wallets || []; state.transactions = transactions || []; state.notifications = notifications || []; state.summary = summary; state.adminOverview = adminOverview;
  if (!state.wallets.some((wallet) => wallet.id === state.selected)) state.selected = state.wallets[0]?.id || '';
}

function logout() {
  localStorage.removeItem('walletToken'); localStorage.removeItem('walletRole'); state.token = ''; state.role = 'CUSTOMER'; state.adminOverview = null; state.wallets = []; state.transactions = [];
  state.error = ''; state.notice = ''; renderAuth();
}

function historyPanel() {
  const h = state.history;
  const page = Math.floor(h.offset / h.limit) + 1;
  const pageCount = Math.max(1, Math.ceil(h.total / h.limit));
  return `<section class="history-card"><div class="section-heading"><div><p class="eyebrow">FULL RECORD</p><h2>Transaction history</h2></div><button class="quiet-button" id="hide-history">Hide</button></div>
    <form id="history-filters" class="history-filters"><label>Search<input name="q" maxlength="80" placeholder="Reference or description" value="${escapeHtml(h.q)}" /></label><label>Type<select name="type"><option value="">All types</option><option ${h.type === 'DEPOSIT' ? 'selected' : ''}>DEPOSIT</option><option ${h.type === 'WITHDRAWAL' ? 'selected' : ''}>WITHDRAWAL</option><option ${h.type === 'TRANSFER' ? 'selected' : ''}>TRANSFER</option></select></label><label>Status<select name="status"><option value="">All statuses</option>${['PENDING','PROCESSING','COMPLETED','FAILED','REVERSED'].map((status) => `<option ${h.status === status ? 'selected' : ''}>${status}</option>`).join('')}</select></label><label>Sort<select name="sort"><option value="createdAt:DESC" ${h.sortBy === 'createdAt' && h.direction === 'DESC' ? 'selected' : ''}>Newest first</option><option value="createdAt:ASC" ${h.sortBy === 'createdAt' && h.direction === 'ASC' ? 'selected' : ''}>Oldest first</option><option value="amountMinor:DESC" ${h.sortBy === 'amountMinor' && h.direction === 'DESC' ? 'selected' : ''}>Largest amount</option><option value="amountMinor:ASC" ${h.sortBy === 'amountMinor' && h.direction === 'ASC' ? 'selected' : ''}>Smallest amount</option></select></label><button class="primary" ${h.loading ? 'disabled' : ''}>Apply filters</button></form>
    ${h.loading ? '<div class="empty-activity">Loading transactions…</div>' : h.items.length === 0 ? '<div class="empty-activity">No transactions match those filters.</div>' : `<div class="table-wrap"><table><thead><tr><th>Reference</th><th>Type</th><th>Date</th><th>Status</th><th class="right">Amount</th><th></th></tr></thead><tbody>${h.items.map((tx, index) => `<tr><td><strong>${escapeHtml(tx.reference)}</strong><small>${escapeHtml(tx.description || '—')}</small></td><td>${escapeHtml(tx.type)}<small>${escapeHtml(tx.category || 'OTHER')}</small></td><td>${tx.createdAt ? new Date(tx.createdAt).toLocaleString() : '—'}</td><td><span class="status ${escapeHtml(String(tx.status).toLowerCase())}">${escapeHtml(tx.status)}</span></td><td class="right"><strong>${escapeHtml(tx.currency)} ${formatKes(tx.amountMinor)}</strong></td><td><button class="mark-read" data-receipt-index="${index}">Receipt</button></td></tr>`).join('')}</tbody></table></div>`}
    <div class="history-pagination"><span>${h.total === 0 ? '0 transactions' : `${h.offset + 1}–${Math.min(h.offset + h.limit, h.total)} of ${h.total}`}</span><div><button class="outline-button" id="history-prev" ${h.offset <= 0 || h.loading ? 'disabled' : ''}>Previous</button><span>Page ${page} of ${pageCount}</span><button class="outline-button" id="history-next" ${h.offset + h.limit >= h.total || h.loading ? 'disabled' : ''}>Next</button></div></div>
    ${state.receipt ? `<dialog id="receipt-dialog" class="receipt-dialog"><div class="receipt-head"><span class="brand-mark small">W</span><button id="close-receipt" class="quiet-button">Close</button></div><p class="eyebrow">TRANSACTION RECEIPT</p><h2>${escapeHtml(state.receipt.reference)}</h2><div class="receipt-amount">KES ${formatKes(state.receipt.amountMinor)}</div><dl><dt>Type</dt><dd>${escapeHtml(state.receipt.type)}</dd><dt>Category</dt><dd>${escapeHtml(state.receipt.category || 'OTHER')}</dd><dt>Status</dt><dd>${escapeHtml(state.receipt.status)}</dd><dt>Date</dt><dd>${state.receipt.createdAt ? new Date(state.receipt.createdAt).toLocaleString() : '—'}</dd><dt>Source wallet</dt><dd>${escapeHtml(state.receipt.sourceWalletId || 'External')}</dd><dt>Recipient wallet</dt><dd>${escapeHtml(state.receipt.recipientWalletId || 'External')}</dd><dt>Description</dt><dd>${escapeHtml(state.receipt.description || '—')}</dd></dl></dialog>` : ''}
  </section>`;
}

async function loadHistory() {
  const h = state.history;
  h.loading = true; state.error = ''; render();
  try {
    const params = new URLSearchParams({ limit: String(h.limit), offset: String(h.offset), sortBy: h.sortBy, direction: h.direction });
    if (h.q) params.set('q', h.q); if (h.type) params.set('type', h.type); if (h.status) params.set('status', h.status);
    const result = await api(`/api/transactions/search?${params}`);
    h.items = result.items || []; h.total = result.totalElements || 0;
  } catch (error) { state.error = error.message; }
  finally { h.loading = false; render(); }
}

function render() {
  if (!state.token) return renderAuth();
  if (state.role === 'ADMIN') return renderAdminDashboard();
  const wallet = state.wallets.find((item) => item.id === state.selected);
  const balance = Number(wallet?.balanceMinor || 0) / 100;
  const monthlyStats = state.summary?.monthlyStats || [];
  const categoryStats = state.summary?.categoryStats || [];
  const maxMonthTotal = Math.max(1, ...monthlyStats.map((item) => Number(item.receivedMinor || 0) + Number(item.sentMinor || 0)));
  const maxCategoryTotal = Math.max(1, ...categoryStats.map((item) => Number(item.amountMinor || 0)));
  root.innerHTML = `
    <main class="dashboard"><header class="topbar"><a class="wordmark" href="#top"><span class="brand-mark small">W</span><span>pocket<span class="wordmark-light">wise</span></span></a><div class="top-actions"><span class="secure-label"><i></i> Secure session</span><button class="quiet-button" id="logout">Sign out</button></div></header>
      <section class="welcome-row" id="top"><div><p class="eyebrow">YOUR WALLET</p><h1>Good day.</h1><p class="muted">Here’s what’s happening with your money.</p></div><button class="outline-button" id="refresh">↻ &nbsp;Refresh</button></section>
      ${message()}
      <section class="kpi-grid"><article class="kpi-card"><span>Total received</span><strong>KES ${formatKes(state.summary?.totalReceivedMinor)}</strong></article><article class="kpi-card"><span>Total sent</span><strong>KES ${formatKes(state.summary?.totalSentMinor)}</strong></article><article class="kpi-card"><span>This month’s volume</span><strong>KES ${formatKes(state.summary?.currentMonthVolumeMinor)}</strong></article><article class="kpi-card"><span>Transactions this month</span><strong>${Number(state.summary?.currentMonthTransactionCount || 0).toLocaleString()}</strong></article></section>
      <section class="report-chart"><div class="section-heading"><div><p class="eyebrow">LAST SIX MONTHS</p><h2>Money movement</h2></div><div class="chart-legend"><span><i class="received-key"></i>Received</span><span><i class="sent-key"></i>Sent</span></div></div><div class="chart-bars">${monthlyStats.map((month) => { const received = Number(month.receivedMinor || 0), sent = Number(month.sentMinor || 0); return `<div class="month-column" title="${escapeHtml(month.month)}: received KES ${formatKes(received)}, sent KES ${formatKes(sent)}"><div class="bar-pair"><span class="chart-bar received-bar" style="height:${Math.max(4, Math.round(received / maxMonthTotal * 100))}%"></span><span class="chart-bar sent-bar" style="height:${Math.max(4, Math.round(sent / maxMonthTotal * 100))}%"></span></div><small>${escapeHtml(month.month)}</small></div>`; }).join('')}</div></section>
      <section class="category-chart"><div class="section-heading"><div><p class="eyebrow">THIS MONTH</p><h2>Spending by category</h2></div><span class="activity-count">Completed outgoing</span></div>${categoryStats.length === 0 ? '<div class="empty-activity">Completed withdrawals and transfers will appear here.</div>' : `<div class="category-bars">${categoryStats.map((item, index) => `<div class="category-row"><div class="category-label"><span>${escapeHtml(item.category[0] + item.category.slice(1).toLowerCase())}</span><strong>KES ${formatKes(item.amountMinor)}</strong></div><div class="category-track"><span class="category-fill category-color-${index % 6}" style="width:${Math.max(2, Math.round(Number(item.amountMinor || 0) / maxCategoryTotal * 100))}%"></span></div><small>${Number(item.transactionCount || 0)} transaction${Number(item.transactionCount || 0) === 1 ? '' : 's'}</small></div>`).join('')}</div>`}</section>
      ${state.wallets.length === 0 ? `<section class="empty-card"><div class="empty-icon">＋</div><h2>No wallet found</h2><p>Create a wallet to start using deposits and withdrawals.</p><button class="primary" id="create-wallet" ${state.busy ? 'disabled' : ''}>Create wallet</button></section>` : `
        <section class="overview-grid"><article class="balance-card"><div class="balance-top"><span>Available balance</span><span class="currency-chip">KES</span></div><div class="balance-amount">${balance.toLocaleString('en-KE', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</div><div class="wallet-select-wrap"><label for="wallet-select">Wallet</label><select id="wallet-select">${state.wallets.map((item) => `<option value="${escapeHtml(item.id)}" ${item.id === state.selected ? 'selected' : ''}>${escapeHtml(item.walletNumber || `Wallet ${item.id.slice(0, 8)}`)} · ${escapeHtml(item.currency || 'KES')}</option>`).join('')}</select></div><div class="wallet-share"><span>Wallet ID</span><code>${escapeHtml(state.selected)}</code><button id="copy-wallet" type="button">Copy</button></div><div class="card-orbit orbit-one"></div><div class="card-orbit orbit-two"></div></article>
          <article class="funding-card"><div class="section-heading"><div><p class="eyebrow">MOVE MONEY</p><h2>Deposit or withdraw</h2></div><span class="lock">⌑</span></div><label>Amount <span class="field-hint">KES</span><div class="amount-input"><span>KES</span><input id="amount" aria-label="Amount in Kenyan shillings" type="number" min="1" step="0.01" placeholder="0.00" value="${escapeHtml(state.amount)}" /></div></label><label>Withdrawal category${categorySelect('funding-category', state.fundingCategory)}</label><label>Simulation result<select id="payment-method"><option value="SIMULATED_SUCCESS" ${state.paymentMethod === 'SIMULATED_SUCCESS' ? 'selected' : ''}>Simulate success</option><option value="SIMULATED_DECLINE" ${state.paymentMethod === 'SIMULATED_DECLINE' ? 'selected' : ''}>Simulate decline</option></select></label><div class="button-row"><button class="primary" id="deposit" ${state.busy ? 'disabled' : ''}>↓ &nbsp;Deposit</button><button class="outline-button" id="withdraw" ${state.busy ? 'disabled' : ''}>↑ &nbsp;Withdraw</button></div><p class="fine-print">Deposits are recorded as income. Withdrawals use the selected category.</p><p class="fine-print">Simulation only. No real bank or mobile money is connected.</p></article></section>
        <section class="transfer-card"><div class="section-heading"><div><p class="eyebrow">SEND MONEY</p><h2>Transfer to a wallet</h2></div><span class="lock">↗</span></div><form id="transfer-form" class="transfer-form"><label>Recipient wallet ID<input id="recipient-wallet" required placeholder="Paste the recipient wallet ID" autocomplete="off" /></label><div class="transfer-fields"><label>Amount <span class="field-hint">KES</span><div class="amount-input"><span>KES</span><input id="transfer-amount" required type="number" min="0.01" step="0.01" placeholder="0.00" /></div></label><label>Category${categorySelect('transfer-category', state.transferCategory)}</label></div><label>Description <span class="field-hint">Optional</span><input id="transfer-description" maxlength="255" placeholder="What is this transfer for?" /></label><button class="primary" ${state.busy ? 'disabled' : ''}>Review and send transfer</button><p class="fine-print">You’ll be asked to confirm the recipient, amount, and wallet before sending.</p></form></section>
        <section class="notifications-card"><div class="section-heading"><div><p class="eyebrow">UPDATES</p><h2>Notifications</h2></div><span class="activity-count">${state.notifications.filter((item) => !item.read).length} unread</span></div>${state.notifications.length === 0 ? '<div class="empty-activity">Transaction updates will appear here.</div>' : `<div class="notification-list">${state.notifications.map((item) => `<article class="notification-row ${item.read ? '' : 'unread'}"><span class="notification-dot"></span><div class="notification-copy"><strong>${escapeHtml(item.title)}</strong><p>${escapeHtml(item.body)}</p><small>${item.createdAt ? new Date(item.createdAt).toLocaleString() : ''}${item.transactionReference ? ` · ${escapeHtml(item.transactionReference)}` : ''}</small></div>${item.read ? '' : `<button class="mark-read" data-notification-id="${escapeHtml(item.id)}">Mark read</button>`}</article>`).join('')}</div>`}</section>
        ${state.historyVisible ? historyPanel() : ''}
        <section class="activity-card"><div class="section-heading"><div><p class="eyebrow">YOUR ACCOUNT</p><h2>Recent activity</h2></div><div class="activity-tools"><span class="activity-count">${state.transactions.length} recent</span><button class="mark-read" id="view-history">${state.historyVisible ? 'Hide full history' : 'View full history'}</button></div></div>${state.transactions.length === 0 ? '<div class="empty-activity">Your transactions will appear here.</div>' : `<div class="table-wrap"><table><thead><tr><th>Transaction</th><th>Type</th><th>Date</th><th>Status</th><th class="right">Amount</th></tr></thead><tbody>${state.transactions.map((tx) => `<tr><td><strong>${escapeHtml(tx.reference)}</strong><small>${escapeHtml(tx.description || 'Wallet transaction')}</small></td><td>${escapeHtml(tx.type)}</td><td>${tx.createdAt ? new Date(tx.createdAt).toLocaleString() : '—'}</td><td><span class="status ${escapeHtml(String(tx.status).toLowerCase())}">${escapeHtml(tx.status)}</span></td><td class="right"><strong>${escapeHtml(tx.currency)} ${formatKes(tx.amountMinor)}</strong></td></tr>`).join('')}</tbody></table></div>`}</section>`}
      <footer class="footer">Digital Wallet <span>·</span> Simulated payment environment</footer></main>`;

  root.querySelector('#logout').addEventListener('click', logout);
  root.querySelector('#refresh').addEventListener('click', runRefresh);
  root.querySelector('#copy-wallet')?.addEventListener('click', async () => {
    try { await navigator.clipboard.writeText(state.selected); state.notice = 'Wallet ID copied. Share it with the recipient.'; render(); }
    catch { state.notice = `Wallet ID: ${state.selected}`; render(); }
  });
  const walletSelect = root.querySelector('#wallet-select');
  if (walletSelect) walletSelect.addEventListener('change', (event) => { state.selected = event.target.value; render(); });
  const amountInput = root.querySelector('#amount');
  if (amountInput) amountInput.addEventListener('input', (event) => { state.amount = event.target.value; });
  const method = root.querySelector('#payment-method');
  if (method) method.addEventListener('change', (event) => { state.paymentMethod = event.target.value; });
  root.querySelector('#funding-category')?.addEventListener('change', (event) => { state.fundingCategory = event.target.value; });
  root.querySelector('#transfer-category')?.addEventListener('change', (event) => { state.transferCategory = event.target.value; });
  root.querySelector('#deposit')?.addEventListener('click', () => funding('deposit'));
  root.querySelector('#withdraw')?.addEventListener('click', () => funding('withdraw'));
  root.querySelector('#create-wallet')?.addEventListener('click', createWallet);
  root.querySelector('#transfer-form')?.addEventListener('submit', submitTransfer);
  root.querySelectorAll('[data-notification-id]').forEach((button) => button.addEventListener('click', () => markRead(button.dataset.notificationId)));
  root.querySelector('#view-history')?.addEventListener('click', () => {
    state.historyVisible = !state.historyVisible; render(); if (state.historyVisible && state.history.items.length === 0) loadHistory();
  });
  root.querySelector('#hide-history')?.addEventListener('click', () => { state.historyVisible = false; state.receipt = null; render(); });
  root.querySelector('#history-filters')?.addEventListener('submit', (event) => {
    event.preventDefault(); const form = new FormData(event.currentTarget); const [sortBy, direction] = String(form.get('sort')).split(':');
    Object.assign(state.history, { q: String(form.get('q') || '').trim(), type: String(form.get('type') || ''), status: String(form.get('status') || ''), sortBy, direction, offset: 0 });
    loadHistory();
  });
  root.querySelector('#history-prev')?.addEventListener('click', () => { state.history.offset = Math.max(0, state.history.offset - state.history.limit); loadHistory(); });
  root.querySelector('#history-next')?.addEventListener('click', () => { if (state.history.offset + state.history.limit < state.history.total) { state.history.offset += state.history.limit; loadHistory(); } });
  root.querySelectorAll('[data-receipt-index]').forEach((button) => button.addEventListener('click', () => {
    state.receipt = state.history.items[Number(button.dataset.receiptIndex)]; render(); root.querySelector('#receipt-dialog')?.showModal();
  }));
  root.querySelector('#close-receipt')?.addEventListener('click', () => { state.receipt = null; render(); });
  root.querySelector('#receipt-dialog')?.addEventListener('close', () => { if (state.receipt) { state.receipt = null; render(); } });
}

function renderAdminDashboard() {
  const overview = state.adminOverview;
  const days = overview?.last30Days || [];
  const maxDaily = Math.max(1, ...days.map((day) => Number(day.completedVolumeMinor || 0)));
  const metrics = [
    ['All transactions', overview?.totalTransactions], ['Completed', overview?.completedTransactions],
    ['Open', overview?.openTransactions], ['Failed or reversed', overview?.unsuccessfulTransactions],
    ['Completed volume', `KES ${formatKes(overview?.completedVolumeMinor)}`],
  ];
  root.innerHTML = `<main class="dashboard"><header class="topbar"><a class="wordmark" href="#top"><span class="brand-mark small">W</span><span>pocket<span class="wordmark-light">wise</span></span></a><div class="top-actions"><span class="secure-label"><i></i> Administrator</span><button class="quiet-button" id="logout">Sign out</button></div></header><section class="welcome-row" id="top"><div><p class="eyebrow">PLATFORM REPORTS</p><h1>Admin overview</h1><p class="muted">Transaction operations across the wallet platform.</p></div><button class="outline-button" id="refresh">↻ &nbsp;Refresh</button></section>${message()}<section class="admin-metrics">${metrics.map(([label, value]) => `<article class="kpi-card"><span>${label}</span><strong>${typeof value === 'number' ? value.toLocaleString() : value || 'KES 0.00'}</strong></article>`).join('')}</section><section class="admin-panels"><article class="admin-report-card"><div class="section-heading"><div><p class="eyebrow">COMPLETED TRANSACTIONS</p><h2>By type</h2></div></div>${(overview?.byType || []).length === 0 ? '<div class="empty-activity">No completed transactions yet.</div>' : `<div class="table-wrap"><table><thead><tr><th>Type</th><th>Count</th><th class="right">Volume</th></tr></thead><tbody>${overview.byType.map((item) => `<tr><td>${escapeHtml(item.type)}</td><td>${Number(item.transactionCount).toLocaleString()}</td><td class="right">KES ${formatKes(item.completedVolumeMinor)}</td></tr>`).join('')}</tbody></table></div>`}</article><article class="admin-report-card"><div class="section-heading"><div><p class="eyebrow">DAILY COMPLETED VOLUME</p><h2>Last 30 days</h2></div></div>${days.length === 0 ? '<div class="empty-activity">No completed activity in this period.</div>' : `<div class="admin-day-chart">${days.map((day) => `<div class="admin-day-column" title="${escapeHtml(day.day)} · ${Number(day.completedCount).toLocaleString()} transactions · KES ${formatKes(day.completedVolumeMinor)}"><span style="height:${Math.max(3, Math.round(Number(day.completedVolumeMinor || 0) / maxDaily * 100))}%"></span></div>`).join('')}</div><div class="admin-day-labels"><small>${escapeHtml(days[0].day)}</small><small>${escapeHtml(days[days.length - 1].day)}</small></div>`}</article></section><section class="activity-card"><div class="section-heading"><div><p class="eyebrow">PLATFORM ACTIVITY</p><h2>Recent transactions</h2></div></div>${(overview?.recentTransactions || []).length === 0 ? '<div class="empty-activity">Transactions will appear here.</div>' : `<div class="table-wrap"><table><thead><tr><th>Reference</th><th>Type</th><th>Category</th><th>Date</th><th>Status</th><th class="right">Amount</th></tr></thead><tbody>${overview.recentTransactions.map((tx) => `<tr><td><strong>${escapeHtml(tx.reference)}</strong></td><td>${escapeHtml(tx.type)}</td><td>${escapeHtml(tx.category)}</td><td>${tx.createdAt ? new Date(tx.createdAt).toLocaleString() : '—'}</td><td><span class="status ${escapeHtml(String(tx.status).toLowerCase())}">${escapeHtml(tx.status)}</span></td><td class="right"><strong>${escapeHtml(tx.currency)} ${formatKes(tx.amountMinor)}</strong></td></tr>`).join('')}</tbody></table></div>`}</section><footer class="footer">Digital Wallet <span>·</span> Administrator reporting</footer></main>`;
  root.querySelector('#logout').addEventListener('click', logout);
  root.querySelector('#refresh').addEventListener('click', runRefresh);
}

async function runRefresh() {
  state.error = ''; state.notice = ''; state.busy = true; render();
  try { await refresh(); } catch (error) { state.error = error.message; }
  finally { state.busy = false; render(); }
}

async function createWallet() {
  state.busy = true; state.error = ''; render();
  try { await api('/api/wallets', { method: 'POST' }); await refresh(); state.notice = 'Wallet created.'; }
  catch (error) { state.error = error.message; }
  finally { state.busy = false; render(); }
}

async function funding(direction) {
  const amountMinor = toMinor(state.amount);
  if (!state.selected || amountMinor === null || amountMinor <= 0) { state.error = 'Choose a wallet and enter an amount with up to two decimal places.'; render(); return; }
  state.busy = true; state.error = ''; state.notice = ''; render();
  try {
    const result = await api(`/api/payments/${direction}`, {
      method: 'POST', headers: { 'Idempotency-Key': crypto.randomUUID() },
      body: JSON.stringify({ walletId: state.selected, amountMinor, paymentMethod: state.paymentMethod, category: state.fundingCategory }),
    });
    state.amount = '';
    state.notice = `${direction === 'deposit' ? 'Deposit' : 'Withdrawal'} ${String(result.transaction?.status || 'submitted').toLowerCase()}.`;
    await refresh();
  } catch (error) { state.error = error.message; }
  finally { state.busy = false; render(); }
}

async function submitTransfer(event) {
  event.preventDefault();
  const recipientWalletId = root.querySelector('#recipient-wallet').value.trim();
  const amountMinor = toMinor(root.querySelector('#transfer-amount').value);
  const description = root.querySelector('#transfer-description').value.trim();
  const category = root.querySelector('#transfer-category').value;
  if (!state.selected || !recipientWalletId || amountMinor === null || amountMinor <= 0) {
    state.error = 'Choose your wallet, enter a recipient wallet ID, and enter an amount with up to two decimal places.'; render(); return;
  }
  if (recipientWalletId === state.selected) { state.error = 'Choose a different recipient wallet.'; render(); return; }
  const source = state.wallets.find((wallet) => wallet.id === state.selected);
  const sourceName = source?.walletNumber || `Wallet ${state.selected.slice(0, 8)}`;
  const amountText = (amountMinor / 100).toLocaleString('en-KE', { style: 'currency', currency: 'KES' });
  if (!window.confirm(`Send ${amountText} from ${sourceName} to wallet ${recipientWalletId}?`)) return;

  state.busy = true; state.error = ''; state.notice = ''; render();
  try {
    const result = await api('/api/transactions/transfer', {
      method: 'POST', headers: { 'Idempotency-Key': crypto.randomUUID() },
      body: JSON.stringify({ sourceWalletId: state.selected, recipientWalletId, amountMinor, category, ...(description ? { description } : {}) }),
    });
    state.notice = `Transfer ${String(result.status || 'submitted').toLowerCase()} · ${result.reference}`;
    await refresh();
  } catch (error) { state.error = error.message; }
  finally { state.busy = false; render(); }
}

async function markRead(id) {
  try { await api(`/api/notifications/${encodeURIComponent(id)}/read`, { method: 'PATCH' }); await runRefresh(); }
  catch (error) { state.error = error.message; render(); }
}

if (state.token) refresh().then(render).catch((error) => { state.error = error.message; if (error.message.includes('401')) logout(); else render(); });
else renderAuth();
