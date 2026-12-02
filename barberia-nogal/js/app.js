/* Enrutador por hash y control de acceso por rol. */
(function () {
  const HOME = { cliente: '#/cliente/agendar', barbero: '#/barbero/agenda', admin: '#/admin/citas' };

  // [patrón, vista, rol requerido (null = público, 'guest' = solo sin sesión)]
  const ROUTES = [
    [/^\/login$/, 'login', 'guest'],
    [/^\/registro$/, 'registro', 'guest'],
    [/^\/verificar$/, 'verificar', 'guest'],
    [/^\/recuperar$/, 'recuperar', 'guest'],
    [/^\/inicio$/, 'inicio', null],
    [/^\/cliente\/agendar$/, 'agendar', 'cliente'],
    [/^\/cliente\/citas$/, 'misCitas', 'cliente'],
    [/^\/barbero\/agenda$/, 'agenda', 'barbero'],
    [/^\/barbero\/cita\/(\d+)$/, 'citaBarbero', 'barbero'],
    [/^\/barbero\/horario$/, 'horarioBarbero', 'barbero'],
    [/^\/admin\/citas$/, 'adminCitas', 'admin'],
    [/^\/admin\/cita\/(\d+)$/, 'adminCita', 'admin'],
    [/^\/admin\/usuarios$/, 'adminUsuarios', 'admin'],
    [/^\/admin\/usuarios\/(\d+)$/, 'adminUsuario', 'admin'],
    [/^\/admin\/servicios$/, 'adminServicios', 'admin'],
    [/^\/admin\/horarios$/, 'adminHorarios', 'admin'],
    [/^\/admin\/bloqueos$/, 'adminBloqueos', 'admin'],
  ];

  function render() {
    const path = (location.hash.slice(1) || '/').split('?')[0];
    const s = Store.getSession();
    if (s && s.expired) UI.toast('Tu sesión expiró por inactividad. Inicia sesión de nuevo.', 'warning');
    const me = s && s.user;

    // Raíz: si no hay sesión, la primera pantalla es Inicio de sesión (RF-02)
    if (path === '/' || path === '') { location.replace(me ? HOME[me.rol] : '#/login'); return; }

    const route = ROUTES.find(([re]) => re.test(path));
    if (!route) { location.replace(me ? HOME[me.rol] : '#/login'); return; }
    const [re, view, rol] = route;
    if (rol === 'guest' && me) { location.replace(HOME[me.rol]); return; }
    if (rol && rol !== 'guest') {
      if (!me) { location.replace('#/login'); return; }
      if (me.rol !== rol) { UI.toast('No tienes acceso a esa sección', 'warning'); location.replace(HOME[me.rol]); return; }
    }

    // Raíz nueva en cada render para no acumular listeners
    const app = document.getElementById('app');
    const root = document.createElement('div');
    root.className = 'view';
    app.replaceChildren(root);
    window.scrollTo(0, 0);
    const params = path.match(re).slice(1);
    Views[view](root, me, ...params);
  }

  window.addEventListener('hashchange', render);
  window.App = { render };
  render();
})();
