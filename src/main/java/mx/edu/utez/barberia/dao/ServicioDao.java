package mx.edu.utez.barberia.dao;

import mx.edu.utez.barberia.model.Pagina;
import mx.edu.utez.barberia.model.Servicio;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ServicioDao extends DaoBase {

    private static final String COLUMNAS = "id, nombre, duracion_min, precio, descripcion, activo";

    public ServicioDao(Connection con) {
        super(con);
    }

    public Servicio buscarPorId(long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNAS + " FROM servicios WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public List<Servicio> listarActivos() throws SQLException {
        return lista("SELECT " + COLUMNAS + " FROM servicios WHERE activo = 1 ORDER BY id");
    }

    public List<Servicio> listarTodos() throws SQLException {
        return lista("SELECT " + COLUMNAS + " FROM servicios ORDER BY nombre");
    }

    public Pagina<Servicio> listar(int pagina, int tamano) throws SQLException {
        long total = contar("SELECT COUNT(*) FROM servicios", new ArrayList<>());
        List<Servicio> elementos = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT " + COLUMNAS
                + " FROM servicios ORDER BY nombre OFFSET ? ROWS FETCH NEXT ? ROWS ONLY")) {
            ps.setInt(1, Pagina.offset(pagina, tamano));
            ps.setInt(2, tamano);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    elementos.add(mapear(rs));
                }
            }
        }
        return new Pagina<>(elementos, pagina, tamano, total);
    }

    public boolean existeNombre(String nombre, Long excluirId) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(nombre.trim().toUpperCase());
        String sql = "SELECT COUNT(*) FROM servicios WHERE UPPER(nombre) = ?";
        if (excluirId != null) {
            sql += " AND id <> ?";
            p.add(excluirId);
        }
        return contar(sql, p) > 0;
    }

    public long insertar(Servicio s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO servicios (nombre, duracion_min, precio, descripcion, activo) VALUES (?, ?, ?, ?, 1)",
                new String[]{"ID"})) {
            ps.setString(1, s.getNombre());
            ps.setInt(2, s.getDuracionMin());
            ps.setBigDecimal(3, s.getPrecio());
            setTextoNulo(ps, 4, s.getDescripcion());
            return insertarConId(ps);
        }
    }

    public void actualizar(Servicio s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE servicios SET nombre = ?, duracion_min = ?, precio = ?, descripcion = ? WHERE id = ?")) {
            ps.setString(1, s.getNombre());
            ps.setInt(2, s.getDuracionMin());
            ps.setBigDecimal(3, s.getPrecio());
            setTextoNulo(ps, 4, s.getDescripcion());
            ps.setLong(5, s.getId());
            ps.executeUpdate();
        }
    }

    public void cambiarEstado(long id, boolean activo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE servicios SET activo = ? WHERE id = ?")) {
            ps.setInt(1, activo ? 1 : 0);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    // ---------- RF-16: servicios que realiza cada barbero ----------

    public Set<Long> idsDeBarbero(long barberoId) throws SQLException {
        Set<Long> ids = new HashSet<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT servicio_id FROM barbero_servicio WHERE barbero_id = ?")) {
            ps.setLong(1, barberoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
            }
        }
        return ids;
    }

    public List<Servicio> deBarbero(long barberoId) throws SQLException {
        List<Servicio> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT s.id, s.nombre, s.duracion_min, s.precio, "
                + "s.descripcion, s.activo FROM servicios s JOIN barbero_servicio bs ON bs.servicio_id = s.id "
                + "WHERE bs.barbero_id = ? ORDER BY s.nombre")) {
            ps.setLong(1, barberoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public void asignarABarbero(long barberoId, Set<Long> servicioIds) throws SQLException {
        try (PreparedStatement del = con.prepareStatement("DELETE FROM barbero_servicio WHERE barbero_id = ?")) {
            del.setLong(1, barberoId);
            del.executeUpdate();
        }
        if (servicioIds.isEmpty()) {
            return;
        }
        try (PreparedStatement ins = con.prepareStatement(
                "INSERT INTO barbero_servicio (barbero_id, servicio_id) VALUES (?, ?)")) {
            for (Long id : servicioIds) {
                ins.setLong(1, barberoId);
                ins.setLong(2, id);
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    public long contarActivos() throws SQLException {
        return contar("SELECT COUNT(*) FROM servicios WHERE activo = 1", new ArrayList<>());
    }

    private List<Servicio> lista(String sql) throws SQLException {
        List<Servicio> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    private Servicio mapear(ResultSet rs) throws SQLException {
        Servicio s = new Servicio();
        s.setId(rs.getLong("id"));
        s.setNombre(rs.getString("nombre"));
        s.setDuracionMin(rs.getInt("duracion_min"));
        s.setPrecio(rs.getBigDecimal("precio"));
        s.setDescripcion(rs.getString("descripcion"));
        s.setActivo(rs.getInt("activo") == 1);
        return s;
    }
}
