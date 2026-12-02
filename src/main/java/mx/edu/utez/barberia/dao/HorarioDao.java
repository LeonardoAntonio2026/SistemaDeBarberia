package mx.edu.utez.barberia.dao;

import mx.edu.utez.barberia.model.Horario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class HorarioDao extends DaoBase {

    private static final String COLUMNAS =
            "barbero_id, dia_semana, hora_entrada, hora_salida, descanso_inicio, descanso_fin";

    public HorarioDao(Connection con) {
        super(con);
    }

    public List<Horario> deBarbero(long barberoId) throws SQLException {
        List<Object> p = new ArrayList<>();
        p.add(barberoId);
        return consultar("SELECT " + COLUMNAS + " FROM horarios WHERE barbero_id = ? ORDER BY dia_semana", p);
    }

    public List<Horario> deBarberos(Collection<Long> ids) throws SQLException {
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        return consultar("SELECT " + COLUMNAS + " FROM horarios WHERE barbero_id IN (" + marcadores(ids) + ")",
                new ArrayList<>(ids));
    }

    /** RF-15: reemplaza el horario semanal completo del barbero. */
    public void reemplazar(long barberoId, List<Horario> horarios) throws SQLException {
        try (PreparedStatement del = con.prepareStatement("DELETE FROM horarios WHERE barbero_id = ?")) {
            del.setLong(1, barberoId);
            del.executeUpdate();
        }
        if (horarios.isEmpty()) {
            return;
        }
        try (PreparedStatement ins = con.prepareStatement("INSERT INTO horarios (barbero_id, dia_semana, "
                + "hora_entrada, hora_salida, descanso_inicio, descanso_fin) VALUES (?, ?, ?, ?, ?, ?)")) {
            for (Horario h : horarios) {
                ins.setLong(1, barberoId);
                ins.setInt(2, h.getDiaSemana());
                ins.setInt(3, h.getHoraEntrada());
                ins.setInt(4, h.getHoraSalida());
                setEnteroNulo(ins, 5, h.getDescansoInicio());
                setEnteroNulo(ins, 6, h.getDescansoFin());
                ins.addBatch();
            }
            ins.executeBatch();
        }
    }

    private List<Horario> consultar(String sql, List<Object> params) throws SQLException {
        List<Horario> lista = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Horario h = new Horario();
                    h.setBarberoId(rs.getLong("barbero_id"));
                    h.setDiaSemana(rs.getInt("dia_semana"));
                    h.setHoraEntrada(rs.getInt("hora_entrada"));
                    h.setHoraSalida(rs.getInt("hora_salida"));
                    h.setDescansoInicio(enteroNulo(rs, "descanso_inicio"));
                    h.setDescansoFin(enteroNulo(rs, "descanso_fin"));
                    lista.add(h);
                }
            }
        }
        return lista;
    }
}
