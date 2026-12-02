package mx.edu.utez.barberia.model;

import mx.edu.utez.barberia.util.Formatos;

import java.io.Serializable;
import java.time.LocalDate;

/** Bloqueo de agenda. Sin horas = todo el dia en cada fecha del rango. */
public class Bloqueo implements Serializable {

    private long id;
    private long barberoId;
    private String barberoNombre;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private Integer horaInicio;
    private Integer horaFin;
    private String motivo;

    /** true si el bloqueo afecta el intervalo [ini, fin) (minutos) del dia indicado. */
    public boolean cubre(LocalDate dia, int ini, int fin) {
        if (dia.isBefore(fechaInicio) || dia.isAfter(fechaFin)) {
            return false;
        }
        if (isDiaCompleto()) {
            return true;
        }
        return ini < horaFin && fin > horaInicio;
    }

    public boolean aplicaEn(LocalDate dia) {
        return !dia.isBefore(fechaInicio) && !dia.isAfter(fechaFin);
    }

    public boolean isDiaCompleto() {
        return horaInicio == null || horaFin == null;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBarberoId() {
        return barberoId;
    }

    public void setBarberoId(long barberoId) {
        this.barberoId = barberoId;
    }

    public String getBarberoNombre() {
        return barberoNombre;
    }

    public void setBarberoNombre(String barberoNombre) {
        this.barberoNombre = barberoNombre;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public Integer getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(Integer horaInicio) {
        this.horaInicio = horaInicio;
    }

    public Integer getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(Integer horaFin) {
        this.horaFin = horaFin;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    /** Tabla de bloqueos: "Vie 20 nov 2026" o "Vie 20 nov 2026 – Dom 22 nov 2026" */
    public String getFechasTexto() {
        if (fechaInicio.equals(fechaFin)) {
            return Formatos.fechaCorta(fechaInicio);
        }
        return Formatos.fechaCorta(fechaInicio) + " – " + Formatos.fechaCorta(fechaFin);
    }

    /** Vista del barbero: "Viernes 20 de noviembre de 2026" o "Vie 20 nov 2026 al Dom 22 nov 2026" */
    public String getFechasLargo() {
        if (fechaInicio.equals(fechaFin)) {
            return Formatos.fechaLarga(fechaInicio);
        }
        return Formatos.fechaCorta(fechaInicio) + " al " + Formatos.fechaCorta(fechaFin);
    }

    public String getHorasTexto() {
        return isDiaCompleto() ? "Día completo" : Formatos.minutos(horaInicio) + " – " + Formatos.minutos(horaFin);
    }

    public String getMotivoTexto() {
        return motivo == null || motivo.isBlank() ? "Bloqueo" : motivo;
    }
}
