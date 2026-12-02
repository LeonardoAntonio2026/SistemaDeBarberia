/* Utilidades generales: fechas, horas, HTML seguro. */
(function () {
  const DIAS = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
  const DIAS_CORTO = ['Dom', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb'];
  const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
  const MESES_CORTO = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];

  const pad = (n) => String(n).padStart(2, '0');

  const U = {
    DIAS, DIAS_CORTO, MESES, MESES_CORTO,

    /** Date -> 'YYYY-MM-DD' (hora local) */
    iso(d) { return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; },
    /** 'YYYY-MM-DD' -> Date local a medianoche */
    parse(s) { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); },
    today() { return U.iso(new Date()); },
    addDays(s, n) { const d = U.parse(s); d.setDate(d.getDate() + n); return U.iso(d); },
    /** Día de la semana 0=Dom..6=Sáb */
    dow(s) { return U.parse(s).getDay(); },
    /** Lunes de la semana de la fecha dada */
    monday(s) { const w = U.dow(s); return U.addDays(s, w === 0 ? -6 : 1 - w); },

    toMin(h) { const [a, b] = h.split(':').map(Number); return a * 60 + b; },
    fromMin(m) { return `${pad(Math.floor(m / 60))}:${pad(m % 60)}`; },
    nowMin() { const d = new Date(); return d.getHours() * 60 + d.getMinutes(); },
    /** Timestamp (ms) del inicio de una cita */
    stamp(fecha, hora) { const d = U.parse(fecha); const m = U.toMin(hora); d.setHours(Math.floor(m / 60), m % 60, 0, 0); return d.getTime(); },
    overlap(a1, a2, b1, b2) { return a1 < b2 && b1 < a2; },

    /** "Viernes 20 de noviembre de 2026" */
    fechaLarga(s) { const d = U.parse(s); return `${DIAS[d.getDay()]} ${d.getDate()} de ${MESES[d.getMonth()]} de ${d.getFullYear()}`; },
    /** "Vie 20 nov 2026" */
    fechaCorta(s) { const d = U.parse(s); return `${DIAS_CORTO[d.getDay()]} ${d.getDate()} ${MESES_CORTO[d.getMonth()]} ${d.getFullYear()}`; },
    /** "15 nov 2026 · 18:42" */
    fechaHora(ts) { const d = new Date(ts); return `${d.getDate()} ${MESES_CORTO[d.getMonth()]} ${d.getFullYear()} · ${pad(d.getHours())}:${pad(d.getMinutes())}`; },
    mesAnio(y, m) { return `${MESES[m][0].toUpperCase()}${MESES[m].slice(1)} ${y}`; },

    money(n) { return '$' + Number(n).toLocaleString('es-MX', { minimumFractionDigits: 0 }); },

    esc(s) {
      return String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    },
    initials(n) { return n.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join(''); },

    $(sel, root = document) { return root.querySelector(sel); },
    $$(sel, root = document) { return [...root.querySelectorAll(sel)]; },

    /** Lee los parámetros de la ruta (#/ruta?x=1) */
    query() {
      const q = location.hash.split('?')[1] || '';
      return Object.fromEntries(new URLSearchParams(q));
    },
    sleep(ms) { return new Promise((r) => setTimeout(r, ms)); },
    validEmail(s) { return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(s); },
  };

  window.U = U;
})();
