package mx.edu.utez.barberia.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Properties;

/**
 * Lee credentials.properties del classpath y, si existe, un archivo externo indicado
 * con -Dbarberia.config o la variable de entorno BARBERIA_CONFIG (sus valores ganan).
 */
public final class AppConfig {

    private static final Properties PROPS = cargar();

    private AppConfig() {
    }

    private static Properties cargar() {
        Properties p = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("credentials.properties")) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer credentials.properties", e);
        }
        String externo = System.getProperty("barberia.config");
        if (externo == null || externo.isBlank()) {
            externo = System.getenv("BARBERIA_CONFIG");
        }
        if (externo != null && !externo.isBlank()) {
            try (Reader r = Files.newBufferedReader(Path.of(externo), StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la configuracion externa " + externo, e);
            }
        }
        return p;
    }

    public static String get(String clave, String porDefecto) {
        String v = PROPS.getProperty(clave);
        return v == null || v.isBlank() ? porDefecto : v.trim();
    }

    public static int getInt(String clave, int porDefecto) {
        try {
            return Integer.parseInt(get(clave, String.valueOf(porDefecto)));
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }

    public static boolean getBool(String clave, boolean porDefecto) {
        return Boolean.parseBoolean(get(clave, String.valueOf(porDefecto)));
    }

    public static ZoneId zona() {
        return ZoneId.of(get("app.zona", "America/Mexico_City"));
    }

    public static int intervaloMinutos() {
        return Math.max(5, getInt("app.intervaloMinutos", 30));
    }

    public static int horasAnticipacion() {
        return getInt("app.horasAnticipacion", 2);
    }

    /** Hasta cuantos dias adelante puede agendar el cliente. */
    public static int diasAdelante() {
        return Math.max(1, getInt("app.diasAdelante", 60));
    }

    public static String nombreApp() {
        return get("app.nombre", "Barbería Nogal");
    }

    public static String baseUrl() {
        String url = get("app.baseUrl", "http://localhost:8080/barberia");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
