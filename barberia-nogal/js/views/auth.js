/* Vistas públicas: inicio de sesión, registro, verificación, recuperación y página de inicio. */
(function () {
  const { esc, $ } = U;
  const { I } = UI;
  const V = (window.Views = window.Views || {});

  const authLayout = (card) => `
    <div class="auth">
      <aside class="auth-side">
        <img src="assets/logo.png" alt="Barbería Nogal" class="auth-logo">
        <h2 class="auth-tag">Tu próximo corte, a un clic.</h2>
        <small class="auth-foot">© ${new Date().getFullYear()} Barbería · Sistema gestor de citas</small>
      </aside>
      <section class="auth-main">
        <img src="assets/logo.png" alt="" class="auth-logo-sm">
        <div class="card auth-card">${card}</div>
      </section>
    </div>`;

  /* RF-02 Inicio de sesión */
  V.login = function (root) {
    root.innerHTML = authLayout(`
      <a href="#/inicio" class="icon-btn back" title="Cancelar">${I.back}</a>
      <h1>Inicia sesión</h1>
      <p class="muted">Ingresa tu correo y contraseña para agendar tu cita.</p>
      <form id="f" novalidate>
        <div class="field"><label for="correo">Correo electrónico *</label><input id="correo" type="email" required placeholder="tu@correo.com" autocomplete="email"></div>
        ${UI.pwdField('pwd', 'Contraseña')}
        <div class="form-alert" id="alert" hidden></div>
        <div class="row-end"><a href="#/recuperar" class="link">¿Olvidaste tu contraseña?</a></div>
        <button class="btn btn-primary btn-block-sm center-btn" type="submit">Iniciar sesión</button>
        <p class="center sm muted">¿No tienes una cuenta? <a href="#/registro" class="link">Regístrate aquí</a></p>
      </form>
      <details class="demo">
        <summary>Cuentas de demostración</summary>
        <div class="demo-grid">
          <button type="button" data-demo="cliente@nogal.com|Cliente123"><b>Cliente</b><span>cliente@nogal.com</span></button>
          <button type="button" data-demo="luis@nogal.com|Barbero123"><b>Barbero</b><span>luis@nogal.com</span></button>
          <button type="button" data-demo="admin@nogal.com|Admin123"><b>Administrador</b><span>admin@nogal.com</span></button>
          <button type="button" data-demo="inactivo@nogal.com|Cliente123"><b>Cuenta inactiva</b><span>inactivo@nogal.com</span></button>
        </div>
        <p class="sm muted">Contraseñas: Cliente123 · Barbero123 · Admin123</p>
      </details>`);

    const f = $('#f', root), alert = $('#alert', root);
    root.addEventListener('click', (e) => {
      const d = e.target.closest('[data-demo]');
      if (!d) return;
      const [c, p] = d.dataset.demo.split('|');
      $('#correo', root).value = c; $('#pwd', root).value = p;
    });
    f.addEventListener('submit', async (e) => {
      e.preventDefault();
      UI.clearErrors(f); alert.hidden = true;
      if (!UI.validateRequired(f)) return;
      const btn = $('button[type=submit]', f); btn.disabled = true;
      const r = await UI.withLoading(() => Store.login($('#correo', root).value.trim(), $('#pwd', root).value));
      btn.disabled = false;
      if (!r.ok) {
        alert.hidden = false;
        alert.innerHTML = esc(r.msg) + (r.noVerificado ? ` <a class="link" href="#/verificar?correo=${encodeURIComponent(r.correo)}">Verificar ahora</a>` : '');
        return;
      }
      UI.toast(`¡Hola, ${r.user.nombre.split(' ')[0]}!`, 'success');
      location.hash = '#/';
    });
  };

  /* RF-01 Registro */
  V.registro = function (root) {
    root.innerHTML = authLayout(`
      <a href="#/login" class="icon-btn back" title="Volver">${I.back}</a>
      <h1>Crea tu cuenta</h1>
      <p class="muted">Regístrate para reservar y consultar tus citas.</p>
      <form id="f" novalidate>
        <div class="field"><label for="nombre">Nombre completo *</label><input id="nombre" required placeholder="Ej. Jorge Ramírez" maxlength="80" autocomplete="name"></div>
        <div class="field"><label for="correo">Correo electrónico *</label><input id="correo" type="email" required placeholder="tu@correo.com" autocomplete="email"></div>
        ${UI.pwdField('pwd', 'Contraseña', '<small class="hint">Mínimo 8 caracteres, con letras y números.</small>')}
        ${UI.pwdField('pwdconf', 'Confirmar contraseña')}
        <div class="form-alert" id="alert" hidden></div>
        <button class="btn btn-primary center-btn" type="submit">Crear cuenta</button>
        <p class="center sm muted">¿Ya tienes una cuenta? <a href="#/login" class="link">Inicia sesión</a></p>
      </form>`);

    const f = $('#f', root), alert = $('#alert', root);
    f.addEventListener('submit', async (e) => {
      e.preventDefault();
      UI.clearErrors(f); alert.hidden = true;
      let valid = UI.validateRequired(f);
      const nombre = $('#nombre', root), correo = $('#correo', root), pwd = $('#pwd', root), conf = $('#pwdconf', root);
      if (nombre.value.trim() && nombre.value.trim().length < 3) { UI.fieldError(nombre, 'Escribe tu nombre completo.'); valid = false; }
      if (correo.value.trim() && !U.validEmail(correo.value.trim())) { UI.fieldError(correo, 'Escribe un correo válido.'); valid = false; }
      if (pwd.value && !(pwd.value.length >= 8 && /[a-zA-Z]/.test(pwd.value) && /\d/.test(pwd.value))) { UI.fieldError(pwd, 'Mínimo 8 caracteres, con letras y números.'); valid = false; }
      if (conf.value && conf.value !== pwd.value) { UI.fieldError(conf, 'Las contraseñas no coinciden.'); valid = false; }
      if (!valid) return;
      const r = await UI.withLoading(() => Store.registrar({ nombre: nombre.value.trim(), correo: correo.value.trim(), password: pwd.value }));
      if (!r.ok) { alert.hidden = false; alert.textContent = r.msg; return; }
      location.hash = `#/verificar?correo=${encodeURIComponent(r.user.correo)}`;
    });
  };

  /* Verificación de correo (Req. de confiabilidad) — simulada */
  V.verificar = function (root) {
    const correo = U.query().correo || '';
    root.innerHTML = authLayout(`
      <div class="verify-ic">${I.mail}</div>
      <h1>Verifica tu correo</h1>
      <p class="muted">Enviamos un enlace de verificación a <b>${esc(correo)}</b>. Ábrelo para activar tu cuenta y poder agendar.</p>
      <div class="note">${I.info}<span>En este prototipo no se envían correos. Usa el botón para simular que abriste el enlace.</span></div>
      <button class="btn btn-primary center-btn" id="ver">Simular verificación</button>
      <p class="center sm muted"><a href="#/login" class="link">Volver a iniciar sesión</a></p>`);
    $('#ver', root).addEventListener('click', async () => {
      const r = await UI.withLoading(() => Store.verificarCorreo(correo));
      if (!r.ok) return UI.toast(r.msg, 'error');
      UI.toast('Tu correo fue verificado. Ya puedes iniciar sesión.', 'success');
      location.hash = '#/login';
    });
  };

  /* Restablecer contraseña — simulado */
  V.recuperar = function (root) {
    root.innerHTML = authLayout(`
      <a href="#/login" class="icon-btn back" title="Volver">${I.back}</a>
      <h1>Restablecer contraseña</h1>
      <p class="muted">Escribe el correo de tu cuenta y te enviaremos un enlace para crear una nueva contraseña.</p>
      <form id="f" novalidate>
        <div class="field"><label for="correo">Correo electrónico *</label><input id="correo" type="email" required placeholder="tu@correo.com"></div>
        <button class="btn btn-primary center-btn" type="submit">Enviar enlace</button>
        <p class="center sm muted"><a href="#/login" class="link">Volver a iniciar sesión</a></p>
      </form>`);
    const f = $('#f', root);
    f.addEventListener('submit', async (e) => {
      e.preventDefault(); UI.clearErrors(f);
      if (!UI.validateRequired(f)) return;
      const c = $('#correo', root);
      if (!U.validEmail(c.value.trim())) return UI.fieldError(c, 'Escribe un correo válido.');
      await UI.withLoading(() => true);
      // Mensaje genérico para no revelar qué correos existen
      UI.toast('Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.', 'info', 5000);
      location.hash = '#/login';
    });
  };

  /* Página pública: servicios, barberos, precios y contacto */
  V.inicio = function (root, ses) {
    const db = Store.db;
    const servicios = db.servicios.filter((s) => s.activo);
    const barberos = db.usuarios.filter((u) => u.rol === 'barbero' && u.activo);
    const cta = ses ? '#/cliente/agendar' : '#/login';
    root.innerHTML = UI.shell(ses, '', `
      <section class="hero">
        <div><h1>Tu próximo corte, a un clic.</h1><p>Elige tu servicio, el día y la hora. Nosotros asignamos al barbero disponible.</p>
        <a class="btn btn-primary btn-lg" href="${cta}">Agendar cita</a></div>
        <img src="assets/logo.png" alt="Barbería Nogal">
      </section>
      <section id="servicios" class="section"><h2>Servicios</h2>
        <div class="grid-cards">${servicios.map((s) => `<div class="card svc-card"><div class="svc-ic">${I.scissors}</div><h3>${esc(s.nombre)}</h3><p class="muted sm">${esc(s.descripcion)}</p><div class="svc-meta"><span>${I.clock} ${s.duracion} min</span><b>${U.money(s.precio)}</b></div></div>`).join('')}</div>
      </section>
      <section id="barberos" class="section"><h2>Barberos</h2>
        <div class="grid-cards">${barberos.map((b) => `<div class="card barber-card"><span class="avatar avatar-lg">${esc(U.initials(b.nombre))}</span><div><h3>${esc(b.nombre)}</h3><p class="muted sm">${(b.servicios || []).map((id) => Store.servicio(id)?.nombre).filter(Boolean).join(' · ') || 'Sin servicios asignados'}</p></div></div>`).join('')}</div>
      </section>
      <section id="precios" class="section"><h2>Precios</h2>
        <div class="card"><table class="table"><thead><tr><th>Servicio</th><th>Duración</th><th class="r">Precio</th></tr></thead><tbody>
        ${servicios.map((s) => `<tr><td>${esc(s.nombre)}</td><td>${s.duracion} min</td><td class="r"><b>${U.money(s.precio)}</b></td></tr>`).join('')}</tbody></table></div>
      </section>
      <section id="contacto" class="section"><h2>Contacto</h2>
        <div class="grid-cards">
          <div class="card contact"><span>${I.pin}</span><div><b>Dirección</b><p class="muted sm">[Dirección de la barbería]</p></div></div>
          <div class="card contact"><span>${I.phone}</span><div><b>Teléfono</b><p class="muted sm">[Teléfono de la barbería]</p></div></div>
          <div class="card contact"><span>${I.clockL}</span><div><b>Horario</b><p class="muted sm">Lunes a sábado, 9:00 a 20:00</p></div></div>
        </div>
      </section>`);
    const s = U.query().s;
    if (s) setTimeout(() => document.getElementById(s)?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 30);
  };
})();
