package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.filter.AuthFilter;
import mx.edu.utez.barberia.model.Usuario;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/** Al abrir la aplicacion: sin sesion -> Inicio de sesion (RF-02); con sesion -> pantalla de su rol. */
@WebServlet("")
public class RaizServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        Usuario u = s == null ? null : (Usuario) s.getAttribute(AuthFilter.USUARIO);
        redirigir(req, resp, inicioDe(u));
    }

    public static String inicioDe(Usuario u) {
        if (u == null) {
            return "/login";
        }
        switch (u.getRol()) {
            case ADMIN:
                return "/admin/citas";
            case BARBERO:
                return "/barbero/agenda";
            default:
                return "/cliente/agendar";
        }
    }
}
