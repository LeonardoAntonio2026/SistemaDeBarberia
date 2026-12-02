package mx.edu.utez.barberia.model;

public enum EstadoCita {
    CONFIRMADA("Confirmada", "confirmada"),
    CANCELADA("Cancelada", "cancelada"),
    ATENDIDA("Atendida", "atendida"),
    NO_ASISTIO("No asistió", "noasistio");

    private final String etiqueta;
    private final String css;

    EstadoCita(String etiqueta, String css) {
        this.etiqueta = etiqueta;
        this.css = css;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Sufijo de clase del diseño: badge-confirmada, ev.atendida, sq.noasistio... */
    public String getCss() {
        return css;
    }

    public String getNombre() {
        return name();
    }

    public static EstadoCita desde(String s) {
        if (s == null) {
            return null;
        }
        for (EstadoCita e : values()) {
            if (e.name().equalsIgnoreCase(s.trim())) {
                return e;
            }
        }
        return null;
    }
}
