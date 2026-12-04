package mx.edu.utez.barberia.util;

import mx.edu.utez.barberia.model.Cita;

import jakarta.servlet.http.HttpServletRequest;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mensajes que sobreviven a una redireccion (patron PRG). Se muestran como toast;
 * si traen detalles (citas afectadas) se muestran como banner con enlaces.
 */
public final class Flash {

    private Flash() {
    }

    public static void ok(HttpServletRequest req, String texto) {
        poner(req, new Mensaje("success", texto, null));
    }

    public static void error(HttpServletRequest req, String texto) {
        poner(req, new Mensaje("error", texto, null));
    }

    public static void aviso(HttpServletRequest req, String texto) {
        poner(req, new Mensaje("warning", texto, null));
    }

    public static void info(HttpServletRequest req, String texto) {
        poner(req, new Mensaje("info", texto, null));
    }

    public static void aviso(HttpServletRequest req, String texto, List<Detalle> detalles) {
        poner(req, new Mensaje("warning", texto, detalles));
    }

    private static void poner(HttpServletRequest req, Mensaje m) {
        req.getSession().setAttribute("flash", m);
    }

    /** "Vie 20 nov 2026 · 10:00 — Corte · Cliente" con enlace al detalle de la cita. */
    public static List<Detalle> deCitas(List<Cita> citas, int max) {
        return citas.stream().limit(max)
                .map(c -> new Detalle(c.getFechaCorta() + " · " + c.getHoraTexto(),
                        c.getServicioNombre() + " · " + c.getClienteNombre(), c.getId()))
                .collect(Collectors.toList());
    }

    public static final class Detalle implements Serializable {
        private final String enlace;
        private final String texto;
        private final Long citaId;

        public Detalle(String enlace, String texto, Long citaId) {
            this.enlace = enlace;
            this.texto = texto;
            this.citaId = citaId;
        }

        public String getEnlace() {
            return enlace;
        }

        public String getTexto() {
            return texto;
        }

        public Long getCitaId() {
            return citaId;
        }
    }

    public static final class Mensaje implements Serializable {
        private final String tipo;
        private final String texto;
        private final List<Detalle> detalles;

        public Mensaje(String tipo, String texto, List<Detalle> detalles) {
            this.tipo = tipo;
            this.texto = texto;
            this.detalles = detalles == null ? new ArrayList<>() : new ArrayList<>(detalles);
        }

        public String getTipo() {
            return tipo;
        }

        public String getTexto() {
            return texto;
        }

        public List<Detalle> getDetalles() {
            return detalles;
        }
    }
}
