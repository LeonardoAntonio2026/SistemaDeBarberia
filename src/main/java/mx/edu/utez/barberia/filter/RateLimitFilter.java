package mx.edu.utez.barberia.filter;

import mx.edu.utez.barberia.config.AppConfig;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** "Evitar que el usuario sature de consultas repetidas": limite por sesion (o IP) cada 10 s. */
public class RateLimitFilter implements Filter {

    private static final long VENTANA_MS = 10_000;
    private final Map<String, Deque<Long>> peticiones = new ConcurrentHashMap<>();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        if (req.getRequestURI().startsWith(req.getContextPath() + "/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession s = req.getSession(false);
        String clave = s != null ? "s:" + s.getId() : "ip:" + req.getRemoteAddr();
        long ahora = System.currentTimeMillis();
        int max = AppConfig.getInt("app.maxPeticiones10s", 40);
        Deque<Long> cola = peticiones.computeIfAbsent(clave, k -> new ArrayDeque<>());
        boolean excedido;
        synchronized (cola) {
            while (!cola.isEmpty() && ahora - cola.peekFirst() > VENTANA_MS) {
                cola.pollFirst();
            }
            excedido = cola.size() >= max;
            if (!excedido) {
                cola.addLast(ahora);
            }
        }
        if (peticiones.size() > 5000) {
            peticiones.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    Long ultimo = e.getValue().peekLast();
                    return ultimo == null || ahora - ultimo > VENTANA_MS;
                }
            });
        }
        if (excedido) {
            ((HttpServletResponse) response).sendError(429);
            return;
        }
        chain.doFilter(request, response);
    }
}
