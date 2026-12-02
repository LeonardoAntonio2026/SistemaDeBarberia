package mx.edu.utez.barberia.model;

import mx.edu.utez.barberia.util.Formatos;

import java.io.Serializable;

/** Horario de un dia de la semana. Horas en minutos desde las 00:00. */
public class Horario implements Serializable {

    private long barberoId;
    private int diaSemana;
    private int horaEntrada;
    private int horaSalida;
    private Integer descansoInicio;
    private Integer descansoFin;

    public long getBarberoId() {
        return barberoId;
    }

    public void setBarberoId(long barberoId) {
        this.barberoId = barberoId;
    }

    public int getDiaSemana() {
        return diaSemana;
    }

    public void setDiaSemana(int diaSemana) {
        this.diaSemana = diaSemana;
    }

    public int getHoraEntrada() {
        return horaEntrada;
    }

    public void setHoraEntrada(int horaEntrada) {
        this.horaEntrada = horaEntrada;
    }

    public int getHoraSalida() {
        return horaSalida;
    }

    public void setHoraSalida(int horaSalida) {
        this.horaSalida = horaSalida;
    }

    public Integer getDescansoInicio() {
        return descansoInicio;
    }

    public void setDescansoInicio(Integer descansoInicio) {
        this.descansoInicio = descansoInicio;
    }

    public Integer getDescansoFin() {
        return descansoFin;
    }

    public void setDescansoFin(Integer descansoFin) {
        this.descansoFin = descansoFin;
    }

    public boolean isTieneDescanso() {
        return descansoInicio != null && descansoFin != null;
    }

    /** true si el intervalo [ini, fin) en minutos cabe en la jornada y no pisa el descanso. */
    public boolean admite(int ini, int fin) {
        if (ini < horaEntrada || fin > horaSalida) {
            return false;
        }
        return !isTieneDescanso() || fin <= descansoInicio || ini >= descansoFin;
    }

    public String getDiaNombre() {
        return Formatos.diaSemana(diaSemana);
    }

    public String getEntradaTexto() {
        return Formatos.minutos(horaEntrada);
    }

    public String getSalidaTexto() {
        return Formatos.minutos(horaSalida);
    }

    public String getDescansoInicioTexto() {
        return Formatos.minutos(descansoInicio);
    }

    public String getDescansoFinTexto() {
        return Formatos.minutos(descansoFin);
    }
}
