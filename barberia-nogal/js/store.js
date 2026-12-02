/*
 * Store: "backend" simulado.
 * Toda la lógica de negocio del SRS vive aquí. Cuando migren a Tomcat,
 * cada función pública de este archivo se convierte en un endpoint
 * (Servlet) y los datos pasan a Oracle. Las vistas no deberían cambiar
 * mucho: solo cambian las llamadas Store.x() por fetch('/api/...').
 */
(function () {
  const KEY = 'nogal_db_v1';
  const SKEY = 'nogal_session_v1';
  const SLOT = 30;            // minutos entre horarios ofrecidos
  const HORIZONTE_DIAS = 60;  // hasta cuántos días adelante se puede agendar
  const ANTICIPACION_MIN = 120; // RF-06 / RF-07: 2 horas
  // Duración de la sesión por inactividad, según rol (Req. de confiabilidad)
  const SESION_MIN = { cliente: 30, barbero: 12 * 60, admin: 60 };

  let memory = null; // respaldo si localStorage no está disponible
  const ls = {
    get(k) { try { return localStorage.getItem(k); } catch { return memory && memory[k]; } },
    set(k, v) { try { localStorage.setItem(k, v); } catch { memory = memory || {}; memory[k] = v; } },
    del(k) { try { localStorage.removeItem(k); } catch { if (memory) delete memory[k]; } },
  };

  let db = null;

  /* ------------------------------------------------------------------ */
  /* Datos semilla                                                       */
  /* ------------------------------------------------------------------ */
  function seed() {
    const T = U.today();
    const now = Date.now();
    const d = {
      seq: 100,
      usuarios: [
        { id: 1, nombre: 'Ana Torres', correo: 'admin@nogal.com', telefono: '7771000001', password: 'Admin123', rol: 'admin', activo: true, verificado: true },
        { id: 2, nombre: 'Luis Hernández', correo: 'luis@nogal.com', telefono: '7771000002', password: 'Barbero123', rol: 'barbero', activo: true, verificado: true, servicios: [1, 2, 3, 4] },
        { id: 3, nombre: 'Marco Díaz', correo: 'marco@nogal.com', telefono: '7771000003', password: 'Barbero123', rol: 'barbero', activo: true, verificado: true, servicios: [1, 2, 3, 4] },
        { id: 4, nombre: 'Diego Salas', correo: 'diego@nogal.com', telefono: '7771000004', password: 'Barbero123', rol: 'barbero', activo: true, verificado: true, servicios: [1, 3] },
        { id: 10, nombre: 'Carlos Vega', correo: 'cliente@nogal.com', telefono: '7771234567', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 11, nombre: 'Jorge Ramírez', correo: 'jorge@correo.com', telefono: '7772000011', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 12, nombre: 'Miguel Ángel Soto', correo: 'miguel@correo.com', telefono: '7772000012', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 13, nombre: 'Raúl Medina', correo: 'raul@correo.com', telefono: '7772000013', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 14, nombre: 'Daniel Ortiz', correo: 'daniel@correo.com', telefono: '7772000014', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 15, nombre: 'Héctor Ruiz', correo: 'hector@correo.com', telefono: '7772000015', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 16, nombre: 'Pablo Núñez', correo: 'pablo@correo.com', telefono: '7772000016', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 17, nombre: 'Fernando Gil', correo: 'fernando@correo.com', telefono: '7772000017', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 18, nombre: 'Sergio Lara', correo: 'sergio@correo.com', telefono: '7772000018', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 19, nombre: 'Tomás Vera', correo: 'tomas@correo.com', telefono: '7772000019', password: 'Cliente123', rol: 'cliente', activo: true, verificado: true },
        { id: 20, nombre: 'Cuenta Inactiva', correo: 'inactivo@nogal.com', telefono: '7772000020', password: 'Cliente123', rol: 'cliente', activo: false, verificado: true },
      ],
      servicios: [
        { id: 1, nombre: 'Corte de cabello', duracion: 30, precio: 150, descripcion: 'Corte clásico o moderno, incluye lavado.', activo: true },
        { id: 2, nombre: 'Arreglo de barba', duracion: 30, precio: 100, descripcion: 'Perfilado y recorte con navaja.', activo: true },
        { id: 3, nombre: 'Corte y barba', duracion: 60, precio: 220, descripcion: 'Corte de cabello más arreglo de barba.', activo: true },
        { id: 4, nombre: 'Afeitado clásico', duracion: 30, precio: 130, descripcion: 'Toalla caliente y navaja.', activo: true },
      ],
      horarios: {
        2: { dias: [1, 2, 3, 4, 5, 6], entrada: '10:00', salida: '19:00', descansoIni: '14:00', descansoFin: '15:00' },
        3: { dias: [2, 3, 4, 5, 6], entrada: '11:00', salida: '20:00', descansoIni: '15:00', descansoFin: '16:00' },
        4: { dias: [1, 2, 3, 4, 5], entrada: '09:00', salida: '17:00', descansoIni: '13:00', descansoFin: '14:00' },
      },
      bloqueos: [],
      citas: [],
    };
    db = d;

    // Bloqueos de ejemplo (futuros)
    const nextDow = (dow, from) => { let f = from; while (U.dow(f) !== dow) f = U.addDays(f, 1); return f; };
    const miercolesProx = nextDow(3, U.addDays(T, 1));
    d.bloqueos.push({ id: nextId(), barberoId: 2, fechaIni: miercolesProx, fechaFin: miercolesProx, horaIni: '16:00', horaFin: '19:00', motivo: 'Permiso' });
    const vac = U.addDays(T, 14);
    d.bloqueos.push({ id: nextId(), barberoId: 3, fechaIni: vac, fechaFin: U.addDays(vac, 2), horaIni: '', horaFin: '', motivo: 'Vacaciones' });
    const viernesProx = nextDow(5, U.addDays(T, 3));
    d.bloqueos.push({ id: nextId(), barberoId: 4, fechaIni: viernesProx, fechaFin: viernesProx, horaIni: '', horaFin: '', motivo: 'Día libre' });

    // Generador pseudoaleatorio determinista (siempre el mismo demo)
    let s = 7;
    const rnd = () => { s = (s * 9301 + 49297) % 233280; return s / 233280; };
    const hist = (ts, txt) => ({ ts, txt });

    const place = (clienteId, servicioId, fecha, hora, barberoId, estado, extra = {}) => {
      const sv = d.servicios.find((x) => x.id === servicioId);
      const ini = U.toMin(hora);
      if (!barberoLibre(barberoId, fecha, ini, sv.duracion, null)) return null;
      if (clienteTraslape(clienteId, fecha, ini, sv.duracion, null)) return null;
      const st = U.stamp(fecha, hora);
      const creado = Math.min(st, now) - 3 * 86400000;
      const b = d.usuarios.find((u) => u.id === barberoId);
      const c = {
        id: nextId(), clienteId, barberoId, servicioId, fecha, hora, duracion: sv.duracion, estado,
        motivo: '', reasignada: null,
        historial: [hist(creado, 'Cita agendada por el cliente'), hist(creado, `Barbero asignado automáticamente: ${b.nombre}`)],
        ...extra,
      };
      if (estado === 'Atendida' || estado === 'No asistió') c.historial.push(hist(st + c.duracion * 60000, `Resultado registrado por ${b.nombre}: ${estado}`));
      if (estado === 'Cancelada') { c.motivo = c.motivo || 'Cancelada por el cliente'; c.historial.push(hist(st - 86400000, 'Cancelada por el cliente')); }
      d.citas.push(c);
      return c;
    };

    // Citas del cliente demo (Carlos Vega, id 10)
    const tryDays = (fromOffset, horas, servicioId, barberoId, estado, extra) => {
      for (let i = 0; i < 20; i++) {
        const f = U.addDays(T, fromOffset + (fromOffset < 0 ? -i : i));
        for (const h of horas) {
          if (f === T && U.toMin(h) <= U.nowMin() + ANTICIPACION_MIN && estado === 'Confirmada') continue;
          const c = place(10, servicioId, f, h, barberoId, estado, extra);
          if (c) return c;
        }
      }
      return null;
    };
    // Reasignada (como en el diseño): Marco -> Luis
    const r = tryDays(1, ['12:30', '12:00', '13:00', '11:00'], 3, 2, 'Confirmada');
    if (r) {
      r.historial[1] = hist(r.historial[1].ts, 'Barbero asignado automáticamente: Marco Díaz');
      r.historial.push(hist(r.historial[1].ts + 2 * 86400000 > now ? now - 3600000 : r.historial[1].ts + 2 * 86400000, 'Reasignada a Luis Hernández por Ana Torres · Motivo: Marco Díaz no estaba disponible en este horario'));
      r.reasignada = { motivo: 'Marco Díaz no estaba disponible en este horario', por: 'Ana Torres' };
    }
    tryDays(8, ['17:00', '17:30', '16:00'], 2, 3, 'Confirmada');
    tryDays(-3, ['11:00', '12:00', '16:00'], 1, 2, 'Atendida');
    tryDays(-10, ['12:00', '13:00', '10:00'], 3, 3, 'Atendida');
    tryDays(-6, ['10:00', '10:30', '11:30'], 4, 4, 'Cancelada');
    tryDays(-17, ['16:30', '17:00'], 1, 2, 'No asistió');

    // Citas de relleno para que las agendas se vean vivas
    const pool = [11, 12, 13, 14, 15, 16, 17, 18, 19];
    for (let off = -21; off <= 12; off++) {
      const f = U.addDays(T, off);
      for (const bid of [2, 3, 4]) {
        const h = d.horarios[bid];
        if (!h.dias.includes(U.dow(f))) continue;
        const dens = off < 0 ? 0.42 : off === 0 ? 0.5 : Math.max(0.12, 0.45 - off * 0.03);
        for (let m = U.toMin(h.entrada); m < U.toMin(h.salida); m += SLOT) {
          if (rnd() > dens) continue;
          const b = d.usuarios.find((u) => u.id === bid);
          const opts = b.servicios;
          const sid = opts[Math.floor(rnd() * opts.length)];
          const cli = pool[Math.floor(rnd() * pool.length)];
          const st = U.stamp(f, U.fromMin(m));
          let estado = 'Confirmada';
          if (st < now) {
            const x = rnd();
            estado = x < 0.78 ? 'Atendida' : x < 0.9 ? 'No asistió' : 'Cancelada';
          } else if (rnd() < 0.07) estado = 'Cancelada';
          place(cli, sid, f, U.fromMin(m), bid, estado);
        }
      }
    }
    // Hoy: la última cita ya iniciada de cada barbero queda pendiente de resultado
    for (const bid of [2, 3, 4]) {
      const hoy = d.citas.filter((c) => c.barberoId === bid && c.fecha === T && c.estado !== 'Cancelada' && U.stamp(c.fecha, c.hora) < now)
        .sort((a, b) => U.toMin(b.hora) - U.toMin(a.hora));
      if (hoy[0]) { hoy[0].estado = 'Confirmada'; hoy[0].historial = hoy[0].historial.slice(0, 2); continue; }
      // Si no hubo ninguna, se crea una para poder probar "Registrar resultado"
      const h = d.horarios[bid];
      if (!h.dias.includes(U.dow(T))) continue;
      for (let m = Math.floor(U.nowMin() / SLOT) * SLOT; m >= U.toMin(h.entrada); m -= SLOT) {
        if (U.stamp(T, U.fromMin(m)) >= now) continue;
        if (place(pool[bid % pool.length], 1, T, U.fromMin(m), bid, 'Confirmada')) break;
      }
    }
    return d;
  }

  function nextId() { return ++db.seq; }
  function save() { ls.set(KEY, JSON.stringify(db)); }
  function load() {
    try { db = JSON.parse(ls.get(KEY) || 'null'); } catch { db = null; }
    if (!db || !db.usuarios) { seed(); save(); }
  }

  /* ------------------------------------------------------------------ */
  /* Consultas básicas                                                   */
  /* ------------------------------------------------------------------ */
  const user = (id) => db.usuarios.find((u) => u.id === Number(id));
  const servicio = (id) => db.servicios.find((s) => s.id === Number(id));
  const cita = (id) => db.citas.find((c) => c.id === Number(id));
  const ocupa = (c) => c.estado !== 'Cancelada';
  const ok = (data = {}) => ({ ok: true, ...data });
  const fail = (msg, data = {}) => ({ ok: false, msg, ...data });

  function bloqueosDe(barberoId, fecha) {
    return db.bloqueos.filter((b) => b.barberoId === barberoId && fecha >= b.fechaIni && fecha <= b.fechaFin);
  }
  /** Rangos [ini, fin] en minutos bloqueados para un barbero en una fecha */
  function rangosBloqueados(barberoId, fecha) {
    const out = [];
    const h = db.horarios[barberoId];
    if (h && h.descansoIni && h.descansoFin) out.push({ ini: U.toMin(h.descansoIni), fin: U.toMin(h.descansoFin), motivo: 'Descanso', tipo: 'descanso' });
    for (const b of bloqueosDe(barberoId, fecha)) {
      out.push(b.horaIni && b.horaFin
        ? { ini: U.toMin(b.horaIni), fin: U.toMin(b.horaFin), motivo: b.motivo || 'Bloqueo', tipo: 'bloqueo', id: b.id }
        : { ini: 0, fin: 24 * 60, motivo: b.motivo || 'Bloqueo', tipo: 'bloqueo', id: b.id, diaCompleto: true });
    }
    return out;
  }

  function barberoLibre(barberoId, fecha, ini, dur, ignoreCitaId) {
    const b = user(barberoId);
    if (!b || b.rol !== 'barbero' || !b.activo) return false;
    const h = db.horarios[barberoId];
    if (!h || !h.dias.includes(U.dow(fecha))) return false;
    const fin = ini + dur;
    if (ini < U.toMin(h.entrada) || fin > U.toMin(h.salida)) return false;
    if (rangosBloqueados(barberoId, fecha).some((r) => U.overlap(ini, fin, r.ini, r.fin))) return false;
    return !db.citas.some((c) => c.id !== ignoreCitaId && c.barberoId === barberoId && c.fecha === fecha && ocupa(c)
      && U.overlap(ini, fin, U.toMin(c.hora), U.toMin(c.hora) + c.duracion));
  }

  function clienteTraslape(clienteId, fecha, ini, dur, ignoreCitaId) {
    return db.citas.find((c) => c.id !== ignoreCitaId && c.clienteId === clienteId && c.fecha === fecha && ocupa(c)
      && U.overlap(ini, ini + dur, U.toMin(c.hora), U.toMin(c.hora) + c.duracion));
  }

  /** RF-03: barberos activos, con el servicio, libres y en horario */
  function barberosDisponibles(servicioId, fecha, hora, ignoreCitaId = null) {
    const sv = servicio(servicioId);
    if (!sv) return [];
    const ini = U.toMin(hora);
    return db.usuarios.filter((u) => u.rol === 'barbero' && u.activo && (u.servicios || []).includes(sv.id)
      && barberoLibre(u.id, fecha, ini, sv.duracion, ignoreCitaId));
  }

  function enHorizonte(fecha) {
    const T = U.today();
    return fecha >= T && fecha <= U.addDays(T, HORIZONTE_DIAS);
  }

  /** RF-03: horarios libres de un día */
  function slotsDisponibles(servicioId, fecha, clienteId = null, ignoreCitaId = null) {
    const sv = servicio(servicioId);
    if (!sv || !sv.activo || !enHorizonte(fecha)) return [];
    const starts = new Set();
    for (const b of db.usuarios) {
      if (b.rol !== 'barbero' || !b.activo || !(b.servicios || []).includes(sv.id)) continue;
      const h = db.horarios[b.id];
      if (!h || !h.dias.includes(U.dow(fecha))) continue;
      for (let m = U.toMin(h.entrada); m + sv.duracion <= U.toMin(h.salida); m += SLOT) starts.add(m);
    }
    const esHoy = fecha === U.today();
    const ahora = U.nowMin();
    return [...starts].sort((a, b) => a - b)
      .filter((m) => !(esHoy && m <= ahora))
      .filter((m) => !(clienteId && clienteTraslape(clienteId, fecha, m, sv.duracion, ignoreCitaId)))
      .filter((m) => barberosDisponibles(sv.id, fecha, U.fromMin(m), ignoreCitaId).length > 0)
      .map(U.fromMin);
  }

  function diasDisponibles(servicioId, year, month, clienteId = null, ignoreCitaId = null) {
    const out = new Set();
    const last = new Date(year, month + 1, 0).getDate();
    for (let day = 1; day <= last; day++) {
      const f = U.iso(new Date(year, month, day));
      if (slotsDisponibles(servicioId, f, clienteId, ignoreCitaId).length) out.add(f);
    }
    return out;
  }

  /** Criterio de asignación: el barbero libre con menos citas ese día (empate: el de menor id). */
  function elegirBarbero(lista, fecha) {
    const carga = (b) => db.citas.filter((c) => c.barberoId === b.id && c.fecha === fecha && ocupa(c)).length;
    return [...lista].sort((a, b) => carga(a) - carga(b) || a.id - b.id)[0];
  }

  function minutosParaCita(c) { return (U.stamp(c.fecha, c.hora) - Date.now()) / 60000; }

  /* ------------------------------------------------------------------ */
  /* Sesión (RF-01, RF-02)                                               */
  /* ------------------------------------------------------------------ */
  function getSession() {
    let s; try { s = JSON.parse(ls.get(SKEY) || 'null'); } catch { s = null; }
    if (!s) return null;
    const u = user(s.userId);
    if (!u || !u.activo) { ls.del(SKEY); return null; }
    if (Date.now() - s.last > SESION_MIN[u.rol] * 60000) { ls.del(SKEY); return { expired: true }; }
    s.last = Date.now(); ls.set(SKEY, JSON.stringify(s));
    return { user: u };
  }

  const intentos = {}; // limitador de intentos de login
  function login(correo, password) {
    const k = correo.toLowerCase();
    const it = intentos[k] || { n: 0, hasta: 0 };
    if (it.hasta > Date.now()) return fail(`Demasiados intentos. Espera ${Math.ceil((it.hasta - Date.now()) / 1000)} segundos.`);
    const u = db.usuarios.find((x) => x.correo.toLowerCase() === k);
    if (!u || u.password !== password) {
      it.n++; if (it.n >= 5) { it.hasta = Date.now() + 60000; it.n = 0; }
      intentos[k] = it;
      return fail('Los datos ingresados son incorrectos');
    }
    delete intentos[k];
    if (!u.activo) return fail('Tu cuenta está inactiva. Comunícate con la barbería.');
    if (!u.verificado) return fail('Debes verificar tu correo antes de iniciar sesión.', { noVerificado: true, correo: u.correo });
    ls.set(SKEY, JSON.stringify({ userId: u.id, last: Date.now() }));
    return ok({ user: u });
  }
  function logout() { ls.del(SKEY); }

  function registrar({ nombre, correo, password }) {
    if (db.usuarios.some((u) => u.correo.toLowerCase() === correo.toLowerCase())) return fail('El correo ingresado ya está registrado');
    const u = { id: nextId(), nombre, correo, telefono: '', password, rol: 'cliente', activo: true, verificado: false };
    db.usuarios.push(u); save();
    return ok({ user: u });
  }
  function verificarCorreo(correo) {
    const u = db.usuarios.find((x) => x.correo.toLowerCase() === String(correo).toLowerCase());
    if (!u) return fail('No encontramos esa cuenta.');
    u.verificado = true; save();
    return ok();
  }

  /* ------------------------------------------------------------------ */
  /* Cliente: RF-04 a RF-07                                              */
  /* ------------------------------------------------------------------ */
  function agendar(clienteId, servicioId, fecha, hora) {
    const sv = servicio(servicioId);
    if (!sv || !sv.activo) return fail('El servicio ya no está disponible.');
    if (!enHorizonte(fecha) || U.stamp(fecha, hora) <= Date.now()) return fail('Este horario ya no está disponible', { tomado: true });
    if (clienteTraslape(clienteId, fecha, U.toMin(hora), sv.duracion, null)) return fail('Ya tienes una cita que se traslapa con este horario.');
    const libres = barberosDisponibles(sv.id, fecha, hora);
    if (!libres.length) return fail('Este horario ya no está disponible', { tomado: true });
    const b = elegirBarbero(libres, fecha);
    const now = Date.now();
    const c = {
      id: nextId(), clienteId, barberoId: b.id, servicioId: sv.id, fecha, hora, duracion: sv.duracion,
      estado: 'Confirmada', motivo: '', reasignada: null,
      historial: [{ ts: now, txt: 'Cita agendada por el cliente' }, { ts: now, txt: `Barbero asignado automáticamente: ${b.nombre}` }],
    };
    db.citas.push(c); save();
    return ok({ cita: c, barbero: b });
  }

  function citasCliente(clienteId) {
    return db.citas.filter((c) => c.clienteId === clienteId);
  }
  function esProxima(c) { return U.stamp(c.fecha, c.hora) + c.duracion * 60000 > Date.now() && c.estado === 'Confirmada'; }

  function cancelarCliente(citaId, clienteId) {
    const c = cita(citaId);
    if (!c || c.clienteId !== clienteId) return fail('Cita no encontrada.');
    if (c.estado !== 'Confirmada') return fail('Solo se pueden cancelar citas confirmadas.');
    if (minutosParaCita(c) < ANTICIPACION_MIN) return fail('Ya no es posible cancelar esta cita');
    c.estado = 'Cancelada'; c.motivo = 'Cancelada por el cliente';
    c.historial.push({ ts: Date.now(), txt: 'Cancelada por el cliente' });
    save(); return ok();
  }

  function puedeModificar(c) { return c.estado === 'Confirmada' && minutosParaCita(c) >= ANTICIPACION_MIN; }

  function reprogramar(citaId, clienteId, fecha, hora) {
    const c = cita(citaId);
    if (!c || c.clienteId !== clienteId) return fail('Cita no encontrada.');
    if (c.estado !== 'Confirmada') return fail('Solo se pueden reprogramar citas confirmadas.');
    if (minutosParaCita(c) < ANTICIPACION_MIN) return fail('Ya no es posible reprogramar esta cita');
    if (!enHorizonte(fecha) || U.stamp(fecha, hora) <= Date.now()) return fail('Este horario ya no está disponible', { tomado: true });
    if (clienteTraslape(clienteId, fecha, U.toMin(hora), c.duracion, c.id)) return fail('Ya tienes una cita que se traslapa con este horario.');
    const libres = barberosDisponibles(c.servicioId, fecha, hora, c.id);
    if (!libres.length) return fail('Este horario ya no está disponible', { tomado: true });
    // El horario anterior se libera solo hasta que la nueva queda confirmada (operación atómica)
    const b = libres.find((x) => x.id === c.barberoId) || elegirBarbero(libres, fecha);
    const antes = `${U.fechaCorta(c.fecha)} ${c.hora}`;
    c.fecha = fecha; c.hora = hora;
    const cambioBarbero = b.id !== c.barberoId;
    c.barberoId = b.id;
    c.historial.push({ ts: Date.now(), txt: `Reprogramada por el cliente (antes: ${antes})${cambioBarbero ? ` · Barbero asignado: ${b.nombre}` : ''}` });
    save(); return ok({ cita: c, barbero: b });
  }

  /* ------------------------------------------------------------------ */
  /* Barbero: RF-21 a RF-24                                              */
  /* ------------------------------------------------------------------ */
  function citasBarbero(barberoId, desde, hasta) {
    return db.citas.filter((c) => c.barberoId === barberoId && c.fecha >= desde && c.fecha <= hasta);
  }

  function registrarResultado(citaId, actor, resultado) {
    const c = cita(citaId);
    if (!c) return fail('Cita no encontrada.');
    const esAdmin = actor.rol === 'admin';
    if (!esAdmin && c.barberoId !== actor.id) return fail('Esta cita no está asignada a ti.');
    if (!['Atendida', 'No asistió'].includes(resultado)) return fail('Resultado inválido.');
    if (U.stamp(c.fecha, c.hora) > Date.now()) return fail('Aún no puedes registrar el resultado de esta cita');
    if (!esAdmin) {
      if (c.estado !== 'Confirmada') return fail('El resultado de esta cita ya fue registrado.');
      if (c.fecha < U.today()) return fail('El plazo para registrar el resultado terminó. Solo el administrador puede corregirlo.');
    } else if (c.estado === 'Cancelada') return fail('No se puede registrar resultado en una cita cancelada.');
    const previo = c.estado;
    c.estado = resultado;
    c.historial.push({ ts: Date.now(), txt: esAdmin && previo !== 'Confirmada'
      ? `Resultado corregido por ${actor.nombre}: ${previo} → ${resultado}`
      : `Resultado registrado por ${actor.nombre}: ${resultado}` });
    save(); return ok();
  }

  /* ------------------------------------------------------------------ */
  /* Administrador: citas RF-18 a RF-20                                  */
  /* ------------------------------------------------------------------ */
  function cancelarAdmin(citaId, admin, motivo) {
    const c = cita(citaId);
    if (!c) return fail('Cita no encontrada.');
    if (c.estado !== 'Confirmada') return fail('Solo se pueden cancelar citas confirmadas.');
    if (!motivo || !motivo.trim()) return fail('Debes capturar un motivo de cancelación.');
    c.estado = 'Cancelada'; c.motivo = motivo.trim();
    c.historial.push({ ts: Date.now(), txt: `Cancelada por ${admin.nombre} · Motivo: ${c.motivo}` });
    save(); return ok();
  }

  function barberosParaReasignar(citaId) {
    const c = cita(citaId);
    if (!c) return [];
    return barberosDisponibles(c.servicioId, c.fecha, c.hora, c.id).filter((b) => b.id !== c.barberoId);
  }

  function reasignar(citaId, nuevoId, admin, motivo) {
    const c = cita(citaId);
    if (!c) return fail('Cita no encontrada.');
    if (c.estado !== 'Confirmada') return fail('Solo se pueden reasignar citas confirmadas.');
    const lista = barberosParaReasignar(citaId);
    const b = lista.find((x) => x.id === Number(nuevoId));
    if (!b) return fail('No hay barberos disponibles en este horario');
    c.barberoId = b.id;
    c.reasignada = { motivo: motivo || 'Sin motivo especificado', por: admin.nombre };
    c.historial.push({ ts: Date.now(), txt: `Reasignada a ${b.nombre} por ${admin.nombre}${motivo ? ` · Motivo: ${motivo}` : ''}` });
    save(); return ok({ barbero: b });
  }

  /* ------------------------------------------------------------------ */
  /* Administrador: usuarios RF-10 a RF-13                               */
  /* ------------------------------------------------------------------ */
  function citasFuturasBarbero(barberoId) {
    return db.citas.filter((c) => c.barberoId === barberoId && c.estado === 'Confirmada' && U.stamp(c.fecha, c.hora) > Date.now());
  }

  function crearUsuario({ nombre, correo, telefono, rol, password }) {
    if (db.usuarios.some((u) => u.correo.toLowerCase() === correo.toLowerCase())) return fail('El correo ingresado ya está registrado');
    const u = { id: nextId(), nombre, correo, telefono, password, rol, activo: true, verificado: true };
    if (rol === 'barbero') u.servicios = []; // sin servicios ni horario hasta configurarlos
    db.usuarios.push(u); save();
    return ok({ user: u });
  }

  function editarUsuario(id, { nombre, telefono, rol }) {
    const u = user(id);
    if (!u) return fail('Usuario no encontrado.');
    if (u.rol === 'barbero' && rol !== 'barbero') {
      const fut = citasFuturasBarbero(u.id);
      if (fut.length) return fail(`Este barbero tiene ${fut.length} cita(s) futura(s). Reasígnalas o cancélalas antes de cambiar su rol.`, { citas: fut });
    }
    u.nombre = nombre; u.telefono = telefono;
    if (u.rol !== rol) {
      u.rol = rol;
      if (rol === 'barbero' && !u.servicios) u.servicios = [];
    }
    save(); return ok();
  }

  function cambiarEstado(id, admin) {
    const u = user(id);
    if (!u) return fail('Usuario no encontrado.');
    if (u.id === admin.id) return fail('No puedes deshabilitar tu propia cuenta.');
    if (u.activo && u.rol === 'barbero') {
      const fut = citasFuturasBarbero(u.id);
      if (fut.length) return fail(`Este barbero tiene ${fut.length} cita(s) futura(s). Reasígnalas o cancélalas antes de deshabilitarlo.`, { citas: fut });
    }
    u.activo = !u.activo; save();
    return ok({ activo: u.activo });
  }

  /* ------------------------------------------------------------------ */
  /* Administrador: servicios, horarios y bloqueos RF-14 a RF-17         */
  /* ------------------------------------------------------------------ */
  function guardarServicio(data) {
    const nombre = data.nombre.trim();
    const dup = db.servicios.find((s) => s.nombre.toLowerCase() === nombre.toLowerCase() && s.id !== Number(data.id));
    if (dup) return fail('Ya existe un servicio con ese nombre.');
    if (!/^\d+$/.test(String(data.duracion)) || Number(data.duracion) <= 0) return fail('La duración debe ser un número entero positivo.');
    if (!/^\d+(\.\d{1,2})?$/.test(String(data.precio))) return fail('El precio debe ser un número válido.');
    if (data.id) {
      const s = servicio(data.id);
      Object.assign(s, { nombre, duracion: Number(data.duracion), precio: Number(data.precio), descripcion: data.descripcion || '' });
    } else {
      db.servicios.push({ id: nextId(), nombre, duracion: Number(data.duracion), precio: Number(data.precio), descripcion: data.descripcion || '', activo: true });
    }
    save(); return ok();
  }
  function toggleServicio(id) { const s = servicio(id); s.activo = !s.activo; save(); return ok({ activo: s.activo }); }

  function guardarHorario(barberoId, h, serviciosIds) {
    if (!h.dias.length) return fail('Selecciona al menos un día laboral.');
    if (!h.entrada || !h.salida) return fail('Captura la hora de entrada y de salida.');
    if (U.toMin(h.salida) <= U.toMin(h.entrada)) return fail('La hora de salida debe ser posterior a la de entrada.');
    if ((h.descansoIni && !h.descansoFin) || (!h.descansoIni && h.descansoFin)) return fail('Captura inicio y fin del descanso, o deja ambos vacíos.');
    if (h.descansoIni) {
      if (U.toMin(h.descansoFin) <= U.toMin(h.descansoIni)) return fail('El fin del descanso debe ser posterior al inicio.');
      if (U.toMin(h.descansoIni) < U.toMin(h.entrada) || U.toMin(h.descansoFin) > U.toMin(h.salida)) return fail('El descanso debe estar dentro del horario laboral.');
    }
    db.horarios[barberoId] = { ...h };
    const b = user(barberoId);
    b.servicios = serviciosIds.map(Number);
    save();
    // Los cambios no afectan citas ya agendadas, pero se avisa cuáles quedaron fuera
    const fuera = citasFuturasBarbero(barberoId).filter((c) => {
      const ini = U.toMin(c.hora), fin = ini + c.duracion;
      return !h.dias.includes(U.dow(c.fecha)) || ini < U.toMin(h.entrada) || fin > U.toMin(h.salida)
        || (h.descansoIni && U.overlap(ini, fin, U.toMin(h.descansoIni), U.toMin(h.descansoFin)));
    });
    return ok({ fuera });
  }

  function conflictosBloqueo(b) {
    return db.citas.filter((c) => c.barberoId === Number(b.barberoId) && c.estado === 'Confirmada'
      && c.fecha >= b.fechaIni && c.fecha <= b.fechaFin
      && (!b.horaIni || U.overlap(U.toMin(c.hora), U.toMin(c.hora) + c.duracion, U.toMin(b.horaIni), U.toMin(b.horaFin))));
  }

  function validarBloqueo(b) {
    if (!b.barberoId) return 'Selecciona un barbero.';
    if (!b.fechaIni || !b.fechaFin) return 'Captura la fecha de inicio y fin.';
    if (b.fechaIni < U.today()) return 'No se pueden crear bloqueos en fechas pasadas.';
    if (b.fechaFin < b.fechaIni) return 'La fecha fin debe ser igual o posterior a la fecha inicio.';
    if ((b.horaIni && !b.horaFin) || (!b.horaIni && b.horaFin)) return 'Captura ambas horas o deja ambas vacías (día completo).';
    if (b.horaIni && U.toMin(b.horaFin) <= U.toMin(b.horaIni)) return 'La hora fin debe ser posterior a la hora inicio.';
    return null;
  }

  function crearBloqueo(b, admin, cancelarConflictos = false) {
    const err = validarBloqueo(b);
    if (err) return fail(err);
    const conf = conflictosBloqueo(b);
    if (conf.length && !cancelarConflictos) return fail('El bloqueo choca con citas existentes.', { conflictos: conf });
    for (const c of conf) cancelarAdmin(c.id, admin, `Bloqueo de agenda: ${b.motivo || 'Sin motivo'}`);
    db.bloqueos.push({ id: nextId(), barberoId: Number(b.barberoId), fechaIni: b.fechaIni, fechaFin: b.fechaFin, horaIni: b.horaIni || '', horaFin: b.horaFin || '', motivo: b.motivo || '' });
    save(); return ok({ canceladas: conf.length });
  }
  function eliminarBloqueo(id) { db.bloqueos = db.bloqueos.filter((b) => b.id !== Number(id)); save(); return ok(); }

  function reset() { ls.del(KEY); ls.del(SKEY); load(); }

  load();

  window.Store = {
    SLOT, HORIZONTE_DIAS, ANTICIPACION_MIN,
    get db() { return db; },
    user, servicio, cita, rangosBloqueados, bloqueosDe,
    barberosDisponibles, slotsDisponibles, diasDisponibles, enHorizonte,
    getSession, login, logout, registrar, verificarCorreo,
    agendar, citasCliente, esProxima, cancelarCliente, puedeModificar, reprogramar, minutosParaCita,
    citasBarbero, registrarResultado,
    cancelarAdmin, barberosParaReasignar, reasignar,
    citasFuturasBarbero, crearUsuario, editarUsuario, cambiarEstado,
    guardarServicio, toggleServicio, guardarHorario, crearBloqueo, eliminarBloqueo, conflictosBloqueo,
    reset,
  };
})();
