package mx.edu.utez.barberia.service;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.dao.TokenDao;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.PasswordUtil;
import mx.edu.utez.barberia.util.Reloj;

import java.sql.Connection;
import java.sql.SQLException;

/** Correos de verificacion de cuenta y de restablecimiento de contrasena. */
public final class CuentaService {

    private CuentaService() {
    }

    public static void enviarVerificacion(Connection c, Usuario u) throws SQLException {
        TokenDao dao = new TokenDao(c);
        dao.invalidarDeUsuario(u.getId(), TokenDao.VERIFICAR);
        String token = PasswordUtil.token();
        dao.crear(u.getId(), token, TokenDao.VERIFICAR, Reloj.ahora().plusHours(24));
        EmailService.enviar(u.getCorreo(), "Verifica tu correo", "Hola, " + u.getNombre(),
                "Para activar tu cuenta y poder agendar citas, confirma tu correo electrónico. El enlace vence en 24 horas.",
                AppConfig.baseUrl() + "/verificar?token=" + token, "Verificar mi correo");
    }

    public static void enviarRestablecer(Connection c, Usuario u) throws SQLException {
        TokenDao dao = new TokenDao(c);
        dao.invalidarDeUsuario(u.getId(), TokenDao.RESTABLECER);
        String token = PasswordUtil.token();
        dao.crear(u.getId(), token, TokenDao.RESTABLECER, Reloj.ahora().plusMinutes(30));
        EmailService.enviar(u.getCorreo(), "Restablece tu contraseña", "Hola, " + u.getNombre(),
                "Recibimos una solicitud para restablecer tu contraseña. El enlace vence en 30 minutos.",
                AppConfig.baseUrl() + "/restablecer?token=" + token, "Crear nueva contraseña");
    }
}
