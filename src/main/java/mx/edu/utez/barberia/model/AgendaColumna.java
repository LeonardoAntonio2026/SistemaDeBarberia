package mx.edu.utez.barberia.model;

import java.util.ArrayList;
import java.util.List;

/** Una columna (un dia) de la linea de tiempo de la agenda del barbero (RF-21). */
public class AgendaColumna {

    private final String iso;
    private final String diaCorto;
    private final int numero;
    private final boolean hoy;
    private final List<Evento> eventos = new ArrayList<>();
    private Double ahoraTop;

    public AgendaColumna(String iso, String diaCorto, int numero, boolean hoy) {
        this.iso = iso;
        this.diaCorto = diaCorto;
        this.numero = numero;
        this.hoy = hoy;
    }

    public String getIso() {
        return iso;
    }

    public String getDiaCorto() {
        return diaCorto;
    }

    public int getNumero() {
        return numero;
    }

    public boolean isHoy() {
        return hoy;
    }

    public List<Evento> getEventos() {
        return eventos;
    }

    public Double getAhoraTop() {
        return ahoraTop;
    }

    public void setAhoraTop(Double ahoraTop) {
        this.ahoraTop = ahoraTop;
    }

    /** Bloque posicionado: cita (con enlace) o bloqueo/descanso/fuera de horario. */
    public static class Evento {
        private final String clase;
        private final String estilo;
        private final String titulo;
        private final String sub;
        private final Long citaId;
        private final boolean candado;
        private final String tooltip;

        public Evento(String clase, String estilo, String titulo, String sub, Long citaId, boolean candado,
                      String tooltip) {
            this.clase = clase;
            this.estilo = estilo;
            this.titulo = titulo;
            this.sub = sub;
            this.citaId = citaId;
            this.candado = candado;
            this.tooltip = tooltip;
        }

        public String getClase() {
            return clase;
        }

        public String getEstilo() {
            return estilo;
        }

        public String getTitulo() {
            return titulo;
        }

        public String getSub() {
            return sub;
        }

        public Long getCitaId() {
            return citaId;
        }

        public boolean isCandado() {
            return candado;
        }

        public String getTooltip() {
            return tooltip;
        }
    }
}
