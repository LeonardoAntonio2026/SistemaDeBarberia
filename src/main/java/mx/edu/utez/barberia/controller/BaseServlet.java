package mx.edu.utez.barberia.controller;

import mx.edu.utez.barberia.filter.AuthFilter;
import mx.edu.utez.barberia.model.Usuario;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/** Utilidades comunes de los servlets. Los errores de BD terminan en la pagina de error 500. */
public abstract class BaseServlet extends HttpServlet {

    @Override
    protected final void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            get(req, resp);
        } catch (SQLException e) {
            log("Error de base de datos", e);
            throw new ServletException("Error de base de datos", e);
        }
    }

    @Override
    protected final void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            post(req, resp);
        } catch (SQLException e) {
            log("Error de base de datos", e);
            throw new ServletException("Error de base de datos", e);
        }
    }

    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    protected void vista(HttpServletRequest req, HttpServletResponse resp, String nombre, String titulo)
            throws ServletException, IOException {
        req.setAttribute("titulo", titulo);
        req.getRequestDispatcher("/WEB-INF/views/" + nombre + ".jsp").forward(req, resp);
    }

    protected void redirigir(HttpServletRequest req, HttpServletResponse resp, String ruta) throws IOException {
        resp.sendRedirect(req.getContextPath() + ruta);
    }

    protected Usuario usuario(HttpServletRequest req) {
        return (Usuario) req.getSession().getAttribute(AuthFilter.USUARIO);
    }

    protected static String enc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }
}
