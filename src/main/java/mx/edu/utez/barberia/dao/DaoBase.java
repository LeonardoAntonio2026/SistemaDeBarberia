package mx.edu.utez.barberia.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** Utilidades comunes. Todos los DAO trabajan sobre una conexion recibida (para transacciones). */
abstract class DaoBase {

    protected final Connection con;

    protected DaoBase(Connection con) {
        this.con = con;
    }

    protected static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            bindUno(ps, i + 1, params.get(i));
        }
    }

    protected static void bindUno(PreparedStatement ps, int i, Object v) throws SQLException {
        if (v == null) {
            ps.setNull(i, Types.VARCHAR);
        } else if (v instanceof Long) {
            ps.setLong(i, (Long) v);
        } else if (v instanceof Integer) {
            ps.setInt(i, (Integer) v);
        } else if (v instanceof Boolean) {
            ps.setInt(i, ((Boolean) v) ? 1 : 0);
        } else if (v instanceof LocalDateTime) {
            ps.setTimestamp(i, Timestamp.valueOf((LocalDateTime) v));
        } else if (v instanceof LocalDate) {
            ps.setDate(i, Date.valueOf((LocalDate) v));
        } else if (v instanceof BigDecimal) {
            ps.setBigDecimal(i, (BigDecimal) v);
        } else {
            ps.setString(i, v.toString());
        }
    }

    protected static void setEnteroNulo(PreparedStatement ps, int i, Integer v) throws SQLException {
        if (v == null) {
            ps.setNull(i, Types.INTEGER);
        } else {
            ps.setInt(i, v);
        }
    }

    protected static void setTextoNulo(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null || v.isBlank()) {
            ps.setNull(i, Types.VARCHAR);
        } else {
            ps.setString(i, v);
        }
    }

    protected static Integer enteroNulo(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }

    protected static LocalDateTime fechaHora(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }

    protected static LocalDate fecha(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime().toLocalDate();
    }

    /** "?,?,?" para clausulas IN. */
    protected static String marcadores(Collection<?> valores) {
        return String.join(",", Collections.nCopies(valores.size(), "?"));
    }

    protected long contar(String sql, List<Object> params) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    protected long insertarConId(PreparedStatement ps) throws SQLException {
        ps.executeUpdate();
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        }
        throw new SQLException("No se obtuvo el id generado");
    }
}
