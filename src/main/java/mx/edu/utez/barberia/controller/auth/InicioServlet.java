package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Servicio;
import mx.edu.utez.barberia.model.Usuario;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Pagina publica: servicios, barberos, precios y contacto. */
@WebServlet("/inicio")
public class InicioServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            ServicioDao servicios = new ServicioDao(c);
            req.setAttribute("servicios", servicios.listarActivos());
            Map<Usuario, String> barberos = new LinkedHashMap<>();
            for (Usuario b : new UsuarioDao(c).listarBarberos(true)) {
                List<Servicio> suyos = servicios.deBarbero(b.getId());
                String txt = suyos.stream().filter(Servicio::isActivo).map(Servicio::getNombre)
                        .collect(Collectors.joining(" · "));
                barberos.put(b, txt.isEmpty() ? "Sin servicios asignados" : txt);
            }
            req.setAttribute("barberos", barberos);
        }
        vista(req, resp, "inicio", "Inicio");
    }
}
