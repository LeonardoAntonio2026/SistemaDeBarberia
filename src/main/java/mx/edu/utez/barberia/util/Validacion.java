package mx.edu.utez.barberia.util;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

public final class Validacion {

    private Validacion() {
    }

    /** Parametro recortado; nunca null. */
    public static String texto(HttpServletRequest req, String nombre) {
        String v = req.getParameter(nombre);
        return v == null ? "" : v.trim();
    }

    public static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    public static boolean nombreValido(String s) {
        return s != null && s.matches("[\\p{L} .'-]{2,100}");
    }

    public static boolean correoValido(String s) {
        return s != null && s.length() <= 150 && s.matches("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    }

    /** Solo digitos, 10 posiciones. */
    public static boolean telefonoValido(String s) {
        return s != null && s.matches("\\d{10}");
    }

    /** Minimo 8 caracteres, con al menos una letra y un numero. */
    public static boolean passwordValida(String s) {
        return s != null && s.length() >= 8 && s.length() <= 64
                && s.matches(".*[A-Za-z].*") && s.matches(".*\\d.*");
    }

    /** Entero positivo, solo digitos [0-9] (sin signo ni decimales). */
    public static boolean enteroPositivo(String s, int max) {
        if (s == null || !s.matches("\\d{1,6}")) {
            return false;
        }
        int v = Integer.parseInt(s);
        return v > 0 && v <= max;
    }

    public static boolean precioValido(String s) {
        return s != null && s.matches("\\d{1,7}(\\.\\d{1,2})?");
    }

    public static Long aLong(String s) {
        try {
            return s == null || s.isBlank() ? null : Long.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static LocalDate aFecha(String s) {
        try {
            return s == null || s.isBlank() ? null : LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static LocalTime aHora(String s) {
        try {
            return s == null || s.isBlank() ? null : LocalTime.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static YearMonth aMes(String s) {
        try {
            return s == null || s.isBlank() ? null : YearMonth.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static int pagina(HttpServletRequest req) {
        Long p = aLong(req.getParameter("page"));
        return p == null || p < 1 ? 1 : (int) Math.min(p, 100_000);
    }
}
