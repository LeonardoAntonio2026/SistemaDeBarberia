package mx.edu.utez.barberia.controller.admin;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.HorarioDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.Horario;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Mensajes;
import mx.edu.utez.barberia.util.PasswordUtil;
import mx.edu.utez.barberia.util.Reloj;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RF-10 Consultar, RF-11 Registrar, RF-12 Editar y RF-13 Habilitar/Deshabilitar usuarios. */
@WebServlet("/admin/usuarios")
public class UsuariosServlet extends BaseServlet {

    private static final int TAMANO = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        try (Connection c = ConnectionFactory.getConnection()) {
            if (id != null) {
                Usuario u = new UsuarioDao(c).buscarPorId(id);
                if (u != null) {
                    cargarDetalle(req, c, u);
                }
                vista(req, resp, "admin/usuario-detalle", "Detalle de usuario");
                return;
            }
            cargarListado(req, c);
        }
        vista(req, resp, "admin/usuarios", "Usuarios");
    }

    private void cargarListado(HttpServletRequest req, Connection c) throws SQLException {
        String q = Validacion.texto(req, "q");
        Rol rol = Rol.desde(req.getParameter("rol"));
        String estado = Validacion.texto(req, "estado");
        Boolean activo = "activo".equals(estado) ? Boolean.TRUE : "inactivo".equals(estado) ? Boolean.FALSE : null;
        req.setAttribute("pagina", new UsuarioDao(c).buscar(q, rol, activo, Validacion.pagina(req), TAMANO));
        req.setAttribute("q", q);
        req.setAttribute("rolSel", rol == null ? "" : rol.name());
        req.setAttribute("estadoSel", estado);
        req.setAttribute("qs", "&q=" + enc(q) + "&rol=" + (rol == null ? "" : rol.name()) + "&estado=" + enc(estado));
        if (req.getAttribute("passTemporal") == null) {
            req.setAttribute("passTemporal", "Temp" + (1000 + RANDOM.nextInt(9000)));
        }
    }

    private void cargarDetalle(HttpServletRequest req, Connection c, Usuario u) throws SQLException {
        req.setAttribute("u", u);
        CitaDao citas = new CitaDao(c);
        boolean barbero = u.getRol() == Rol.BARBERO;
        req.setAttribute("citasTotales", citas.contarDeUsuario(u.getId(), barbero));
        if (barbero) {
            req.setAttribute("citasFuturas", citas.futurasConfirmadasDeBarbero(u.getId(), Reloj.ahora()).size());
            List<Horario> hs = new HorarioDao(c).deBarbero(u.getId());
            req.setAttribute("horarioTexto", hs.isEmpty() ? "Sin configurar"
                    : hs.get(0).getEntradaTexto() + " – " + hs.get(0).getSalidaTexto());
            int n = new ServicioDao(c).idsDeBarbero(u.getId()).size();
            req.setAttribute("serviciosTexto", n == 0 ? "Ninguno" : String.valueOf(n));
        }
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String accion = Validacion.texto(req, "accion");
        switch (accion) {
            case "crear":
                crear(req, resp);
                break;
            case "actualizar":
                actualizar(req, resp);
                break;
            case "estado":
                cambiarEstado(req, resp);
                break;
            default:
                redirigir(req, resp, "/admin/usuarios");
        }
    }

    private void crear(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String nombre = Validacion.texto(req, "nombre");
        String correo = Validacion.texto(req, "correo").toLowerCase();
        String telefono = Validacion.texto(req, "telefono");
        Rol rol = Rol.desde(req.getParameter("rol"));
        String password = Validacion.texto(req, "password");

        Map<String, String> errores = new LinkedHashMap<>();
        if (!Validacion.nombreValido(nombre)) {
            errores.put("nombre", nombre.isEmpty() ? "Este campo es obligatorio." : "Escribe el nombre (solo letras y espacios).");
        }
        if (correo.isEmpty()) {
            errores.put("correo", "Este campo es obligatorio.");
        } else if (!Validacion.correoValido(correo)) {
            errores.put("correo", "Escribe un correo válido.");
        }
        if (!Validacion.telefonoValido(telefono)) {
            errores.put("telefono", telefono.isEmpty() ? "Este campo es obligatorio." : "El teléfono debe tener 10 dígitos.");
        }
        if (rol != Rol.BARBERO && rol != Rol.ADMIN) {
            errores.put("rol", "Selecciona Barbero o Administrador.");
        }
        if (!Validacion.passwordValida(password)) {
            errores.put("password", "Mínimo 8 caracteres, con letras y números.");
        }
        try (Connection c = ConnectionFactory.getConnection()) {
            UsuarioDao dao = new UsuarioDao(c);
            if (!errores.containsKey("correo") && dao.existeCorreo(correo)) {
                errores.put("correo", Mensajes.CORREO_DUPLICADO);
                req.setAttribute("error", Mensajes.CORREO_DUPLICADO);
            }
            if (!errores.isEmpty()) {
                Map<String, String> form = new HashMap<>();
                form.put("nombre", nombre);
                form.put("correo", correo);
                form.put("telefono", telefono);
                form.put("rol", rol == null ? "" : rol.name());
                req.setAttribute("errores", errores);
                req.setAttribute("form", form);
                req.setAttribute("passTemporal", password);
                req.setAttribute("abrirNuevo", true);
                cargarListado(req, c);
                vista(req, resp, "admin/usuarios", "Usuarios");
                return;
            }
            Usuario u = new Usuario();
            u.setNombre(nombre);
            u.setCorreo(correo);
            u.setTelefono(telefono);
            u.setRol(rol);
            u.setPasswordHash(PasswordUtil.hash(password));
            u.setActivo(true);
            u.setCorreoVerificado(true);
            dao.insertar(u);
        }
        Flash.ok(req, Mensajes.USUARIO_REGISTRADO);
        redirigir(req, resp, "/admin/usuarios");
    }

    private void actualizar(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        String nombre = Validacion.texto(req, "nombre");
        String telefono = Validacion.texto(req, "telefono");
        try (Connection c = ConnectionFactory.getConnection()) {
            UsuarioDao dao = new UsuarioDao(c);
            Usuario u = id == null ? null : dao.buscarPorId(id);
            if (u == null) {
                Flash.error(req, "Usuario no encontrado.");
                redirigir(req, resp, "/admin/usuarios");
                return;
            }
            // El propio rol no se puede cambiar
            Rol rol = u.getId() == usuario(req).getId() ? u.getRol() : Rol.desde(req.getParameter("rol"));
            Map<String, String> errores = new LinkedHashMap<>();
            if (!Validacion.nombreValido(nombre)) {
                errores.put("nombre", nombre.isEmpty() ? "Este campo es obligatorio." : "Escribe el nombre (solo letras y espacios).");
            }
            if (!telefono.isEmpty() && !Validacion.telefonoValido(telefono)) {
                errores.put("telefono", "El teléfono debe tener 10 dígitos.");
            }
            if (rol == null) {
                errores.put("rol", "Selecciona un rol.");
            }
            if (!errores.isEmpty()) {
                req.setAttribute("errores", errores);
                cargarDetalle(req, c, u);
                u.setNombre(nombre);
                u.setTelefono(telefono);
                vista(req, resp, "admin/usuario-detalle", "Detalle de usuario");
                return;
            }
            if (u.getRol() == Rol.BARBERO && rol != Rol.BARBERO) {
                List<Cita> futuras = new CitaDao(c).futurasConfirmadasDeBarbero(u.getId(), Reloj.ahora());
                if (!futuras.isEmpty()) {
                    Flash.aviso(req, "Este barbero tiene " + futuras.size() + " cita(s) futura(s). "
                            + "Reasígnalas o cancélalas antes de cambiar su rol.", Flash.deCitas(futuras, 8));
                    redirigir(req, resp, "/admin/usuarios?id=" + u.getId());
                    return;
                }
            }
            dao.actualizar(u.getId(), nombre, telefono, rol);
        }
        Flash.ok(req, "Los cambios se guardaron correctamente");
        redirigir(req, resp, "/admin/usuarios?id=" + id);
    }

    private void cambiarEstado(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("id"));
        try (Connection c = ConnectionFactory.getConnection()) {
            UsuarioDao dao = new UsuarioDao(c);
            Usuario u = id == null ? null : dao.buscarPorId(id);
            if (u == null) {
                Flash.error(req, "Usuario no encontrado.");
                redirigir(req, resp, "/admin/usuarios");
                return;
            }
            if (u.getId() == usuario(req).getId()) {
                Flash.error(req, "No puedes deshabilitar tu propia cuenta.");
            } else {
                List<Cita> futuras = u.isActivo() && u.getRol() == Rol.BARBERO
                        ? new CitaDao(c).futurasConfirmadasDeBarbero(u.getId(), Reloj.ahora()) : List.of();
                if (!futuras.isEmpty()) {
                    Flash.aviso(req, "Este barbero tiene " + futuras.size() + " cita(s) futura(s). "
                            + "Reasígnalas o cancélalas antes de deshabilitarlo.", Flash.deCitas(futuras, 8));
                } else {
                    dao.cambiarEstado(u.getId(), !u.isActivo());
                    Flash.ok(req, Mensajes.ESTADO_ACTUALIZADO);
                }
            }
        }
        redirigir(req, resp, "/admin/usuarios?id=" + id);
    }
}
