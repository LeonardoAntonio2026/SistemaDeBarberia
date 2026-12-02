package mx.edu.utez.barberia.service;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.dao.BloqueoDao;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.HorarioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Bloqueo;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.Horario;
import mx.edu.utez.barberia.model.Servicio;
import mx.edu.utez.barberia.model.Usuario;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * RF-03: un horario esta disponible si existe al menos un barbero activo, con el servicio
 * asignado, dentro de su horario laboral, fuera de su descanso, sin bloqueos y sin otra cita.
 * Ademas, el cliente no puede tener otra cita que se traslape.
 *
 * Se cargan todos los datos del rango en pocas consultas y se calcula en memoria.
 */
public class DisponibilidadService {

    private final Connection con;

    public DisponibilidadService(Connection con) {
        this.con = con;
    }

    /** Datos de agenda necesarios para calcular disponibilidad en un rango de fechas. */
    public static final class Datos {
        final Servicio servicio;
        final List<Usuario> barberos;
        final Map<Long, Map<Integer, Horario>> horarios = new HashMap<>();
        final Map<Long, List<Bloqueo>> bloqueos = new HashMap<>();
        final Map<Long, List<Cita>> citas = new HashMap<>();
        final List<Cita> citasCliente;

        Datos(Servicio servicio, List<Usuario> barberos, List<Cita> citasCliente) {
            this.servicio = servicio;
            this.barberos = barberos;
            this.citasCliente = citasCliente;
        }

        public List<Usuario> getBarberos() {
            return barberos;
        }

        public Usuario barbero(long id) {
            return barberos.stream().filter(b -> b.getId() == id).findFirst().orElse(null);
        }
    }

    public Datos cargar(Servicio servicio, LocalDate desde, LocalDate hasta, Long clienteId, Long excluirCitaId)
            throws SQLException {
        List<Usuario> barberos = new UsuarioDao(con).barberosConServicio(servicio.getId());
        List<Long> ids = barberos.stream().map(Usuario::getId).collect(Collectors.toList());
        LocalDateTime ini = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();
        CitaDao citaDao = new CitaDao(con);
        List<Cita> deCliente = clienteId == null ? new ArrayList<>()
                : citaDao.confirmadasDeCliente(clienteId, ini, fin, excluirCitaId);
        Datos d = new Datos(servicio, barberos, deCliente);
        for (Horario h : new HorarioDao(con).deBarberos(ids)) {
            d.horarios.computeIfAbsent(h.getBarberoId(), k -> new HashMap<>()).put(h.getDiaSemana(), h);
        }
        for (Bloqueo b : new BloqueoDao(con).deBarberosEnRango(ids, desde, hasta)) {
            d.bloqueos.computeIfAbsent(b.getBarberoId(), k -> new ArrayList<>()).add(b);
        }
        for (Cita c : citaDao.ocupadasDeBarberos(ids, ini, fin, excluirCitaId)) {
            d.citas.computeIfAbsent(c.getBarberoId(), k -> new ArrayList<>()).add(c);
        }
        return d;
    }

    /** ¿El barbero puede atender en [ini, fin)? (horario, descanso, bloqueos y otras citas) */
    public boolean barberoLibre(Datos d, long barberoId, LocalDateTime ini, LocalDateTime fin) {
        if (!ini.toLocalDate().equals(fin.toLocalDate()) && !fin.toLocalTime().equals(LocalTime.MIDNIGHT)) {
            return false;
        }
        LocalDate dia = ini.toLocalDate();
        Horario h = d.horarios.getOrDefault(barberoId, Map.of()).get(dia.getDayOfWeek().getValue());
        if (h == null) {
            return false;
        }
        int a = ini.getHour() * 60 + ini.getMinute();
        int z = a + (int) java.time.Duration.between(ini, fin).toMinutes();
        if (!h.admite(a, z)) {
            return false;
        }
        for (Bloqueo b : d.bloqueos.getOrDefault(barberoId, List.of())) {
            if (b.cubre(dia, a, z)) {
                return false;
            }
        }
        for (Cita c : d.citas.getOrDefault(barberoId, List.of())) {
            if (ini.isBefore(c.getFin()) && fin.isAfter(c.getInicio())) {
                return false;
            }
        }
        return true;
    }

    public boolean clienteLibre(Datos d, LocalDateTime ini, LocalDateTime fin) {
        for (Cita c : d.citasCliente) {
            if (ini.isBefore(c.getFin()) && fin.isAfter(c.getInicio())) {
                return false;
            }
        }
        return true;
    }

    public List<Long> barberosLibres(Datos d, LocalDateTime ini, LocalDateTime fin) {
        List<Long> libres = new ArrayList<>();
        for (Usuario b : d.barberos) {
            if (barberoLibre(d, b.getId(), ini, fin)) {
                libres.add(b.getId());
            }
        }
        return libres;
    }

    /** Horarios libres de un dia: hora de inicio -> barberos que pueden atender. */
    public TreeMap<LocalTime, List<Long>> horariosDelDia(Datos d, LocalDate fecha, LocalDateTime ahora) {
        TreeMap<LocalTime, List<Long>> res = new TreeMap<>();
        if (fecha.isBefore(ahora.toLocalDate())) {
            return res;
        }
        int dur = d.servicio.getDuracionMin();
        int paso = AppConfig.intervaloMinutos();
        Set<Integer> candidatos = new TreeSet<>();
        for (Usuario b : d.barberos) {
            Horario h = d.horarios.getOrDefault(b.getId(), Map.of()).get(fecha.getDayOfWeek().getValue());
            if (h == null) {
                continue;
            }
            for (int t = h.getHoraEntrada(); t + dur <= h.getHoraSalida(); t += paso) {
                candidatos.add(t);
            }
        }
        for (int t : candidatos) {
            LocalDateTime ini = fecha.atStartOfDay().plusMinutes(t);
            LocalDateTime fin = ini.plusMinutes(dur);
            if (!ini.isAfter(ahora) || !clienteLibre(d, ini, fin)) {
                continue;
            }
            List<Long> libres = barberosLibres(d, ini, fin);
            if (!libres.isEmpty()) {
                res.put(ini.toLocalTime(), libres);
            }
        }
        return res;
    }

    public Set<LocalDate> diasDisponibles(Datos d, LocalDate desde, LocalDate hasta, LocalDateTime ahora) {
        Set<LocalDate> dias = new TreeSet<>();
        for (LocalDate f = desde; !f.isAfter(hasta); f = f.plusDays(1)) {
            if (!horariosDelDia(d, f, ahora).isEmpty()) {
                dias.add(f);
            }
        }
        return dias;
    }

    /**
     * Criterio de asignacion automatica (RF-04): el barbero libre con menos citas ese dia;
     * si empatan, el de menor id (el mas antiguo).
     */
    public long elegirBarbero(Datos d, List<Long> libres, LocalDate dia) {
        return libres.stream()
                .min(Comparator.<Long>comparingLong(id -> citasDelDia(d, id, dia)).thenComparingLong(id -> id))
                .orElseThrow();
    }

    private long citasDelDia(Datos d, long barberoId, LocalDate dia) {
        return d.citas.getOrDefault(barberoId, List.of()).stream()
                .filter(c -> c.getInicio().toLocalDate().equals(dia)).count();
    }
}
