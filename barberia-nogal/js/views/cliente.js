/* Vistas del cliente: agendar / reprogramar (RF-03, RF-04, RF-07) y mis citas (RF-05, RF-06). */
(function () {
  const { esc, $, $$ } = U;
  const { I } = UI;
  const V = (window.Views = window.Views || {});

  /* ------------------------------------------------------------ */
  /* Agendar cita / Reprogramar                                    */
  /* ------------------------------------------------------------ */
  V.agendar = function (root, ses) {
    const me = ses;
    const q = U.query();
    const repro = q.reprogramar ? Store.cita(q.reprogramar) : null;
    if (q.reprogramar && (!repro || repro.clienteId !== me.id)) { UI.toast('Cita no encontrada', 'error'); location.hash = '#/cliente/citas'; return; }
    if (repro && !Store.puedeModificar(repro)) { UI.toast('Ya no es posible reprogramar esta cita', 'error'); location.hash = '#/cliente/citas'; return; }

    const T = U.today();
    const st = {
      step: 1,
      servicioId: repro ? repro.servicioId : null,
      fecha: null, hora: null,
      y: new Date().getFullYear(), m: new Date().getMonth(),
    };
    const ignore = repro ? repro.id : null;
    const titulo = repro ? 'Reprogramar cita' : 'Agenda una cita';

    function servicios() {
      const list = repro ? [Store.servicio(repro.servicioId)] : Store.db.servicios.filter((s) => s.activo);
      return list.map((s) => `
        <button class="svc-opt ${st.servicioId === s.id ? 'on' : ''}" data-svc="${s.id}" ${repro ? 'disabled' : ''}>
          <span><b>${esc(s.nombre)}</b><small>${s.duracion} min</small></span><span class="price">${U.money(s.precio)}</span>
        </button>`).join('') + (repro ? '<p class="sm muted">Al reprogramar se conserva el mismo servicio.</p>' : '');
    }

    function calendario() {
      if (!st.servicioId) return `<div class="placeholder">Primero elige un servicio.</div>`;
      const dias = Store.diasDisponibles(st.servicioId, st.y, st.m, me.id, ignore);
      const first = new Date(st.y, st.m, 1);
      const lead = (first.getDay() + 6) % 7; // lunes primero
      const last = new Date(st.y, st.m + 1, 0).getDate();
      const min = new Date(); const max = U.parse(U.addDays(T, Store.HORIZONTE_DIAS));
      const canPrev = st.y > min.getFullYear() || (st.y === min.getFullYear() && st.m > min.getMonth());
      const canNext = st.y < max.getFullYear() || (st.y === max.getFullYear() && st.m < max.getMonth());
      let cells = '';
      for (let i = 0; i < lead; i++) cells += '<span></span>';
      for (let d = 1; d <= last; d++) {
        const f = U.iso(new Date(st.y, st.m, d));
        const av = dias.has(f);
        cells += `<button class="day ${av ? 'av' : ''} ${st.fecha === f ? 'on' : ''} ${f === T ? 'today' : ''}" data-day="${f}" ${av ? '' : 'disabled'} aria-label="${U.fechaLarga(f)}${av ? ', con horarios' : ', sin disponibilidad'}">${d}${av ? '<i></i>' : ''}</button>`;
      }
      return `
        <div class="cal-head">
          <button class="icon-btn bordered" data-mv="-1" ${canPrev ? '' : 'disabled'} aria-label="Mes anterior">${I.left}</button>
          <b>${U.mesAnio(st.y, st.m)}</b>
          <button class="icon-btn bordered" data-mv="1" ${canNext ? '' : 'disabled'} aria-label="Mes siguiente">${I.right}</button>
        </div>
        <div class="cal-grid cal-dow">${['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'].map((x) => `<span>${x}</span>`).join('')}</div>
        <div class="cal-grid">${cells}</div>
        <div class="cal-legend"><span><i class="dot av"></i>Con horarios disponibles</span><span><i class="dot"></i>Sin disponibilidad</span></div>
        ${dias.size === 0 ? '<p class="sm muted center">No hay horarios disponibles este mes.</p>' : ''}`;
    }

    function horarios() {
      if (!st.fecha) return `<div class="placeholder">${st.servicioId ? 'Elige un día del calendario.' : 'Primero elige un servicio.'}</div>`;
      const slots = Store.slotsDisponibles(st.servicioId, st.fecha, me.id, ignore);
      if (!slots.length) return `<p class="sm muted">${U.fechaLarga(st.fecha)}</p><div class="placeholder">Ya no hay horarios libres este día.</div>`;
      return `<p class="sm muted">${U.fechaLarga(st.fecha)}</p>
        <div class="slots">${slots.map((h) => `<button class="slot ${st.hora === h ? 'on' : ''}" data-h="${h}">${h}</button>`).join('')}</div>
        <button class="btn btn-primary btn-block" id="cont" ${st.hora ? '' : 'disabled'}>Continuar</button>`;
    }

    function step1() {
      return UI.shell(me, '#/cliente/agendar', `
        <div class="page-head">${repro ? `<a href="#/cliente/citas" class="back-link">${I.left} Volver a mis citas</a>` : ''}<h1>${titulo}</h1>
        ${repro ? `<p class="muted">Cita actual: <b>${esc(Store.servicio(repro.servicioId).nombre)}</b> · ${U.fechaCorta(repro.fecha)} · ${repro.hora}</p>` : ''}</div>
        <div class="booking">
          <div class="card bk-col"><div class="step-lbl"><span>1</span>Servicio</div><div id="svcBox">${servicios()}</div></div>
          <div class="card bk-col"><div class="step-lbl"><span>2</span>Día</div><div id="calBox">${calendario()}</div></div>
          <div class="card bk-col"><div class="step-lbl"><span>3</span>Horario</div><div id="hrBox">${horarios()}</div></div>
        </div>`);
    }

    function step2() {
      const s = Store.servicio(st.servicioId);
      const fin = U.fromMin(U.toMin(st.hora) + s.duracion);
      const rows = repro
        ? `<div class="sum-row"><span>Servicio</span><b>${esc(s.nombre)}</b></div>
           <div class="sum-row"><span>Antes</span><b class="strike">${U.fechaCorta(repro.fecha)} · ${repro.hora}</b></div>
           <div class="sum-row"><span>Nuevo horario</span><b>${U.fechaCorta(st.fecha)} · ${st.hora} – ${fin}</b></div>
           <div class="sum-row"><span>Duración</span><b>${s.duracion} min</b></div>`
        : `<div class="sum-row"><span>Servicio</span><b>${esc(s.nombre)}</b></div>
           <div class="sum-row"><span>Fecha</span><b>${U.fechaCorta(st.fecha)}</b></div>
           <div class="sum-row"><span>Hora</span><b>${st.hora} – ${fin}</b></div>
           <div class="sum-row"><span>Duración</span><b>${s.duracion} min</b></div>
           <div class="sum-row"><span>Precio</span><b>${U.money(s.precio)}</b></div>`;
      return UI.shell(me, '#/cliente/agendar', `
        <div class="page-head"><h1>${repro ? 'Confirmar cambio' : 'Confirmar cita'}</h1></div>
        <div class="card narrow">
          <p class="eyebrow">${repro ? 'Resumen del cambio' : 'Resumen de tu cita'}</p>
          ${rows}
          <p class="sm muted">El barbero se asigna automáticamente al confirmar.</p>
          <div class="btn-row"><button class="btn btn-ghost" id="back">Cambiar</button><button class="btn btn-primary" id="ok">Confirmar</button></div>
        </div>`);
    }

    function step3(c, b) {
      const s = Store.servicio(c.servicioId);
      return UI.shell(me, '#/cliente/agendar', `
        <div class="card narrow success-card">
          <div class="ok-ic">${I.check}</div>
          <h2>${repro ? 'Tu cita fue reprogramada correctamente' : 'Tu cita fue agendada correctamente'}</h2>
          <div class="sum-row"><span>Servicio</span><b>${esc(s.nombre)}</b></div>
          <div class="sum-row"><span>Barbero</span><b>${esc(b.nombre)}</b></div>
          <div class="sum-row"><span>Fecha</span><b>${U.fechaCorta(c.fecha)}</b></div>
          <div class="sum-row"><span>Hora</span><b>${c.hora} – ${U.fromMin(U.toMin(c.hora) + c.duracion)}</b></div>
          <div class="btn-row"><a class="btn btn-ghost" href="#/cliente/agendar">Agendar otra</a><a class="btn btn-primary" href="#/cliente/citas">Ver mis citas</a></div>
        </div>`);
    }

    function render() {
      root.innerHTML = st.step === 1 ? step1() : step2();
    }
    const refresh = (box) => {
      if (box.includes('svc')) $('#svcBox', root).innerHTML = servicios();
      if (box.includes('cal')) $('#calBox', root).innerHTML = calendario();
      if (box.includes('hr')) $('#hrBox', root).innerHTML = horarios();
    };

    root.addEventListener('click', async (e) => {
      const t = e.target.closest('button');
      if (!t || t.disabled) return;
      if (t.dataset.svc) { st.servicioId = Number(t.dataset.svc); st.fecha = null; st.hora = null; return refresh('svc cal hr'); }
      if (t.dataset.mv) { st.m += Number(t.dataset.mv); if (st.m < 0) { st.m = 11; st.y--; } if (st.m > 11) { st.m = 0; st.y++; } return refresh('cal'); }
      if (t.dataset.day) { st.fecha = t.dataset.day; st.hora = null; return refresh('cal hr'); }
      if (t.dataset.h) { st.hora = t.dataset.h; return refresh('hr'); }
      if (t.id === 'cont') { st.step = 2; return render(); }
      if (t.id === 'back') { st.step = 1; return render(); }
      if (t.id === 'ok') {
        t.disabled = true;
        const r = await UI.withLoading(() => repro
          ? Store.reprogramar(repro.id, me.id, st.fecha, st.hora)
          : Store.agendar(me.id, st.servicioId, st.fecha, st.hora), 600);
        if (!r.ok) {
          UI.toast(r.msg, 'error');
          st.step = 1; if (r.tomado) st.hora = null;
          return render();
        }
        UI.toast(repro ? 'Tu cita fue reprogramada correctamente' : 'Tu cita fue agendada correctamente', 'success');
        root.innerHTML = step3(r.cita, r.barbero);
      }
    });

    // Preseleccionar el primer servicio para reducir pasos
    if (!st.servicioId) st.servicioId = Store.db.servicios.find((s) => s.activo)?.id || null;
    render();
  };

  /* ------------------------------------------------------------ */
  /* Mis citas                                                     */
  /* ------------------------------------------------------------ */
  V.misCitas = function (root, me) {
    const st = { tab: U.query().tab === 'pasadas' ? 'pasadas' : 'proximas', page: 1 };
    const SIZE = 5;

    function card(c) {
      const s = Store.servicio(c.servicioId), b = Store.user(c.barberoId);
      const d = U.parse(c.fecha);
      const fin = U.fromMin(U.toMin(c.hora) + c.duracion);
      const prox = Store.esProxima(c);
      const mod = prox && Store.puedeModificar(c);
      return `
        <div class="card appt">
          <div class="appt-date"><b>${String(d.getDate()).padStart(2, '0')}</b><small>${U.MESES_CORTO[d.getMonth()].toUpperCase()}</small><small class="yr">${d.getFullYear()}</small></div>
          <div class="appt-info">
            <div class="appt-title"><b>${esc(s?.nombre || 'Servicio')}</b>${UI.badge(c.estado)}</div>
            <div class="appt-meta"><span>${I.clock} ${c.hora} – ${fin} · ${c.duracion} min</span><span>${I.user} Barbero: ${esc(b?.nombre || '—')}</span></div>
            ${c.estado === 'Cancelada' && c.motivo ? `<div class="sm muted">Motivo: ${esc(c.motivo)}</div>` : ''}
            ${prox && !mod ? '<div class="sm muted">Faltan menos de 2 horas: ya no se puede cancelar ni reprogramar.</div>' : ''}
          </div>
          ${prox ? `<div class="appt-actions">
            <button class="btn btn-ghost btn-sm" data-repro="${c.id}">Reprogramar</button>
            <button class="btn btn-danger btn-sm" data-cancel="${c.id}">Cancelar</button></div>` : ''}
        </div>`;
    }

    function render() {
      const all = Store.citasCliente(me.id);
      const prox = all.filter(Store.esProxima).sort((a, b) => U.stamp(a.fecha, a.hora) - U.stamp(b.fecha, b.hora));
      const pas = all.filter((c) => !Store.esProxima(c)).sort((a, b) => U.stamp(b.fecha, b.hora) - U.stamp(a.fecha, a.hora));
      const list = st.tab === 'proximas' ? prox : pas;
      const pg = UI.paginate(list, st.page, SIZE);
      root.innerHTML = UI.shell(me, '#/cliente/citas', `
        <div class="page-head row-between"><h1>Mis citas</h1><a class="btn btn-primary" href="#/cliente/agendar">${I.plus} Agendar cita</a></div>
        <div class="tabs"><button class="tab ${st.tab === 'proximas' ? 'on' : ''}" data-tab="proximas">Próximas <span class="count">${prox.length}</span></button><button class="tab ${st.tab === 'pasadas' ? 'on' : ''}" data-tab="pasadas">Pasadas <span class="count">${pas.length}</span></button></div>
        <div class="stack">${all.length === 0 ? UI.emptyState('Aún no tienes citas agendadas', '<a class="link" href="#/cliente/agendar">Agenda tu primera cita</a>')
          : pg.rows.length ? pg.rows.map(card).join('') : UI.emptyState(st.tab === 'proximas' ? 'No tienes citas próximas' : 'No tienes citas pasadas')}</div>
        ${UI.pager(pg)}`);
    }

    root.addEventListener('click', async (e) => {
      const t = e.target.closest('button');
      if (!t || t.disabled) return;
      if (t.dataset.tab) { st.tab = t.dataset.tab; st.page = 1; return render(); }
      if (t.dataset.page) { st.page = Number(t.dataset.page); return render(); }
      if (t.dataset.repro) {
        const c = Store.cita(t.dataset.repro);
        if (!Store.puedeModificar(c)) return UI.toast('Ya no es posible reprogramar esta cita', 'error');
        location.hash = `#/cliente/agendar?reprogramar=${c.id}`;
      }
      if (t.dataset.cancel) {
        const c = Store.cita(t.dataset.cancel);
        if (!Store.puedeModificar(c)) return UI.toast('Ya no es posible cancelar esta cita', 'error');
        const s = Store.servicio(c.servicioId);
        const yes = await UI.confirmDialog({ title: 'Cancelar cita', text: `¿Seguro que quieres cancelar tu cita de ${s.nombre} del ${U.fechaCorta(c.fecha)} a las ${c.hora}?`, ok: 'Sí, cancelar', danger: true });
        if (!yes) return;
        const r = await UI.withLoading(() => Store.cancelarCliente(c.id, me.id));
        UI.toast(r.ok ? 'Tu cita fue cancelada correctamente' : r.msg, r.ok ? 'success' : 'error');
        render();
      }
    });
    render();
  };
})();
