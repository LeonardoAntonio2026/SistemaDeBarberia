package mx.edu.utez.barberia.model;

import mx.edu.utez.barberia.util.Formatos;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Evento del historial de una cita (se muestra como linea de tiempo al administrador). */
public class HistorialCita implements Serializable {

    private final LocalDateTime fecha;
    private final String detalle;

    public HistorialCita(LocalDateTime fecha, String detalle) {
        this.fecha = fecha;
        this.detalle = detalle;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getFechaTexto() {
        return Formatos.fechaHora(fecha);
    }
}
