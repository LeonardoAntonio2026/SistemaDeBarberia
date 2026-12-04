package mx.edu.utez.barberia.filter;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.auth.RaizServlet;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Flash;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Exige sesion iniciada y el rol correcto segun la ruta (/cliente, /admin, /barbero).
 * En cada peticion vuelve a leer al usuario: si el administrador lo deshabilita, pierde el acceso.
 */
public class AuthFilter implements Filter {

    public static final String USUARIO = "usuario";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        HttpSession session = req.getSession(false);
        Usuario enSesion = session == null ? null : (Usuario) session.getAttribute(USUARIO);
        if (enSesion == null) {
            if (session != null && "GET".equals(req.getMethod())) {
                Flash.aviso(req, "Tu sesión expiró o no has iniciado sesión. Inicia sesión de nuevo.");
            }
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        Usuario actual;
        try (Connection c = ConnectionFactory.getConnection()) {
            actual = new UsuarioDao(c).buscarPorId(enSesion.getId());
        } catch (SQLException e) {
            throw new ServletException("Error de base de datos", e);
        }
        if (actual == null || !actual.isActivo()) {
            session.invalidate();
            HttpSession nueva = req.getSession(true);
            nueva.setAttribute("flash", new Flash.Mensaje("error", "Tu cuenta está inactiva. Comunícate con la barbería.", null));
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        session.setAttribute(USUARIO, actual);

        String ruta = req.getServletPath();
        Rol requerido = ruta.startsWith("/admin") ? Rol.ADMIN
                : ruta.startsWith("/barbero") ? Rol.BARBERO
                : ruta.startsWith("/cliente") ? Rol.CLIENTE
                : null;
        if (requerido != null && actual.getRol() != requerido) {
            Flash.aviso(req, "No tienes acceso a esa sección");
            resp.sendRedirect(req.getContextPath() + RaizServlet.inicioDe(actual));
            return;
        }
        chain.doFilter(request, response);
    }
}
