package mx.edu.utez.barberia.dao;

import mx.edu.utez.barberia.model.Bloqueo;
import mx.edu.utez.barberia.model.Pagina;
import mx.edu.utez.barberia.util.Reloj;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class BloqueoDao extends DaoBase {

    private static final String SELECT = "SELECT b.id, b.barbero_id, u.nombre AS barbero_nombre, b.fecha_inicio, "
            + "b.fecha_fin, b.hora_inicio, b.hora_fin, b.motivo FROM bloqueos b JOIN usuarios u ON u.id = b.barbero_id";

    public BloqueoDao(Connection con) {
        super(con);
    }

    public long insertar(Bloqueo b) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO bloqueos (barbero_id, fecha_inicio, fecha_fin, "
                + "hora_inicio, hora_fin, motivo, creado_en) VALUES (?, ?, ?, ?, ?, ?, ?)", new String[]{"ID"})) {
            ps.setLong(1, b.getBarberoId());
            bindUno(ps, 2, b.getFechaInicio());
            bindUno(ps, 3, b.getFechaFin());
            setEnteroNulo(ps, 4, b.getHoraInicio());
            setEnteroNulo(ps, 5, b.getHoraFin());
            setTextoNulo(ps, 6, b.getMotivo());
            bindUno(ps, 7, Reloj.ahora());
            return insertarConId(ps);
        }
    }

    public void eliminar(long id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM bloqueos WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    public List<Bloqueo> deBarberosEnRango(Collection<Long> ids, LocalDate desde, LocalDate hasta) throws SQLException {
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object> p = new ArrayList<>(ids);
        p.add(hasta);
        p.add(desde);
        return consultar(SELECT + " WHERE b.barbero_id IN (" + marcadores(ids) + ") AND b.fecha_inicio <= ? "
                + "AND b.fecha_fin >= ? ORDER BY b.fecha_inicio", p);
    }

    /** RF-24: bloqueos vigentes o proximos de un barbero. */
    public List<Bloqueo> proximosDeBarbero(long barberoId, LocalDate hoy) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(barberoId);
        p.add(hoy);
        return consultar(SELECT + " WHERE b.barbero_id = ? AND b.fecha_fin >= ? ORDER BY b.fecha_inicio", p);
    }

    public Pagina<Bloqueo> listar(Long barberoId, boolean soloVigentes, LocalDate hoy, int pagina, int tamano)
            throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if (barberoId != null) {
            where.append(" AND b.barbero_id = ?");
            p.add(barberoId);
        }
        if (soloVigentes) {
            where.append(" AND b.fecha_fin >= ?");
            p.add(hoy);
        }
        long total = contar("SELECT COUNT(*) FROM bloqueos b" + where, p);
        List<Object> p2 = new ArrayList<>(p);
        p2.add(Pagina.offset(pagina, tamano));
        p2.add(tamano);
        List<Bloqueo> lista = consultar(SELECT + where
                + " ORDER BY b.fecha_inicio, b.id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", p2);
        return new Pagina<>(lista, pagina, tamano, total);
    }

    private List<Bloqueo> consultar(String sql, List<Object> params) throws SQLException {
        List<Bloqueo> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Bloqueo b = new Bloqueo();
                    b.setId(rs.getLong("id"));
                    b.setBarberoId(rs.getLong("barbero_id"));
                    b.setBarberoNombre(rs.getString("barbero_nombre"));
                    b.setFechaInicio(fecha(rs, "fecha_inicio"));
                    b.setFechaFin(fecha(rs, "fecha_fin"));
                    b.setHoraInicio(enteroNulo(rs, "hora_inicio"));
                    b.setHoraFin(enteroNulo(rs, "hora_fin"));
                    b.setMotivo(rs.getString("motivo"));
                    lista.add(b);
                }
            }
        }
        return lista;
    }
}
