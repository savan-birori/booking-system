(() => {
  const services = [
    { name: 'Signature cut', duration: 45, price: 48, color: 'purple' },
    { name: 'Wash & blow dry', duration: 45, price: 38, color: 'green' },
    { name: 'Colour & gloss', duration: 90, price: 95, color: 'orange' },
    { name: 'Gel manicure', duration: 60, price: 52, color: 'blue' },
    { name: 'Brow shape', duration: 30, price: 28, color: 'rose' },
    { name: 'Skin reset facial', duration: 60, price: 72, color: 'purple' },
  ];
  const stylists = ['Mia Chen', 'Olivia Reed', 'Noah Blake', 'Sofia Patel'];
  const today = new Date();
  const dateKey = (d) => `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
  const plusDays = (n) => { const d = new Date(today); d.setDate(d.getDate()+n); return dateKey(d); };
  const seed = [
    ['Ava Williams','Signature cut','Mia Chen','09:00','confirmed'],['Olivia Parker','Colour & gloss','Olivia Reed','09:30','checked-in'],['Isabella Brown','Wash & blow dry','Mia Chen','10:00','confirmed'],['Sophia Davis','Gel manicure','Sofia Patel','10:30','confirmed'],['Emily Wilson','Signature cut','Noah Blake','11:00','confirmed'],['Mia Taylor','Brow shape','Olivia Reed','12:00','confirmed'],['Charlotte Martin','Skin reset facial','Sofia Patel','13:00','confirmed'],['Amelia Moore','Wash & blow dry','Mia Chen','14:00','confirmed']
  ].map((a,i)=>({id:`seed-${i}`,client:a[0],service:a[1],stylist:a[2],date:plusDays(0),time:a[3],status:a[4],notes:''}));
  let bookings;
  try { bookings = JSON.parse(localStorage.getItem('studio-one-bookings') || 'null') || seed; } catch { bookings = seed; }
  let calendarOffset = 0;
  const $ = (s,root=document) => root.querySelector(s);
  const esc = (s='') => String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const money = n => '$'+Number(n).toFixed(0);
  const initials = name => name.split(/\s+/).map(x=>x[0]).slice(0,2).join('').toUpperCase();
  const serviceFor = name => services.find(s=>s.name===name)||services[0];
  const save = () => localStorage.setItem('studio-one-bookings',JSON.stringify(bookings));
  const dayLabel = d => new Date(`${d}T12:00:00`).toLocaleDateString('en-US',{weekday:'short',month:'short',day:'numeric'});
  const friendlyDate = () => today.toLocaleDateString('en-US',{weekday:'long',month:'long',day:'numeric',year:'numeric'});
  const initialsBg = (i)=>['#efeaff','#e8f6ef','#fff0e5','#eaf2ff','#fff0f1'][i%5];
  const sortedBookings = () => [...bookings].sort((a,b)=>(a.date+a.time).localeCompare(b.date+b.time));
  const stats = () => {
    const day = bookings.filter(b=>b.date===dateKey(today)&&b.status!=='cancelled');
    const revenue = bookings.filter(b=>b.date===dateKey(today)&&b.status==='completed').reduce((n,b)=>n+serviceFor(b.service).price,0);
    return {day,revenue};
  };
  function appointmentRows(list, actions=false) {
    if(!list.length) return '<div class="empty-state">Nothing scheduled here yet.</div>';
    return list.map((b,i)=>`<div class="appointment-row"><span class="appt-time">${esc(b.time)}</span><span><span class="client-avatar" style="background:${initialsBg(i)}">${esc(initials(b.client))}</span><span class="client-name">${esc(b.client)}</span><div class="appt-detail">${esc(b.service)} · ${esc(b.stylist)}</div></span><span><span class="status ${esc(b.status)}">${b.status==='checked-in'?'Checked in':b.status[0].toUpperCase()+b.status.slice(1)}</span>${actions&&['confirmed','checked-in'].includes(b.status)?`<button class="table-action" data-action="${b.status==='confirmed'?'checkin':'checkout'}" data-id="${esc(b.id)}">${b.status==='confirmed'?'Check in':'Check out'}</button>`:''}</span></div>`).join('');
  }
  function calendarMarkup() {
    const monday = new Date(today); monday.setDate(today.getDate()-((today.getDay()+6)%7)+calendarOffset*7);
    const days = Array.from({length:5},(_,i)=>{const d=new Date(monday);d.setDate(monday.getDate()+i);return dateKey(d);});
    const hours=['09:00','10:00','11:00','12:00','13:00','14:00'];
    const head = days.map(d=>`<div class="cal-day ${d===dateKey(today)?'today':''}">${new Date(d+'T12:00:00').toLocaleDateString('en-US',{weekday:'short'})}<b>${new Date(d+'T12:00:00').getDate()}</b></div>`).join('');
    const rows = hours.map(h=>`<div class="time-label">${h.slice(0,5)}</div>${days.map(d=>{const b=bookings.find(x=>x.date===d&&x.time.slice(0,2)===h.slice(0,2)&&x.status!=='cancelled');return `<div class="cal-cell">${b?`<div class="booking-chip chip-${serviceFor(b.service).color}"><b>${esc(b.client)}</b>${esc(b.service)}<br>${esc(b.stylist.split(' ')[0])}</div>`:''}</div>`}).join('')}`).join('');
    return `<div class="calendar-toolbar"><div class="date-nav"><button data-week="-1">‹</button><b>${new Date(days[0]+'T12:00:00').toLocaleDateString('en-US',{month:'long'})} ${new Date(days[0]+'T12:00:00').getFullYear()}</b><button data-week="1">›</button></div><div class="segmented"><button class="selected">Week</button><button>Day</button></div></div><div class="calendar-grid"><div class="cal-day"></div>${head}${rows}</div>`;
  }
  function heading(kicker,title,description,action='') { return `<div class="page-heading"><div><p class="eyebrow">${kicker}</p><h1>${title}</h1><p>${description}</p></div><div class="heading-actions">${action}</div></div>`; }
  function dashboard() {
    const {day,revenue}=stats(), tomorrow=bookings.filter(b=>b.date===plusDays(1)&&b.status!=='cancelled').length;
    return `${heading(friendlyDate().toUpperCase(),'Good morning, Jamie <span style="font-size:20px">☀</span>','Here’s what’s happening at your salon today.',`<button class="button" data-export>↓ &nbsp;Export</button><button class="button button-primary" data-new-booking>＋ &nbsp;New appointment</button>`)}
    <section class="stats-grid"><article class="stat-card"><div class="stat-head">Today's appointments <span class="stat-icon purple">◷</span></div><div class="stat-number">${day.length}</div><div class="stat-foot"><span class="up">${tomorrow} tomorrow</span> · on the books</div></article><article class="stat-card"><div class="stat-head">Today's takings <span class="stat-icon green">＄</span></div><div class="stat-number">${money(revenue)}</div><div class="stat-foot"><span class="up">${day.filter(b=>b.status==='completed').length} paid</span> · updated live</div></article><article class="stat-card"><div class="stat-head">Clients this month <span class="stat-icon orange">♙</span></div><div class="stat-number">${new Set(bookings.filter(b=>b.status!=='cancelled').map(b=>b.client)).size+124}</div><div class="stat-foot"><span class="up">↑ 12%</span> vs. last month</div></article><article class="stat-card"><div class="stat-head">Your team <span class="stat-icon blue">♧</span></div><div class="stat-number">4 <span style="font:400 10px 'DM Sans';color:#93959d">stylists</span></div><div class="stat-foot"><span class="up">All available</span> · today</div></article></section>
    <section class="dashboard-grid"><article class="panel calendar-panel"><div class="panel-header"><div><h2 class="panel-title">Your calendar</h2><div class="panel-subtitle">See your team's week at a glance</div></div><a class="text-link" href="#calendar" data-page="calendar">Full calendar →</a></div>${calendarMarkup()}</article><article class="panel appointments-panel"><div class="panel-header"><div><h2 class="panel-title">Today's appointments</h2><div class="panel-subtitle">${day.length} bookings · ${friendlyDate()}</div></div><a class="text-link" href="#appointments" data-page="appointments">View all</a></div><div class="appointment-list">${appointmentRows(day.slice(0,6))}</div></article></section>
    <article class="panel list-panel"><div class="panel-header"><div><h2 class="panel-title">Next up</h2><div class="panel-subtitle">Your upcoming appointments</div></div><a class="text-link" href="#appointments" data-page="appointments">All appointments →</a></div><div class="appointment-list">${appointmentRows(sortedBookings().filter(b=>(b.date+b.time)>dateKey(today)+'12:00'&&b.status!=='cancelled').slice(0,3))}</div></article>`;
  }
  function appointmentPage() {
    const list=sortedBookings().filter(b=>b.status!=='cancelled');
    return `${heading('YOUR DAY, AT A GLANCE','Appointments','Manage bookings, greet clients, and check out visits.',`<button class="button button-primary" data-new-booking>＋ &nbsp;New appointment</button>`)}<article class="panel"><div class="panel-header"><div><h2 class="panel-title">All appointments</h2><div class="panel-subtitle">${list.length} bookings</div></div><div class="period">◷ &nbsp;<select id="appt-filter"><option value="all">All dates</option><option value="today">Today</option><option value="upcoming">Upcoming</option></select></div></div><div class="appointment-list" id="appt-list">${appointmentRows(list,true)}</div></article>`;
  }
  function clientsPage() {
    const names=[...new Set([...bookings.map(b=>b.client),'Grace Thompson','Lily Anderson','Zoe Garcia','Ella Robinson','Harper Lee','Mila Clark'])];
    return `${heading('YOUR COMMUNITY','Clients','Get to know the people who make your salon special.',`<button class="button button-primary" data-new-booking>＋ &nbsp;Book a client</button>`)}<article class="panel"><div class="panel-header"><div><h2 class="panel-title">Client directory</h2><div class="panel-subtitle">${names.length} clients</div></div><div class="period">⌕ &nbsp;<input id="client-search" placeholder="Search clients…" style="border:0;outline:0;width:110px;font:10px 'DM Sans'"></div></div><div class="table-wrap"><table><thead><tr><th>CLIENT</th><th>LAST VISIT</th><th>FAVOURITE SERVICE</th><th>VISITS</th><th>TOTAL SPENT</th><th></th></tr></thead><tbody id="clients-body">${names.map((n,i)=>{const bs=sortedBookings().filter(b=>b.client===n),last=bs.at(-1);return `<tr><td><span class="client-cell"><span class="client-avatar" style="background:${initialsBg(i)}">${esc(initials(n))}</span><b>${esc(n)}</b></span></td><td>${last?dayLabel(last.date):'—'}</td><td>${esc(bs[0]?.service||services[i%services.length].name)}</td><td>${Math.max(1,bs.length)}</td><td>${money(bs.reduce((s,b)=>s+serviceFor(b.service).price,0)||125)}</td><td><button class="table-action" data-client="${esc(n)}">Book</button></td></tr>`}).join('')}</tbody></table></div></article>`;
  }
  function servicesPage() { return `${heading('WHAT YOU OFFER','Services','Your menu of treatments, with pricing and timing.',`<button class="button button-primary" data-toast="Service editing is coming soon">＋ &nbsp;Add service</button>`)}<section class="service-grid">${services.map(s=>`<article class="service-card"><span class="stat-icon ${s.color}">✳</span><h3>${s.name}</h3><p>Hair & beauty</p><div class="service-meta"><span>◷ &nbsp;${s.duration} min</span><b>${money(s.price)}</b></div></article>`).join('')}</section>`; }
  function teamPage() { return `${heading('MEET THE TEAM','Your team','Your stylists, their schedules, and today’s availability.',`<button class="button button-primary" data-toast="Invite link copied">＋ &nbsp;Invite stylist</button>`)}<section class="team-grid">${stylists.map((n,i)=>`<article class="team-card"><div class="staff-badge">${esc(initials(n))}</div><h3>${n}</h3><p>${['Senior stylist','Colour specialist','Barber & stylist','Nail artist'][i]}</p><div class="service-meta"><span>${bookings.filter(b=>b.stylist===n&&b.date===dateKey(today)).length} appointments today</span><b class="up">Available</b></div></article>`).join('')}</section>`; }
  function reportsPage() { const total=bookings.filter(b=>b.status==='completed').reduce((n,b)=>n+serviceFor(b.service).price,0);return `${heading('YOUR BUSINESS, IN FOCUS','Reports','Understand your bookings and takings at a glance.',`<div class="period">▦ &nbsp;<select><option>This week</option><option>This month</option></select></div><button class="button" data-export>↓ &nbsp;Export CSV</button>`)}<section class="report-grid"><article class="report-card"><span>Appointments</span><b>${bookings.length}</b><small class="up">↑ 8.4% from last week</small></article><article class="report-card"><span>Revenue collected</span><b>${money(total)}</b><small class="up">↑ 12.2% from last week</small></article><article class="report-card"><span>Average booking</span><b>${money(bookings.length?Math.round(total/bookings.filter(b=>b.status==='completed').length||total):0)}</b><small>Across your services</small></article></section><article class="panel"><div class="panel-header"><div><h2 class="panel-title">Weekly performance</h2><div class="panel-subtitle">Bookings and revenue by day</div></div></div><div class="bar-chart">${['Mon','Tue','Wed','Thu','Fri','Sat','Sun'].map((d,i)=>{const h=[56,76,48,88,65,94,36][i];return `<div class="bar-group"><div class="bar-pair"><div class="bar" style="height:${h*.62}%"></div><div class="bar alt" style="height:${h}%"></div></div>${d}</div>`}).join('')}</div></article>`; }
  const pageMap={overview:['Overview',dashboard],calendar:['Calendar',()=>`${heading('PLAN THE WEEK','Calendar','A clear view of every stylist and every appointment.',`<button class="button button-primary" data-new-booking>＋ &nbsp;New appointment</button>`)}<article class="panel calendar-panel">${calendarMarkup()}</article>`],appointments:['Appointments',appointmentPage],clients:['Clients',clientsPage],services:['Services',servicesPage],team:['Team',teamPage],reports:['Reports',reportsPage]};
  function render() { const key=(location.hash.slice(1)||'overview');const [title,fn]=pageMap[key]||pageMap.overview;$('#crumb').textContent=title;document.querySelectorAll('[data-page]').forEach(a=>a.classList.toggle('active',a.dataset.page===key));$('#page-content').innerHTML=fn();$('#nav-count').textContent=bookings.filter(b=>b.status!=='cancelled').length; }
  function toast(message){const el=$('#toast');el.textContent=message;el.classList.add('show');setTimeout(()=>el.classList.remove('show'),2400);}
  const modal=$('#modal-backdrop');
  function openModal(client=''){const form=$('#booking-form');form.reset();form.elements.client.value=client;form.elements.date.value=dateKey(today);form.elements.service.innerHTML=services.map(s=>`<option>${esc(s.name)}</option>`).join('');form.elements.stylist.innerHTML=stylists.map(s=>`<option>${esc(s)}</option>`).join('');modal.classList.add('open');setTimeout(()=>form.elements.client.focus(),30);}
  document.addEventListener('click',e=>{
    const link=e.target.closest('[data-page]');if(link){e.preventDefault();location.hash=link.dataset.page;return;}
    if(e.target.closest('[data-new-booking]')){openModal();return;}
    if(e.target.closest('.close-modal')||e.target===modal){modal.classList.remove('open');return;}
    const week=e.target.closest('[data-week]');if(week){calendarOffset+=Number(week.dataset.week);render();return;}
    const act=e.target.closest('[data-action]');if(act){const b=bookings.find(x=>x.id===act.dataset.id);if(!b)return;if(act.dataset.action==='checkin'){b.status='checked-in';toast(`${b.client} checked in`);}else if(act.dataset.action==='checkout'){b.status='completed';toast(`Visit completed · ${money(serviceFor(b.service).price)} added to takings`);}else{b.status='cancelled';toast('Appointment cancelled');}save();render();return;}
    const client=e.target.closest('[data-client]');if(client){openModal(client.dataset.client);return;}
    const t=e.target.closest('[data-toast]');if(t){toast(t.dataset.toast);return;}
    if(e.target.closest('[data-export]')){const rows=[['Client','Service','Stylist','Date','Time','Status','Price'],...sortedBookings().map(b=>[b.client,b.service,b.stylist,b.date,b.time,b.status,serviceFor(b.service).price])];const csv=rows.map(r=>r.map(x=>`"${String(x).replaceAll('"','""')}"`).join(',')).join('\n');const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([csv],{type:'text/csv'}));a.download='studio-appointments.csv';a.click();URL.revokeObjectURL(a.href);toast('Your report is ready');return;}
  });
  document.addEventListener('change',e=>{if(e.target.id==='appt-filter'){const filter=e.target.value;const list=sortedBookings().filter(b=>b.status!=='cancelled'&&(filter==='all'||filter==='today'&&b.date===dateKey(today)||filter==='upcoming'&&b.date>=dateKey(today)));$('#appt-list').innerHTML=appointmentRows(list,true);}});
  document.addEventListener('input',e=>{if(e.target.id==='client-search'){const q=e.target.value.toLowerCase();$('#clients-body').querySelectorAll('tr').forEach(tr=>tr.hidden=!tr.textContent.toLowerCase().includes(q));}});
  $('#booking-form').addEventListener('submit',e=>{e.preventDefault();const f=new FormData(e.currentTarget);bookings.push({id:`b-${Date.now()}`,client:f.get('client').trim(),service:f.get('service'),stylist:f.get('stylist'),date:f.get('date'),time:f.get('time'),status:'confirmed',notes:f.get('notes')});save();modal.classList.remove('open');render();toast('Appointment added to the calendar');});
  window.addEventListener('hashchange',render);window.addEventListener('keydown',e=>{if(e.key==='Escape')modal.classList.remove('open');if(e.key==='n'&&!['INPUT','TEXTAREA'].includes(document.activeElement.tagName))openModal();});
  render();
})();
