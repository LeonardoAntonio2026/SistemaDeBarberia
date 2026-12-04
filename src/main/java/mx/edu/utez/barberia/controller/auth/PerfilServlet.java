package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.PasswordUtil;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/** Mi cuenta: datos y cambio de contrasena (necesario tras recibir una contrasena temporal). */
@WebServlet("/perfil")
public class PerfilServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        vista(req, resp, "perfil", "Mi cuenta");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        Usuario u = usuario(req);
        String actual = req.getParameter("actual");
        String nueva = req.getParameter("nueva");
        String confirmar = req.getParameter("confirmar");
        String error = null;
        if (!PasswordUtil.verificar(actual, u.getPasswordHash())) {
            error = "La contraseña actual no es correcta.";
        } else if (!Validacion.passwordValida(nueva)) {
            error = "La nueva contraseña debe tener mínimo 8 caracteres, con al menos una letra y un número.";
        } else if (!nueva.equals(confirmar)) {
            error = "Las contraseñas no coinciden.";
        }
        if (error != null) {
            req.setAttribute("error", error);
            vista(req, resp, "perfil", "Mi cuenta");
            return;
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            new UsuarioDao(c).cambiarPassword(u.getId(), PasswordUtil.hash(nueva));
        }
        Flash.ok(req, "Tu contraseña fue actualizada.");
        redirigir(req, resp, "/perfil");
    }
}
