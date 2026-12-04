package mx.edu.utez.barberia.config;

import mx.edu.utez.barberia.dao.HorarioDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Horario;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Servicio;
import mx.edu.utez.barberia.model.Usuario;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import mx.edu.utez.barberia.service.EmailService;
import mx.edu.utez.barberia.util.PasswordUtil;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/** Al arrancar: crea las tablas si no existen y el administrador inicial. */
@WebListener
public class AppInitListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppInitListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().setAttribute("appNombre", AppConfig.nombreApp());
        if (!AppConfig.getBool("db.autoInit", true)) {
            return;
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            if (!existenTablas(c)) {
                ejecutarScript(c, "db/schema.sql");
                LOG.info("Esquema de la barberia creado");
            }
            crearAdminInicial(c);
            if (AppConfig.getBool("db.datosDemo", false)) {
                cargarDemo(c);
            }
        } catch (SQLException | IOException | RuntimeException e) {
            LOG.log(Level.SEVERE, "No se pudo inicializar la base de datos. Revisa credentials.properties", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        ConnectionFactory.cerrar();
        EmailService.cerrar();
    }

    private boolean existenTablas(Connection c) {
        try (Statement st = c.createStatement()) {
            st.executeQuery("SELECT COUNT(*) FROM usuarios WHERE 1 = 0").close();
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private void ejecutarScript(Connection c, String recurso) throws IOException, SQLException {
        String sql;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(recurso)) {
            if (in == null) {
                throw new IOException("No se encontro " + recurso);
            }
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String sinComentarios = sql.lines()
                .filter(l -> !l.trim().startsWith("--"))
                .collect(Collectors.joining("\n"));
        try (Statement st = c.createStatement()) {
            for (String sentencia : sinComentarios.split(";")) {
                if (!sentencia.isBlank()) {
                    st.execute(sentencia.trim());
                }
            }
        }
    }

    /** Datos de ejemplo del prototipo. Solo si todavia no hay servicios registrados. */
    private void cargarDemo(Connection c) throws SQLException {
        ServicioDao servicios = new ServicioDao(c);
        if (!servicios.listarTodos().isEmpty()) {
            return;
        }
        Object[][] svc = {
                {"Corte de cabello", 30, "150", "Corte clásico o moderno, incluye lavado."},
                {"Arreglo de barba", 30, "100", "Perfilado y recorte con navaja."},
                {"Corte y barba", 60, "220", "Corte de cabello más arreglo de barba."},
                {"Afeitado clásico", 30, "130", "Toalla caliente y navaja."}};
        long[] ids = new long[svc.length];
        for (int i = 0; i < svc.length; i++) {
            Servicio s = new Servicio();
            s.setNombre((String) svc[i][0]);
            s.setDuracionMin((Integer) svc[i][1]);
            s.setPrecio(new BigDecimal((String) svc[i][2]));
            s.setDescripcion((String) svc[i][3]);
            ids[i] = servicios.insertar(s);
        }
        // nombre, correo, dias (1=lun..7=dom), entrada, salida, descanso, servicios
        Object[][] barberos = {
                {"Luis Hernández", "luis@nogal.com", new int[]{1, 2, 3, 4, 5, 6}, 600, 1140, 840, 900, new int[]{0, 1, 2, 3}},
                {"Marco Díaz", "marco@nogal.com", new int[]{2, 3, 4, 5, 6}, 660, 1200, 900, 960, new int[]{0, 1, 2, 3}},
                {"Diego Salas", "diego@nogal.com", new int[]{1, 2, 3, 4, 5}, 540, 1020, 780, 840, new int[]{0, 2}}};
        UsuarioDao usuarios = new UsuarioDao(c);
        HorarioDao horarios = new HorarioDao(c);
        int tel = 2;
        for (Object[] b : barberos) {
            long id = usuarios.insertar(usuario((String) b[0], (String) b[1], "777100000" + tel++, "Barbero123", Rol.BARBERO));
            List<Horario> lista = new ArrayList<>();
            for (int d : (int[]) b[2]) {
                Horario h = new Horario();
                h.setDiaSemana(d);
                h.setHoraEntrada((Integer) b[3]);
                h.setHoraSalida((Integer) b[4]);
                h.setDescansoInicio((Integer) b[5]);
                h.setDescansoFin((Integer) b[6]);
                lista.add(h);
            }
            horarios.reemplazar(id, lista);
            Set<Long> asignados = new LinkedHashSet<>();
            for (int i : (int[]) b[7]) {
                asignados.add(ids[i]);
            }
            servicios.asignarABarbero(id, asignados);
        }
        usuarios.insertar(usuario("Carlos Vega", "cliente@nogal.com", "7771234567", "Cliente123", Rol.CLIENTE));
        LOG.info("Datos de demostracion cargados");
    }

    private static Usuario usuario(String nombre, String correo, String tel, String pass, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setTelefono(tel);
        u.setPasswordHash(PasswordUtil.hash(pass));
        u.setRol(rol);
        u.setActivo(true);
        u.setCorreoVerificado(true);
        return u;
    }

    private void crearAdminInicial(Connection c) throws SQLException {
        UsuarioDao dao = new UsuarioDao(c);
        if (dao.contarPorRol(Rol.ADMIN, false) > 0) {
            return;
        }
        Usuario u = new Usuario();
        u.setNombre(AppConfig.get("admin.nombre", "Administrador"));
        u.setCorreo(AppConfig.get("admin.correo", "admin@barberia.local"));
        u.setPasswordHash(PasswordUtil.hash(AppConfig.get("admin.password", "Admin12345")));
        u.setRol(Rol.ADMIN);
        u.setActivo(true);
        u.setCorreoVerificado(true);
        dao.insertar(u);
        LOG.info("Administrador inicial creado: " + u.getCorreo());
    }
}
