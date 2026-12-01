<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="csrf-token" content="<?= htmlspecialchars($csrf, ENT_QUOTES, 'UTF-8') ?>">
  <title>Studio — Salon desk</title>
  <link rel="preconnect" href="https://fonts.googleapis.com"><link href="https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;600;700&family=Manrope:wght@400;500;600;700;800&display=swap" rel="stylesheet">
  <link rel="stylesheet" href="<?= htmlspecialchars(url('/public/assets/salon.css'), ENT_QUOTES, 'UTF-8') ?>">
</head>
<body>
<div class="app-shell">
  <aside class="sidebar"><a class="brand" href="/"><span class="brand-icon">s</span><span>studio<span class="brand-dot">.</span><small> SALON DESK</small></span></a>
    <div class="salon-switch"><span class="salon-avatar">S</span><span><b>Studio One</b><small>Hair & beauty</small></span><span class="chevron">⌄</span></div>
    <div class="nav-label">WORKSPACE</div>
    <nav class="main-nav"><a class="nav-item active" href="#overview" data-page="overview"><span>▦</span> Overview</a><a class="nav-item" href="#calendar" data-page="calendar"><span>▣</span> Calendar</a><a class="nav-item" href="#appointments" data-page="appointments"><span>◷</span> Appointments <i id="nav-count">8</i></a><a class="nav-item" href="#clients" data-page="clients"><span>♙</span> Clients</a></nav>
    <div class="nav-label">MANAGE</div><nav class="main-nav"><a class="nav-item" href="#services" data-page="services"><span>✳</span> Services</a><a class="nav-item" href="#team" data-page="team"><span>♧</span> Team</a><a class="nav-item" href="#reports" data-page="reports"><span>⌁</span> Reports</a></nav>
    <div class="sidebar-bottom"><div class="help-box"><span class="help-icon">?</span><b>Need a hand?</b><small>We're here to help you.</small><a href="#help">Visit help centre ↗</a></div><button class="user-profile"><span class="user-avatar">JM</span><span><b>Jamie Morgan</b><small>Salon owner</small></span><span class="dots">•••</span></button></div>
  </aside>
  <main class="main-area"><header class="topbar"><div class="breadcrumb">Studio One <span>/</span> <b id="crumb">Overview</b></div><div class="top-actions"><button class="icon-button" aria-label="Search">⌕</button><button class="icon-button bell" aria-label="Notifications">♧<i></i></button><span class="top-avatar">JM</span></div></header>
    <div class="content" id="page-content"></div>
  </main>
</div>
<div class="toast" id="toast"></div>
<div class="modal-backdrop" id="modal-backdrop"><section class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-title"><div class="modal-head"><div><p class="eyebrow">NEW APPOINTMENT</p><h2 id="modal-title">Book a visit</h2></div><button class="close-modal" aria-label="Close">×</button></div><form id="booking-form"><label>Client name<input name="client" required placeholder="e.g. Alex Johnson"></label><div class="form-row"><label>Service<select name="service" required></select></label><label>Stylist<select name="stylist" required></select></label></div><div class="form-row"><label>Date<input type="date" name="date" required></label><label>Time<input type="time" name="time" value="10:00" required></label></div><label>Notes <span class="optional">Optional</span><textarea name="notes" rows="2" placeholder="Anything the stylist should know?"></textarea></label><div class="modal-actions"><button type="button" class="button button-quiet close-modal">Cancel</button><button class="button button-primary" type="submit">Create appointment</button></div></form></section></div>
<script src="<?= htmlspecialchars(url('/public/assets/salon.js'), ENT_QUOTES, 'UTF-8') ?>"></script>
</body></html>
