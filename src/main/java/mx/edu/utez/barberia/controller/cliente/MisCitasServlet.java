package mx.edu.utez.barberia.controller.cliente;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.CitaDao;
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
import java.time.LocalDateTime;

/** RF-05 Consultar mis citas y RF-06 Cancelar cita. */
@WebServlet("/cliente/citas")
public class MisCitasServlet extends BaseServlet {

    private static final int TAMANO = 5;
    private final CitaService citas = new CitaService();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        boolean proximas = !"pasadas".equals(req.getParameter("tab"));
        long id = usuario(req).getId();
        LocalDateTime ahora = Reloj.ahora();
        try (Connection c = ConnectionFactory.getConnection()) {
            CitaDao dao = new CitaDao(c);
            req.setAttribute("pagina", dao.deCliente(id, proximas, ahora, Validacion.pagina(req), TAMANO));
            req.setAttribute("totalProximas", dao.contarDeCliente(id, true, ahora));
            req.setAttribute("totalPasadas", dao.contarDeCliente(id, false, ahora));
        }
        req.setAttribute("tab", proximas ? "proximas" : "pasadas");
        req.setAttribute("qs", "&tab=" + (proximas ? "proximas" : "pasadas"));
        req.setAttribute("sinCitas", Mensajes.SIN_CITAS_CLIENTE);
        vista(req, resp, "cliente/citas", "Mis citas");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        if (id != null && "cancelar".equals(req.getParameter("accion"))) {
            try {
                citas.cancelarPorCliente(usuario(req).getId(), id);
                Flash.ok(req, Mensajes.CITA_CANCELADA_CLIENTE);
            } catch (CitaService.ReglaException e) {
                Flash.error(req, e.getMessage());
            }
        }
        redirigir(req, resp, "/cliente/citas");
    }
}
