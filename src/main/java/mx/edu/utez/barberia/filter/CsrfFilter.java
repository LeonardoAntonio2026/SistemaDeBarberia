package mx.edu.utez.barberia.filter;

import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.PasswordUtil;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

/**
 * Protege todos los formularios POST con un token por sesion (campo oculto _csrf).
 */
public class CsrfFilter implements Filter {

    public static final String ATRIBUTO = "csrfToken";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        if (req.getRequestURI().startsWith(req.getContextPath() + "/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = req.getSession();
        String token = (String) session.getAttribute(ATRIBUTO);
        boolean nueva = token == null;
        if (nueva) {
            token = PasswordUtil.token();
            session.setAttribute(ATRIBUTO, token);
        }
        if ("POST".equalsIgnoreCase(req.getMethod())) {
            String enviado = req.getParameter("_csrf");
            boolean valido = enviado != null && MessageDigest.isEqual(
                    token.getBytes(StandardCharsets.UTF_8), enviado.getBytes(StandardCharsets.UTF_8));
            if (!valido) {
                if (nueva) {
                    Flash.aviso(req, "Tu sesión expiró. Vuelve a intentarlo.");
                    resp.sendRedirect(req.getContextPath() + "/login");
                } else {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                }
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
