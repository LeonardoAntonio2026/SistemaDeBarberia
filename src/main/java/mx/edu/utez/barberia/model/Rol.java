package mx.edu.utez.barberia.model;

public enum Rol {
    CLIENTE("Cliente"),
    BARBERO("Barbero"),
    ADMIN("Administrador");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getNombre() {
        return name();
    }

    public static Rol desde(String s) {
        if (s == null) {
            return null;
        }
        for (Rol r : values()) {
            if (r.name().equalsIgnoreCase(s.trim())) {
                return r;
            }
        }
        return null;
    }
}
