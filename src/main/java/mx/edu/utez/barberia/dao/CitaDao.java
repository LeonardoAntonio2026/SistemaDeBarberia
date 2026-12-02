package mx.edu.utez.barberia.dao;

import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.EstadoCita;
import mx.edu.utez.barberia.model.HistorialCita;
import mx.edu.utez.barberia.model.Pagina;
import mx.edu.utez.barberia.util.Reloj;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CitaDao extends DaoBase {

    private static final String SELECT = "SELECT c.id, c.cliente_id, cl.nombre AS cliente_nombre, "
            + "cl.telefono AS cliente_telefono, cl.correo AS cliente_correo, c.barbero_id, b.nombre AS barbero_nombre, "
            + "c.servicio_id, s.nombre AS servicio_nombre, c.inicio, c.fin, c.estado, c.motivo_cancelacion, "
            + "c.cancelada_por, c.motivo_reasignacion, ba.nombre AS barbero_anterior_nombre "
            + "FROM citas c JOIN usuarios cl ON cl.id = c.cliente_id JOIN usuarios b ON b.id = c.barbero_id "
            + "JOIN servicios s ON s.id = c.servicio_id LEFT JOIN usuarios ba ON ba.id = c.barbero_anterior_id";

    private static final String FROM_CONTEO = "SELECT COUNT(*) FROM citas c JOIN usuarios cl ON cl.id = c.cliente_id";

    public CitaDao(Connection con) {
        super(con);
    }

    public Cita buscarPorId(long id) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(id);
        List<Cita> l = consultar(SELECT + " WHERE c.id = ?", p);
        return l.isEmpty() ? null : l.get(0);
    }

    public long insertar(Cita c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO citas (cliente_id, barbero_id, servicio_id, "
                + "inicio, fin, estado, creado_en) VALUES (?, ?, ?, ?, ?, ?, ?)", new String[]{"ID"})) {
            ps.setLong(1, c.getClienteId());
            ps.setLong(2, c.getBarberoId());
            ps.setLong(3, c.getServicioId());
            bindUno(ps, 4, c.getInicio());
            bindUno(ps, 5, c.getFin());
            ps.setString(6, EstadoCita.CONFIRMADA.name());
            bindUno(ps, 7, Reloj.ahora());
            return insertarConId(ps);
        }
    }

    /** Citas que ocupan agenda (no canceladas) de los barberos en el rango. */
    public List<Cita> ocupadasDeBarberos(Collection<Long> ids, LocalDateTime desde, LocalDateTime hasta,
                                         Long excluirCitaId) throws SQLException {
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        List<Object> p = new ArrayList<>(ids);
        p.add(hasta);
        p.add(desde);
        String sql = SELECT + " WHERE c.barbero_id IN (" + marcadores(ids) + ") AND c.estado <> 'CANCELADA' "
                + "AND c.inicio < ? AND c.fin > ?";
        if (excluirCitaId != null) {
            sql += " AND c.id <> ?";
            p.add(excluirCitaId);
        }
        return consultar(sql + " ORDER BY c.inicio", p);
    }

    /** Citas confirmadas del cliente en el rango (para impedir traslapes). */
    public List<Cita> confirmadasDeCliente(long clienteId, LocalDateTime desde, LocalDateTime hasta,
                                           Long excluirCitaId) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(clienteId);
        p.add(hasta);
        p.add(desde);
        String sql = SELECT + " WHERE c.cliente_id = ? AND c.estado = 'CONFIRMADA' AND c.inicio < ? AND c.fin > ?";
        if (excluirCitaId != null) {
            sql += " AND c.id <> ?";
            p.add(excluirCitaId);
        }
        return consultar(sql, p);
    }

    /**
     * RF-05: historial del cliente. Proximas = confirmadas que aun no terminan;
     * pasadas = todas las demas (atendidas, no asistio, canceladas o ya terminadas).
     */
    public Pagina<Cita> deCliente(long clienteId, boolean proximas, LocalDateTime ahora, int pagina, int tamano)
            throws SQLException {
        String where = " WHERE c.cliente_id = ? AND " + (proximas
                ? "(c.estado = 'CONFIRMADA' AND c.fin > ?)" : "NOT (c.estado = 'CONFIRMADA' AND c.fin > ?)");
        List<Object> p = new ArrayList<>();
        p.add(clienteId);
        p.add(ahora);
        long total = contar(FROM_CONTEO + where, p);
        List<Object> p2 = new ArrayList<>(p);
        p2.add(Pagina.offset(pagina, tamano));
        p2.add(tamano);
        List<Cita> lista = consultar(SELECT + where + " ORDER BY c.inicio " + (proximas ? "ASC" : "DESC")
                + ", c.id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", p2);
        return new Pagina<>(lista, pagina, tamano, total);
    }

    public long contarDeCliente(long clienteId, boolean proximas, LocalDateTime ahora) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(clienteId);
        p.add(ahora);
        return contar(FROM_CONTEO + " WHERE c.cliente_id = ? AND " + (proximas
                ? "(c.estado = 'CONFIRMADA' AND c.fin > ?)" : "NOT (c.estado = 'CONFIRMADA' AND c.fin > ?)"), p);
    }

    /** Citas totales de un usuario (como barbero o como cliente). */
    public long contarDeUsuario(long usuarioId, boolean comoBarbero) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(usuarioId);
        return contar("SELECT COUNT(*) FROM citas WHERE " + (comoBarbero ? "barbero_id" : "cliente_id") + " = ?", p);
    }

    // ---------- historial ----------

    public void registrarHistorial(long citaId, String accion, String detalle, Long usuarioId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO citas_historial (cita_id, fecha, accion, "
                + "detalle, usuario_id) VALUES (?, ?, ?, ?, ?)")) {
            ps.setLong(1, citaId);
            bindUno(ps, 2, Reloj.ahora());
            ps.setString(3, accion);
            ps.setString(4, detalle.length() > 400 ? detalle.substring(0, 400) : detalle);
            bindUno(ps, 5, usuarioId);
            ps.executeUpdate();
        }
    }

    public List<HistorialCita> historial(long citaId) throws SQLException {
        List<HistorialCita> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT fecha, detalle FROM citas_historial WHERE cita_id = ? ORDER BY fecha, id")) {
            ps.setLong(1, citaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new HistorialCita(fechaHora(rs, "fecha"), rs.getString("detalle")));
                }
            }
        }
        return lista;
    }

    /** RF-18: todas las citas con filtros, paginadas. */
    public Pagina<Cita> buscar(LocalDate fecha, Long barberoId, String cliente, Long servicioId, EstadoCita estado,
                               boolean soloFuturas, LocalDateTime ahora, int pagina, int tamano) throws SQLException {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if (fecha != null) {
            where.append(" AND c.inicio >= ? AND c.inicio < ?");
            p.add(fecha.atStartOfDay());
            p.add(fecha.plusDays(1).atStartOfDay());
        }
        if (barberoId != null) {
            where.append(" AND c.barbero_id = ?");
            p.add(barberoId);
        }
        if (cliente != null && !cliente.isBlank()) {
            where.append(" AND UPPER(cl.nombre) LIKE ?");
            p.add("%" + cliente.trim().toUpperCase() + "%");
        }
        if (servicioId != null) {
            where.append(" AND c.servicio_id = ?");
            p.add(servicioId);
        }
        if (estado != null) {
            where.append(" AND c.estado = ?");
            p.add(estado.name());
        }
        if (soloFuturas) {
            where.append(" AND c.inicio >= ?");
            p.add(ahora);
        }
        long total = contar(FROM_CONTEO + where, p);
        // Primero las proximas (la mas cercana arriba), luego las pasadas (la mas reciente arriba)
        List<Object> p2 = new ArrayList<>(p);
        p2.add(ahora);
        p2.add(ahora);
        p2.add(Pagina.offset(pagina, tamano));
        p2.add(tamano);
        List<Cita> lista = consultar(SELECT + where + " ORDER BY CASE WHEN c.inicio >= ? THEN 0 ELSE 1 END, "
                + "CASE WHEN c.inicio >= ? THEN c.inicio END ASC, c.inicio DESC, c.id "
                + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", p2);
        return new Pagina<>(lista, pagina, tamano, total);
    }

    /** RF-21: agenda del barbero en un rango. */
    public List<Cita> deBarberoEnRango(long barberoId, LocalDateTime desde, LocalDateTime hasta,
                                       boolean incluirCanceladas) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(barberoId);
        p.add(desde);
        p.add(hasta);
        String sql = SELECT + " WHERE c.barbero_id = ? AND c.inicio >= ? AND c.inicio < ?"
                + (incluirCanceladas ? "" : " AND c.estado <> 'CANCELADA'");
        return consultar(sql + " ORDER BY c.inicio", p);
    }

    public List<Cita> futurasConfirmadasDeBarbero(long barberoId, LocalDateTime ahora) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(barberoId);
        p.add(ahora);
        return consultar(SELECT + " WHERE c.barbero_id = ? AND c.estado = 'CONFIRMADA' AND c.inicio >= ? "
                + "ORDER BY c.inicio", p);
    }

    public Map<EstadoCita, Long> resumenDelDia(LocalDate dia) throws SQLException {
        Map<EstadoCita, Long> m = new EnumMap<>(EstadoCita.class);
        for (EstadoCita e : EstadoCita.values()) {
            m.put(e, 0L);
        }
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT estado, COUNT(*) FROM citas WHERE inicio >= ? AND inicio < ? GROUP BY estado")) {
            bindUno(ps, 1, dia.atStartOfDay());
            bindUno(ps, 2, dia.plusDays(1).atStartOfDay());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EstadoCita e = EstadoCita.desde(rs.getString(1));
                    if (e != null) {
                        m.put(e, rs.getLong(2));
                    }
                }
            }
        }
        return m;
    }

    /** Cancela solo si sigue confirmada; devuelve false si otro proceso la cambio antes. */
    public boolean cancelar(long id, String motivo, String canceladaPor) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE citas SET estado = 'CANCELADA', "
                + "motivo_cancelacion = ?, cancelada_por = ?, actualizado_en = ? WHERE id = ? AND estado = 'CONFIRMADA'")) {
            setTextoNulo(ps, 1, motivo);
            ps.setString(2, canceladaPor);
            bindUno(ps, 3, Reloj.ahora());
            ps.setLong(4, id);
            return ps.executeUpdate() == 1;
        }
    }

    public void reprogramar(long id, LocalDateTime inicio, LocalDateTime fin, long barberoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE citas SET inicio = ?, fin = ?, barbero_id = ?, "
                + "actualizado_en = ? WHERE id = ?")) {
            bindUno(ps, 1, inicio);
            bindUno(ps, 2, fin);
            ps.setLong(3, barberoId);
            bindUno(ps, 4, Reloj.ahora());
            ps.setLong(5, id);
            ps.executeUpdate();
        }
    }

    public void reasignar(long id, long nuevoBarbero, long barberoAnterior, String motivo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE citas SET barbero_id = ?, barbero_anterior_id = ?, "
                + "motivo_reasignacion = ?, actualizado_en = ? WHERE id = ?")) {
            ps.setLong(1, nuevoBarbero);
            ps.setLong(2, barberoAnterior);
            setTextoNulo(ps, 3, motivo);
            bindUno(ps, 4, Reloj.ahora());
            ps.setLong(5, id);
            ps.executeUpdate();
        }
    }

    public void registrarResultado(long id, EstadoCita estado) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE citas SET estado = ?, actualizado_en = ? WHERE id = ?")) {
            ps.setString(1, estado.name());
            bindUno(ps, 2, Reloj.ahora());
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    private List<Cita> consultar(String sql, List<Object> params) throws SQLException {
        List<Cita> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    private Cita mapear(ResultSet rs) throws SQLException {
        Cita c = new Cita();
        c.setId(rs.getLong("id"));
        c.setClienteId(rs.getLong("cliente_id"));
        c.setClienteNombre(rs.getString("cliente_nombre"));
        c.setClienteTelefono(rs.getString("cliente_telefono"));
        c.setClienteCorreo(rs.getString("cliente_correo"));
        c.setBarberoId(rs.getLong("barbero_id"));
        c.setBarberoNombre(rs.getString("barbero_nombre"));
        c.setServicioId(rs.getLong("servicio_id"));
        c.setServicioNombre(rs.getString("servicio_nombre"));
        c.setInicio(fechaHora(rs, "inicio"));
        c.setFin(fechaHora(rs, "fin"));
        c.setEstado(EstadoCita.desde(rs.getString("estado")));
        c.setMotivoCancelacion(rs.getString("motivo_cancelacion"));
        c.setCanceladaPor(rs.getString("cancelada_por"));
        c.setMotivoReasignacion(rs.getString("motivo_reasignacion"));
        c.setBarberoAnteriorNombre(rs.getString("barbero_anterior_nombre"));
        return c;
    }
}
