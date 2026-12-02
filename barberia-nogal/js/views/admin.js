/* Vistas del administrador: citas (RF-18..20), usuarios (RF-10..13), servicios (RF-14), horarios (RF-15/16), bloqueos (RF-17). */
(function () {
  const { esc, $, $$ } = U;
  const { I } = UI;
  const V = (window.Views = window.Views || {});
  const barberos = () => Store.db.usuarios.filter((u) => u.rol === 'barbero');
  const opt = (v, t, sel) => `<option value="${esc(v)}" ${String(sel) === String(v) ? 'selected' : ''}>${esc(t)}</option>`;

  /** Lista de citas con enlace (para avisos de conflicto) */
  const listaCitas = (citas) => `<ul class="conf-list">${citas.map((c) => `<li><a class="link" href="#/admin/cita/${c.id}">${U.fechaCorta(c.fecha)} · ${c.hora}</a> — ${esc(Store.servicio(c.servicioId)?.nombre)} · ${esc(Store.user(c.clienteId)?.nombre)}</li>`).join('')}</ul>`;

  /* ------------------------------------------------------------ */
  /* RF-18 Consultar todas las citas                               */
  /* ------------------------------------------------------------ */
  V.adminCitas = function (root, me) {
    const q = U.query();
    const st = { fecha: q.fecha || '', barbero: q.barbero || '', cliente: '', servicio: '', estado: q.estado || '', page: 1 };
    const SIZE = 10;

    function filtrar() {
      const txt = st.cliente.trim().toLowerCase();
      return Store.db.citas.filter((c) => (!st.fecha || c.fecha === st.fecha)
        && (!st.barbero || c.barberoId === Number(st.barbero))
        && (!st.servicio || c.servicioId === Number(st.servicio))
        && (!st.estado || c.estado === st.estado)
        && (!txt || (Store.user(c.clienteId)?.nombre || '').toLowerCase().includes(txt)))
        .sort((a, b) => {
          // Primero las próximas (la más cercana arriba), luego las pasadas (la más reciente arriba)
          const n = Date.now(), sa = U.stamp(a.fecha, a.hora), sb = U.stamp(b.fecha, b.hora);
          const fa = sa >= n, fb = sb >= n;
          if (fa !== fb) return fa ? -1 : 1;
          return fa ? sa - sb : sb - sa;
        });
    }

    function tabla() {
      const pg = UI.paginate(filtrar(), st.page, SIZE);
      if (!pg.total) return UI.emptyState('No hay citas con esos filtros');
      return `<div class="table-wrap"><table class="table hover">
        <thead><tr><th>Cliente</th><th>Servicio</th><th>Barbero</th><th>Fecha</th><th>Hora</th><th>Estado</th><th></th></tr></thead>
        <tbody>${pg.rows.map((c) => `<tr data-href="#/admin/cita/${c.id}">
          <td>${esc(Store.user(c.clienteId)?.nombre)}</td><td>${esc(Store.servicio(c.servicioId)?.nombre)}</td><td>${esc(Store.user(c.barberoId)?.nombre)}</td>
          <td>${U.fechaCorta(c.fecha)}</td><td>${c.hora}</td><td>${UI.badge(c.estado)}</td><td class="r"><a class="link" href="#/admin/cita/${c.id}">Ver</a></td></tr>`).join('')}
        </tbody></table></div>${UI.pager(pg)}`;
    }

    root.innerHTML = UI.shell(me, '#/admin/citas', `
      <div class="page-head"><h1>Citas</h1><p class="muted">Todas las citas del sistema.</p></div>
      <div class="card filters">
        <div class="field"><label>Fecha</label><input type="date" id="fFecha" value="${st.fecha}"></div>
        <div class="field"><label>Barbero</label><select id="fBarbero"><option value="">Todos</option>${barberos().map((b) => opt(b.id, b.nombre, st.barbero)).join('')}</select></div>
        <div class="field"><label>Cliente</label><input id="fCliente" placeholder="Buscar por nombre"></div>
        <div class="field"><label>Servicio</label><select id="fServicio"><option value="">Todos</option>${Store.db.servicios.map((s) => opt(s.id, s.nombre)).join('')}</select></div>
        <div class="field"><label>Estado</label><select id="fEstado"><option value="">Todos</option>${['Confirmada', 'Atendida', 'No asistió', 'Cancelada'].map((e) => opt(e, e, st.estado)).join('')}</select></div>
        <button class="btn btn-ghost btn-sm" id="clr">Limpiar</button>
      </div>
      <div class="card" id="tbl">${tabla()}</div>`);

    const upd = () => { st.page = 1; $('#tbl', root).innerHTML = tabla(); };
    let tmr;
    root.addEventListener('input', (e) => {
      const map = { fFecha: 'fecha', fBarbero: 'barbero', fCliente: 'cliente', fServicio: 'servicio', fEstado: 'estado' };
      if (!map[e.target.id]) return;
      st[map[e.target.id]] = e.target.value;
      clearTimeout(tmr); tmr = setTimeout(upd, e.target.id === 'fCliente' ? 250 : 0); // evita consultas repetidas
    });
    root.addEventListener('click', (e) => {
      if (e.target.id === 'clr') { Object.assign(st, { fecha: '', barbero: '', cliente: '', servicio: '', estado: '' }); $$('.filters input,.filters select', root).forEach((i) => (i.value = '')); upd(); }
      const p = e.target.closest('[data-page]');
      if (p && !p.disabled) { st.page = Number(p.dataset.page); $('#tbl', root).innerHTML = tabla(); }
      const tr = e.target.closest('tr[data-href]');
      if (tr && !e.target.closest('a')) location.hash = tr.dataset.href;
    });
  };

  /* ------------------------------------------------------------ */
  /* Detalle de cita · RF-19 cancelar · RF-20 reasignar            */
  /* ------------------------------------------------------------ */
  V.adminCita = function (root, me, id) {
    const c = Store.cita(id);
    if (!c) { root.innerHTML = UI.shell(me, '#/admin/citas', `<a href="#/admin/citas" class="back-link">${I.left} Volver a citas</a>${UI.emptyState('Cita no encontrada')}`); return; }
    const s = Store.servicio(c.servicioId), cl = Store.user(c.clienteId), b = Store.user(c.barberoId);
    const fin = U.fromMin(U.toMin(c.hora) + c.duracion);
    const item = (ic, lbl, val) => `<div class="info-item"><span class="info-ic">${ic}</span><div><small>${lbl}</small><b>${val}</b></div></div>`;
    const confirmada = c.estado === 'Confirmada';
    const iniciada = U.stamp(c.fecha, c.hora) <= Date.now();
    const puedeResultado = c.estado !== 'Cancelada' && iniciada;

    root.innerHTML = UI.shell(me, '#/admin/citas', `
      <a href="#/admin/citas" class="back-link">${I.left} Volver a citas</a>
      <div class="row-between wrap gap head-actions"><h1>Detalle de cita</h1>
        <div class="btn-row">
          ${puedeResultado ? `<button class="btn btn-ghost" id="res">${c.estado === 'Confirmada' ? 'Registrar resultado' : 'Corregir resultado'}</button>` : ''}
          ${confirmada ? `<button class="btn btn-outline" id="reas">Reasignar barbero</button><button class="btn btn-danger" id="canc">Cancelar cita</button>` : ''}
        </div></div>
      <div class="detail">
        <div class="card">
          <div class="card-title row-between"><h2>${esc(s.nombre)}</h2>${UI.badge(c.estado)}</div>
          <div class="info-grid">
            ${item(I.userL, 'Cliente', esc(cl?.nombre))}${item(I.phone, 'Teléfono', esc(cl?.telefono || 'No registrado'))}
            ${item(I.mail, 'Correo electrónico', esc(cl?.correo))}${item(I.scissors, 'Servicio', `${esc(s.nombre)} · ${c.duracion} min`)}
            ${item(I.userL, 'Barbero asignado', esc(b?.nombre))}${item(I.cal, 'Fecha y hora', `${U.fechaCorta(c.fecha)} · ${c.hora} – ${fin}`)}
          </div>
          ${c.estado === 'Cancelada' ? `<div class="banner red"><b>Cita cancelada</b><span>Motivo: ${esc(c.motivo || 'Sin motivo')}</span></div>` : ''}
        </div>
        <div class="card side"><h3>Historial</h3>
          <ol class="timeline">${c.historial.map((h, i) => `<li class="${i === c.historial.length - 1 ? 'last' : ''}"><b>${esc(h.txt)}</b><small>${U.fechaHora(h.ts)}</small></li>`).join('')}</ol>
        </div>
      </div>`);

    root.addEventListener('click', async (e) => {
      const t = e.target.closest('button');
      if (!t) return;
      if (t.id === 'canc') {
        await UI.modal({
          title: 'Cancelar cita',
          body: `<p class="muted">Se cancelará la cita de <b>${esc(cl.nombre)}</b> del ${U.fechaCorta(c.fecha)} a las ${c.hora}. El horario quedará libre.</p>
            <div class="field"><label for="mot">Motivo de cancelación *</label><textarea id="mot" rows="3" maxlength="200" required placeholder="Ej. El barbero se reportó enfermo"></textarea></div>`,
          actions: [{ label: 'Volver', value: null }, {
            label: 'Cancelar cita', cls: 'btn-danger', onClick: async (w) => {
              const m = $('#mot', w);
              if (!m.value.trim()) { UI.fieldError(m, 'Debes capturar un motivo.'); return false; }
              const r = Store.cancelarAdmin(c.id, me, m.value);
              UI.toast(r.ok ? 'La cita fue cancelada correctamente' : r.msg, r.ok ? 'success' : 'error');
              App.render();
            },
          }],
        });
      }
      if (t.id === 'reas') {
        const lista = Store.barberosParaReasignar(c.id);
        if (!lista.length) return UI.toast('No hay barberos disponibles en este horario', 'warning');
        await UI.modal({
          title: 'Reasignar barbero',
          body: `<p class="muted sm">Solo se muestran barberos activos, con el servicio <b>${esc(s.nombre)}</b> y libres el ${U.fechaCorta(c.fecha)} a las ${c.hora}. La fecha y hora no cambian.</p>
            <div class="field"><label for="nb">Nuevo barbero *</label><select id="nb" required>${lista.map((x) => opt(x.id, x.nombre)).join('')}</select></div>
            <div class="field"><label for="mr">Motivo</label><input id="mr" maxlength="150" placeholder="Ej. ${esc(b.nombre)} no estaba disponible"></div>`,
          actions: [{ label: 'Volver', value: null }, {
            label: 'Reasignar', cls: 'btn-primary', onClick: async (w) => {
              const r = Store.reasignar(c.id, $('#nb', w).value, me, $('#mr', w).value.trim());
              UI.toast(r.ok ? `La cita fue reasignada a ${r.barbero.nombre}` : r.msg, r.ok ? 'success' : 'error');
              App.render();
            },
          }],
        });
      }
      if (t.id === 'res') {
        await UI.modal({
          title: c.estado === 'Confirmada' ? 'Registrar resultado' : 'Corregir resultado',
          body: `<p class="muted sm">Como administrador puedes registrar o corregir el resultado aunque haya pasado el día de la cita.</p>
            <div class="field"><label for="rs">Resultado *</label><select id="rs">${['Atendida', 'No asistió'].map((x) => opt(x, x, c.estado)).join('')}</select></div>`,
          actions: [{ label: 'Volver', value: null }, {
            label: 'Guardar', cls: 'btn-primary', onClick: async (w) => {
              const r = Store.registrarResultado(c.id, me, $('#rs', w).value);
              UI.toast(r.ok ? 'El resultado de la cita fue registrado correctamente' : r.msg, r.ok ? 'success' : 'error');
              App.render();
            },
          }],
        });
      }
    });
  };

  /* ------------------------------------------------------------ */
  /* RF-10 Consultar usuarios · RF-11 Registrar                    */
  /* ------------------------------------------------------------ */
  V.adminUsuarios = function (root, me) {
    const st = { q: '', rol: '', estado: '', page: 1 };
    const SIZE = 8;

    function tabla() {
      const txt = st.q.trim().toLowerCase();
      const list = Store.db.usuarios.filter((u) => (!txt || u.nombre.toLowerCase().includes(txt))
        && (!st.rol || u.rol === st.rol) && (!st.estado || String(u.activo) === st.estado))
        .sort((a, b) => a.nombre.localeCompare(b.nombre));
      const pg = UI.paginate(list, st.page, SIZE);
      if (!pg.total) return UI.emptyState('No hay usuarios con esos filtros');
      return `<div class="table-wrap"><table class="table hover"><thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th></th></tr></thead>
        <tbody>${pg.rows.map((u) => `<tr data-href="#/admin/usuarios/${u.id}"><td><span class="avatar sm">${esc(U.initials(u.nombre))}</span> ${esc(u.nombre)}</td><td>${esc(u.correo)}</td><td>${UI.ROL[u.rol]}</td><td>${UI.badgeActivo(u.activo)}</td><td class="r"><a class="link" href="#/admin/usuarios/${u.id}">Ver</a></td></tr>`).join('')}</tbody></table></div>${UI.pager(pg)}`;
    }

    root.innerHTML = UI.shell(me, '#/admin/usuarios', `
      <div class="page-head row-between wrap"><div><h1>Usuarios</h1><p class="muted">Clientes, barberos y administradores.</p></div><button class="btn btn-primary" id="nuevo">${I.plus} Registrar usuario</button></div>
      <div class="card filters">
        <div class="field grow"><label>Nombre</label><input id="q" placeholder="Buscar por nombre"></div>
        <div class="field"><label>Rol</label><select id="rol"><option value="">Todos</option>${opt('cliente', 'Cliente')}${opt('barbero', 'Barbero')}${opt('admin', 'Administrador')}</select></div>
        <div class="field"><label>Estado</label><select id="estado"><option value="">Todos</option>${opt('true', 'Activo')}${opt('false', 'Inactivo')}</select></div>
      </div>
      <div class="card" id="tbl">${tabla()}</div>`);

    let tmr;
    root.addEventListener('input', (e) => {
      if (!['q', 'rol', 'estado'].includes(e.target.id)) return;
      st[e.target.id] = e.target.value; st.page = 1;
      clearTimeout(tmr); tmr = setTimeout(() => ($('#tbl', root).innerHTML = tabla()), e.target.id === 'q' ? 250 : 0);
    });
    root.addEventListener('click', async (e) => {
      const p = e.target.closest('[data-page]');
      if (p && !p.disabled) { st.page = Number(p.dataset.page); $('#tbl', root).innerHTML = tabla(); }
      const tr = e.target.closest('tr[data-href]');
      if (tr && !e.target.closest('a')) location.hash = tr.dataset.href;
      if (e.target.closest('#nuevo')) {
        await UI.modal({
          title: 'Registrar usuario',
          body: `<form id="fu" novalidate class="form-grid">
            <div class="field span2"><label for="un">Nombre *</label><input id="un" required maxlength="80"></div>
            <div class="field span2"><label for="uc">Correo electrónico *</label><input id="uc" type="email" required></div>
            <div class="field"><label for="ut">Teléfono *</label><input id="ut" required inputmode="numeric" data-digits="10" placeholder="10 dígitos"></div>
            <div class="field"><label for="ur">Rol *</label><select id="ur" required>${opt('barbero', 'Barbero')}${opt('admin', 'Administrador')}</select></div>
            <div class="field span2"><label for="up">Contraseña temporal *</label><input id="up" required value="Temp${Math.floor(1000 + Math.random() * 9000)}"><small class="hint">Compártela con el usuario para su primer acceso.</small></div>
            <div class="note span2">${I.info}<span>Un barbero nuevo no aparece en la disponibilidad hasta que le configures servicios y horario.</span></div></form>`,
          actions: [{ label: 'Cancelar', value: null }, {
            label: 'Registrar', cls: 'btn-primary', onClick: async (w) => {
              const f = $('#fu', w); UI.clearErrors(f);
              let valid = UI.validateRequired(f);
              const uc = $('#uc', w), ut = $('#ut', w);
              if (uc.value && !U.validEmail(uc.value.trim())) { UI.fieldError(uc, 'Escribe un correo válido.'); valid = false; }
              if (ut.value && ut.value.length !== 10) { UI.fieldError(ut, 'El teléfono debe tener 10 dígitos.'); valid = false; }
              if (!valid) return false;
              const r = Store.crearUsuario({ nombre: $('#un', w).value.trim(), correo: uc.value.trim(), telefono: ut.value, rol: $('#ur', w).value, password: $('#up', w).value });
              if (!r.ok) { UI.fieldError(uc, r.msg); UI.toast(r.msg, 'error'); return false; }
              UI.toast('El usuario fue registrado correctamente', 'success');
              $('#tbl', root).innerHTML = tabla();
            },
          }],
        });
      }
    });
  };

  /* ------------------------------------------------------------ */
  /* Detalle de usuario · RF-12 editar · RF-13 habilitar           */
  /* ------------------------------------------------------------ */
  V.adminUsuario = function (root, me, id) {
    const u = Store.user(id);
    if (!u) { root.innerHTML = UI.shell(me, '#/admin/usuarios', `<a href="#/admin/usuarios" class="back-link">${I.left} Volver a usuarios</a>${UI.emptyState('Usuario no encontrado')}`); return; }
    const citas = u.rol === 'barbero' ? Store.db.citas.filter((c) => c.barberoId === u.id) : Store.db.citas.filter((c) => c.clienteId === u.id);
    const fut = u.rol === 'barbero' ? Store.citasFuturasBarbero(u.id) : [];
    const h = Store.db.horarios[u.id];

    root.innerHTML = UI.shell(me, '#/admin/usuarios', `
      <a href="#/admin/usuarios" class="back-link">${I.left} Volver a usuarios</a>
      <div class="row-between wrap gap"><div class="user-head"><span class="avatar avatar-lg">${esc(U.initials(u.nombre))}</span><div><h1>${esc(u.nombre)}</h1><p class="muted">${UI.ROL[u.rol]} · ${UI.badgeActivo(u.activo)}</p></div></div>
        ${u.id !== me.id ? `<button class="btn ${u.activo ? 'btn-danger' : 'btn-primary'}" id="toggle">${u.activo ? 'Deshabilitar' : 'Habilitar'}</button>` : '<span class="muted sm">No puedes deshabilitar tu propia cuenta</span>'}</div>
      <div class="detail">
        <div class="card">
          <h3>Datos del usuario</h3>
          <form id="fe" novalidate class="form-grid">
            <div class="field span2"><label for="en">Nombre *</label><input id="en" required value="${esc(u.nombre)}" maxlength="80"></div>
            <div class="field span2"><label>Correo electrónico</label><input value="${esc(u.correo)}" disabled><small class="hint">El correo no se puede modificar.</small></div>
            <div class="field"><label for="et">Teléfono</label><input id="et" inputmode="numeric" data-digits="10" value="${esc(u.telefono || '')}"></div>
            <div class="field"><label for="er">Rol *</label><select id="er" ${u.id === me.id ? 'disabled' : ''}>${opt('cliente', 'Cliente', u.rol)}${opt('barbero', 'Barbero', u.rol)}${opt('admin', 'Administrador', u.rol)}</select></div>
            <div class="span2 btn-row end"><button class="btn btn-primary" type="submit">Guardar cambios</button></div>
          </form>
          <div id="warn"></div>
        </div>
        <div class="card side">
          <h3>Resumen</h3>
          <div class="sum-row"><span>Citas totales</span><b>${citas.length}</b></div>
          ${u.rol === 'barbero' ? `<div class="sum-row"><span>Citas futuras</span><b>${fut.length}</b></div>
            <div class="sum-row"><span>Horario</span><b>${h ? `${h.entrada} – ${h.salida}` : 'Sin configurar'}</b></div>
            <div class="sum-row"><span>Servicios</span><b>${(u.servicios || []).length || 'Ninguno'}</b></div>
            <a class="btn btn-outline btn-block" href="#/admin/horarios?b=${u.id}">Configurar horario y servicios</a>
            ${fut.length ? `<a class="btn btn-ghost btn-block" href="#/admin/citas?barbero=${u.id}&estado=Confirmada">Ver sus citas</a>` : ''}` : ''}
          ${u.rol === 'cliente' ? `<div class="sum-row"><span>Correo verificado</span><b>${u.verificado ? 'Sí' : 'No'}</b></div>` : ''}
        </div>
      </div>`);

    $('#fe', root).addEventListener('submit', (e) => {
      e.preventDefault();
      const f = e.target; UI.clearErrors(f); $('#warn', root).innerHTML = '';
      if (!UI.validateRequired(f)) return;
      const et = $('#et', root);
      if (et.value && et.value.length !== 10) return UI.fieldError(et, 'El teléfono debe tener 10 dígitos.');
      const r = Store.editarUsuario(u.id, { nombre: $('#en', root).value.trim(), telefono: et.value, rol: u.id === me.id ? u.rol : $('#er', root).value });
      if (!r.ok) {
        UI.toast(r.msg, 'warning');
        if (r.citas) $('#warn', root).innerHTML = `<div class="banner orange"><b>${esc(r.msg)}</b>${listaCitas(r.citas.slice(0, 8))}</div>`;
        return;
      }
      UI.toast('Los cambios se guardaron correctamente', 'success');
      App.render();
    });
    root.addEventListener('click', async (e) => {
      if (!e.target.closest('#toggle')) return;
      const yes = await UI.confirmDialog({ title: u.activo ? 'Deshabilitar usuario' : 'Habilitar usuario', text: u.activo ? `${u.nombre} ya no podrá iniciar sesión${u.rol === 'barbero' ? ' ni aparecerá en la disponibilidad' : ''}.` : `${u.nombre} podrá volver a iniciar sesión.`, ok: u.activo ? 'Deshabilitar' : 'Habilitar', danger: u.activo });
      if (!yes) return;
      const r = Store.cambiarEstado(u.id, me);
      if (!r.ok) {
        UI.toast(r.msg, 'warning');
        if (r.citas) $('#warn', root).innerHTML = `<div class="banner orange"><b>${esc(r.msg)}</b>${listaCitas(r.citas.slice(0, 8))}${r.citas.length > 8 ? `<a class="link" href="#/admin/citas?barbero=${u.id}&estado=Confirmada">Ver todas (${r.citas.length})</a>` : ''}</div>`;
        return;
      }
      UI.toast('El estado del usuario fue actualizado', 'success');
      App.render();
    });
  };

  /* ------------------------------------------------------------ */
  /* RF-14 Gestionar servicios                                     */
  /* ------------------------------------------------------------ */
  V.adminServicios = function (root, me) {
    const st = { page: 1 };
    function tabla() {
      const pg = UI.paginate([...Store.db.servicios].sort((a, b) => a.nombre.localeCompare(b.nombre)), st.page, 8);
      return `<div class="table-wrap"><table class="table"><thead><tr><th>Servicio</th><th>Duración</th><th>Precio</th><th>Estado</th><th class="r">Acciones</th></tr></thead>
        <tbody>${pg.rows.map((s) => `<tr><td><b>${esc(s.nombre)}</b><br><small class="muted">${esc(s.descripcion)}</small></td><td>${s.duracion} min</td><td>${U.money(s.precio)}</td><td>${UI.badgeActivo(s.activo)}</td>
          <td class="r nowrap"><button class="btn btn-ghost btn-sm" data-edit="${s.id}">Editar</button> <button class="btn btn-sm ${s.activo ? 'btn-outline-danger' : 'btn-outline'}" data-tog="${s.id}">${s.activo ? 'Deshabilitar' : 'Habilitar'}</button></td></tr>`).join('')}</tbody></table></div>${UI.pager(pg)}`;
    }
    function form(s = {}) {
      return UI.modal({
        title: s.id ? 'Editar servicio' : 'Nuevo servicio',
        body: `<form id="fs" novalidate class="form-grid">
          <div class="field span2"><label for="sn">Nombre *</label><input id="sn" required maxlength="60" value="${esc(s.nombre || '')}"></div>
          <div class="field"><label for="sd">Duración (minutos) *</label><input id="sd" required inputmode="numeric" data-digits="3" value="${s.duracion || ''}"></div>
          <div class="field"><label for="sp">Precio *</label><input id="sp" required inputmode="decimal" value="${s.precio ?? ''}" placeholder="0.00"></div>
          <div class="field span2"><label for="sx">Descripción</label><textarea id="sx" rows="2" maxlength="160">${esc(s.descripcion || '')}</textarea></div></form>`,
        actions: [{ label: 'Cancelar', value: null }, {
          label: 'Guardar', cls: 'btn-primary', onClick: async (w) => {
            const f = $('#fs', w); UI.clearErrors(f);
            if (!UI.validateRequired(f)) return false;
            const r = Store.guardarServicio({ id: s.id, nombre: $('#sn', w).value, duracion: $('#sd', w).value, precio: $('#sp', w).value.trim(), descripcion: $('#sx', w).value.trim() });
            if (!r.ok) { UI.toast(r.msg, 'error'); return false; }
            UI.toast(s.id ? 'El servicio fue actualizado correctamente' : 'El servicio fue registrado correctamente', 'success');
            $('#tbl', root).innerHTML = tabla();
          },
        }],
      });
    }
    root.innerHTML = UI.shell(me, '#/admin/servicios', `
      <div class="page-head row-between wrap"><div><h1>Servicios</h1><p class="muted">La duración define cuántos espacios ocupa en la agenda.</p></div><button class="btn btn-primary" id="nuevo">${I.plus} Nuevo servicio</button></div>
      <div class="card" id="tbl">${tabla()}</div>`);
    root.addEventListener('click', async (e) => {
      const t = e.target.closest('button');
      if (!t || t.disabled) return;
      if (t.id === 'nuevo') form();
      if (t.dataset.edit) form(Store.servicio(t.dataset.edit));
      if (t.dataset.page) { st.page = Number(t.dataset.page); $('#tbl', root).innerHTML = tabla(); }
      if (t.dataset.tog) {
        const s = Store.servicio(t.dataset.tog);
        const yes = await UI.confirmDialog({ title: s.activo ? 'Deshabilitar servicio' : 'Habilitar servicio', text: s.activo ? `"${s.nombre}" dejará de mostrarse a los clientes. Las citas ya agendadas se conservan.` : `"${s.nombre}" volverá a mostrarse a los clientes.`, ok: s.activo ? 'Deshabilitar' : 'Habilitar', danger: s.activo });
        if (!yes) return;
        Store.toggleServicio(s.id);
        UI.toast('El servicio fue actualizado correctamente', 'success');
        $('#tbl', root).innerHTML = tabla();
      }
    });
  };

  /* ------------------------------------------------------------ */
  /* RF-15 Horario laboral + servicios del barbero                 */
  /* ------------------------------------------------------------ */
  V.adminHorarios = function (root, me) {
    const lista = barberos();
    let sel = Number(U.query().b) || lista[0]?.id;
    const orden = [1, 2, 3, 4, 5, 6, 0];

    function render() {
      const b = Store.user(sel);
      const h = Store.db.horarios[sel] || { dias: [], entrada: '', salida: '', descansoIni: '', descansoFin: '' };
      root.innerHTML = UI.shell(me, '#/admin/horarios', `
        <div class="page-head"><h1>Horarios</h1><p class="muted">Días, horas de trabajo y servicios de cada barbero. Alimentan el calendario del cliente.</p></div>
        <div class="sched">
          <div class="card barber-list">${lista.map((x) => `<button class="bl-item ${x.id === sel ? 'on' : ''}" data-b="${x.id}"><span class="avatar sm">${esc(U.initials(x.nombre))}</span><span><b>${esc(x.nombre)}</b><small>${Store.db.horarios[x.id] ? `${Store.db.horarios[x.id].entrada} – ${Store.db.horarios[x.id].salida}` : 'Sin horario'}${x.activo ? '' : ' · Inactivo'}</small></span></button>`).join('')}</div>
          ${b ? `<div class="card">
            <h3>${esc(b.nombre)}</h3>
            ${!Store.db.horarios[sel] || !(b.servicios || []).length ? `<div class="note warn">${I.alert}<span>Este barbero no aparece en la disponibilidad hasta tener horario y al menos un servicio.</span></div>` : ''}
            <form id="fh" novalidate>
              <p class="eyebrow">Días laborales *</p>
              <div class="day-checks">${orden.map((d) => `<label class="chk"><input type="checkbox" name="dia" value="${d}" ${h.dias.includes(d) ? 'checked' : ''}><span>${U.DIAS_CORTO[d]}</span></label>`).join('')}</div>
              <div class="form-grid four">
                <div class="field"><label for="he">Hora de entrada *</label><input type="time" id="he" step="1800" value="${h.entrada}" required></div>
                <div class="field"><label for="hs">Hora de salida *</label><input type="time" id="hs" step="1800" value="${h.salida}" required></div>
                <div class="field"><label for="di">Inicio de descanso</label><input type="time" id="di" step="1800" value="${h.descansoIni}"></div>
                <div class="field"><label for="df">Fin de descanso</label><input type="time" id="df" step="1800" value="${h.descansoFin}"></div>
              </div>
              <p class="eyebrow">Servicios que realiza</p>
              <div class="day-checks">${Store.db.servicios.map((s) => `<label class="chk wide"><input type="checkbox" name="svc" value="${s.id}" ${(b.servicios || []).includes(s.id) ? 'checked' : ''}><span>${esc(s.nombre)}${s.activo ? '' : ' (inactivo)'}</span></label>`).join('')}</div>
              <div class="btn-row end"><button class="btn btn-primary" type="submit">Guardar horario</button></div>
            </form>
            <div id="warn"></div>
            <p class="eyebrow mt">Horario semanal actual</p>
            ${Store.db.horarios[sel] ? `<div class="week-mini">${orden.map((d) => `<div class="${h.dias.includes(d) ? 'on' : ''}"><small>${U.DIAS_CORTO[d]}</small><b>${h.dias.includes(d) ? `${h.entrada}<br>${h.salida}` : '—'}</b></div>`).join('')}</div>${h.descansoIni ? `<p class="sm muted">Descanso diario: ${h.descansoIni} – ${h.descansoFin}</p>` : ''}` : '<p class="muted sm">Sin horario configurado.</p>'}
          </div>` : UI.emptyState('No hay barberos registrados', '<a class="link" href="#/admin/usuarios">Registra uno en Usuarios</a>')}
        </div>`);
      const f = $('#fh', root);
      if (!f) return;
      f.addEventListener('submit', async (e) => {
        e.preventDefault(); UI.clearErrors(f);
        if (!UI.validateRequired(f)) return;
        const dias = $$('input[name=dia]:checked', f).map((i) => Number(i.value));
        const svcs = $$('input[name=svc]:checked', f).map((i) => Number(i.value));
        const r = await UI.withLoading(() => Store.guardarHorario(sel, { dias, entrada: $('#he', f).value, salida: $('#hs', f).value, descansoIni: $('#di', f).value, descansoFin: $('#df', f).value }, svcs), 300);
        if (!r.ok) return UI.toast(r.msg, 'error');
        UI.toast('El horario fue guardado correctamente', 'success');
        render();
        if (r.fuera.length) $('#warn', root).innerHTML = `<div class="banner orange"><b>${r.fuera.length} cita(s) quedaron fuera del nuevo horario.</b><span>Se conservan, pero revisa si conviene reasignarlas o cancelarlas:</span>${listaCitas(r.fuera.slice(0, 10))}</div>`;
      });
    }
    root.addEventListener('click', (e) => {
      const t = e.target.closest('[data-b]');
      if (t) { sel = Number(t.dataset.b); history.replaceState(null, '', `#/admin/horarios?b=${sel}`); render(); }
    });
    render();
  };

  /* ------------------------------------------------------------ */
  /* RF-17 Bloqueos                                                */
  /* ------------------------------------------------------------ */
  V.adminBloqueos = function (root, me) {
    const st = { page: 1, barbero: '' };
    const T = U.today();
    function tabla() {
      const list = Store.db.bloqueos.filter((b) => b.fechaFin >= T && (!st.barbero || b.barberoId === Number(st.barbero)))
        .sort((a, b) => a.fechaIni.localeCompare(b.fechaIni));
      const pg = UI.paginate(list, st.page, 8);
      if (!pg.total) return UI.emptyState('No hay bloqueos próximos');
      return `<div class="table-wrap"><table class="table"><thead><tr><th>Barbero</th><th>Fechas</th><th>Horario</th><th>Motivo</th><th></th></tr></thead>
        <tbody>${pg.rows.map((b) => `<tr><td>${esc(Store.user(b.barberoId)?.nombre)}</td><td>${b.fechaIni === b.fechaFin ? U.fechaCorta(b.fechaIni) : `${U.fechaCorta(b.fechaIni)} – ${U.fechaCorta(b.fechaFin)}`}</td><td>${b.horaIni ? `${b.horaIni} – ${b.horaFin}` : 'Día completo'}</td><td>${esc(b.motivo || '—')}</td><td class="r"><button class="btn btn-outline-danger btn-sm" data-del="${b.id}">Eliminar</button></td></tr>`).join('')}</tbody></table></div>${UI.pager(pg)}`;
    }
    root.innerHTML = UI.shell(me, '#/admin/bloqueos', `
      <div class="page-head"><h1>Bloqueos</h1><p class="muted">Vacaciones, incapacidades, días libres o eventos. Los horarios bloqueados no se ofrecen a los clientes.</p></div>
      <div class="two-col wide-right">
        <div class="card">
          <h3>Nuevo bloqueo</h3>
          <form id="fb" novalidate>
            <div class="field"><label for="bb">Barbero *</label><select id="bb" required><option value="">Selecciona…</option>${barberos().filter((b) => b.activo).map((b) => opt(b.id, b.nombre)).join('')}</select></div>
            <div class="form-grid">
              <div class="field"><label for="fi">Fecha inicio *</label><input type="date" id="fi" min="${T}" required></div>
              <div class="field"><label for="ff">Fecha fin *</label><input type="date" id="ff" min="${T}" required></div>
              <div class="field"><label for="hi">Hora inicio</label><input type="time" id="hi" step="1800"></div>
              <div class="field"><label for="hf">Hora fin</label><input type="time" id="hf" step="1800"></div>
            </div>
            <small class="hint">Deja las horas vacías para bloquear el día completo.</small>
            <div class="field"><label for="bm">Motivo</label><select id="bm">${['Vacaciones', 'Incapacidad', 'Día libre', 'Evento', 'Permiso', 'Otro'].map((m) => opt(m, m)).join('')}</select></div>
            <button class="btn btn-primary btn-block" type="submit">Crear bloqueo</button>
          </form>
        </div>
        <div class="card">
          <div class="row-between wrap gap"><h3>Próximos bloqueos</h3><select id="fbar" class="sm-select"><option value="">Todos los barberos</option>${barberos().map((b) => opt(b.id, b.nombre)).join('')}</select></div>
          <div id="tbl">${tabla()}</div>
        </div>
      </div>`);

    const f = $('#fb', root);
    $('#fi', root).addEventListener('change', (e) => { const ff = $('#ff', root); ff.min = e.target.value; if (!ff.value || ff.value < e.target.value) ff.value = e.target.value; });
    f.addEventListener('submit', async (e) => {
      e.preventDefault(); UI.clearErrors(f);
      if (!UI.validateRequired(f)) return;
      const data = { barberoId: $('#bb', f).value, fechaIni: $('#fi', f).value, fechaFin: $('#ff', f).value, horaIni: $('#hi', f).value, horaFin: $('#hf', f).value, motivo: $('#bm', f).value };
      let r = Store.crearBloqueo(data, me);
      if (!r.ok && r.conflictos) {
        const go = await UI.modal({
          title: 'El bloqueo choca con citas',
          wide: true,
          body: `<p class="muted">Estas ${r.conflictos.length} cita(s) confirmadas quedan dentro del bloqueo. Reasígnalas o cancélalas antes de continuar:</p>${listaCitas(r.conflictos)}
            <div class="note warn">${I.alert}<span>Si eliges cancelarlas, se registrará como motivo: "Bloqueo de agenda: ${esc(data.motivo)}".</span></div>`,
          actions: [{ label: 'Revisar citas una por una', value: 'revisar' }, { label: 'Cancelar citas y crear bloqueo', value: 'cancelar', cls: 'btn-danger' }],
        });
        if (go === 'revisar') { location.hash = `#/admin/citas?barbero=${data.barberoId}&estado=Confirmada`; return; }
        if (go !== 'cancelar') return;
        r = Store.crearBloqueo(data, me, true);
      }
      if (!r.ok) return UI.toast(r.msg, 'error');
      UI.toast(r.canceladas ? `Bloqueo creado. Se cancelaron ${r.canceladas} cita(s).` : 'El bloqueo fue creado correctamente', 'success');
      f.reset(); $('#tbl', root).innerHTML = tabla();
    });
    root.addEventListener('change', (e) => { if (e.target.id === 'fbar') { st.barbero = e.target.value; st.page = 1; $('#tbl', root).innerHTML = tabla(); } });
    root.addEventListener('click', async (e) => {
      const t = e.target.closest('button');
      if (!t) return;
      if (t.dataset.page && !t.disabled) { st.page = Number(t.dataset.page); $('#tbl', root).innerHTML = tabla(); }
      if (t.dataset.del) {
        if (!(await UI.confirmDialog({ title: 'Eliminar bloqueo', text: 'Esos horarios volverán a estar disponibles para los clientes.', ok: 'Eliminar', danger: true }))) return;
        Store.eliminarBloqueo(t.dataset.del);
        UI.toast('El bloqueo fue eliminado', 'success');
        $('#tbl', root).innerHTML = tabla();
      }
    });
  };
})();
