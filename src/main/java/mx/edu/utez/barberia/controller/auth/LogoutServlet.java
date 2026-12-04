package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.util.Flash;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends BaseServlet {

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession s = req.getSession(false);
        if (s != null) {
            s.invalidate();
        }
        Flash.info(req, "Sesión cerrada");
        redirigir(req, resp, "/login");
    }
}
