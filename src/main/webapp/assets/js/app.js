/* Interaccion del lado del cliente, igual que en el prototipo (js/ui.js):
   tema claro/oscuro, menu movil, toasts, modales, confirmaciones, pantalla de carga,
   campos solo-digitos y mostrar/ocultar contrasena. Todo lo demas lo resuelve el servidor. */
(function () {
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const svg = (p, s = 18) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${p}</svg>`;
  const I = {
    check: svg('<path d="M20 6L9 17l-5-5"/>'),
    x: svg('<path d="M18 6L6 18M6 6l12 12"/>'),
    info: svg('<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>'),
    alert: svg('<path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0zM12 9v4M12 17h.01"/>'),
    eye: svg('<path d="M1 12s4-7 11-7 11 7 11 7-4 7-11 7S1 12 1 12z"/><circle cx="12" cy="12" r="3"/>'),
    eyeOff: svg('<path d="M17.9 17.9A10 10 0 0 1 12 19C5 19 1 12 1 12a18 18 0 0 1 5.1-5.9M9.9 4.2A9 9 0 0 1 12 4c7 0 11 7 11 7a18 18 0 0 1-2.2 3.2M1 1l22 22"/>'),
  };
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* ---------------- Tema ---------------- */
  function getTheme() { try { return localStorage.getItem('nogal_theme') || 'light'; } catch (e) { return 'light'; } }
  function applyTheme(t) { document.documentElement.dataset.theme = t; try { localStorage.setItem('nogal_theme', t); } catch (e) { /* sin almacenamiento */ } }

  /* ---------------- Toasts ---------------- */
  function toast(msg, type = 'success', ms = 3800) {
    let box = $('#toasts');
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
  $$('#flash, #flash2').forEach((f) => toast(f.dataset.texto, f.dataset.tipo, 4500));

  /* ---------------- Modales ---------------- */
  function abrir(w) {
    w.hidden = false;
    requestAnimationFrame(() => w.classList.add('in'));
    setTimeout(() => ($('input:not([type=hidden]):not([disabled]),select,textarea', w) || $('button', w))?.focus(), 50);
  }
  function cerrar(w) { w.classList.remove('in'); setTimeout(() => { w.hidden = true; if (w.dataset.temporal) w.remove(); }, 180); }
  $$('.modal-wrap[data-auto-open]').forEach(abrir);

  /** Dialogo de confirmacion con el estilo del prototipo (UI.confirmDialog). */
  function confirmar({ titulo, texto, ok, peligro }) {
    return new Promise((resolve) => {
      const w = document.createElement('div');
      w.className = 'modal-wrap';
      w.dataset.temporal = '1';
      w.innerHTML = `<div class="modal" role="dialog" aria-modal="true" aria-label="${esc(titulo)}">
        <div class="modal-head"><h3>${esc(titulo)}</h3><button class="icon-btn" data-close type="button">${I.x}</button></div>
        <div class="modal-body"><p class="muted">${esc(texto)}</p></div>
        <div class="modal-foot"><button class="btn btn-ghost" type="button" data-r="0">Volver</button><button class="btn ${peligro ? 'btn-danger' : 'btn-primary'}" type="button" data-r="1">${esc(ok || 'Confirmar')}</button></div></div>`;
      document.body.appendChild(w);
      abrir(w);
      w.addEventListener('click', (e) => {
        const r = e.target.closest('[data-r]');
        if (e.target === w || e.target.closest('[data-close]') || r) { cerrar(w); resolve(!!(r && r.dataset.r === '1')); }
      });
    });
  }

  /* ---------------- Clicks globales ---------------- */
  document.addEventListener('click', (e) => {
    const act = e.target.closest('[data-act]');
    if (act && act.dataset.act === 'theme') applyTheme(getTheme() === 'dark' ? 'light' : 'dark');
    if (act && act.dataset.act === 'menu') $('#tbNav')?.classList.toggle('open');

    const abre = e.target.closest('[data-open]');
    if (abre) {
      const w = document.getElementById(abre.dataset.open);
      if (w) {
        // data-v-ID="valor" llena el campo ID del modal (editar servicio, etc.)
        for (const a of abre.attributes) {
          if (!a.name.startsWith('data-v-')) continue;
          const el = document.getElementById(a.name.slice(7));
          if (!el) continue;
          if ('value' in el && el.tagName !== 'BUTTON') el.value = a.value; else el.textContent = a.value;
        }
        $$('.field.has-error', w).forEach((f) => { f.classList.remove('has-error'); const er = $('.field-err', f); if (er) er.textContent = ''; });
        abrir(w);
      }
    }
    const wrap = e.target.closest('.modal-wrap');
    if (wrap && !wrap.dataset.temporal && (e.target === wrap || e.target.closest('[data-close]'))) cerrar(wrap);

    const t = e.target.closest('[data-toast]');
    if (t) { e.preventDefault(); toast(t.dataset.toast, t.dataset.toastTipo || 'warning'); }

    const href = e.target.closest('[data-href]');
    if (href && !e.target.closest('a, form') ) location.href = href.dataset.href;

    // Mostrar / ocultar contrasena
    const eye = e.target.closest('[data-eye]');
    if (eye) {
      const inp = eye.parentElement.querySelector('input');
      inp.type = inp.type === 'password' ? 'text' : 'password';
      eye.innerHTML = inp.type === 'password' ? I.eye : I.eyeOff;
    }

    // Seleccion de horario (agendar): marca el boton y habilita "Continuar"
    const slot = e.target.closest('[data-h]');
    if (slot) {
      $$('.slot.on').forEach((s) => s.classList.remove('on'));
      slot.classList.add('on');
      const h = $('#horaSel'); if (h) h.value = slot.dataset.h;
      const c = $('#cont'); if (c) c.disabled = false;
    }
  });
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape') $$('.modal-wrap.in').forEach(cerrar); });

  /* ---------------- Formularios ---------------- */
  document.addEventListener('submit', async (e) => {
    const form = e.target;
    if (form.dataset.confirmar && !form.dataset.confirmado) {
      e.preventDefault();
      const sub = e.submitter;
      const ok = await confirmar({ titulo: form.dataset.titulo || 'Confirmar', texto: form.dataset.confirmar, ok: form.dataset.ok, peligro: 'peligro' in form.dataset });
      if (!ok) return;
      if (sub && sub.name) { const h = document.createElement('input'); h.type = 'hidden'; h.name = sub.name; h.value = sub.value; form.appendChild(h); }
      form.dataset.confirmado = '1';
      form.requestSubmit ? form.requestSubmit() : form.submit();
      return;
    }
    if (!('sinCarga' in form.dataset)) $('#loader')?.classList.add('in');
    setTimeout(() => $$('button[type=submit], button:not([type])', form).forEach((b) => { b.disabled = true; }), 0);
  });
  window.addEventListener('pageshow', () => {
    $('#loader')?.classList.remove('in');
    $$('form button').forEach((b) => { if (!b.hasAttribute('data-off')) b.disabled = false; });
    $$('form[data-confirmado]').forEach((f) => delete f.dataset.confirmado);
  });

  // Campos numericos: solo digitos 0-9 (Req. de confiabilidad)
  document.addEventListener('input', (e) => {
    if (e.target.matches('[data-digits]')) e.target.value = e.target.value.replace(/\D+/g, '').slice(0, Number(e.target.dataset.digits) || 20);
    const f = e.target.closest('.field.has-error');
    if (f) { f.classList.remove('has-error'); const er = $('.field-err', f); if (er) er.textContent = ''; }
  });

  // Filtros que se aplican solos (evita consultas repetidas con una pausa al escribir)
  let tmr;
  document.addEventListener('change', (e) => { if (e.target.matches('[data-auto]')) e.target.form.submit(); });
  document.addEventListener('input', (e) => {
    if (!e.target.matches('[data-auto-texto]')) return;
    clearTimeout(tmr);
    tmr = setTimeout(() => e.target.form.submit(), 500);
  });
  const foco = $('[data-auto-texto]');
  if (foco && foco.value) { foco.focus(); foco.setSelectionRange(foco.value.length, foco.value.length); }

  // Bloqueos: la fecha fin no puede ser anterior a la de inicio
  $('#fi')?.addEventListener('change', (e) => { const ff = $('#ff'); if (!ff) return; ff.min = e.target.value; if (!ff.value || ff.value < e.target.value) ff.value = e.target.value; });

  // Ir a una seccion de la pagina de inicio (#servicios, #barberos...)
  if (location.hash.length > 1) setTimeout(() => document.getElementById(location.hash.slice(1))?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 30);
})();
