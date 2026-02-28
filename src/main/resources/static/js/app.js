/* ═══════════════════════════════════════════════════════════════════════════
   PixelForge Nexus — Single-Page Application
   Vanilla JS, no frameworks, talks to Spring Boot REST API via JWT
   ═══════════════════════════════════════════════════════════════════════════ */

// ── State ──────────────────────────────────────────────────────────────────
const State = {
  token: sessionStorage.getItem('pfn_token'),   // sessionStorage = cleared on tab close
  user:  JSON.parse(sessionStorage.getItem('pfn_user') || 'null'),
  view:  'dashboard',

  save(token, user) {
    this.token = token; this.user = user;
    sessionStorage.setItem('pfn_token', token);
    sessionStorage.setItem('pfn_user', JSON.stringify(user));
  },
  clear() {
    this.token = null; this.user = null;
    sessionStorage.removeItem('pfn_token');
    sessionStorage.removeItem('pfn_user');
  }
};

// ── API helper ─────────────────────────────────────────────────────────────
async function api(method, path, body = null, isMultipart = false) {
  const headers = { Authorization: `Bearer ${State.token}` };
  const opts = { method, headers };

  if (body && !isMultipart) {
    headers['Content-Type'] = 'application/json';
    opts.body = JSON.stringify(body);
  } else if (body && isMultipart) {
    opts.body = body; // FormData
  }

  const res = await fetch('/api/v1' + path, opts);

  if (res.status === 401) { logout(); throw new Error('Session expired'); }

  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.message || `HTTP ${res.status}`);
  return data.data !== undefined ? data.data : data;
}

// ── Toast ──────────────────────────────────────────────────────────────────
function toast(msg, type = 'success', duration = 4000) {
  const box = document.getElementById('toast-container');
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.textContent = msg;
  box.appendChild(el);
  setTimeout(() => el.remove(), duration);
}

// ── Icons ──────────────────────────────────────────────────────────────────
const Icons = {
  home:     `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 9l9-7 9 7v11a2 2 0 01-2 2H5a2 2 0 01-2-2z"/><polyline points="9,22 9,12 15,12 15,22"/></svg>`,
  folder:   `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 19a2 2 0 01-2 2H4a2 2 0 01-2-2V5a2 2 0 012-2h5l2 3h9a2 2 0 012 2z"/></svg>`,
  users:    `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 00-3-3.87"/><path d="M16 3.13a4 4 0 010 7.75"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 00.33 1.82l.06.06a2 2 0 010 2.83 2 2 0 01-2.83 0l-.06-.06a1.65 1.65 0 00-1.82-.33 1.65 1.65 0 00-1 1.51V21a2 2 0 01-4 0v-.09A1.65 1.65 0 009 19.4a1.65 1.65 0 00-1.82.33l-.06.06a2 2 0 01-2.83-2.83l.06-.06A1.65 1.65 0 004.68 15a1.65 1.65 0 00-1.51-1H3a2 2 0 010-4h.09A1.65 1.65 0 004.6 9a1.65 1.65 0 00-.33-1.82l-.06-.06a2 2 0 012.83-2.83l.06.06A1.65 1.65 0 009 4.68a1.65 1.65 0 001-1.51V3a2 2 0 014 0v.09a1.65 1.65 0 001 1.51 1.65 1.65 0 001.82-.33l.06-.06a2 2 0 012.83 2.83l-.06.06A1.65 1.65 0 0019.4 9a1.65 1.65 0 001.51 1H21a2 2 0 010 4h-.09a1.65 1.65 0 00-1.51 1z"/></svg>`,
  plus:     `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>`,
  upload:   `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16,16 12,12 8,16"/><line x1="12" y1="12" x2="12" y2="21"/><path d="M20.39 18.39A5 5 0 0018 9h-1.26A8 8 0 103 16.3"/></svg>`,
  download: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="8,17 12,21 16,17"/><line x1="12" y1="12" x2="12" y2="21"/><path d="M20.88 18.09A5 5 0 0018 9h-1.26A8 8 0 103 16.29"/></svg>`,
  trash:    `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3,6 5,6 21,6"/><path d="M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a1 1 0 011-1h4a1 1 0 011 1v2"/></svg>`,
  file:     `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M13 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V9z"/><polyline points="13,2 13,9 20,9"/></svg>`,
  check:    `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="20,6 9,17 4,12"/></svg>`,
  shield:   `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>`,
  log:      `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><polyline points="14,2 14,8 20,8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/><polyline points="10,9 9,9 8,9"/></svg>`,
  lock:     `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0110 0v4"/></svg>`,
  logout:   `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4"/><polyline points="16,17 21,12 16,7"/><line x1="21" y1="12" x2="9" y2="12"/></svg>`,
};

// ── Helpers ────────────────────────────────────────────────────────────────
const esc = s => String(s ?? '').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
const fmtBytes = b => b < 1024 ? b+'B' : b < 1048576 ? (b/1024).toFixed(1)+'KB' : (b/1048576).toFixed(1)+'MB';
const fmtDate  = d => d ? new Date(d).toLocaleDateString('en-GB',{day:'2-digit',month:'short',year:'numeric'}) : '—';
const roleBadge = r => `<span class="badge badge-${r?.toLowerCase()}">${(r||'').replace('_',' ')}</span>`;
const statusBadge = s => `<span class="badge badge-${s?.toLowerCase()}">${s||'—'}</span>`;

function closeModal(id) {
  document.getElementById(id)?.remove();
}

function openModal(html) {
  const bd = document.createElement('div');
  bd.className = 'modal-backdrop';
  bd.id = 'active-modal';
  bd.innerHTML = html;
  bd.addEventListener('click', e => { if (e.target === bd) bd.remove(); });
  document.body.appendChild(bd);
  return bd;
}

// ── Boot ───────────────────────────────────────────────────────────────────
document.addEventListener('DOMContentLoaded', () => {
  if (!State.token) {
    renderLogin();
  } else {
    renderApp();
    navigate('dashboard');
  }
});

function logout() {
  State.clear();
  renderLogin();
}

// ══════════════════════════════════════════════════════════════════════════════
// LOGIN
// ══════════════════════════════════════════════════════════════════════════════
function renderLogin() {
  document.getElementById('root').innerHTML = `
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-header">
        <div class="auth-logo">⬡ PixelForge Nexus</div>
        <p class="auth-subtitle">Secure Game Studio Management</p>
      </div>
      <div id="auth-alert"></div>

      <div id="login-section">
        <div class="form-group">
          <label class="form-label">Email Address</label>
          <input id="l-email" type="email" class="form-input" placeholder="you@pixelforge.com" autocomplete="email" />
        </div>
        <div class="form-group">
          <label class="form-label">Password</label>
          <input id="l-pass" type="password" class="form-input" placeholder="••••••••" autocomplete="current-password" />
        </div>
        <button id="login-btn" class="btn btn-primary btn-full btn-lg">Sign In</button>
      </div>

      <div id="mfa-section" style="display:none">
        <div class="alert alert-info">Enter the 6-digit code from your authenticator app.</div>
        <div class="form-group">
          <label class="form-label">Authentication Code</label>
          <input id="mfa-code" type="text" class="form-input" placeholder="000000" maxlength="6" inputmode="numeric" autocomplete="one-time-code" />
        </div>
        <div style="display:flex;gap:.625rem">
          <button id="mfa-back-btn" class="btn btn-ghost btn-full">Back</button>
          <button id="mfa-verify-btn" class="btn btn-primary btn-full">Verify</button>
        </div>
      </div>
    </div>
  </div>`;

  let pendingEmail = '';

  document.getElementById('login-btn').addEventListener('click', async () => {
    const email = document.getElementById('l-email').value.trim();
    const pass  = document.getElementById('l-pass').value;
    const alert = document.getElementById('auth-alert');
    alert.innerHTML = '';

    const btn = document.getElementById('login-btn');
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner"></span>';

    try {
      const data = await fetch('/api/v1/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password: pass })
      }).then(r => r.json());

      if (!data.success) throw new Error(data.message || 'Login failed');

      if (data.data.mfaRequired) {
        pendingEmail = email;
        document.getElementById('login-section').style.display = 'none';
        document.getElementById('mfa-section').style.display   = 'block';
      } else {
        State.save(data.data.token, { id: data.data.id, email: data.data.email, role: data.data.role });
        renderApp(); navigate('dashboard');
      }
    } catch(e) {
      alert.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`;
    } finally {
      const btn2 = document.getElementById('login-btn');
      if (btn2) { btn2.disabled = false; btn2.textContent = 'Sign In'; }
    }
  });

  // Allow Enter key to submit
  document.getElementById('l-pass').addEventListener('keydown', e => {
    if (e.key === 'Enter') document.getElementById('login-btn').click();
  });

  document.getElementById('mfa-verify-btn').addEventListener('click', async () => {
    const code = document.getElementById('mfa-code').value.trim();
    const alert = document.getElementById('auth-alert');
    try {
      const data = await fetch('/api/v1/auth/mfa-verify', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: pendingEmail, totpCode: code })
      }).then(r => r.json());
      if (!data.success) throw new Error(data.message || 'Invalid code');
      State.save(data.data.token, { id: data.data.id, email: data.data.email, role: data.data.role });
      renderApp(); navigate('dashboard');
    } catch(e) { alert.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
  });

  document.getElementById('mfa-code').addEventListener('keydown', e => {
    if (e.key === 'Enter') document.getElementById('mfa-verify-btn').click();
  });

  document.getElementById('mfa-back-btn').addEventListener('click', () => {
    document.getElementById('login-section').style.display = 'block';
    document.getElementById('mfa-section').style.display   = 'none';
    document.getElementById('auth-alert').innerHTML = '';
  });
}

// ══════════════════════════════════════════════════════════════════════════════
// APP SHELL
// ══════════════════════════════════════════════════════════════════════════════
function renderApp() {
  const u = State.user;
  const isAdmin = u.role === 'ADMIN';

  document.getElementById('root').innerHTML = `
  <div class="app-shell">
    <aside class="sidebar" id="sidebar">
      <div class="sidebar-logo">
        <span class="logo-hex">⬡</span>
        <span class="sidebar-logo-text">PixelForge Nexus</span>
      </div>
      <nav>
        <div class="nav-group">
          <div class="nav-group-label">Main</div>
          <button class="nav-btn" data-view="dashboard">${Icons.home} Dashboard</button>
          <button class="nav-btn" data-view="projects">${Icons.folder} Projects</button>
        </div>
        ${isAdmin ? `
        <div class="nav-group">
          <div class="nav-group-label">Admin</div>
          <button class="nav-btn" data-view="users">${Icons.users} Team Members</button>
          <button class="nav-btn" data-view="audit">${Icons.log} Audit Logs</button>
        </div>` : ''}
        <div class="nav-group">
          <div class="nav-group-label">Account</div>
          <button class="nav-btn" data-view="settings">${Icons.settings} Settings</button>
        </div>
      </nav>
      <div class="sidebar-footer">
        <div class="user-chip">
          <div class="user-avatar">${esc(u.email.substring(0,2).toUpperCase())}</div>
          <div>
            <div class="user-email">${esc(u.email.split('@')[0])}</div>
            <div class="user-role-badge">${u.role.replace('_',' ')}</div>
          </div>
        </div>
        <button id="logout-btn" class="btn btn-ghost btn-sm btn-full" style="margin-top:.625rem">
          ${Icons.logout} Sign Out
        </button>
      </div>
    </aside>
    <main class="main" id="main"></main>
  </div>`;

  document.querySelectorAll('.nav-btn[data-view]').forEach(btn => {
    btn.addEventListener('click', () => navigate(btn.dataset.view));
  });
  document.getElementById('logout-btn').addEventListener('click', logout);
}

function navigate(view) {
  State.view = view;
  document.querySelectorAll('.nav-btn[data-view]').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.view === view);
  });
  const main = document.getElementById('main');
  main.innerHTML = `<div style="display:flex;align-items:center;justify-content:center;min-height:50vh"><div class="splash-spinner"></div></div>`;
  const views = { dashboard: viewDashboard, projects: viewProjects, users: viewUsers, audit: viewAudit, settings: viewSettings };
  (views[view] || viewDashboard)();
}

// ══════════════════════════════════════════════════════════════════════════════
// DASHBOARD
// ══════════════════════════════════════════════════════════════════════════════
async function viewDashboard() {
  const main = document.getElementById('main');
  try {
    const [projects] = await Promise.all([api('GET', '/projects')]);
    const active    = projects.filter(p => p.status === 'ACTIVE').length;
    const completed = projects.filter(p => p.status === 'COMPLETED').length;
    const isAdmin   = State.user.role === 'ADMIN';

    main.innerHTML = `
    <div class="page-header">
      <div>
        <h1 class="page-title">Dashboard</h1>
        <p class="page-subtitle">Welcome back, ${esc(State.user.email.split('@')[0])}</p>
      </div>
    </div>
    <div class="stats-row">
      <div class="stat-tile">
        <div class="stat-icon" style="background:rgba(88,166,255,.12);color:var(--clr-primary)">📁</div>
        <div><div class="stat-num">${projects.length}</div><div class="stat-lbl">Total Projects</div></div>
      </div>
      <div class="stat-tile">
        <div class="stat-icon" style="background:rgba(63,185,80,.12);color:#3fb950">🟢</div>
        <div><div class="stat-num">${active}</div><div class="stat-lbl">Active</div></div>
      </div>
      <div class="stat-tile">
        <div class="stat-icon" style="background:rgba(188,140,255,.12);color:var(--clr-purple)">🏆</div>
        <div><div class="stat-num">${completed}</div><div class="stat-lbl">Completed</div></div>
      </div>
      ${isAdmin ? `<div class="stat-tile" id="user-stat">
        <div class="stat-icon" style="background:rgba(210,153,34,.12);color:var(--clr-warn)">👥</div>
        <div><div class="stat-num" id="user-count">…</div><div class="stat-lbl">Team Members</div></div>
      </div>` : ''}
    </div>
    <div class="card">
      <div class="card-header">
        <span class="card-title">Recent Projects</span>
        <button class="btn btn-ghost btn-sm" onclick="navigate('projects')">View All</button>
      </div>
      <div class="projects-grid" id="dash-projects">
        ${projects.slice(0,6).map(projectCard).join('') ||
          `<div class="empty"><div class="empty-icon">📂</div><h3>No projects yet</h3></div>`}
      </div>
    </div>`;

    document.querySelectorAll('.project-card[data-id]').forEach(c =>
      c.addEventListener('click', () => showProjectDetail(c.dataset.id)));

    if (isAdmin) {
      api('GET', '/admin/users').then(users => {
        const el = document.getElementById('user-count');
        if (el) el.textContent = users.length;
      }).catch(() => {});
    }
  } catch(e) {
    main.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`;
  }
}

function projectCard(p) {
  const days = p.deadline ? Math.ceil((new Date(p.deadline) - new Date()) / 86400000) : null;
  const overdue = days !== null && days < 0;
  return `
  <div class="project-card" data-id="${esc(p.id)}">
    <div class="project-card-top">
      <div class="project-name">${esc(p.name)}</div>
      ${statusBadge(p.status)}
    </div>
    <div class="project-desc">${esc(p.description || '')}</div>
    <div class="project-meta">
      <span>👥 ${p.members?.length ?? 0} members</span>
      <span>📄 ${p.documentCount ?? 0} docs</span>
      ${days !== null ? `<span style="color:${overdue ? 'var(--clr-danger)' : 'inherit'}">${overdue ? '⚠️ Overdue' : `⏰ ${days}d left`}</span>` : ''}
      ${p.leadName ? `<span>👑 ${esc(p.leadName)}</span>` : ''}
    </div>
  </div>`;
}

// ══════════════════════════════════════════════════════════════════════════════
// PROJECTS VIEW
// ══════════════════════════════════════════════════════════════════════════════
async function viewProjects() {
  const main = document.getElementById('main');
  try {
    const projects = await api('GET', '/projects');
    const isAdmin  = State.user.role === 'ADMIN';

    main.innerHTML = `
    <div class="page-header">
      <div>
        <h1 class="page-title">Projects</h1>
        <p class="page-subtitle">${projects.length} project(s)</p>
      </div>
      ${isAdmin ? `<button id="new-proj-btn" class="btn btn-primary">${Icons.plus} New Project</button>` : ''}
    </div>
    <div class="projects-grid">
      ${projects.length
        ? projects.map(projectCard).join('')
        : `<div class="empty" style="grid-column:1/-1">
             <div class="empty-icon">📂</div>
             <h3>No Projects</h3>
             <p>${isAdmin ? 'Create your first project.' : 'No projects assigned yet.'}</p>
           </div>`}
    </div>`;

    document.querySelectorAll('.project-card[data-id]').forEach(c =>
      c.addEventListener('click', () => showProjectDetail(c.dataset.id)));

    document.getElementById('new-proj-btn')?.addEventListener('click', showCreateProjectModal);
  } catch(e) {
    main.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`;
  }
}

// ── Project Detail Modal ────────────────────────────────────────────────────
async function showProjectDetail(projectId) {
  document.getElementById('active-modal')?.remove();
  const role    = State.user.role;
  const isAdmin = role === 'ADMIN';

  try {
    const [project, docs] = await Promise.all([
      api('GET', `/projects/${projectId}`),
      api('GET', `/projects/${projectId}/documents`)
    ]);
    const isLead      = role === 'PROJECT_LEAD' && project.leadId === State.user.id;
    const canManage   = isAdmin || isLead;
    const canUpload   = canManage;

    openModal(`
    <div class="modal modal-lg">
      <div class="modal-header">
        <h2 class="modal-title">${esc(project.name)}</h2>
        <button class="modal-close" onclick="document.getElementById('active-modal').remove()">✕</button>
      </div>

      <div style="display:flex;gap:.5rem;flex-wrap:wrap;margin-bottom:1rem">
        ${statusBadge(project.status)}
        ${project.deadline ? `<span style="font-size:.75rem;color:var(--txt-secondary)">📅 ${fmtDate(project.deadline)}</span>` : ''}
        ${project.leadName ? `<span style="font-size:.75rem;color:var(--txt-secondary)">👑 ${esc(project.leadName)}</span>` : ''}
      </div>

      <p style="color:var(--txt-secondary);font-size:.8rem;margin-bottom:1.25rem;line-height:1.6">${esc(project.description || 'No description provided.')}</p>

      ${canManage ? `
      <div style="display:flex;gap:.5rem;flex-wrap:wrap;margin-bottom:1.25rem">
        ${isAdmin && project.status === 'ACTIVE' ? `<button class="btn btn-success btn-sm" id="pd-complete">${Icons.check} Mark Complete</button>` : ''}
        ${isAdmin ? `<button class="btn btn-danger btn-sm" id="pd-archive">${Icons.trash} Archive</button>` : ''}
        <button class="btn btn-secondary btn-sm" id="pd-assign">${Icons.users} Assign Member</button>
      </div>` : ''}

      <hr class="divider" />

      <div class="card" style="margin-bottom:1rem">
        <div class="card-header">
          <span class="card-title">Team Members (${project.members?.length ?? 0})</span>
        </div>
        ${project.members?.length ? `
        <div class="table-wrap"><table>
          <thead><tr><th>Name</th><th>Email</th>${canManage ? '<th></th>' : ''}</tr></thead>
          <tbody>
            ${project.members.map(m => `
            <tr>
              <td>${esc(m.firstName + ' ' + m.lastName)}</td>
              <td>${esc(m.email)}</td>
              ${canManage ? `<td><button class="btn btn-danger btn-sm" onclick="removeMember('${esc(projectId)}','${esc(m.id)}')">${Icons.trash}</button></td>` : ''}
            </tr>`).join('')}
          </tbody>
        </table></div>` : `<p style="color:var(--txt-secondary);font-size:.8rem">No members assigned yet.</p>`}
      </div>

      <div class="card">
        <div class="card-header">
          <span class="card-title">Documents (${docs.length})</span>
          ${canUpload ? `<button class="btn btn-primary btn-sm" id="pd-upload">${Icons.upload} Upload</button>` : ''}
        </div>
        ${docs.length ? `
        <div class="table-wrap"><table>
          <thead><tr><th>File</th><th>Ver</th><th>Size</th><th>Date</th><th></th></tr></thead>
          <tbody>
            ${docs.map(d => `
            <tr>
              <td>${Icons.file} ${esc(d.originalFileName)}</td>
              <td>v${d.version}</td>
              <td>${fmtBytes(d.fileSize)}</td>
              <td>${fmtDate(d.uploadedAt)}</td>
              <td style="display:flex;gap:.25rem">
                <a href="/api/v1/projects/${esc(projectId)}/documents/${esc(d.id)}/download"
                   class="btn btn-ghost btn-sm"
                   download="${esc(d.originalFileName)}">${Icons.download}</a>
                ${canUpload ? `<button class="btn btn-danger btn-sm" onclick="deleteDoc('${esc(projectId)}','${esc(d.id)}')">${Icons.trash}</button>` : ''}
              </td>
            </tr>`).join('')}
          </tbody>
        </table></div>` : `<p style="color:var(--txt-secondary);font-size:.8rem">No documents uploaded.</p>`}
      </div>
    </div>`);

    // Wire up buttons
    document.getElementById('pd-complete')?.addEventListener('click', async () => {
      if (!confirm('Mark this project as completed?')) return;
      try {
        await api('POST', `/projects/${projectId}/complete`);
        toast('Project marked complete!');
        document.getElementById('active-modal').remove();
        navigate(State.view);
      } catch(e) { toast(e.message, 'error'); }
    });

    document.getElementById('pd-archive')?.addEventListener('click', async () => {
      if (!confirm('Archive this project? This cannot be undone.')) return;
      try {
        await api('DELETE', `/projects/${projectId}`);
        toast('Project archived');
        document.getElementById('active-modal').remove();
        navigate(State.view);
      } catch(e) { toast(e.message, 'error'); }
    });

    document.getElementById('pd-assign')?.addEventListener('click', () => {
      document.getElementById('active-modal').remove();
      showAssignMemberModal(projectId);
    });

    document.getElementById('pd-upload')?.addEventListener('click', () => {
      document.getElementById('active-modal').remove();
      showUploadModal(projectId);
    });

  } catch(e) { toast(e.message, 'error'); }
}

async function removeMember(projectId, memberId) {
  if (!confirm('Remove this member from the project?')) return;
  try {
    await api('DELETE', `/projects/${projectId}/members/${memberId}`);
    toast('Member removed');
    document.getElementById('active-modal').remove();
    showProjectDetail(projectId);
  } catch(e) { toast(e.message, 'error'); }
}

async function deleteDoc(projectId, docId) {
  if (!confirm('Delete this document permanently?')) return;
  try {
    await api('DELETE', `/projects/${projectId}/documents/${docId}`);
    toast('Document deleted');
    document.getElementById('active-modal').remove();
    showProjectDetail(projectId);
  } catch(e) { toast(e.message, 'error'); }
}

// ── Create Project ──────────────────────────────────────────────────────────
function showCreateProjectModal() {
  const today = new Date().toISOString().split('T')[0];
  openModal(`
  <div class="modal">
    <div class="modal-header">
      <h2 class="modal-title">Create New Project</h2>
      <button class="modal-close" onclick="document.getElementById('active-modal').remove()">✕</button>
    </div>
    <div id="cp-alert"></div>
    <div class="form-group">
      <label class="form-label">Project Name *</label>
      <input id="cp-name" type="text" class="form-input" placeholder="e.g. Galaxy Warriors" maxlength="120" />
    </div>
    <div class="form-group">
      <label class="form-label">Description *</label>
      <textarea id="cp-desc" class="form-textarea" placeholder="Describe the project…" maxlength="2000"></textarea>
    </div>
    <div class="form-group">
      <label class="form-label">Deadline *</label>
      <input id="cp-deadline" type="date" class="form-input" min="${today}" />
    </div>
    <div class="modal-actions">
      <button class="btn btn-ghost" onclick="document.getElementById('active-modal').remove()">Cancel</button>
      <button id="cp-submit" class="btn btn-primary">Create Project</button>
    </div>
  </div>`);

  document.getElementById('cp-submit').addEventListener('click', async () => {
    const name        = document.getElementById('cp-name').value.trim();
    const description = document.getElementById('cp-desc').value.trim();
    const deadline    = document.getElementById('cp-deadline').value;
    const alertEl     = document.getElementById('cp-alert');

    if (!name || !description || !deadline) {
      alertEl.innerHTML = '<div class="alert alert-error">All fields are required</div>'; return;
    }
    try {
      await api('POST', '/projects', { name, description, deadline });
      document.getElementById('active-modal').remove();
      toast('Project created!');
      navigate('projects');
    } catch(e) { alertEl.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
  });
}

// ── Assign Member ───────────────────────────────────────────────────────────
async function showAssignMemberModal(projectId) {
  let developers = [];
  try { developers = await api('GET', '/admin/users'); }
  catch(e) { toast('Could not load users', 'error'); return; }

  const devs = developers.filter(u => u.role === 'DEVELOPER' && u.active);

  openModal(`
  <div class="modal">
    <div class="modal-header">
      <h2 class="modal-title">Assign Developer</h2>
      <button class="modal-close" onclick="document.getElementById('active-modal').remove()">✕</button>
    </div>
    <div id="am-alert"></div>
    <div class="form-group">
      <label class="form-label">Select Developer</label>
      <select id="am-select" class="form-select">
        <option value="">— Choose a developer —</option>
        ${devs.map(d => `<option value="${esc(d.id)}">${esc(d.firstName + ' ' + d.lastName)} (${esc(d.email)})</option>`).join('')}
      </select>
    </div>
    <div class="modal-actions">
      <button class="btn btn-ghost" onclick="document.getElementById('active-modal').remove()">Cancel</button>
      <button id="am-submit" class="btn btn-primary">Assign</button>
    </div>
  </div>`);

  document.getElementById('am-submit').addEventListener('click', async () => {
    const memberId = document.getElementById('am-select').value;
    const alertEl  = document.getElementById('am-alert');
    if (!memberId) { alertEl.innerHTML = '<div class="alert alert-error">Please select a developer</div>'; return; }
    try {
      await api('POST', `/projects/${projectId}/members`, { memberId });
      document.getElementById('active-modal').remove();
      toast('Member assigned!');
      showProjectDetail(projectId);
    } catch(e) { alertEl.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
  });
}

// ── Upload Document ─────────────────────────────────────────────────────────
function showUploadModal(projectId) {
  openModal(`
  <div class="modal">
    <div class="modal-header">
      <h2 class="modal-title">Upload Document</h2>
      <button class="modal-close" onclick="document.getElementById('active-modal').remove()">✕</button>
    </div>
    <div id="up-alert"></div>
    <div class="form-group">
      <label class="form-label">File *</label>
      <div class="file-drop" id="up-drop">
        <div class="file-drop-icon">📤</div>
        <p>Click to select or drag & drop</p>
        <p class="file-drop-hint">PDF, DOC, DOCX, XLS, XLSX, PPT, TXT, MD, PNG, JPG, ZIP — max 10 MB</p>
        <div id="up-filename" class="file-preview"></div>
        <input id="up-file" type="file" style="display:none" />
      </div>
    </div>
    <div class="form-group">
      <label class="form-label">Description</label>
      <input id="up-desc" type="text" class="form-input" placeholder="Optional brief description…" maxlength="255" />
    </div>
    <div class="modal-actions">
      <button class="btn btn-ghost" onclick="document.getElementById('active-modal').remove()">Cancel</button>
      <button id="up-submit" class="btn btn-primary">${Icons.upload} Upload</button>
    </div>
  </div>`);

  let selectedFile = null;
  const drop = document.getElementById('up-drop');
  const inp  = document.getElementById('up-file');

  drop.addEventListener('click', () => inp.click());
  inp.addEventListener('change', e => {
    selectedFile = e.target.files[0];
    document.getElementById('up-filename').textContent = selectedFile ? '📄 ' + selectedFile.name : '';
  });
  drop.addEventListener('dragover', e => { e.preventDefault(); drop.classList.add('over'); });
  drop.addEventListener('dragleave', () => drop.classList.remove('over'));
  drop.addEventListener('drop', e => {
    e.preventDefault(); drop.classList.remove('over');
    selectedFile = e.dataTransfer.files[0];
    document.getElementById('up-filename').textContent = selectedFile ? '📄 ' + selectedFile.name : '';
  });

  document.getElementById('up-submit').addEventListener('click', async () => {
    const alertEl = document.getElementById('up-alert');
    if (!selectedFile) { alertEl.innerHTML = '<div class="alert alert-error">Please select a file</div>'; return; }

    const fd = new FormData();
    fd.append('file', selectedFile);
    const desc = document.getElementById('up-desc').value;
    if (desc) fd.append('description', desc);

    const btn = document.getElementById('up-submit');
    btn.disabled = true; btn.innerHTML = '<span class="spinner"></span> Uploading…';
    try {
      await api('POST', `/projects/${projectId}/documents/upload`, fd, true);
      document.getElementById('active-modal').remove();
      toast('Document uploaded!');
      showProjectDetail(projectId);
    } catch(e) {
      alertEl.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`;
      btn.disabled = false; btn.innerHTML = `${Icons.upload} Upload`;
    }
  });
}

// ══════════════════════════════════════════════════════════════════════════════
// USERS (Admin)
// ══════════════════════════════════════════════════════════════════════════════
async function viewUsers() {
  const main = document.getElementById('main');
  if (State.user.role !== 'ADMIN') {
    main.innerHTML = '<div class="alert alert-error">Access denied</div>'; return;
  }
  try {
    const users = await api('GET', '/admin/users');
    main.innerHTML = `
    <div class="page-header">
      <div>
        <h1 class="page-title">Team Members</h1>
        <p class="page-subtitle">${users.length} account(s)</p>
      </div>
      <button id="new-user-btn" class="btn btn-primary">${Icons.plus} Add Member</button>
    </div>
    <div class="card">
      <div class="table-wrap"><table>
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>MFA</th><th>Joined</th><th></th></tr></thead>
        <tbody>
          ${users.map(u => `
          <tr>
            <td>${esc(u.firstName + ' ' + u.lastName)}</td>
            <td>${esc(u.email)}</td>
            <td>${roleBadge(u.role)}</td>
            <td><span class="badge badge-${u.active ? 'active' : 'archived'}">${u.active ? 'Active' : 'Inactive'}</span></td>
            <td><span class="badge badge-${u.mfaEnabled ? 'on' : 'off'}">${u.mfaEnabled ? 'ON' : 'OFF'}</span></td>
            <td>${fmtDate(u.createdAt)}</td>
            <td style="display:flex;gap:.25rem">
              <button class="btn btn-ghost btn-sm" onclick="showEditUserModal('${esc(u.id)}','${esc(u.firstName)}','${esc(u.lastName)}','${esc(u.role)}',${u.active})">Edit</button>
              <button class="btn btn-${u.active ? 'danger' : 'success'} btn-sm" onclick="toggleUser('${esc(u.id)}',${u.active})">${u.active ? 'Disable' : 'Enable'}</button>
            </td>
          </tr>`).join('')}
        </tbody>
      </table></div>
    </div>`;

    document.getElementById('new-user-btn').addEventListener('click', showCreateUserModal);
  } catch(e) { main.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
}

async function toggleUser(userId, currentActive) {
  if (!confirm(`${currentActive ? 'Disable' : 'Enable'} this account?`)) return;
  try {
    await api('PUT', `/admin/users/${userId}`, { active: !currentActive });
    toast('Account updated');
    viewUsers();
  } catch(e) { toast(e.message, 'error'); }
}

function showCreateUserModal() {
  openModal(`
  <div class="modal">
    <div class="modal-header">
      <h2 class="modal-title">Add Team Member</h2>
      <button class="modal-close" onclick="document.getElementById('active-modal').remove()">✕</button>
    </div>
    <div id="cu-alert"></div>
    <div class="form-row">
      <div class="form-group">
        <label class="form-label">First Name *</label>
        <input id="cu-fn" type="text" class="form-input" maxlength="50" />
      </div>
      <div class="form-group">
        <label class="form-label">Last Name *</label>
        <input id="cu-ln" type="text" class="form-input" maxlength="50" />
      </div>
    </div>
    <div class="form-group">
      <label class="form-label">Email *</label>
      <input id="cu-email" type="email" class="form-input" />
    </div>
    <div class="form-group">
      <label class="form-label">Temporary Password *</label>
      <input id="cu-pass" type="password" class="form-input" placeholder="Min 8 chars, upper, lower, digit, special" />
      <div class="form-hint">Must contain uppercase, lowercase, digit & special character</div>
    </div>
    <div class="form-group">
      <label class="form-label">Role *</label>
      <select id="cu-role" class="form-select">
        <option value="DEVELOPER">Developer</option>
        <option value="PROJECT_LEAD">Project Lead</option>
        <option value="ADMIN">Admin</option>
      </select>
    </div>
    <div class="modal-actions">
      <button class="btn btn-ghost" onclick="document.getElementById('active-modal').remove()">Cancel</button>
      <button id="cu-submit" class="btn btn-primary">Create Account</button>
    </div>
  </div>`);

  document.getElementById('cu-submit').addEventListener('click', async () => {
    const alertEl = document.getElementById('cu-alert');
    try {
      await api('POST', '/admin/users', {
        firstName: document.getElementById('cu-fn').value.trim(),
        lastName:  document.getElementById('cu-ln').value.trim(),
        email:     document.getElementById('cu-email').value.trim(),
        password:  document.getElementById('cu-pass').value,
        role:      document.getElementById('cu-role').value
      });
      document.getElementById('active-modal').remove();
      toast('Account created!');
      viewUsers();
    } catch(e) { alertEl.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
  });
}

function showEditUserModal(id, fn, ln, role, active) {
  openModal(`
  <div class="modal">
    <div class="modal-header">
      <h2 class="modal-title">Edit User</h2>
      <button class="modal-close" onclick="document.getElementById('active-modal').remove()">✕</button>
    </div>
    <div id="eu-alert"></div>
    <div class="form-row">
      <div class="form-group">
        <label class="form-label">First Name</label>
        <input id="eu-fn" type="text" class="form-input" value="${esc(fn)}" maxlength="50" />
      </div>
      <div class="form-group">
        <label class="form-label">Last Name</label>
        <input id="eu-ln" type="text" class="form-input" value="${esc(ln)}" maxlength="50" />
      </div>
    </div>
    <div class="form-group">
      <label class="form-label">Role</label>
      <select id="eu-role" class="form-select">
        <option value="DEVELOPER" ${role==='DEVELOPER'?'selected':''}>Developer</option>
        <option value="PROJECT_LEAD" ${role==='PROJECT_LEAD'?'selected':''}>Project Lead</option>
        <option value="ADMIN" ${role==='ADMIN'?'selected':''}>Admin</option>
      </select>
    </div>
    <div class="modal-actions">
      <button class="btn btn-ghost" onclick="document.getElementById('active-modal').remove()">Cancel</button>
      <button id="eu-submit" class="btn btn-primary">Save Changes</button>
    </div>
  </div>`);

  document.getElementById('eu-submit').addEventListener('click', async () => {
    try {
      await api('PUT', `/admin/users/${id}`, {
        firstName: document.getElementById('eu-fn').value.trim(),
        lastName:  document.getElementById('eu-ln').value.trim(),
        role:      document.getElementById('eu-role').value
      });
      document.getElementById('active-modal').remove();
      toast('User updated!');
      viewUsers();
    } catch(e) {
      document.getElementById('eu-alert').innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`;
    }
  });
}

// ══════════════════════════════════════════════════════════════════════════════
// AUDIT LOGS (Admin)
// ══════════════════════════════════════════════════════════════════════════════
async function viewAudit() {
  const main = document.getElementById('main');
  if (State.user.role !== 'ADMIN') {
    main.innerHTML = '<div class="alert alert-error">Access denied</div>'; return;
  }
  try {
    const resp = await api('GET', '/admin/audit-logs?page=0&size=100');
    const logs = resp.content || resp;
    main.innerHTML = `
    <div class="page-header">
      <div>
        <h1 class="page-title">Audit Logs</h1>
        <p class="page-subtitle">Recent system activity</p>
      </div>
    </div>
    <div class="card">
      <div class="table-wrap"><table>
        <thead><tr><th>Time</th><th>User</th><th>Action</th><th>Resource</th><th>Details</th></tr></thead>
        <tbody>
          ${(Array.isArray(logs) ? logs : []).map(l => `
          <tr>
            <td style="white-space:nowrap">${fmtDate(l.timestamp)}</td>
            <td>${esc(l.userEmail || l.userId || '—')}</td>
            <td><code style="font-size:.72rem;color:var(--clr-primary)">${esc(l.action)}</code></td>
            <td>${esc(l.resource)}</td>
            <td style="max-width:260px;overflow:hidden;text-overflow:ellipsis">${esc(l.details || '')}</td>
          </tr>`).join('')}
        </tbody>
      </table></div>
    </div>`;
  } catch(e) { main.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
}

// ══════════════════════════════════════════════════════════════════════════════
// SETTINGS
// ══════════════════════════════════════════════════════════════════════════════
async function viewSettings() {
  const main = document.getElementById('main');
  try {
    const me = await api('GET', '/auth/me');
    main.innerHTML = `
    <div class="page-header">
      <div>
        <h1 class="page-title">Account Settings</h1>
        <p class="page-subtitle">Manage security for ${esc(me.email)}</p>
      </div>
    </div>

    <div style="display:grid;grid-template-columns:1fr 1fr;gap:1.25rem;align-items:start">

      <!-- Change Password -->
      <div class="card">
        <div class="card-header"><span class="card-title">${Icons.lock} Change Password</span></div>
        <div id="pwd-alert"></div>
        <div class="form-group">
          <label class="form-label">Current Password</label>
          <input id="s-cur" type="password" class="form-input" />
        </div>
        <div class="form-group">
          <label class="form-label">New Password</label>
          <input id="s-new" type="password" class="form-input" placeholder="Min 8 chars…" />
          <div class="form-hint">Must have uppercase, lowercase, digit & special character</div>
        </div>
        <div class="form-group">
          <label class="form-label">Confirm New Password</label>
          <input id="s-conf" type="password" class="form-input" />
        </div>
        <button id="s-pwd-btn" class="btn btn-primary btn-full">Update Password</button>
      </div>

      <!-- MFA -->
      <div class="card">
        <div class="card-header"><span class="card-title">${Icons.shield} Two-Factor Authentication</span></div>
        <div id="mfa-alert"></div>
        <p style="font-size:.8rem;color:var(--txt-secondary);margin-bottom:1rem">
          Status: <strong style="color:${me.mfaEnabled ? '#3fb950' : 'var(--clr-warn)'}">${me.mfaEnabled ? '🔐 Enabled' : '⚠️ Disabled'}</strong>
        </p>
        ${me.mfaEnabled ? `
        <p style="font-size:.8rem;color:var(--txt-secondary);margin-bottom:1rem">Your account is protected with TOTP-based MFA.</p>
        <button id="s-mfa-disable" class="btn btn-danger btn-full">Disable MFA</button>
        ` : `
        <p style="font-size:.8rem;color:var(--txt-secondary);margin-bottom:1rem">Enable MFA with Google Authenticator, Authy, or any TOTP app.</p>
        <button id="s-mfa-setup" class="btn btn-primary btn-full">Set Up MFA</button>
        <div id="mfa-setup-content" style="display:none;margin-top:1rem"></div>
        `}
      </div>

    </div>`;

    // Password change
    document.getElementById('s-pwd-btn').addEventListener('click', async () => {
      const cur  = document.getElementById('s-cur').value;
      const nw   = document.getElementById('s-new').value;
      const conf = document.getElementById('s-conf').value;
      const al   = document.getElementById('pwd-alert');
      al.innerHTML = '';
      if (nw !== conf) { al.innerHTML = '<div class="alert alert-error">Passwords do not match</div>'; return; }
      try {
        await api('POST', '/auth/change-password', { currentPassword: cur, newPassword: nw });
        al.innerHTML = '<div class="alert alert-success">Password updated successfully!</div>';
        document.getElementById('s-cur').value = '';
        document.getElementById('s-new').value = '';
        document.getElementById('s-conf').value = '';
      } catch(e) { al.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
    });

    // MFA setup
    document.getElementById('s-mfa-setup')?.addEventListener('click', async () => {
      const al = document.getElementById('mfa-alert');
      try {
        const setup = await api('POST', '/auth/mfa/setup');
        const sec = document.getElementById('mfa-setup-content');
        sec.style.display = 'block';
        sec.innerHTML = `
        <div class="mfa-qr-wrap">
          <p style="font-size:.75rem;color:var(--txt-secondary);margin-bottom:.75rem">Scan with your authenticator app:</p>
          <img src="${esc(setup.qrDataUri)}" alt="MFA QR Code" />
          <p style="font-size:.72rem;color:var(--txt-secondary);margin:.5rem 0 .25rem">Or enter secret manually:</p>
          <div class="secret-code">${esc(setup.secret)}</div>
        </div>
        <div class="form-group">
          <label class="form-label">Enter 6-digit code to confirm</label>
          <input id="s-totp" type="text" class="form-input" placeholder="000000" maxlength="6" inputmode="numeric" />
        </div>
        <button id="s-mfa-enable" class="btn btn-success btn-full">Activate MFA</button>`;

        document.getElementById('s-mfa-enable').addEventListener('click', async () => {
          try {
            await api('POST', '/auth/mfa/enable', { totpCode: document.getElementById('s-totp').value });
            toast('MFA enabled!');
            viewSettings();
          } catch(e) { al.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
        });
      } catch(e) { al.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
    });

    // MFA disable
    document.getElementById('s-mfa-disable')?.addEventListener('click', async () => {
      if (!confirm('Disable MFA? Your account will be less secure.')) return;
      try {
        await api('POST', '/auth/mfa/disable');
        toast('MFA disabled');
        viewSettings();
      } catch(e) {
        document.getElementById('mfa-alert').innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`;
      }
    });

  } catch(e) { main.innerHTML = `<div class="alert alert-error">${esc(e.message)}</div>`; }
}
