package mx.edu.utez.barberia.util;

import mx.edu.utez.barberia.config.AppConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Hora oficial de la barberia (zona configurada), nunca la de la base de datos. */
public final class Reloj {

    private Reloj() {
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now(AppConfig.zona()).truncatedTo(ChronoUnit.SECONDS);
    }

    public static LocalDate hoy() {
        return LocalDate.now(AppConfig.zona());
    }
}
