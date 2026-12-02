package mx.edu.utez.barberia.dao;

import mx.edu.utez.barberia.model.Pagina;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Reloj;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDao extends DaoBase {

    private static final String COLUMNAS =
            "id, nombre, correo, telefono, password_hash, rol, activo, correo_verificado, creado_en";

    public UsuarioDao(Connection con) {
        super(con);
    }

    public Usuario buscarPorId(long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNAS + " FROM usuarios WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public Usuario buscarPorCorreo(String correo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNAS + " FROM usuarios WHERE correo = ?")) {
            ps.setString(1, correo.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public boolean existeCorreo(String correo) throws SQLException {
        return buscarPorCorreo(correo) != null;
    }

    public long insertar(Usuario u) throws SQLException {
        String sql = "INSERT INTO usuarios (nombre, correo, telefono, password_hash, rol, activo, correo_verificado, creado_en) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, new String[]{"ID"})) {
            ps.setString(1, u.getNombre());
            ps.setString(2, u.getCorreo().trim().toLowerCase());
            setTextoNulo(ps, 3, u.getTelefono());
            ps.setString(4, u.getPasswordHash());
            ps.setString(5, u.getRol().name());
            ps.setInt(6, u.isActivo() ? 1 : 0);
            ps.setInt(7, u.isCorreoVerificado() ? 1 : 0);
            bindUno(ps, 8, Reloj.ahora());
            return insertarConId(ps);
        }
    }

    public void actualizar(long id, String nombre, String telefono, Rol rol) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE usuarios SET nombre = ?, telefono = ?, rol = ? WHERE id = ?")) {
            ps.setString(1, nombre);
            setTextoNulo(ps, 2, telefono);
            ps.setString(3, rol.name());
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }

    public void cambiarEstado(long id, boolean activo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE usuarios SET activo = ? WHERE id = ?")) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void cambiarPassword(long id, String hash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE usuarios SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, hash);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void marcarVerificado(long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE usuarios SET correo_verificado = 1 WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    /** RF-10: busqueda por nombre y filtros por rol y estado, paginada. */
    public Pagina<Usuario> buscar(String nombre, Rol rol, Boolean activo, int pagina, int tamano) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (nombre != null && !nombre.isBlank()) {
            where.append(" AND UPPER(nombre) LIKE ?");
            params.add("%" + nombre.trim().toUpperCase() + "%");
        }
        if (rol != null) {
            where.append(" AND rol = ?");
            params.add(rol.name());
        }
        if (activo != null) {
            where.append(" AND activo = ?");
            params.add(activo);
        }
        long total = contar("SELECT COUNT(*) FROM usuarios" + where, params);
        List<Object> p2 = new ArrayList<>(params);
        p2.add(Pagina.offset(pagina, tamano));
        p2.add(tamano);
        List<Usuario> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNAS + " FROM usuarios" + where
                + " ORDER BY nombre, id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY")) {
            bind(ps, p2);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return new Pagina<>(lista, pagina, tamano, total);
    }

    public List<Usuario> listarBarberos(boolean soloActivos) throws SQLException {
        String sql = "SELECT " + COLUMNAS + " FROM usuarios WHERE rol = 'BARBERO'"
                + (soloActivos ? " AND activo = 1" : "") + " ORDER BY id";
        List<Usuario> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    /** Barberos activos que tienen asignado el servicio (base de la disponibilidad). */
    public List<Usuario> barberosConServicio(long servicioId) throws SQLException {
        String sql = "SELECT u.id, u.nombre, u.correo, u.telefono, u.password_hash, u.rol, u.activo, "
                + "u.correo_verificado, u.creado_en FROM usuarios u "
                + "JOIN barbero_servicio bs ON bs.barbero_id = u.id "
                + "WHERE bs.servicio_id = ? AND u.rol = 'BARBERO' AND u.activo = 1 ORDER BY u.id";
        List<Usuario> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, servicioId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public long contarPorRol(Rol rol, boolean soloActivos) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(rol.name());
        return contar("SELECT COUNT(*) FROM usuarios WHERE rol = ?" + (soloActivos ? " AND activo = 1" : ""), p);
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setId(rs.getLong("id"));
        u.setNombre(rs.getString("nombre"));
        u.setCorreo(rs.getString("correo"));
        u.setTelefono(rs.getString("telefono"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRol(Rol.desde(rs.getString("rol")));
        u.setActivo(rs.getInt("activo") == 1);
        u.setCorreoVerificado(rs.getInt("correo_verificado") == 1);
        u.setCreadoEn(fechaHora(rs, "creado_en"));
        return u;
    }
}
