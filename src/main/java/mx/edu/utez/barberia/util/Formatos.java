package mx.edu.utez.barberia.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Formatos de fecha, hora y dinero iguales a los del prototipo (js/util.js). */
public final class Formatos {

    /** Indice 0 = domingo, como en el prototipo. */
    public static final String[] DIAS = {"Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
    public static final String[] DIAS_CORTO = {"Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb"};
    public static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto",
            "septiembre", "octubre", "noviembre", "diciembre"};
    public static final String[] MESES_CORTO = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct",
            "nov", "dic"};

    private Formatos() {
    }

    private static int dow(LocalDate f) {
        return f.getDayOfWeek().getValue() % 7;
    }

    /** "Viernes 20 de noviembre de 2026" */
    public static String fechaLarga(LocalDate f) {
        return f == null ? "" : DIAS[dow(f)] + " " + f.getDayOfMonth() + " de " + MESES[f.getMonthValue() - 1]
                + " de " + f.getYear();
    }

    /** "Vie 20 nov 2026" */
    public static String fechaCorta(LocalDate f) {
        return f == null ? "" : DIAS_CORTO[dow(f)] + " " + f.getDayOfMonth() + " " + MESES_CORTO[f.getMonthValue() - 1]
                + " " + f.getYear();
    }

    /** "15 nov 2026 · 18:42" */
    public static String fechaHora(LocalDateTime t) {
        return t == null ? "" : t.getDayOfMonth() + " " + MESES_CORTO[t.getMonthValue() - 1] + " " + t.getYear()
                + " · " + hora(t);
    }

    /** "Noviembre 2026" */
    public static String mes(LocalDate f) {
        String m = MESES[f.getMonthValue() - 1];
        return Character.toUpperCase(m.charAt(0)) + m.substring(1) + " " + f.getYear();
    }

    /** Nombre del dia; dia ISO 1 = lunes ... 7 = domingo. */
    public static String diaSemana(int diaIso) {
        return DIAS[diaIso % 7];
    }

    public static String diaCorto(int diaIso) {
        return DIAS_CORTO[diaIso % 7];
    }

    public static String hora(LocalDateTime t) {
        return t == null ? "" : String.format("%02d:%02d", t.getHour(), t.getMinute());
    }

    public static String hora(LocalTime t) {
        return t == null ? "" : String.format("%02d:%02d", t.getHour(), t.getMinute());
    }

    /** "$150" o "$250.50" */
    public static String dinero(BigDecimal v) {
        if (v == null) {
            return "";
        }
        BigDecimal n = v.stripTrailingZeros();
        java.text.DecimalFormat f = new java.text.DecimalFormat(n.scale() <= 0 ? "#,##0" : "#,##0.00",
                java.text.DecimalFormatSymbols.getInstance(java.util.Locale.US));
        return "$" + f.format(v);
    }

    /** 570 -> "09:30" */
    public static String minutos(Integer m) {
        if (m == null) {
            return "";
        }
        return String.format("%02d:%02d", m / 60, m % 60);
    }

    /** "09:30" -> 570; null si el texto no es una hora valida. */
    public static Integer aMinutos(String hhmm) {
        if (hhmm == null || !hhmm.matches("\\d{1,2}:\\d{2}")) {
            return null;
        }
        String[] p = hhmm.split(":");
        int h = Integer.parseInt(p[0]);
        int m = Integer.parseInt(p[1]);
        if (h > 23 || m > 59) {
            return null;
        }
        return h * 60 + m;
    }

    /** "Jorge Ramírez" -> "JR" */
    public static String iniciales(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "?";
        }
        StringBuilder sb = new StringBuilder();
        for (String p : nombre.trim().split("\\s+")) {
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (sb.length() == 2) {
                break;
            }
        }
        return sb.toString();
    }
}
