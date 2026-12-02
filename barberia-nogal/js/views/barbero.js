/* Vistas del barbero: agenda día/semana (RF-21), detalle y resultado (RF-22, RF-23), horario (RF-24). */
(function () {
  const { esc, $ } = U;
  const { I } = UI;
  const V = (window.Views = window.Views || {});
  const CLS = { 'Confirmada': 'confirmada', 'Atendida': 'atendida', 'No asistió': 'noasistio', 'Cancelada': 'cancelada' };

  /** Calcula el rango horario a dibujar (min, max en minutos) */
  function rango(barberoId, citas) {
    const h = Store.db.horarios[barberoId];
    let a = h ? U.toMin(h.entrada) : 9 * 60, b = h ? U.toMin(h.salida) : 19 * 60;
    for (const c of citas) { a = Math.min(a, U.toMin(c.hora)); b = Math.max(b, U.toMin(c.hora) + c.duracion); }
    return [Math.floor(a / 60) * 60, Math.ceil(b / 60) * 60];
  }

  /** Bloques de una columna (un día) */
  function columna(me, fecha, citas, ini, fin, ppm, compact, linkBase) {
    const h = Store.db.horarios[me.id];
    const trabaja = h && h.dias.includes(U.dow(fecha));
    const pos = (a, b) => `top:${(Math.max(a, ini) - ini) * ppm}px;height:${Math.max(14, (Math.min(b, fin) - Math.max(a, ini)) * ppm - 3)}px`;
    let out = '';
    const bl = Store.rangosBloqueados(me.id, fecha);
    const diaCompleto = bl.find((r) => r.diaCompleto);
    if (!trabaja || diaCompleto) {
      out += `<div class="ev block" style="${pos(ini, fin)}"><b>${diaCompleto ? esc(diaCompleto.motivo) : 'Día libre'}</b><small>${diaCompleto ? 'Bloqueado por el administrador' : 'No laboral'}</small><span class="ev-lock">${I.lock}</span></div>`;
    } else {
      // fuera de horario (después de salida o antes de entrada dentro del rango)
      if (U.toMin(h.entrada) > ini) out += `<div class="ev block off" style="${pos(ini, U.toMin(h.entrada))}"><small>Fuera de horario</small></div>`;
      if (U.toMin(h.salida) < fin) out += `<div class="ev block off" style="${pos(U.toMin(h.salida), fin)}"><small>Fuera de horario</small></div>`;
      for (const r of bl) {
        out += `<div class="ev block" style="${pos(r.ini, r.fin)}"><b>${esc(r.motivo)}</b><small>${U.fromMin(r.ini)} – ${U.fromMin(r.fin)}${!compact && r.tipo === 'descanso' ? ' · Configurado por el administrador' : ''}</small><span class="ev-lock">${I.lock}</span></div>`;
      }
    }
    for (const c of citas) {
      const s = Store.servicio(c.servicioId), cl = Store.user(c.clienteId);
      const a = U.toMin(c.hora), b = a + c.duracion;
      const nombre = compact ? (cl ? `${cl.nombre.split(' ')[0][0]}. ${cl.nombre.split(' ').slice(-1)[0]}` : '') : (cl?.nombre || '');
      out += `<a href="${linkBase}${c.id}" class="ev ${CLS[c.estado]} ${c.duracion * ppm < 50 ? 'short' : ''}" style="${pos(a, b)}" title="${esc(s?.nombre)} · ${c.hora} · ${esc(cl?.nombre)} · ${c.estado}">
        <b>${esc(s?.nombre)}</b><small>${compact ? `${c.hora} · ${esc(nombre)}` : `${c.hora} – ${U.fromMin(b)} · ${esc(nombre)} · ${c.estado}`}</small></a>`;
    }
    if (fecha === U.today()) {
      const n = U.nowMin();
      if (n >= ini && n <= fin) out += `<div class="now-line" style="top:${(n - ini) * ppm}px"></div>`;
    }
    return out;
  }

  function horasEje(ini, fin, ppm) {
    let s = '';
    for (let m = ini; m <= fin; m += 60) s += `<span style="top:${(m - ini) * ppm}px">${U.fromMin(m)}</span>`;
    return s;
  }
  function lineas(ini, fin, ppm) {
    let s = '';
    for (let m = ini; m <= fin; m += 60) s += `<i style="top:${(m - ini) * ppm}px"></i>`;
    return s;
  }

  /* ------------------------------------------------------------ */
  V.agenda = function (root, me) {
    const q = U.query();
    const st = { vista: q.vista === 'semana' ? 'semana' : 'dia', fecha: q.fecha || U.today(), canceladas: q.canc === '1' };

    function sync() { history.replaceState(null, '', `#/barbero/agenda?vista=${st.vista}&fecha=${st.fecha}${st.canceladas ? '&canc=1' : ''}`); }

    function dia() {
      const todas = Store.citasBarbero(me.id, st.fecha, st.fecha);
      const vivas = todas.filter((c) => c.estado !== 'Cancelada');
      const citas = (st.canceladas ? todas : vivas).sort((a, b) => U.toMin(a.hora) - U.toMin(b.hora));
      const [ini, fin] = rango(me.id, citas);
      const ppm = 1.6;
      const cnt = (e) => vivas.filter((c) => c.estado === e).length;
      const sig = vivas.filter((c) => c.estado === 'Confirmada' && U.stamp(c.fecha, c.hora) > Date.now()).sort((a, b) => U.toMin(a.hora) - U.toMin(b.hora))[0];
      const h = Store.db.horarios[me.id];
      return `
        <div class="agenda-day">
          <aside class="stack">
            <div class="card">
              <p class="eyebrow">Resumen del día</p>
              <div class="kpis">
                <div class="kpi"><b>${vivas.length}</b><small>Citas</small></div>
                <div class="kpi"><b>${cnt('Atendida')}</b><small>Atendidas</small></div>
                <div class="kpi"><b>${cnt('Confirmada')}</b><small>Pendientes</small></div>
                <div class="kpi"><b>${cnt('No asistió')}</b><small>No asistió</small></div>
              </div>
              ${sig ? `<a class="next" href="#/barbero/cita/${sig.id}"><p class="eyebrow blue">Siguiente cita</p><b>${sig.hora} · ${esc(Store.servicio(sig.servicioId).nombre)}</b><small>${esc(Store.user(sig.clienteId).nombre)} · ${sig.duracion} min</small></a>` : ''}
            </div>
            <div class="card legend">
              <p class="eyebrow">Leyenda</p>
              <span><i class="sq confirmada"></i>Confirmada</span><span><i class="sq atendida"></i>Atendida</span>
              <span><i class="sq noasistio"></i>No asistió</span><span><i class="sq block"></i>Bloqueado (descanso, día libre)</span>
              ${st.canceladas ? '<span><i class="sq cancelada"></i>Cancelada</span>' : ''}
            </div>
          </aside>
          <div class="card tl-card">
            <div class="tl-top"><h3>${U.DIAS[U.dow(st.fecha)]} ${U.parse(st.fecha).getDate()}</h3>
              <small class="muted">${h ? `Horario: ${h.entrada} – ${h.salida}${h.descansoIni ? ` · Descanso ${h.descansoIni} – ${h.descansoFin}` : ''}` : 'Sin horario configurado'}</small></div>
            ${citas.length === 0 ? `<div class="empty-inline">${I.cal}<span>No tienes citas para esta fecha</span></div>` : ''}
            <div class="tl" style="height:${(fin - ini) * ppm + 8}px">
              <div class="tl-axis">${horasEje(ini, fin, ppm)}</div>
              <div class="tl-col">${lineas(ini, fin, ppm)}${columna(me, st.fecha, citas, ini, fin, ppm, false, '#/barbero/cita/')}</div>
            </div>
          </div>
        </div>`;
    }

    function semana() {
      const lunes = U.monday(st.fecha);
      const dias = [...Array(7)].map((_, i) => U.addDays(lunes, i));
      const todas = Store.citasBarbero(me.id, dias[0], dias[6]);
      const citas = st.canceladas ? todas : todas.filter((c) => c.estado !== 'Cancelada');
      const [ini, fin] = rango(me.id, citas);
      const ppm = 1.3;
      const T = U.today();
      return `
        <div class="card week-card"><div class="week-scroll">
          <div class="week">
            <div class="wk-head"><span></span>${dias.map((d) => `<button class="wk-day ${d === T ? 'today' : ''}" data-goday="${d}"><small>${U.DIAS_CORTO[U.dow(d)].toUpperCase()}</small><b>${U.parse(d).getDate()}</b></button>`).join('')}</div>
            <div class="wk-body" style="height:${(fin - ini) * ppm + 8}px">
              <div class="tl-axis">${horasEje(ini, fin, ppm)}</div>
              ${dias.map((d) => `<div class="tl-col">${lineas(ini, fin, ppm)}${columna(me, d, citas.filter((c) => c.fecha === d), ini, fin, ppm, true, '#/barbero/cita/')}</div>`).join('')}
            </div>
          </div>
        </div>
        ${citas.length === 0 ? `<div class="empty-inline">${I.cal}<span>No tienes citas para esta semana</span></div>` : ''}</div>`;
    }

    function render() {
      sync();
      const lunes = U.monday(st.fecha), dom = U.addDays(lunes, 6);
      const sub = st.vista === 'dia' ? U.fechaLarga(st.fecha)
        : `Semana del ${U.parse(lunes).getDate()}${lunes.slice(5, 7) !== dom.slice(5, 7) ? ` de ${U.MESES[U.parse(lunes).getMonth()]}` : ''} al ${U.parse(dom).getDate()} de ${U.MESES[U.parse(dom).getMonth()]} de ${U.parse(dom).getFullYear()}`;
      root.innerHTML = UI.shell(me, '#/barbero/agenda', `
        <div class="page-head row-between wrap">
          <div><h1>Mi agenda</h1><p class="muted">${sub}</p></div>
          <div class="toolbar">
            <label class="switch"><input type="checkbox" id="canc" ${st.canceladas ? 'checked' : ''}><span></span>Mostrar canceladas</label>
            <div class="nav-btns"><button class="icon-btn bordered" data-nav="-1" aria-label="Anterior">${I.left}</button><button class="btn btn-outline btn-sm" data-hoy>Hoy</button><button class="icon-btn bordered" data-nav="1" aria-label="Siguiente">${I.right}</button></div>
            <div class="seg"><button class="${st.vista === 'dia' ? 'on' : ''}" data-v="dia">Día</button><button class="${st.vista === 'semana' ? 'on' : ''}" data-v="semana">Semana</button></div>
          </div>
        </div>
        ${st.vista === 'dia' ? dia() : semana()}`);
    }

    root.addEventListener('click', (e) => {
      const t = e.target.closest('button');
      if (!t) return;
      if (t.dataset.nav) { st.fecha = U.addDays(st.fecha, Number(t.dataset.nav) * (st.vista === 'dia' ? 1 : 7)); render(); }
      if (t.hasAttribute('data-hoy')) { st.fecha = U.today(); render(); }
      if (t.dataset.v) { st.vista = t.dataset.v; render(); }
      if (t.dataset.goday) { st.fecha = t.dataset.goday; st.vista = 'dia'; render(); }
    });
    root.addEventListener('change', (e) => { if (e.target.id === 'canc') { st.canceladas = e.target.checked; render(); } });
    render();
  };

  /* ------------------------------------------------------------ */
  V.citaBarbero = function (root, me, id) {
    const c = Store.cita(id);
    if (!c || c.barberoId !== me.id) {
      root.innerHTML = UI.shell(me, '#/barbero/agenda', `<a href="#/barbero/agenda" class="back-link">${I.left} Volver a mi agenda</a>${UI.emptyState('Esta cita no existe o no está asignada a ti')}`);
      return;
    }
    const s = Store.servicio(c.servicioId), cl = Store.user(c.clienteId);
    const fin = U.fromMin(U.toMin(c.hora) + c.duracion);
    const iniciada = U.stamp(c.fecha, c.hora) <= Date.now();
    const vencida = c.fecha < U.today();
    const puede = c.estado === 'Confirmada' && iniciada && !vencida;
    const item = (ic, lbl, val) => `<div class="info-item"><span class="info-ic">${ic}</span><div><small>${lbl}</small><b>${val}</b></div></div>`;

    let lado;
    if (c.estado === 'Confirmada') {
      lado = `<p class="muted sm">Marca cómo terminó la cita. Puedes hacerlo desde la hora de inicio y hasta el final del día.</p>
        <button class="btn btn-primary btn-block" data-res="Atendida">Atendida</button>
        <button class="btn btn-outline btn-block" data-res="No asistió">No asistió</button>
        ${!iniciada ? '<div class="note">' + I.info + '<span>Aún no llega la hora de inicio de esta cita.</span></div>' : ''}
        ${vencida ? '<div class="note warn">' + I.alert + '<span>El plazo terminó. Solo el administrador puede registrar o corregir el resultado.</span></div>' : ''}
        <div class="note warn">${I.alert}<span>Una vez registrado el resultado, la cita ya no se puede cancelar ni reprogramar.</span></div>`;
    } else if (c.estado === 'Cancelada') {
      lado = `<p>${UI.badge('Cancelada')}</p><p class="muted sm">Esta cita fue cancelada; no requiere resultado.</p>`;
    } else {
      lado = `<p>Resultado registrado: ${UI.badge(c.estado)}</p><p class="muted sm">Si hay un error, solicita la corrección al administrador.</p>`;
    }

    root.innerHTML = UI.shell(me, '#/barbero/agenda', `
      <a href="#/barbero/agenda?fecha=${c.fecha}" class="back-link">${I.left} Volver a mi agenda</a>
      <h1>Detalle de cita</h1>
      <div class="detail">
        <div class="card">
          <div class="card-title row-between"><h2>${esc(s.nombre)}</h2>${UI.badge(c.estado)}</div>
          <div class="info-grid">
            ${item(I.userL, 'Cliente', esc(cl.nombre))}${item(I.phone, 'Teléfono', esc(cl.telefono || 'No registrado'))}
            ${item(I.scissors, 'Servicio', esc(s.nombre))}${item(I.clockL, 'Duración', `${c.duracion} min`)}
            ${item(I.cal, 'Fecha', U.fechaLarga(c.fecha))}${item(I.clockL, 'Hora', `${c.hora} – ${fin}`)}
          </div>
          ${c.reasignada ? `<div class="banner blue"><b>Cita reasignada</b><span>El administrador reasignó esta cita a tu agenda. Motivo: ${esc(c.reasignada.motivo)}</span></div>` : ''}
          ${c.estado === 'Cancelada' ? `<div class="banner red"><b>Cita cancelada</b><span>Motivo: ${esc(c.motivo || 'Sin motivo')}</span></div>` : ''}
        </div>
        <div class="card side"><h3>Registrar resultado</h3>${lado}</div>
      </div>`);

    root.addEventListener('click', async (e) => {
      const b = e.target.closest('[data-res]');
      if (!b) return;
      if (!puede) {
        return UI.toast(!iniciada ? 'Aún no puedes registrar el resultado de esta cita' : 'El plazo para registrar el resultado terminó. Solo el administrador puede corregirlo.', 'warning');
      }
      const res = b.dataset.res;
      const yes = await UI.confirmDialog({ title: 'Registrar resultado', text: `¿Marcar la cita de ${cl.nombre} como "${res}"? Esta acción no se puede deshacer.`, ok: `Marcar como ${res}` });
      if (!yes) return;
      const r = await UI.withLoading(() => Store.registrarResultado(c.id, me, res));
      UI.toast(r.ok ? 'El resultado de la cita fue registrado correctamente' : r.msg, r.ok ? 'success' : 'error');
      if (r.ok) App.render();
    });
  };

  /* ------------------------------------------------------------ */
  V.horarioBarbero = function (root, me) {
    const h = Store.db.horarios[me.id];
    const T = U.today();
    const bloqueos = Store.db.bloqueos.filter((b) => b.barberoId === me.id && b.fechaFin >= T).sort((a, b) => a.fechaIni.localeCompare(b.fechaIni));
    const orden = [1, 2, 3, 4, 5, 6, 0];
    root.innerHTML = UI.shell(me, '#/barbero/horario', `
      <div class="page-head"><h1>Mi horario</h1><p class="muted">Solo lectura. Lo configura el administrador.</p></div>
      <div class="two-col">
        <div class="card">
          <p class="eyebrow">Horario semanal</p>
          ${h ? `<table class="table"><tbody>${orden.map((d) => `<tr><td><b>${U.DIAS[d]}</b></td><td class="r">${h.dias.includes(d)
            ? `${h.entrada} – ${h.salida}${h.descansoIni ? `<br><small class="muted">Descanso ${h.descansoIni} – ${h.descansoFin}</small>` : ''}`
            : '<span class="muted">No laboral</span>'}</td></tr>`).join('')}</tbody></table>`
          : UI.emptyState('Aún no tienes horario configurado', 'Mientras tanto no apareces en la disponibilidad para clientes.')}
          <p class="eyebrow mt">Servicios que realizas</p>
          <div class="chips">${(me.servicios || []).map((id) => `<span class="chip">${esc(Store.servicio(id)?.nombre)}</span>`).join('') || '<span class="muted sm">Sin servicios asignados</span>'}</div>
        </div>
        <div class="card">
          <p class="eyebrow">Próximos bloqueos</p>
          ${bloqueos.length ? `<div class="stack-sm">${bloqueos.map((b) => `<div class="block-item"><span class="ev-lock">${I.lock}</span><div><b>${esc(b.motivo || 'Bloqueo')}</b><small>${b.fechaIni === b.fechaFin ? U.fechaLarga(b.fechaIni) : `${U.fechaCorta(b.fechaIni)} al ${U.fechaCorta(b.fechaFin)}`} · ${b.horaIni ? `${b.horaIni} – ${b.horaFin}` : 'Día completo'}</small></div></div>`).join('')}</div>`
          : '<p class="muted sm">No tienes bloqueos próximos.</p>'}
        </div>
      </div>`);
  };
})();
