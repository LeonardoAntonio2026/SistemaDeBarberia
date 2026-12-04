package mx.edu.utez.barberia.controller.admin;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.BloqueoDao;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Bloqueo;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.EstadoCita;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.service.CitaService;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Formatos;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** RF-17 Bloquear horarios o dias de un barbero (consultar, crear y eliminar). */
@WebServlet("/admin/bloqueos")
public class BloqueosServlet extends BaseServlet {

    private static final int TAMANO = 8;
    public static final String[] MOTIVOS = {"Vacaciones", "Incapacidad", "Día libre", "Evento", "Permiso", "Otro"};

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            cargarVista(req, c);
        }
        vista(req, resp, "admin/bloqueos", "Bloqueos");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String accion = Validacion.texto(req, "accion");
        try (Connection c = ConnectionFactory.getConnection()) {
            if ("eliminar".equals(accion)) {
                Long id = Validacion.aLong(req.getParameter("id"));
                if (id != null) {
                    new BloqueoDao(c).eliminar(id);
                    Flash.ok(req, "El bloqueo fue eliminado");
                }
                redirigir(req, resp, "/admin/bloqueos");
                return;
            }
            crear(req, resp, c);
        }
    }

    private void crear(HttpServletRequest req, HttpServletResponse resp, Connection c)
            throws ServletException, IOException, SQLException {
        Long barberoId = Validacion.aLong(req.getParameter("barbero"));
        LocalDate inicio = Validacion.aFecha(req.getParameter("fechaInicio"));
        LocalDate fin = Validacion.aFecha(req.getParameter("fechaFin"));
        String hi = Validacion.texto(req, "horaInicio");
        String hf = Validacion.texto(req, "horaFin");
        Integer horaInicio = Formatos.aMinutos(hi);
        Integer horaFin = Formatos.aMinutos(hf);
        String motivo = Validacion.texto(req, "motivo");
        boolean cancelarConflictos = "1".equals(req.getParameter("cancelarConflictos"));

        Usuario barbero = barberoId == null ? null : new UsuarioDao(c).buscarPorId(barberoId);
        String error = null;
        if (barbero == null || barbero.getRol() != Rol.BARBERO) {
            error = "Selecciona un barbero.";
        } else if (inicio == null || fin == null) {
            error = "Captura la fecha de inicio y fin.";
        } else if (inicio.isBefore(Reloj.hoy())) {
            error = "No se pueden crear bloqueos en fechas pasadas.";
        } else if (fin.isBefore(inicio)) {
            error = "La fecha fin debe ser igual o posterior a la fecha inicio.";
        } else if (hi.isEmpty() != hf.isEmpty() || (!hi.isEmpty() && (horaInicio == null || horaFin == null))) {
            error = "Captura ambas horas o deja ambas vacías (día completo).";
        } else if (horaInicio != null && horaFin <= horaInicio) {
            error = "La hora fin debe ser posterior a la hora inicio.";
        } else if (motivo.length() > 200) {
            error = "El motivo no puede pasar de 200 caracteres.";
        }
        if (error != null) {
            req.setAttribute("error", error);
            volverAlFormulario(req, resp, c, null);
            return;
        }

        Bloqueo b = new Bloqueo();
        b.setBarberoId(barbero.getId());
        b.setFechaInicio(inicio);
        b.setFechaFin(fin);
        b.setHoraInicio(horaInicio);
        b.setHoraFin(horaFin);
        b.setMotivo(motivo);

        List<Cita> conflictos = new ArrayList<>();
        c.setAutoCommit(false);
        try {
            CitaService.bloquearAgenda(c);
            for (Cita cita : new CitaDao(c).deBarberoEnRango(barbero.getId(), inicio.atStartOfDay(),
                    fin.plusDays(1).atStartOfDay(), false)) {
                int a = cita.getInicio().getHour() * 60 + cita.getInicio().getMinute();
                if (cita.getEstado() == EstadoCita.CONFIRMADA
                        && b.cubre(cita.getInicio().toLocalDate(), a, a + cita.getDuracionMin())) {
                    conflictos.add(cita);
                }
            }
            if (conflictos.isEmpty() || cancelarConflictos) {
                String m = "Bloqueo de agenda: " + (motivo.isEmpty() ? "Sin motivo" : motivo);
                for (Cita cita : conflictos) {
                    CitaService.cancelarPorAdmin(c, usuario(req), cita.getId(), m);
                }
                new BloqueoDao(c).insertar(b);
            }
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } catch (CitaService.ReglaException e) {
            c.rollback();
            throw new SQLException(e.getMessage(), e);
        } finally {
            c.setAutoCommit(true);
        }
        if (!conflictos.isEmpty() && !cancelarConflictos) {
            volverAlFormulario(req, resp, c, conflictos);
            return;
        }
        Flash.ok(req, conflictos.isEmpty() ? "El bloqueo fue creado correctamente"
                : "Bloqueo creado. Se cancelaron " + conflictos.size() + " cita(s).");
        redirigir(req, resp, "/admin/bloqueos");
    }

    private void volverAlFormulario(HttpServletRequest req, HttpServletResponse resp, Connection c, List<Cita> conflictos)
            throws ServletException, IOException, SQLException {
        req.setAttribute("conflictos", conflictos);
        Map<String, String> form = new HashMap<>();
        for (String k : new String[]{"barbero", "fechaInicio", "fechaFin", "horaInicio", "horaFin", "motivo"}) {
            form.put(k, Validacion.texto(req, k));
        }
        req.setAttribute("form", form);
        cargarVista(req, c);
        vista(req, resp, "admin/bloqueos", "Bloqueos");
    }

    private void cargarVista(HttpServletRequest req, Connection c) throws SQLException {
        Long filtro = Validacion.aLong(req.getParameter("fbar"));
        req.setAttribute("barberos", new UsuarioDao(c).listarBarberos(false));
        req.setAttribute("pagina", new BloqueoDao(c).listar(filtro, true, Reloj.hoy(), Validacion.pagina(req), TAMANO));
        req.setAttribute("fbar", filtro == null ? "" : filtro.toString());
        req.setAttribute("hoy", Reloj.hoy().toString());
        req.setAttribute("motivos", MOTIVOS);
        req.setAttribute("qs", "&fbar=" + (filtro == null ? "" : filtro));
    }
}
