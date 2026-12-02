/* Componentes de interfaz reutilizables: header, toasts, modales, paginación, íconos. */
(function () {
  const { esc } = U;

  const svg = (p, s = 18) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${p}</svg>`;
  const I = {
    back: svg('<path d="M19 12H5M12 19l-7-7 7-7"/>'),
    left: svg('<path d="M15 18l-6-6 6-6"/>'),
    right: svg('<path d="M9 18l6-6-6-6"/>'),
    eye: svg('<path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7S1 12 1 12z"/><circle cx="12" cy="12" r="3"/>'),
    eyeOff: svg('<path d="M17.9 17.9A10 10 0 0 1 12 19C5 19 1 12 1 12a18 18 0 0 1 5.1-5.9M9.9 4.2A9 9 0 0 1 12 4c7 0 11 7 11 7a18 18 0 0 1-2.2 3.2M1 1l22 22"/>'),
    clock: svg('<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>', 14),
    user: svg('<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-6 8-6s8 2 8 6"/>', 14),
    userL: svg('<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-6 8-6s8 2 8 6"/>'),
    phone: svg('<path d="M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1 1 .4 1.9.7 2.8a2 2 0 0 1-.5 2.1L8 9.9a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.4c.9.3 1.8.6 2.8.7a2 2 0 0 1 1.7 2z"/>'),
    mail: svg('<rect x="2" y="4" width="20" height="16" rx="2"/><path d="M22 6l-10 7L2 6"/>'),
    scissors: svg('<circle cx="6" cy="6" r="3"/><circle cx="6" cy="18" r="3"/><path d="M20 4L8.1 15.9M14.5 14.5L20 20M8.1 8.1L12 12"/>'),
    cal: svg('<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>'),
    clockL: svg('<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>'),
    lock: svg('<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>', 15),
    sun: svg('<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>'),
    moon: svg('<path d="M21 12.8A9 9 0 1 1 11.2 3 7 7 0 0 0 21 12.8z"/>'),
    logout: svg('<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>'),
    menu: svg('<path d="M3 6h18M3 12h18M3 18h18"/>'),
    check: svg('<path d="M20 6L9 17l-5-5"/>'),
    x: svg('<path d="M18 6L6 18M6 6l12 12"/>'),
    info: svg('<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>'),
    alert: svg('<path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0zM12 9v4M12 17h.01"/>'),
    plus: svg('<path d="M12 5v14M5 12h14"/>', 16),
    pin: svg('<path d="M21 10c0 7-9 13-9 13S3 17 3 10a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>'),
  };

  const ESTADO_CLASE = { 'Confirmada': 'confirmada', 'Atendida': 'atendida', 'No asistió': 'noasistio', 'Cancelada': 'cancelada' };
  const badge = (estado) => `<span class="badge badge-${ESTADO_CLASE[estado] || 'neutral'}">${esc(estado)}</span>`;
  const badgeActivo = (a) => `<span class="badge ${a ? 'badge-atendida' : 'badge-cancelada'}">${a ? 'Activo' : 'Inactivo'}</span>`;
  const ROL = { cliente: 'Cliente', barbero: 'Barbero', admin: 'Administrador' };

  /* ---------------- Tema claro/oscuro ---------------- */
  function getTheme() { try { return localStorage.getItem('nogal_theme') || 'light'; } catch { return 'light'; } }
  function applyTheme(t) { document.documentElement.dataset.theme = t; try { localStorage.setItem('nogal_theme', t); } catch { /* sin almacenamiento */ } }
  applyTheme(getTheme());

  /* ---------------- Header por rol ---------------- */
  const NAV = {
    publico: [['Servicios', '#/inicio?s=servicios'], ['Barberos', '#/inicio?s=barberos'], ['Precios', '#/inicio?s=precios'], ['Contacto', '#/inicio?s=contacto']],
    cliente: [['Servicios', '#/inicio?s=servicios'], ['Barberos', '#/inicio?s=barberos'], ['Precios', '#/inicio?s=precios'], ['Contacto', '#/inicio?s=contacto'], ['Mis citas', '#/cliente/citas']],
    barbero: [['Mi agenda', '#/barbero/agenda'], ['Mi horario', '#/barbero/horario']],
    admin: [['Citas', '#/admin/citas'], ['Usuarios', '#/admin/usuarios'], ['Servicios', '#/admin/servicios'], ['Horarios', '#/admin/horarios'], ['Bloqueos', '#/admin/bloqueos']],
  };

  function header(u, active) {
    const rol = u ? u.rol : 'publico';
    const links = NAV[rol].map(([t, h]) => `<a href="${h}" class="${active && h.startsWith(active) ? 'active' : ''}">${t}</a>`).join('');
    const themeBtn = `<button class="icon-btn" data-act="theme" title="Cambiar tema">${getTheme() === 'dark' ? I.moon : I.sun}</button>`;
    let right;
    if (!u) right = `<a class="btn btn-ghost btn-sm hide-sm" href="#/login">Iniciar sesión</a><a class="btn btn-primary btn-sm" href="#/login">Agendar cita</a>`;
    else if (rol === 'cliente') right = `<a class="btn btn-primary btn-sm" href="#/cliente/agendar">Agendar cita</a><button class="icon-btn" data-act="logout" title="Cerrar sesión">${I.logout}</button>`;
    else right = `<div class="who"><span class="avatar">${esc(U.initials(u.nombre))}</span><span class="who-txt"><b>${esc(u.nombre)}</b><small>${ROL[rol]}</small></span></div><span class="vsep"></span><button class="link-btn" data-act="logout">${I.logout}<span class="hide-sm">Salir</span></button>`;
    return `
      <header class="topbar-wrap">
        <div class="topbar">
          <div class="tb-left">
            <a href="${u ? '#/' : '#/inicio'}" class="tb-logo"><img src="assets/logo.png" alt="Barbería Nogal"></a>
            ${rol === 'barbero' || rol === 'admin' ? themeBtn : ''}
          </div>
          <nav class="tb-nav" id="tbNav">${links}</nav>
          <div class="tb-right">${right}<button class="icon-btn show-sm" data-act="menu" title="Menú">${I.menu}</button></div>
        </div>
      </header>`;
  }

  function shell(u, active, content) {
    return `${header(u, active)}<main class="page">${content}</main>${footer()}`;
  }

  function footer() {
    return `<footer class="app-foot">© ${new Date().getFullYear()} Barbería Nogal · Sistema gestor de citas · <span class="muted">Prototipo: los datos se guardan en este navegador.</span> <button class="link-btn sm" data-act="reset">Restablecer datos demo</button></footer>`;
  }

  // Delegación global de acciones del header/footer
  document.addEventListener('click', async (e) => {
    const t = e.target.closest('[data-act]');
    if (!t) return;
    const act = t.dataset.act;
    if (act === 'theme') { applyTheme(getTheme() === 'dark' ? 'light' : 'dark'); t.innerHTML = getTheme() === 'dark' ? I.moon : I.sun; }
    if (act === 'logout') { Store.logout(); toast('Sesión cerrada', 'info'); location.hash = '#/login'; }
    if (act === 'menu') U.$('#tbNav')?.classList.toggle('open');
    if (act === 'reset') {
      if (await confirmDialog({ title: 'Restablecer datos', text: 'Se borrarán todos los cambios y se cargarán los datos de demostración otra vez.', ok: 'Restablecer', danger: true })) {
        Store.reset(); toast('Datos de demostración restablecidos', 'success'); location.hash = '#/login'; App.render();
      }
    }
  });

  /* ---------------- Toasts ---------------- */
  function toast(msg, type = 'success', ms = 3800) {
    let box = U.$('#toasts');
    if (!box) { box = document.createElement('div'); box.id = 'toasts'; document.body.appendChild(box); }
    const icon = { success: I.check, error: I.x, warning: I.alert, info: I.info }[type] || I.info;
    const el = document.createElement('div');
    el.className = `toast toast-${type}`;
    el.setAttribute('role', 'status');
    el.innerHTML = `<span class="toast-ic">${icon}</span><span>${esc(msg)}</span>`;
    box.appendChild(el);
    requestAnimationFrame(() => el.classList.add('in'));
    setTimeout(() => { el.classList.remove('in'); setTimeout(() => el.remove(), 250); }, ms);
  }

  /* ---------------- Modal ---------------- */
  function modal({ title, body, actions = [], wide = false, onMount }) {
    return new Promise((resolve) => {
      const wrap = document.createElement('div');
      wrap.className = 'modal-wrap';
      wrap.innerHTML = `
        <div class="modal ${wide ? 'modal-wide' : ''}" role="dialog" aria-modal="true" aria-label="${esc(title)}">
          <div class="modal-head"><h3>${esc(title)}</h3><button class="icon-btn" data-close>${I.x}</button></div>
          <div class="modal-body">${body}</div>
          ${actions.length ? `<div class="modal-foot">${actions.map((a, i) => `<button class="btn ${a.cls || 'btn-ghost'}" data-i="${i}">${esc(a.label)}</button>`).join('')}</div>` : ''}
        </div>`;
      document.body.appendChild(wrap);
      requestAnimationFrame(() => wrap.classList.add('in'));
      const close = (v) => { wrap.classList.remove('in'); setTimeout(() => wrap.remove(), 180); document.removeEventListener('keydown', onKey); resolve(v); };
      const onKey = (e) => { if (e.key === 'Escape') close(null); };
      document.addEventListener('keydown', onKey);
      wrap.addEventListener('click', async (e) => {
        if (e.target === wrap || e.target.closest('[data-close]')) return close(null);
        const b = e.target.closest('[data-i]');
        if (!b) return;
        const a = actions[Number(b.dataset.i)];
        if (a.onClick) {
          const r = await a.onClick(wrap);
          if (r === false) return; // mantener abierto (p. ej. error de validación)
          return close(r === undefined ? a.value : r);
        }
        close(a.value);
      });
      if (onMount) onMount(wrap);
      setTimeout(() => (U.$('input,select,textarea', wrap) || U.$('[data-i]', wrap))?.focus(), 50);
    });
  }

  function confirmDialog({ title, text, ok = 'Confirmar', danger = false }) {
    return modal({
      title, body: `<p class="muted">${esc(text)}</p>`,
      actions: [{ label: 'Volver', value: false }, { label: ok, value: true, cls: danger ? 'btn-danger' : 'btn-primary' }],
    }).then((v) => v === true);
  }

  /* ---------------- Carga (estado del sistema) ---------------- */
  async function withLoading(fn, ms = 450) {
    let ov = U.$('#loader');
    if (!ov) { ov = document.createElement('div'); ov.id = 'loader'; ov.innerHTML = '<div class="spinner"></div>'; document.body.appendChild(ov); }
    ov.classList.add('in');
    try { await U.sleep(ms); return await fn(); } finally { ov.classList.remove('in'); }
  }

  /* ---------------- Paginación ---------------- */
  function paginate(items, page, size) {
    const pages = Math.max(1, Math.ceil(items.length / size));
    const p = Math.min(Math.max(1, page), pages);
    return { rows: items.slice((p - 1) * size, p * size), page: p, pages, total: items.length };
  }
  function pager(pg, attr = 'data-page') {
    if (pg.pages <= 1) return pg.total ? `<div class="pager"><span class="muted sm">${pg.total} resultado${pg.total === 1 ? '' : 's'}</span></div>` : '';
    let btns = '';
    for (let i = 1; i <= pg.pages; i++) {
      if (pg.pages > 7 && i !== 1 && i !== pg.pages && Math.abs(i - pg.page) > 1) { if (!btns.endsWith('…</span>')) btns += '<span class="pg-gap">…</span>'; continue; }
      btns += `<button class="pg ${i === pg.page ? 'on' : ''}" ${attr}="${i}">${i}</button>`;
    }
    return `<div class="pager"><span class="muted sm">${pg.total} resultados</span><div class="pg-btns">
      <button class="pg" ${attr}="${pg.page - 1}" ${pg.page === 1 ? 'disabled' : ''} aria-label="Anterior">${I.left}</button>${btns}
      <button class="pg" ${attr}="${pg.page + 1}" ${pg.page === pg.pages ? 'disabled' : ''} aria-label="Siguiente">${I.right}</button></div></div>`;
  }

  /* ---------------- Formularios ---------------- */
  function fieldError(input, msg) {
    const f = input.closest('.field');
    f.classList.toggle('has-error', !!msg);
    let e = U.$('.field-err', f);
    if (!e) { e = document.createElement('small'); e.className = 'field-err'; f.appendChild(e); }
    e.textContent = msg || '';
  }
  function clearErrors(root) { U.$$('.field.has-error', root).forEach((f) => { f.classList.remove('has-error'); const e = U.$('.field-err', f); if (e) e.textContent = ''; }); }
  /** Valida campos con [required] dentro de root. Devuelve true si todo bien. */
  function validateRequired(root) {
    let okAll = true;
    U.$$('[required]', root).forEach((i) => {
      const v = (i.value || '').trim();
      if (!v) { fieldError(i, 'Este campo es obligatorio.'); okAll = false; }
    });
    return okAll;
  }
  // Campos numéricos: solo dígitos 0-9 (Req. de confiabilidad)
  document.addEventListener('input', (e) => {
    if (e.target.matches('[data-digits]')) e.target.value = e.target.value.replace(/\D+/g, '').slice(0, Number(e.target.dataset.digits) || 20);
    if (e.target.closest('.field.has-error')) fieldError(e.target, '');
  });
  // Mostrar / ocultar contraseña
  document.addEventListener('click', (e) => {
    const b = e.target.closest('[data-eye]');
    if (!b) return;
    const inp = b.parentElement.querySelector('input');
    inp.type = inp.type === 'password' ? 'text' : 'password';
    b.innerHTML = inp.type === 'password' ? I.eye : I.eyeOff;
  });
  const pwdField = (id, label, extra = '') => `
    <div class="field"><label for="${id}">${label} *</label>
      <div class="input-ic"><input id="${id}" type="password" required placeholder="••••••••" autocomplete="${id.includes('conf') ? 'new-password' : 'current-password'}"><button type="button" class="eye" data-eye aria-label="Mostrar contraseña">${I.eye}</button></div>${extra}</div>`;

  function emptyState(text, sub = '') {
    return `<div class="empty"><div class="empty-ic">${I.cal}</div><p><b>${esc(text)}</b></p>${sub ? `<p class="muted sm">${sub}</p>` : ''}</div>`;
  }

  window.UI = { I, badge, badgeActivo, ROL, header, shell, toast, modal, confirmDialog, withLoading, paginate, pager, fieldError, clearErrors, validateRequired, pwdField, emptyState };
})();
