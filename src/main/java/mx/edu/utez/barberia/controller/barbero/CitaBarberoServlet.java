package mx.edu.utez.barberia.controller.barbero;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.CitaDao;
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

/** RF-22 Consultar detalle de cita y RF-23 Registrar resultado. */
@WebServlet("/barbero/cita")
public class CitaBarberoServlet extends BaseServlet {

    private final CitaService citas = new CitaService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        Cita cita = null;
        if (id != null) {
            try (Connection c = ConnectionFactory.getConnection()) {
                cita = new CitaDao(c).buscarPorId(id);
            }
        }
        if (cita != null && cita.getBarberoId() == usuario(req).getId()) {
            boolean iniciada = cita.isYaInicio();
            boolean vencida = cita.getInicio().toLocalDate().isBefore(Reloj.hoy());
            req.setAttribute("cita", cita);
            req.setAttribute("iniciada", iniciada);
            req.setAttribute("vencida", vencida);
            req.setAttribute("puede", cita.isConfirmada() && iniciada && !vencida);
            req.setAttribute("motivoBloqueo", !iniciada ? Mensajes.RESULTADO_ANTES_DE_HORA
                    : "El plazo para registrar el resultado terminó. Solo el administrador puede corregirlo.");
        }
        vista(req, resp, "barbero/cita", "Detalle de cita");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        if (id == null) {
            redirigir(req, resp, "/barbero/agenda");
            return;
        }
        try {
            citas.registrarResultado(usuario(req), id, EstadoCita.desde(req.getParameter("resultado")));
            Flash.ok(req, Mensajes.RESULTADO_REGISTRADO);
        } catch (CitaService.ReglaException e) {
            Flash.error(req, e.getMessage());
        }
        redirigir(req, resp, "/barbero/cita?id=" + id);
    }
}
