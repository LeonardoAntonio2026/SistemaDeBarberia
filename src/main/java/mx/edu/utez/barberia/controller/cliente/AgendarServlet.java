package mx.edu.utez.barberia.controller.cliente;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.Servicio;
import mx.edu.utez.barberia.service.CitaService;
import mx.edu.utez.barberia.service.DisponibilidadService;
import mx.edu.utez.barberia.util.Flash;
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
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RF-03 Consultar disponibilidad, RF-04 Agendar cita y RF-07 Reprogramar (?reprogramar=ID).
 * Pantalla en 3 columnas: servicio, dia (calendario mensual) y horario.
 */
@WebServlet("/cliente/agendar")
public class AgendarServlet extends BaseServlet {

    private final CitaService citas = new CitaService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        long clienteId = usuario(req).getId();

        Long confirmada = Validacion.aLong(req.getParameter("confirmada"));
        if (confirmada != null) {
            mostrarConfirmacion(req, resp, clienteId, confirmada);
            return;
        }

        Long citaId = Validacion.aLong(req.getParameter("reprogramar"));
        Long servicioId = Validacion.aLong(req.getParameter("servicio"));
        if (citaId != null) {
            try {
                Cita cita = citas.citaReprogramable(clienteId, citaId);
                req.setAttribute("cita", cita);
                servicioId = cita.getServicioId();
            } catch (CitaService.ReglaException e) {
                Flash.error(req, e.getMessage());
                redirigir(req, resp, "/cliente/citas");
                return;
            }
        }

        LocalDateTime ahora = Reloj.ahora();
        LocalDate hoy = ahora.toLocalDate();
        LocalDate limite = hoy.plusDays(AppConfig.diasAdelante());
        YearMonth primero = YearMonth.from(hoy);
        YearMonth ultimo = YearMonth.from(limite);
        LocalDate fecha = Validacion.aFecha(req.getParameter("fecha"));
        YearMonth mes = Validacion.aMes(req.getParameter("mes"));
        if (mes == null) {
            mes = fecha != null ? YearMonth.from(fecha) : primero;
        }
        if (mes.isBefore(primero)) {
            mes = primero;
        }
        if (mes.isAfter(ultimo)) {
            mes = ultimo;
        }

        try (Connection c = ConnectionFactory.getConnection()) {
            ServicioDao servicioDao = new ServicioDao(c);
            List<Servicio> activos = servicioDao.listarActivos();
            Servicio servicio = servicioId == null ? null : servicioDao.buscarPorId(servicioId);
            if (servicio != null && !servicio.isActivo() && citaId == null) {
                servicio = null;
            }
            // Preseleccionar el primer servicio para reducir pasos (como el prototipo)
            if (servicio == null && citaId == null && !activos.isEmpty()) {
                servicio = activos.get(0);
            }
            req.setAttribute("servicios", citaId != null && servicio != null ? List.of(servicio) : activos);

            Set<LocalDate> dias = Set.of();
            if (servicio != null) {
                LocalDate desde = mes.atDay(1).isBefore(hoy) ? hoy : mes.atDay(1);
                LocalDate hasta = mes.atEndOfMonth().isAfter(limite) ? limite : mes.atEndOfMonth();
                DisponibilidadService disp = new DisponibilidadService(c);
                DisponibilidadService.Datos datos = disp.cargar(servicio, desde, hasta, clienteId, citaId);
                dias = desde.isAfter(hasta) ? Set.of() : disp.diasDisponibles(datos, desde, hasta, ahora);
                if (fecha != null && YearMonth.from(fecha).equals(mes) && !fecha.isBefore(hoy) && !fecha.isAfter(limite)) {
                    List<String> horas = disp.horariosDelDia(datos, fecha, ahora).keySet().stream()
                            .map(Formatos::hora).collect(Collectors.toList());
                    req.setAttribute("fecha", fecha.toString());
                    req.setAttribute("fechaTexto", Formatos.fechaLarga(fecha));
                    req.setAttribute("horas", horas);
                }
            }
            req.setAttribute("servicio", servicio);
            req.setAttribute("celdas", construirCalendario(mes, dias, fecha, hoy));
            req.setAttribute("mes", mes.toString());
            req.setAttribute("mesTexto", Formatos.mes(mes.atDay(1)));
            req.setAttribute("mesAnterior", mes.isAfter(primero) ? mes.minusMonths(1).toString() : null);
            req.setAttribute("mesSiguiente", mes.isBefore(ultimo) ? mes.plusMonths(1).toString() : null);
            req.setAttribute("diasDisponibles", dias.size());
        }
        vista(req, resp, "cliente/agendar", citaId != null ? "Reprogramar cita" : "Agenda una cita");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        long clienteId = usuario(req).getId();
        String accion = Validacion.texto(req, "accion");
        Long servicioId = Validacion.aLong(req.getParameter("servicio"));
        Long citaId = Validacion.aLong(req.getParameter("reprogramar"));
        LocalDate fecha = Validacion.aFecha(req.getParameter("fecha"));
        LocalTime hora = Validacion.aHora(req.getParameter("hora"));
        if (fecha == null || hora == null || (servicioId == null && citaId == null)) {
            Flash.error(req, "Elige el servicio, el día y el horario.");
            redirigir(req, resp, "/cliente/agendar");
            return;
        }
        String volver = "/cliente/agendar?fecha=" + fecha
                + (citaId != null ? "&reprogramar=" + citaId : "&servicio=" + servicioId);
        try {
            if ("confirmar".equals(accion)) {
                if (citaId != null) {
                    citas.reprogramar(clienteId, citaId, fecha, hora);
                    Flash.ok(req, Mensajes.CITA_REPROGRAMADA);
                    redirigir(req, resp, "/cliente/agendar?confirmada=" + citaId + "&r=1");
                } else {
                    long id = citas.agendar(clienteId, servicioId, fecha, hora);
                    Flash.ok(req, Mensajes.CITA_AGENDADA);
                    redirigir(req, resp, "/cliente/agendar?confirmada=" + id);
                }
                return;
            }
            // Resumen antes de confirmar
            Cita original = null;
            if (citaId != null) {
                original = citas.citaReprogramable(clienteId, citaId);
                servicioId = original.getServicioId();
            }
            req.setAttribute("propuesta", citas.proponer(clienteId, servicioId, fecha, hora, citaId));
            req.setAttribute("cita", original);
            req.setAttribute("hora", Formatos.hora(hora));
            vista(req, resp, "cliente/resumen", citaId != null ? "Confirmar cambio" : "Confirmar cita");
        } catch (CitaService.ReglaException e) {
            Flash.error(req, e.getMessage());
            // Si el horario fue tomado, se regresa al dia para que la lista se actualice
            redirigir(req, resp, volver);
        }
    }

    private void mostrarConfirmacion(HttpServletRequest req, HttpServletResponse resp, long clienteId, long citaId)
            throws ServletException, IOException, SQLException {
        Cita cita;
        try (Connection c = ConnectionFactory.getConnection()) {
            cita = new CitaDao(c).buscarPorId(citaId);
        }
        if (cita == null || cita.getClienteId() != clienteId) {
            redirigir(req, resp, "/cliente/citas");
            return;
        }
        boolean repro = "1".equals(req.getParameter("r"));
        req.setAttribute("cita", cita);
        req.setAttribute("mensaje", repro ? Mensajes.CITA_REPROGRAMADA : Mensajes.CITA_AGENDADA);
        vista(req, resp, "cliente/confirmacion", repro ? "Cita reprogramada" : "Cita agendada");
    }

    /** Celdas del mes con lunes primero; null = hueco antes del dia 1. */
    private List<Dia> construirCalendario(YearMonth mes, Set<LocalDate> disponibles, LocalDate seleccion,
                                          LocalDate hoy) {
        List<Dia> celdas = new ArrayList<>();
        int huecos = mes.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < huecos; i++) {
            celdas.add(null);
        }
        for (int d = 1; d <= mes.lengthOfMonth(); d++) {
            LocalDate f = mes.atDay(d);
            celdas.add(new Dia(f, disponibles.contains(f), f.equals(seleccion), f.equals(hoy)));
        }
        return celdas;
    }

    /** Celda del calendario. */
    public static final class Dia {
        private final LocalDate fecha;
        private final boolean disponible;
        private final boolean seleccionado;
        private final boolean hoy;

        Dia(LocalDate fecha, boolean disponible, boolean seleccionado, boolean hoy) {
            this.fecha = fecha;
            this.disponible = disponible;
            this.seleccionado = seleccionado;
            this.hoy = hoy;
        }

        public String getIso() {
            return fecha.toString();
        }

        public int getNumero() {
            return fecha.getDayOfMonth();
        }

        public String getEtiqueta() {
            return Formatos.fechaLarga(fecha) + (disponible ? ", con horarios" : ", sin disponibilidad");
        }

        public boolean isDisponible() {
            return disponible;
        }

        public boolean isSeleccionado() {
            return seleccionado;
        }

        public boolean isHoy() {
            return hoy;
        }
    }
}
