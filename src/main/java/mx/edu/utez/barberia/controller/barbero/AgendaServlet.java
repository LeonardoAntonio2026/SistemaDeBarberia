package mx.edu.utez.barberia.controller.barbero;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.BloqueoDao;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.HorarioDao;
import mx.edu.utez.barberia.model.AgendaColumna;
import mx.edu.utez.barberia.model.Bloqueo;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.EstadoCita;
import mx.edu.utez.barberia.model.Horario;
import mx.edu.utez.barberia.util.Formatos;
import mx.edu.utez.barberia.util.Mensajes;
import mx.edu.utez.barberia.util.Reloj;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RF-21 Consultar mi agenda: linea de tiempo diaria o semanal, con descansos y bloqueos en gris,
 * canceladas con filtro y linea de "ahora". Reproduce el calculo de js/views/barbero.js.
 */
@WebServlet("/barbero/agenda")
public class AgendaServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        long barberoId = usuario(req).getId();
        boolean semanal = "semana".equals(req.getParameter("vista"));
        boolean canceladas = "1".equals(req.getParameter("canc"));
        LocalDateTime ahora = Reloj.ahora();
        LocalDate hoy = ahora.toLocalDate();
        LocalDate fecha = Validacion.aFecha(req.getParameter("fecha"));
        if (fecha == null) {
            fecha = hoy;
        }
        LocalDate lunes = fecha.minusDays(fecha.getDayOfWeek().getValue() - 1L);
        LocalDate desde = semanal ? lunes : fecha;
        LocalDate hasta = semanal ? lunes.plusDays(6) : fecha;

        Map<Integer, Horario> horarios = new HashMap<>();
        List<Bloqueo> bloqueos;
        List<Cita> todas;
        try (Connection c = ConnectionFactory.getConnection()) {
            new HorarioDao(c).deBarbero(barberoId).forEach(h -> horarios.put(h.getDiaSemana(), h));
            bloqueos = new BloqueoDao(c).deBarberosEnRango(List.of(barberoId), desde, hasta);
            todas = new CitaDao(c).deBarberoEnRango(barberoId, desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay(), true);
        }
        List<Cita> vivas = todas.stream().filter(x -> x.getEstado() != EstadoCita.CANCELADA).collect(Collectors.toList());
        List<Cita> citas = canceladas ? todas : vivas;

        // Rango de horas a dibujar
        int ini = Integer.MAX_VALUE;
        int fin = Integer.MIN_VALUE;
        for (Horario h : horarios.values()) {
            ini = Math.min(ini, h.getHoraEntrada());
            fin = Math.max(fin, h.getHoraSalida());
        }
        if (horarios.isEmpty()) {
            ini = 9 * 60;
            fin = 19 * 60;
        }
        for (Cita x : citas) {
            int a = minutos(x.getInicio());
            ini = Math.min(ini, a);
            fin = Math.max(fin, a + x.getDuracionMin());
        }
        ini = (ini / 60) * 60;
        fin = (int) Math.ceil(fin / 60.0) * 60;
        double ppm = semanal ? 1.3 : 1.6;

        List<AgendaColumna> columnas = new ArrayList<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            final LocalDate dia = d;
            List<Cita> delDia = citas.stream().filter(x -> x.getInicio().toLocalDate().equals(dia))
                    .sorted(Comparator.comparing(Cita::getInicio)).collect(Collectors.toList());
            columnas.add(columna(dia, horarios.get(dia.getDayOfWeek().getValue()), bloqueos, delDia, ini, fin, ppm,
                    semanal, ahora));
        }

        List<String[]> eje = new ArrayList<>();
        for (int m = ini; m <= fin; m += 60) {
            eje.add(new String[]{Formatos.minutos(m), px((m - ini) * ppm)});
        }
        req.setAttribute("eje", eje);
        req.setAttribute("alto", px((fin - ini) * ppm + 8));
        req.setAttribute("columnas", columnas);
        req.setAttribute("semanal", semanal);
        req.setAttribute("canceladas", canceladas);
        req.setAttribute("fecha", fecha.toString());
        req.setAttribute("anterior", fecha.minusDays(semanal ? 7 : 1).toString());
        req.setAttribute("siguiente", fecha.plusDays(semanal ? 7 : 1).toString());
        req.setAttribute("hoy", hoy.toString());
        req.setAttribute("hayCitas", !citas.isEmpty());
        req.setAttribute("sinCitas", Mensajes.SIN_CITAS_BARBERO);

        if (semanal) {
            LocalDate dom = lunes.plusDays(6);
            req.setAttribute("subtitulo", "Semana del " + lunes.getDayOfMonth()
                    + (lunes.getMonthValue() != dom.getMonthValue() ? " de " + Formatos.MESES[lunes.getMonthValue() - 1] : "")
                    + " al " + dom.getDayOfMonth() + " de " + Formatos.MESES[dom.getMonthValue() - 1] + " de " + dom.getYear());
        } else {
            req.setAttribute("subtitulo", Formatos.fechaLarga(fecha));
            req.setAttribute("tituloDia", Formatos.DIAS[fecha.getDayOfWeek().getValue() % 7] + " " + fecha.getDayOfMonth());
            Horario h = horarios.get(fecha.getDayOfWeek().getValue());
            if (h == null && !horarios.isEmpty()) {
                h = horarios.values().iterator().next();
            }
            req.setAttribute("horarioTexto", h == null ? "Sin horario configurado"
                    : "Horario: " + h.getEntradaTexto() + " – " + h.getSalidaTexto()
                    + (h.isTieneDescanso() ? " · Descanso " + h.getDescansoInicioTexto() + " – " + h.getDescansoFinTexto() : ""));
            req.setAttribute("kTotal", vivas.size());
            req.setAttribute("kAtendidas", vivas.stream().filter(x -> x.getEstado() == EstadoCita.ATENDIDA).count());
            req.setAttribute("kPendientes", vivas.stream().filter(x -> x.getEstado() == EstadoCita.CONFIRMADA).count());
            req.setAttribute("kNoAsistio", vivas.stream().filter(x -> x.getEstado() == EstadoCita.NO_ASISTIO).count());
            req.setAttribute("siguienteCita", vivas.stream()
                    .filter(x -> x.getEstado() == EstadoCita.CONFIRMADA && x.getInicio().isAfter(ahora))
                    .min(Comparator.comparing(Cita::getInicio)).orElse(null));
        }
        vista(req, resp, "barbero/agenda", "Mi agenda");
    }

    private AgendaColumna columna(LocalDate fecha, Horario h, List<Bloqueo> bloqueos, List<Cita> citas, int ini, int fin,
                                  double ppm, boolean compacto, LocalDateTime ahora) {
        AgendaColumna col = new AgendaColumna(fecha.toString(),
                Formatos.DIAS_CORTO[fecha.getDayOfWeek().getValue() % 7].toUpperCase(new Locale("es")),
                fecha.getDayOfMonth(), fecha.equals(ahora.toLocalDate()));
        Bloqueo diaCompleto = null;
        List<Bloqueo> parciales = new ArrayList<>();
        for (Bloqueo b : bloqueos) {
            if (b.aplicaEn(fecha)) {
                if (b.isDiaCompleto()) {
                    diaCompleto = b;
                } else {
                    parciales.add(b);
                }
            }
        }
        List<AgendaColumna.Evento> ev = col.getEventos();
        if (h == null || diaCompleto != null) {
            ev.add(new AgendaColumna.Evento("block", pos(ini, fin, ini, fin, ppm),
                    diaCompleto != null ? diaCompleto.getMotivoTexto() : "Día libre",
                    diaCompleto != null ? "Bloqueado por el administrador" : "No laboral", null, true, null));
        } else {
            if (h.getHoraEntrada() > ini) {
                ev.add(new AgendaColumna.Evento("block off", pos(ini, h.getHoraEntrada(), ini, fin, ppm), null,
                        "Fuera de horario", null, false, null));
            }
            if (h.getHoraSalida() < fin) {
                ev.add(new AgendaColumna.Evento("block off", pos(h.getHoraSalida(), fin, ini, fin, ppm), null,
                        "Fuera de horario", null, false, null));
            }
            if (h.isTieneDescanso()) {
                ev.add(new AgendaColumna.Evento("block", pos(h.getDescansoInicio(), h.getDescansoFin(), ini, fin, ppm),
                        "Descanso", h.getDescansoInicioTexto() + " – " + h.getDescansoFinTexto()
                        + (compacto ? "" : " · Configurado por el administrador"), null, true, null));
            }
            for (Bloqueo b : parciales) {
                ev.add(new AgendaColumna.Evento("block", pos(b.getHoraInicio(), b.getHoraFin(), ini, fin, ppm),
                        b.getMotivoTexto(), b.getHorasTexto(), null, true, null));
            }
        }
        for (Cita c : citas) {
            int a = minutos(c.getInicio());
            int z = a + c.getDuracionMin();
            String cliente = c.getClienteNombre() == null ? "" : c.getClienteNombre();
            String[] partes = cliente.trim().split("\\s+");
            String corto = partes.length > 1 ? partes[0].charAt(0) + ". " + partes[partes.length - 1] : cliente;
            String clase = c.getEstado().getCss() + (c.getDuracionMin() * ppm < 50 ? " short" : "");
            String sub = compacto ? c.getHoraTexto() + " · " + corto
                    : c.getHoraTexto() + " – " + c.getHoraFinTexto() + " · " + cliente + " · " + c.getEstado().getEtiqueta();
            ev.add(new AgendaColumna.Evento(clase, pos(a, z, ini, fin, ppm), c.getServicioNombre(), sub, c.getId(), false,
                    c.getServicioNombre() + " · " + c.getHoraTexto() + " · " + cliente + " · " + c.getEstado().getEtiqueta()));
        }
        if (col.isHoy()) {
            int n = minutos(ahora);
            if (n >= ini && n <= fin) {
                col.setAhoraTop((n - ini) * ppm);
            }
        }
        return col;
    }

    private static int minutos(LocalDateTime t) {
        return t.getHour() * 60 + t.getMinute();
    }

    private static String pos(int a, int b, int ini, int fin, double ppm) {
        int desde = Math.max(a, ini);
        int hasta = Math.min(b, fin);
        return "top:" + px((desde - ini) * ppm) + ";height:" + px(Math.max(14, (hasta - desde) * ppm - 3));
    }

    private static String px(double v) {
        return String.format(Locale.US, "%.1fpx", v);
    }
}
