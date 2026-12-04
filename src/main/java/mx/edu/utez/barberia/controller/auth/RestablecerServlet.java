package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.TokenDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.service.CuentaService;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.PasswordUtil;
import mx.edu.utez.barberia.util.Reloj;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/** Vista "Restablecer contraseña" enlazada desde el inicio de sesion. */
@WebServlet("/restablecer")
public class RestablecerServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String token = Validacion.texto(req, "token");
        if (!token.isEmpty()) {
            try (Connection c = ConnectionFactory.getConnection()) {
                if (new TokenDao(c).usuarioDeToken(token, TokenDao.RESTABLECER, Reloj.ahora()) == null) {
                    Flash.error(req, "El enlace no es válido o ya venció. Solicita uno nuevo.");
                    redirigir(req, resp, "/restablecer");
                    return;
                }
            }
            req.setAttribute("token", token);
        }
        vista(req, resp, "restablecer", "Restablecer contraseña");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String token = Validacion.texto(req, "token");
        try (Connection c = ConnectionFactory.getConnection()) {
            if (token.isEmpty()) {
                // Paso 1: pedir el enlace
                String correo = Validacion.texto(req, "correo").toLowerCase();
                if (!Validacion.correoValido(correo)) {
                    req.setAttribute("error", "Escribe un correo electrónico válido.");
                    vista(req, resp, "restablecer", "Restablecer contraseña");
                    return;
                }
                Usuario u = new UsuarioDao(c).buscarPorCorreo(correo);
                if (u != null && u.isActivo()) {
                    CuentaService.enviarRestablecer(c, u);
                }
                Flash.info(req, "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.");
                redirigir(req, resp, "/login");
                return;
            }
            // Paso 2: guardar la nueva contrasena
            TokenDao tokens = new TokenDao(c);
            Long usuarioId = tokens.usuarioDeToken(token, TokenDao.RESTABLECER, Reloj.ahora());
            if (usuarioId == null) {
                Flash.error(req, "El enlace no es válido o ya venció. Solicita uno nuevo.");
                redirigir(req, resp, "/restablecer");
                return;
            }
            String password = req.getParameter("password");
            if (!Validacion.passwordValida(password)) {
                req.setAttribute("token", token);
                req.setAttribute("error", "Mínimo 8 caracteres, con al menos una letra y un número.");
                vista(req, resp, "restablecer", "Restablecer contraseña");
                return;
            }
            if (!password.equals(req.getParameter("confirmar"))) {
                req.setAttribute("token", token);
                req.setAttribute("error", "Las contraseñas no coinciden.");
                vista(req, resp, "restablecer", "Restablecer contraseña");
                return;
            }
            UsuarioDao usuarios = new UsuarioDao(c);
            usuarios.cambiarPassword(usuarioId, PasswordUtil.hash(password));
            // Si llego por su correo, el correo queda verificado
            usuarios.marcarVerificado(usuarioId);
            tokens.invalidarDeUsuario(usuarioId, TokenDao.RESTABLECER);
        }
        Flash.ok(req, "Tu contraseña fue actualizada. Ya puedes iniciar sesión.");
        redirigir(req, resp, "/login");
    }
}
