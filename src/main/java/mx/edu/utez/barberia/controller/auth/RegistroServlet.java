package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.service.CuentaService;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Mensajes;
import mx.edu.utez.barberia.util.PasswordUtil;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** RF-01: registro de clientes (nombre, correo y contrasena). */
@WebServlet("/registro")
public class RegistroServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        vista(req, resp, "registro", "Crea tu cuenta");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String nombre = Validacion.texto(req, "nombre");
        String correo = Validacion.texto(req, "correo").toLowerCase();
        String password = req.getParameter("password");
        String confirmar = req.getParameter("confirmar");

        Map<String, String> errores = new LinkedHashMap<>();
        if (nombre.isEmpty()) {
            errores.put("nombre", "Este campo es obligatorio.");
        } else if (!Validacion.nombreValido(nombre) || nombre.length() < 3) {
            errores.put("nombre", "Escribe tu nombre completo.");
        }
        if (correo.isEmpty()) {
            errores.put("correo", "Este campo es obligatorio.");
        } else if (!Validacion.correoValido(correo)) {
            errores.put("correo", "Escribe un correo válido.");
        }
        if (Validacion.vacio(password)) {
            errores.put("password", "Este campo es obligatorio.");
        } else if (!Validacion.passwordValida(password)) {
            errores.put("password", "Mínimo 8 caracteres, con letras y números.");
        }
        if (Validacion.vacio(confirmar)) {
            errores.put("confirmar", "Este campo es obligatorio.");
        } else if (!confirmar.equals(password)) {
            errores.put("confirmar", "Las contraseñas no coinciden.");
        }

        try (Connection c = ConnectionFactory.getConnection()) {
            UsuarioDao dao = new UsuarioDao(c);
            if (errores.isEmpty() && dao.existeCorreo(correo)) {
                req.setAttribute("error", Mensajes.CORREO_DUPLICADO);
            }
            if (!errores.isEmpty() || req.getAttribute("error") != null) {
                req.setAttribute("errores", errores);
                req.setAttribute("form", Map.of("nombre", nombre, "correo", correo));
                vista(req, resp, "registro", "Crea tu cuenta");
                return;
            }
            boolean verificar = AppConfig.getBool("app.verificarCorreo", true);
            Usuario u = new Usuario();
            u.setNombre(nombre);
            u.setCorreo(correo);
            u.setPasswordHash(PasswordUtil.hash(password));
            u.setRol(Rol.CLIENTE);
            u.setActivo(true);
            u.setCorreoVerificado(!verificar);
            u.setId(dao.insertar(u));
            if (verificar) {
                CuentaService.enviarVerificacion(c, u);
                redirigir(req, resp, "/verificar?correo=" + enc(correo));
                return;
            }
        }
        Flash.ok(req, "Tu cuenta fue creada. Ya puedes iniciar sesión.");
        redirigir(req, resp, "/login");
    }
}
