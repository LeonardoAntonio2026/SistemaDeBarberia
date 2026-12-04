package mx.edu.utez.barberia.controller.admin;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.model.Servicio;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** RF-14 Gestionar servicios (alta y edicion en un modal, como el prototipo). */
@WebServlet("/admin/servicios")
public class ServiciosServlet extends BaseServlet {

    private static final int TAMANO = 8;

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            req.setAttribute("pagina", new ServicioDao(c).listar(Validacion.pagina(req), TAMANO));
        }
        req.setAttribute("qs", "");
        vista(req, resp, "admin/servicios", "Servicios");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String accion = Validacion.texto(req, "accion");
        Long id = Validacion.aLong(req.getParameter("id"));
        try (Connection c = ConnectionFactory.getConnection()) {
            ServicioDao dao = new ServicioDao(c);
            if ("estado".equals(accion) && id != null) {
                Servicio s = dao.buscarPorId(id);
                if (s != null) {
                    dao.cambiarEstado(id, !s.isActivo());
                    Flash.ok(req, "El servicio fue actualizado correctamente");
                }
                redirigir(req, resp, "/admin/servicios");
                return;
            }
            String nombre = Validacion.texto(req, "nombre");
            String duracion = Validacion.texto(req, "duracion");
            String precio = Validacion.texto(req, "precio");
            String descripcion = Validacion.texto(req, "descripcion");
            Map<String, String> errores = new LinkedHashMap<>();
            if (nombre.isEmpty()) {
                errores.put("nombre", "Este campo es obligatorio.");
            } else if (nombre.length() > 100) {
                errores.put("nombre", "Máximo 100 caracteres.");
            } else if (dao.existeNombre(nombre, id)) {
                errores.put("nombre", "Ya existe un servicio con ese nombre.");
            }
            if (!Validacion.enteroPositivo(duracion, 600)) {
                errores.put("duracion", duracion.isEmpty() ? "Este campo es obligatorio." : "La duración debe ser un número entero positivo.");
            }
            if (!Validacion.precioValido(precio)) {
                errores.put("precio", precio.isEmpty() ? "Este campo es obligatorio." : "El precio debe ser un número válido.");
            }
            if (descripcion.length() > 500) {
                errores.put("descripcion", "Máximo 500 caracteres.");
            }
            if (!errores.isEmpty()) {
                Map<String, String> form = new HashMap<>();
                form.put("id", id == null ? "" : id.toString());
                form.put("nombre", nombre);
                form.put("duracion", duracion);
                form.put("precio", precio);
                form.put("descripcion", descripcion);
                req.setAttribute("errores", errores);
                req.setAttribute("form", form);
                req.setAttribute("error", errores.values().iterator().next());
                req.setAttribute("pagina", dao.listar(1, TAMANO));
                req.setAttribute("qs", "");
                vista(req, resp, "admin/servicios", "Servicios");
                return;
            }
            Servicio s = new Servicio();
            s.setId(id == null ? 0 : id);
            s.setNombre(nombre);
            s.setDescripcion(descripcion);
            s.setDuracionMin(Integer.parseInt(duracion));
            s.setPrecio(new BigDecimal(precio));
            if (id == null) {
                dao.insertar(s);
                Flash.ok(req, "El servicio fue registrado correctamente");
            } else {
                dao.actualizar(s);
                Flash.ok(req, "El servicio fue actualizado correctamente");
            }
        }
        redirigir(req, resp, "/admin/servicios");
    }
}
