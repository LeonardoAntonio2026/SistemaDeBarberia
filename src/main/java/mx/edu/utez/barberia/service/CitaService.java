package mx.edu.utez.barberia.service;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.EstadoCita;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Servicio;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Formatos;
import mx.edu.utez.barberia.util.Mensajes;
import mx.edu.utez.barberia.util.Reloj;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Operaciones sobre citas que deben ser atomicas. Agendar, reprogramar y reasignar toman
 * primero el candado de agenda (SELECT ... FOR UPDATE) y vuelven a verificar la disponibilidad,
 * asi dos clientes no pueden quedarse con el mismo horario. Cada cambio queda en el historial.
 */
public class CitaService {

    /** Violacion de una regla de negocio; el mensaje se muestra tal cual al usuario. */
    public static class ReglaException extends Exception {
        public ReglaException(String mensaje) {
            super(mensaje);
        }
    }

    /** Resumen previo a confirmar (RF-04 / RF-07). */
    public static final class Propuesta {
        private final Servicio servicio;
        private final LocalDateTime inicio;

        Propuesta(Servicio servicio, LocalDateTime inicio) {
            this.servicio = servicio;
            this.inicio = inicio;
        }

        public Servicio getServicio() {
            return servicio;
        }

        public String getFechaCorta() {
            return Formatos.fechaCorta(inicio.toLocalDate());
        }

        public String getFechaIso() {
            return inicio.toLocalDate().toString();
        }

        public String getHoraTexto() {
            return Formatos.hora(inicio);
        }

        public String getHoraFinTexto() {
            return Formatos.hora(inicio.plusMinutes(servicio.getDuracionMin()));
        }
    }

    // ---------------------------------------------------------------- cliente

    /** Verifica (sin guardar) que el horario siga libre, para mostrar el resumen. */
    public Propuesta proponer(long clienteId, long servicioId, LocalDate fecha, LocalTime hora, Long citaExcluida)
            throws SQLException, ReglaException {
        try (Connection c = ConnectionFactory.getConnection()) {
            Servicio s = servicioParaAgendar(c, servicioId, citaExcluida != null);
            LocalDateTime ini = fecha.atTime(hora);
            elegir(c, s, clienteId, ini, citaExcluida, null);
            return new Propuesta(s, ini);
        }
    }

    /** RF-04: agenda la cita con estado Confirmada y barbero asignado automaticamente. */
    public long agendar(long clienteId, long servicioId, LocalDate fecha, LocalTime hora)
            throws SQLException, ReglaException {
        try (Connection c = ConnectionFactory.getConnection()) {
            c.setAutoCommit(false);
            try {
                bloquearAgenda(c);
                Servicio s = servicioParaAgendar(c, servicioId, false);
                LocalDateTime ini = fecha.atTime(hora);
                long barbero = elegir(c, s, clienteId, ini, null, null);
                Cita cita = new Cita();
                cita.setClienteId(clienteId);
                cita.setBarberoId(barbero);
                cita.setServicioId(s.getId());
                cita.setInicio(ini);
                cita.setFin(ini.plusMinutes(s.getDuracionMin()));
                CitaDao dao = new CitaDao(c);
                long id = dao.insertar(cita);
                dao.registrarHistorial(id, "AGENDADA", "Cita agendada por el cliente", clienteId);
                dao.registrarHistorial(id, "ASIGNADA", "Barbero asignado automáticamente: " + nombre(c, barbero), null);
                c.commit();
                return id;
            } catch (SQLException | ReglaException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /**
     * RF-07: cambia fecha y hora en la misma transaccion (el horario anterior se libera solo
     * cuando el nuevo queda confirmado). Si el mismo barbero sigue libre, se conserva.
     */
    public void reprogramar(long clienteId, long citaId, LocalDate fecha, LocalTime hora)
            throws SQLException, ReglaException {
        try (Connection c = ConnectionFactory.getConnection()) {
            c.setAutoCommit(false);
            try {
                bloquearAgenda(c);
                CitaDao dao = new CitaDao(c);
                Cita cita = citaDelCliente(dao, clienteId, citaId);
                validarModificable(cita, Mensajes.NO_SE_PUEDE_REPROGRAMAR);
                Servicio s = new ServicioDao(c).buscarPorId(cita.getServicioId());
                LocalDateTime ini = fecha.atTime(hora);
                if (ini.equals(cita.getInicio())) {
                    throw new ReglaException("Elige una fecha u hora diferente a la actual.");
                }
                long barbero = elegir(c, s, clienteId, ini, citaId, cita.getBarberoId());
                dao.reprogramar(citaId, ini, ini.plusMinutes(s.getDuracionMin()), barbero);
                String antes = cita.getFechaCorta() + " " + cita.getHoraTexto();
                dao.registrarHistorial(citaId, "REPROGRAMADA", "Reprogramada por el cliente (antes: " + antes + ")"
                        + (barbero != cita.getBarberoId() ? " · Barbero asignado: " + nombre(c, barbero) : ""), clienteId);
                c.commit();
            } catch (SQLException | ReglaException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** RF-06 */
    public void cancelarPorCliente(long clienteId, long citaId) throws SQLException, ReglaException {
        try (Connection c = ConnectionFactory.getConnection()) {
            CitaDao dao = new CitaDao(c);
            Cita cita = citaDelCliente(dao, clienteId, citaId);
            validarModificable(cita, Mensajes.NO_SE_PUEDE_CANCELAR);
            if (!dao.cancelar(citaId, "Cancelada por el cliente", Rol.CLIENTE.name())) {
                throw new ReglaException(Mensajes.NO_SE_PUEDE_CANCELAR);
            }
            dao.registrarHistorial(citaId, "CANCELADA", "Cancelada por el cliente", clienteId);
        }
    }

    /** Valida que la cita del cliente pueda reprogramarse (para mostrar el calendario). */
    public Cita citaReprogramable(long clienteId, long citaId) throws SQLException, ReglaException {
        try (Connection c = ConnectionFactory.getConnection()) {
            Cita cita = citaDelCliente(new CitaDao(c), clienteId, citaId);
            validarModificable(cita, Mensajes.NO_SE_PUEDE_REPROGRAMAR);
            return cita;
        }
    }

    // ---------------------------------------------------------------- administrador

    /** RF-19: sin restriccion de 2 horas; requiere motivo. */
    public void cancelarPorAdmin(Usuario admin, long citaId, String motivo) throws SQLException, ReglaException {
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaException("Debes capturar un motivo de cancelación.");
        }
        if (motivo.length() > 300) {
            throw new ReglaException("El motivo no puede pasar de 300 caracteres.");
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            cancelarPorAdmin(c, admin, citaId, motivo.trim());
        }
    }

    /** Version que participa en una transaccion existente (la usa el bloqueo de agenda). */
    public static void cancelarPorAdmin(Connection c, Usuario admin, long citaId, String motivo)
            throws SQLException, ReglaException {
        CitaDao dao = new CitaDao(c);
        if (!dao.cancelar(citaId, motivo, Rol.ADMIN.name())) {
            throw new ReglaException("Solo se pueden cancelar citas confirmadas.");
        }
        dao.registrarHistorial(citaId, "CANCELADA", "Cancelada por " + admin.getNombre() + " · Motivo: " + motivo,
                admin.getId());
    }

    /** RF-20: barberos activos, con el servicio y libres en el horario de la cita. */
    public List<Usuario> barberosParaReasignar(Cita cita) throws SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            return barberosParaReasignar(c, cita);
        }
    }

    private List<Usuario> barberosParaReasignar(Connection c, Cita cita) throws SQLException {
        Servicio s = new ServicioDao(c).buscarPorId(cita.getServicioId());
        DisponibilidadService disp = new DisponibilidadService(c);
        LocalDate dia = cita.getInicio().toLocalDate();
        DisponibilidadService.Datos d = disp.cargar(s, dia, dia, null, cita.getId());
        List<Usuario> res = new ArrayList<>();
        for (Usuario b : d.getBarberos()) {
            if (b.getId() != cita.getBarberoId() && disp.barberoLibre(d, b.getId(), cita.getInicio(), cita.getFin())) {
                res.add(b);
            }
        }
        return res;
    }

    /** Devuelve el nombre del nuevo barbero. */
    public String reasignar(Usuario admin, long citaId, long nuevoBarbero, String motivo)
            throws SQLException, ReglaException {
        if (motivo != null && motivo.length() > 300) {
            throw new ReglaException("El motivo no puede pasar de 300 caracteres.");
        }
        String m = motivo == null || motivo.isBlank() ? null : motivo.trim();
        try (Connection c = ConnectionFactory.getConnection()) {
            c.setAutoCommit(false);
            try {
                bloquearAgenda(c);
                CitaDao dao = new CitaDao(c);
                Cita cita = dao.buscarPorId(citaId);
                if (cita == null || cita.getEstado() != EstadoCita.CONFIRMADA) {
                    throw new ReglaException("Solo se pueden reasignar citas confirmadas.");
                }
                if (!cita.getInicio().isAfter(Reloj.ahora())) {
                    throw new ReglaException("No se puede reasignar una cita que ya comenzó.");
                }
                Usuario nuevo = barberosParaReasignar(c, cita).stream()
                        .filter(b -> b.getId() == nuevoBarbero).findFirst().orElse(null);
                if (nuevo == null) {
                    throw new ReglaException(Mensajes.SIN_BARBEROS);
                }
                dao.reasignar(citaId, nuevoBarbero, cita.getBarberoId(), m);
                dao.registrarHistorial(citaId, "REASIGNADA", "Reasignada a " + nuevo.getNombre() + " por "
                        + admin.getNombre() + (m != null ? " · Motivo: " + m : ""), admin.getId());
                c.commit();
                return nuevo.getNombre();
            } catch (SQLException | ReglaException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** RF-23 (correccion): el administrador puede fijar el resultado despues del dia de la cita. */
    public void corregirResultado(Usuario admin, long citaId, EstadoCita estado) throws SQLException, ReglaException {
        if (estado != EstadoCita.ATENDIDA && estado != EstadoCita.NO_ASISTIO) {
            throw new ReglaException("Resultado inválido.");
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            CitaDao dao = new CitaDao(c);
            Cita cita = dao.buscarPorId(citaId);
            if (cita == null || cita.getEstado() == EstadoCita.CANCELADA) {
                throw new ReglaException("No se puede registrar resultado en una cita cancelada.");
            }
            if (cita.getInicio().isAfter(Reloj.ahora())) {
                throw new ReglaException(Mensajes.RESULTADO_ANTES_DE_HORA);
            }
            EstadoCita previo = cita.getEstado();
            dao.registrarResultado(citaId, estado);
            dao.registrarHistorial(citaId, "RESULTADO", previo != EstadoCita.CONFIRMADA
                    ? "Resultado corregido por " + admin.getNombre() + ": " + previo.getEtiqueta() + " → " + estado.getEtiqueta()
                    : "Resultado registrado por " + admin.getNombre() + ": " + estado.getEtiqueta(), admin.getId());
        }
    }

    // ---------------------------------------------------------------- barbero

    /** RF-23 */
    public void registrarResultado(Usuario barbero, long citaId, EstadoCita estado) throws SQLException, ReglaException {
        if (estado != EstadoCita.ATENDIDA && estado != EstadoCita.NO_ASISTIO) {
            throw new ReglaException("Resultado inválido.");
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            CitaDao dao = new CitaDao(c);
            Cita cita = dao.buscarPorId(citaId);
            if (cita == null || cita.getBarberoId() != barbero.getId()) {
                throw new ReglaException("Esta cita no está asignada a ti.");
            }
            LocalDateTime ahora = Reloj.ahora();
            if (ahora.isBefore(cita.getInicio())) {
                throw new ReglaException(Mensajes.RESULTADO_ANTES_DE_HORA);
            }
            if (cita.getEstado() != EstadoCita.CONFIRMADA) {
                throw new ReglaException("El resultado de esta cita ya fue registrado.");
            }
            if (ahora.toLocalDate().isAfter(cita.getInicio().toLocalDate())) {
                throw new ReglaException("El plazo para registrar el resultado terminó. Solo el administrador puede corregirlo.");
            }
            dao.registrarResultado(citaId, estado);
            dao.registrarHistorial(citaId, "RESULTADO", "Resultado registrado por " + barbero.getNombre() + ": "
                    + estado.getEtiqueta(), barbero.getId());
        }
    }

    // ---------------------------------------------------------------- comunes

    public static void bloquearAgenda(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM agenda_lock WHERE id = 1 FOR UPDATE");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new SQLException("Falta la fila de agenda_lock");
            }
        }
    }

    private static String nombre(Connection c, long usuarioId) throws SQLException {
        Usuario u = new UsuarioDao(c).buscarPorId(usuarioId);
        return u == null ? "" : u.getNombre();
    }

    private Servicio servicioParaAgendar(Connection c, long servicioId, boolean reprogramando)
            throws SQLException, ReglaException {
        Servicio s = new ServicioDao(c).buscarPorId(servicioId);
        if (s == null || (!s.isActivo() && !reprogramando)) {
            throw new ReglaException("El servicio ya no está disponible.");
        }
        return s;
    }

    /**
     * Verifica disponibilidad y devuelve el barbero asignado. Si se indica un barbero preferido
     * (reprogramacion) y sigue libre, se conserva; si no, se aplica el criterio general.
     */
    private long elegir(Connection c, Servicio s, long clienteId, LocalDateTime ini, Long citaExcluida, Long preferido)
            throws SQLException, ReglaException {
        LocalDateTime fin = ini.plusMinutes(s.getDuracionMin());
        LocalDateTime ahora = Reloj.ahora();
        if (!ini.isAfter(ahora) || ini.toLocalDate().isAfter(ahora.toLocalDate().plusDays(AppConfig.diasAdelante()))) {
            throw new ReglaException(Mensajes.HORARIO_NO_DISPONIBLE);
        }
        DisponibilidadService disp = new DisponibilidadService(c);
        LocalDate dia = ini.toLocalDate();
        DisponibilidadService.Datos d = disp.cargar(s, dia, dia, clienteId, citaExcluida);
        if (!disp.clienteLibre(d, ini, fin)) {
            throw new ReglaException("Ya tienes una cita que se traslapa con este horario.");
        }
        List<Long> libres = disp.barberosLibres(d, ini, fin);
        if (libres.isEmpty()) {
            throw new ReglaException(Mensajes.HORARIO_NO_DISPONIBLE);
        }
        if (preferido != null && libres.contains(preferido)) {
            return preferido;
        }
        return disp.elegirBarbero(d, libres, dia);
    }

    private Cita citaDelCliente(CitaDao dao, long clienteId, long citaId) throws SQLException, ReglaException {
        Cita cita = dao.buscarPorId(citaId);
        if (cita == null || cita.getClienteId() != clienteId) {
            throw new ReglaException("Cita no encontrada.");
        }
        return cita;
    }

    private void validarModificable(Cita cita, String mensaje) throws ReglaException {
        if (cita.getEstado() != EstadoCita.CONFIRMADA) {
            throw new ReglaException(mensaje);
        }
        long minutos = Duration.between(Reloj.ahora(), cita.getInicio()).toMinutes();
        if (minutos < AppConfig.horasAnticipacion() * 60L) {
            throw new ReglaException(mensaje);
        }
    }
}
