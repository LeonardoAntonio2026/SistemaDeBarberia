package mx.edu.utez.barberia.controller.admin;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.EstadoCita;
import mx.edu.utez.barberia.service.CitaService;
import mx.edu.utez.barberia.util.Flash;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** RF-18 Consultar todas las citas, RF-19 Cancelar, RF-20 Reasignar y correccion de resultado. */
@WebServlet("/admin/citas")
public class CitasAdminServlet extends BaseServlet {

    private static final int TAMANO = 10;
    private final CitaService citas = new CitaService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        if (id != null) {
            detalle(req, resp, id);
            return;
        }
        LocalDate fecha = Validacion.aFecha(req.getParameter("fecha"));
        Long barbero = Validacion.aLong(req.getParameter("barbero"));
        String cliente = Validacion.texto(req, "cliente");
        Long servicio = Validacion.aLong(req.getParameter("servicio"));
        EstadoCita estado = EstadoCita.desde(req.getParameter("estado"));
        try (Connection c = ConnectionFactory.getConnection()) {
            req.setAttribute("pagina", new CitaDao(c).buscar(fecha, barbero, cliente, servicio, estado, false,
                    Reloj.ahora(), Validacion.pagina(req), TAMANO));
            req.setAttribute("barberos", new UsuarioDao(c).listarBarberos(false));
            req.setAttribute("servicios", new ServicioDao(c).listarTodos());
        }
        Map<String, String> f = new HashMap<>();
        f.put("fecha", fecha == null ? "" : fecha.toString());
        f.put("barbero", barbero == null ? "" : barbero.toString());
        f.put("cliente", cliente);
        f.put("servicio", servicio == null ? "" : servicio.toString());
        f.put("estado", estado == null ? "" : estado.name());
        req.setAttribute("f", f);
        req.setAttribute("estados", EstadoCita.values());
        req.setAttribute("qs", "&fecha=" + f.get("fecha") + "&barbero=" + f.get("barbero") + "&cliente=" + enc(cliente)
                + "&servicio=" + f.get("servicio") + "&estado=" + f.get("estado"));
        vista(req, resp, "admin/citas", "Citas");
    }

    private void detalle(HttpServletRequest req, HttpServletResponse resp, long id)
            throws ServletException, IOException, SQLException {
        Cita cita;
        try (Connection c = ConnectionFactory.getConnection()) {
            CitaDao dao = new CitaDao(c);
            cita = dao.buscarPorId(id);
            if (cita != null) {
                req.setAttribute("historial", dao.historial(id));
            }
        }
        if (cita != null) {
            req.setAttribute("cita", cita);
            req.setAttribute("disponibles", cita.isConfirmada() && cita.isFutura()
                    ? citas.barberosParaReasignar(cita) : List.of());
            req.setAttribute("puedeResultado", cita.getEstado() != EstadoCita.CANCELADA && cita.isYaInicio());
        }
        vista(req, resp, "admin/cita-detalle", "Detalle de cita");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        String accion = Validacion.texto(req, "accion");
        if (id == null) {
            redirigir(req, resp, "/admin/citas");
            return;
        }
        try {
            switch (accion) {
                case "cancelar":
                    citas.cancelarPorAdmin(usuario(req), id, Validacion.texto(req, "motivo"));
                    Flash.ok(req, Mensajes.CITA_CANCELADA_ADMIN);
                    break;
                case "reasignar":
                    Long nuevo = Validacion.aLong(req.getParameter("barbero"));
                    if (nuevo == null) {
                        throw new CitaService.ReglaException(Mensajes.SIN_BARBEROS);
                    }
                    String nombre = citas.reasignar(usuario(req), id, nuevo, Validacion.texto(req, "motivo"));
                    Flash.ok(req, "La cita fue reasignada a " + nombre);
                    break;
                case "resultado":
                    citas.corregirResultado(usuario(req), id, EstadoCita.desde(req.getParameter("estado")));
                    Flash.ok(req, Mensajes.RESULTADO_REGISTRADO);
                    break;
                default:
                    break;
            }
        } catch (CitaService.ReglaException e) {
            Flash.error(req, e.getMessage());
        }
        redirigir(req, resp, "/admin/citas?id=" + id);
    }
}
