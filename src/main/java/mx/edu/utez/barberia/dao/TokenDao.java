package mx.edu.utez.barberia.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Tokens de un solo uso (verificar correo / restablecer contrasena). */
public class TokenDao extends DaoBase {

    public static final String VERIFICAR = "VERIFICAR";
    public static final String RESTABLECER = "RESTABLECER";

    public TokenDao(Connection con) {
        super(con);
    }

    public void crear(long usuarioId, String token, String tipo, LocalDateTime expira) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO tokens (usuario_id, token, tipo, expira, usado) VALUES (?, ?, ?, ?, 0)")) {
            ps.setLong(1, usuarioId);
            ps.setString(2, token);
            ps.setString(3, tipo);
            bindUno(ps, 4, expira);
            ps.executeUpdate();
        }
    }

    /** Devuelve el id del usuario si el token existe, es del tipo, no se uso y no expiro. */
    public Long usuarioDeToken(String token, String tipo, LocalDateTime ahora) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT usuario_id FROM tokens WHERE token = ? AND tipo = ? AND usado = 0 AND expira > ?")) {
            ps.setString(1, token);
            ps.setString(2, tipo);
            bindUno(ps, 3, ahora);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    public void invalidarDeUsuario(long usuarioId, String tipo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE tokens SET usado = 1 WHERE usuario_id = ? AND tipo = ? AND usado = 0")) {
            ps.setLong(1, usuarioId);
            ps.setString(2, tipo);
            ps.executeUpdate();
        }
    }
}
