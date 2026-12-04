package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.filter.AuthFilter;
import mx.edu.utez.barberia.filter.CsrfFilter;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Mensajes;
import mx.edu.utez.barberia.util.PasswordUtil;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** RF-02: inicio de sesion con correo y contrasena. */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS = 60_000L;
    /** correo -> {intentos fallidos, bloqueado hasta (ms)} */
    private final Map<String, long[]> intentos = new ConcurrentHashMap<>();

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        if (s != null && s.getAttribute(AuthFilter.USUARIO) != null) {
            redirigir(req, resp, "/");
            return;
        }
        vista(req, resp, "login", "Inicia sesión");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        String correo = Validacion.texto(req, "correo").toLowerCase();
        String password = req.getParameter("password");
        req.setAttribute("correo", correo);

        Map<String, String> errores = new LinkedHashMap<>();
        if (correo.isEmpty()) {
            errores.put("correo", "Este campo es obligatorio.");
        }
        if (Validacion.vacio(password)) {
            errores.put("password", "Este campo es obligatorio.");
        }
        if (!errores.isEmpty()) {
            req.setAttribute("errores", errores);
            vista(req, resp, "login", "Inicia sesión");
            return;
        }
        long ahora = System.currentTimeMillis();
        long[] it = intentos.get(correo);
        if (it != null && it[1] > ahora) {
            error(req, resp, "Demasiados intentos. Espera " + ((it[1] - ahora + 999) / 1000) + " segundos.");
            return;
        }

        Usuario u;
        try (Connection c = ConnectionFactory.getConnection()) {
            u = new UsuarioDao(c).buscarPorCorreo(correo);
        }
        if (u == null || !PasswordUtil.verificar(password, u.getPasswordHash())) {
            long[] nuevo = intentos.compute(correo, (k, v) -> {
                long n = (v == null ? 0 : v[0]) + 1;
                return n >= MAX_INTENTOS ? new long[]{0, ahora + BLOQUEO_MS} : new long[]{n, 0};
            });
            error(req, resp, Mensajes.LOGIN_INCORRECTO);
            return;
        }
        intentos.remove(correo);
        if (!u.isActivo()) {
            error(req, resp, "Tu cuenta está inactiva. Comunícate con la barbería.");
            return;
        }
        if (u.getRol() == Rol.CLIENTE && !u.isCorreoVerificado() && AppConfig.getBool("app.verificarCorreo", true)) {
            req.setAttribute("sinVerificar", true);
            error(req, resp, "Debes verificar tu correo antes de iniciar sesión.");
            return;
        }

        // Nueva sesion para evitar fijacion de sesion
        HttpSession vieja = req.getSession(false);
        if (vieja != null) {
            vieja.invalidate();
        }
        HttpSession s = req.getSession(true);
        s.setAttribute(AuthFilter.USUARIO, u);
        s.setAttribute(CsrfFilter.ATRIBUTO, PasswordUtil.token());
        s.setMaxInactiveInterval(AppConfig.getInt("sesion.minutos." + u.getRol().name(), 60) * 60);
        Flash.ok(req, "¡Hola, " + u.getPrimerNombre() + "!");
        redirigir(req, resp, "/");
    }

    private void error(HttpServletRequest req, HttpServletResponse resp, String msg)
            throws ServletException, IOException {
        req.setAttribute("error", msg);
        vista(req, resp, "login", "Inicia sesión");
    }
}
