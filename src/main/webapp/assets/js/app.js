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
    // Los errores se anuncian de inmediato a lectores de pantalla; el resto, con cortesia
    el.setAttribute('role', type === 'error' ? 'alert' : 'status');
    el.innerHTML = `<span class="toast-ic">${icon}</span><span>${esc(msg)}</span><button type="button" class="toast-close" aria-label="Cerrar aviso">${I.x}</button>`;
    box.appendChild(el);
    requestAnimationFrame(() => el.classList.add('in'));
    const quitar = () => { el.classList.remove('in'); setTimeout(() => el.remove(), 250); };
    // Los errores duran mas para dar tiempo a leerlos
    let t = setTimeout(quitar, type === 'error' ? Math.max(ms, 7000) : ms);
    el.addEventListener('click', quitar);
    el.addEventListener('mouseenter', () => clearTimeout(t));
    el.addEventListener('mouseleave', () => { t = setTimeout(quitar, 2500); });
  }
  $$('#flash, #flash2').forEach((f) => toast(f.dataset.texto, f.dataset.tipo, 4500));

  /* ---------------- Modales ---------------- */
  function abrir(w, origen) {
    w._origen = origen || document.activeElement;
    w.hidden = false;
    requestAnimationFrame(() => w.classList.add('in'));
    setTimeout(() => ($('input:not([type=hidden]):not([disabled]),select,textarea', w) || $('button', w))?.focus(), 50);
  }
  function cerrar(w) {
    w.classList.remove('in');
    setTimeout(() => { w.hidden = true; if (w.dataset.temporal) w.remove(); }, 180);
    // Regresa el foco a donde estaba el usuario antes de abrir el modal
    if (w._origen && document.contains(w._origen)) w._origen.focus();
  }
  const enfocables = (r) => $$('a[href],button:not([disabled]),input:not([type=hidden]):not([disabled]),select:not([disabled]),textarea:not([disabled])', r).filter((el) => el.offsetParent !== null);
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

  /* ---------------- Menu movil ---------------- */
  function menu(abierto) {
    $('#tbNav')?.classList.toggle('open', abierto);
    const b = $('[data-act=menu]');
    if (b) { b.setAttribute('aria-expanded', String(abierto)); b.setAttribute('aria-label', abierto ? 'Cerrar menú' : 'Abrir menú'); }
  }
  $$('.tb-nav a.active').forEach((a) => a.setAttribute('aria-current', 'page'));

  /* ---------------- Clicks globales ---------------- */
  document.addEventListener('click', (e) => {
    const act = e.target.closest('[data-act]');
    if (act && act.dataset.act === 'theme') applyTheme(getTheme() === 'dark' ? 'light' : 'dark');
    if (act && act.dataset.act === 'menu') menu(!$('#tbNav')?.classList.contains('open'));
    else if ($('#tbNav.open') && (!e.target.closest('#tbNav') || e.target.closest('#tbNav a'))) menu(false);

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
        abrir(w, abre);
      }
    }
    const wrap = e.target.closest('.modal-wrap');
    if (wrap && !wrap.dataset.temporal && (e.target === wrap || e.target.closest('[data-close]'))) cerrar(wrap);

    const t = e.target.closest('[data-toast]');
    if (t) { e.preventDefault(); toast(t.dataset.toast, t.dataset.toastTipo || 'warning'); }

    const href = e.target.closest('[data-href]');
    if (href && !e.target.closest('a, form')) {
      // Ctrl/Cmd + clic abre en otra pestana, como un enlace normal
      if (e.ctrlKey || e.metaKey) window.open(href.dataset.href, '_blank'); else location.href = href.dataset.href;
    }

    // Mostrar / ocultar contrasena
    const eye = e.target.closest('[data-eye]');
    if (eye) {
      const inp = eye.parentElement.querySelector('input');
      inp.type = inp.type === 'password' ? 'text' : 'password';
      const oculta = inp.type === 'password';
      eye.innerHTML = oculta ? I.eye : I.eyeOff;
      eye.setAttribute('aria-label', oculta ? 'Mostrar contraseña' : 'Ocultar contraseña');
      eye.setAttribute('aria-pressed', String(!oculta));
    }

    // Seleccion de horario (agendar): marca el boton y habilita "Continuar"
    const slot = e.target.closest('[data-h]');
    if (slot) {
      $$('.slot.on').forEach((s) => { s.classList.remove('on'); s.setAttribute('aria-pressed', 'false'); });
      slot.classList.add('on');
      slot.setAttribute('aria-pressed', 'true');
      const h = $('#horaSel'); if (h) h.value = slot.dataset.h;
      const c = $('#cont'); if (c) { c.disabled = false; c.textContent = `Continuar con las ${slot.dataset.h}`; }
      const ay = $('#contAyuda'); if (ay) ay.hidden = true;
    }
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      if ($('#tbNav.open')) { menu(false); $('[data-act=menu]')?.focus(); }
      // Cierra solo el modal de arriba; uno temporal (confirmacion) responde como "Volver"
      const w = $$('.modal-wrap.in').pop();
      if (w) { if (w.dataset.temporal) $('[data-r="0"]', w)?.click(); else cerrar(w); }
    }
    if (e.key === 'Tab') {
      const w = $$('.modal-wrap.in').pop();
      if (!w) return;
      const els = enfocables(w);
      if (!els.length) return;
      const ini = els[0], fin = els[els.length - 1];
      if (e.shiftKey && (document.activeElement === ini || !w.contains(document.activeElement))) { e.preventDefault(); fin.focus(); }
      else if (!e.shiftKey && (document.activeElement === fin || !w.contains(document.activeElement))) { e.preventDefault(); ini.focus(); }
    }
  });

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
    if (f) { f.classList.remove('has-error'); const er = $('.field-err', f); if (er) er.textContent = ''; e.target.removeAttribute('aria-invalid'); }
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
  /* ---------------- Errores de formulario ---------------- */
  // Liga cada mensaje de error con su campo (lectores de pantalla) y lleva el foco al primero
  $$('.field.has-error').forEach((f, i) => {
    const inp = $('input:not([type=hidden]),select,textarea', f);
    const er = $('.field-err', f);
    if (!inp) return;
    inp.setAttribute('aria-invalid', 'true');
    if (er) { er.id = er.id || `err-${inp.id || i}`; inp.setAttribute('aria-describedby', er.id); }
  });
  const primerError = $('.field.has-error input:not([type=hidden]), .field.has-error select, .field.has-error textarea');
  if (primerError) setTimeout(() => primerError.focus(), 80);

  // Confirmar contrasena: avisa en cuanto no coinciden (el servidor vuelve a validar)
  [['pwd', 'pwdconf'], ['nueva', 'confirmar']].forEach(([a, b]) => {
    const p1 = document.getElementById(a), p2 = document.getElementById(b);
    if (!p1 || !p2 || p2.type !== 'password') return;
    const campo = p2.closest('.field');
    let aviso = $('.field-err', campo);
    const revisar = () => {
      if (!p2.value) return;
      const mal = p1.value !== p2.value;
      if (mal && !aviso) { aviso = document.createElement('small'); aviso.className = 'field-err'; aviso.id = `err-${b}`; campo.appendChild(aviso); }
      if (aviso) aviso.textContent = mal ? 'Las contraseñas no coinciden.' : '';
      campo.classList.toggle('has-error', mal);
      if (mal) { p2.setAttribute('aria-invalid', 'true'); p2.setAttribute('aria-describedby', aviso.id); } else p2.removeAttribute('aria-invalid');
    };
    p2.addEventListener('blur', revisar);
    p1.addEventListener('change', revisar);
  });

  /* ---------------- Agendar: llevar al siguiente paso ---------------- */
  // Tras elegir servicio o dia la pagina se recarga; en pantallas angostas el siguiente paso
  // queda abajo, asi que se desplaza hasta el y le pasa el foco.
  document.addEventListener('click', (e) => {
    if (e.target.closest('a.svc-opt')) try { sessionStorage.setItem('nogal_paso', 'dia'); } catch (er) { /* sin almacenamiento */ }
  });
  if ($('#paso-horario') && !primerError) {
    let pedido = null;
    try { pedido = sessionStorage.getItem('nogal_paso'); sessionStorage.removeItem('nogal_paso'); } catch (e) { /* sin almacenamiento */ }
    const paso = new URLSearchParams(location.search).has('fecha') ? $('#paso-horario') : pedido === 'dia' ? $('#paso-dia') : null;
    if (paso) {
      paso.focus({ preventScroll: true });
      // Se espera a que carguen fuentes e imagenes para que la posicion sea la definitiva
      const ir = () => setTimeout(() => {
        const r = paso.getBoundingClientRect();
        if (r.top < 0 || r.top > window.innerHeight * 0.6) paso.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 60);
      if (document.readyState === 'complete') ir(); else window.addEventListener('load', ir, { once: true });
    }
  }
})();
