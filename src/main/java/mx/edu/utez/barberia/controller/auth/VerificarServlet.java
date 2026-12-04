package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.TokenDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.service.CuentaService;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Reloj;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Verificacion de correo (requerimiento de confiabilidad: evitar citas fantasma).
 * GET ?correo=  -> pantalla "Verifica tu correo";  GET ?token= -> activa la cuenta.
 */
@WebServlet("/verificar")
public class VerificarServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String token = Validacion.texto(req, "token");
        if (token.isEmpty()) {
            req.setAttribute("correo", Validacion.texto(req, "correo"));
            vista(req, resp, "verificar", "Verifica tu correo");
            return;
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            TokenDao tokens = new TokenDao(c);
            Long usuarioId = tokens.usuarioDeToken(token, TokenDao.VERIFICAR, Reloj.ahora());
            if (usuarioId == null) {
                Flash.error(req, "El enlace de verificación no es válido o ya venció. Solicita uno nuevo.");
                redirigir(req, resp, "/verificar");
                return;
            }
            new UsuarioDao(c).marcarVerificado(usuarioId);
            tokens.invalidarDeUsuario(usuarioId, TokenDao.VERIFICAR);
        }
        Flash.ok(req, "Tu correo fue verificado. Ya puedes iniciar sesión.");
        redirigir(req, resp, "/login");
    }

    /** Reenviar el correo de verificacion. */
    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        String correo = Validacion.texto(req, "correo").toLowerCase();
        if (Validacion.correoValido(correo)) {
            try (Connection c = ConnectionFactory.getConnection()) {
                Usuario u = new UsuarioDao(c).buscarPorCorreo(correo);
                if (u != null && u.isActivo() && !u.isCorreoVerificado()) {
                    CuentaService.enviarVerificacion(c, u);
                }
            }
        }
        Flash.info(req, "Si el correo está registrado y pendiente de verificar, te enviamos un nuevo enlace.");
        redirigir(req, resp, "/verificar?correo=" + enc(correo));
    }
}
