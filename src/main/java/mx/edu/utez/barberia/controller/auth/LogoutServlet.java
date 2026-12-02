package mx.edu.utez.barberia.controller.auth;

import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.util.Flash;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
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
