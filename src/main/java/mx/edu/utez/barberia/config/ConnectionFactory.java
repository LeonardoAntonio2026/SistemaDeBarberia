package mx.edu.utez.barberia.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Pool de conexiones (HikariCP) hacia Oracle. Todas las consultas usan PreparedStatement.
 */
public final class ConnectionFactory {

    private static volatile HikariDataSource dataSource;

    private ConnectionFactory() {
    }

    public static Connection getConnection() throws SQLException {
        return dataSource().getConnection();
    }

    private static HikariDataSource dataSource() throws SQLException {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (ConnectionFactory.class) {
                ds = dataSource;
                if (ds == null) {
                    try {
                        ds = crear();
                    } catch (RuntimeException e) {
                        throw new SQLException("No se pudo conectar con la base de datos: " + e.getMessage(), e);
                    }
                    dataSource = ds;
                }
            }
        }
        return ds;
    }

    private static HikariDataSource crear() {
        String url = AppConfig.get("db.url", null);
        if (url == null) {
            String alias = AppConfig.get("db.name", null);
            if (alias == null) {
                throw new IllegalStateException("Configura db.name (wallet) o db.url en credentials.properties");
            }
            Path wallet = resolverWallet(AppConfig.get("db.wallet", "wallet"));
            url = "jdbc:oracle:thin:@" + alias + "?TNS_ADMIN=" + wallet.toString().replace('\\', '/');
        }
        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName("BarberiaPool");
        cfg.setJdbcUrl(url);
        cfg.setDriverClassName(url.startsWith("jdbc:h2:") ? "org.h2.Driver" : "oracle.jdbc.OracleDriver");
        cfg.setUsername(AppConfig.get("db.user", ""));
        cfg.setPassword(AppConfig.get("db.pass", ""));
        cfg.setMaximumPoolSize(AppConfig.getInt("db.poolMax", 10));
        cfg.setMinimumIdle(1);
        cfg.setConnectionTimeout(20_000);
        cfg.setAutoCommit(true);
        return new HikariDataSource(cfg);
    }

    private static Path resolverWallet(String wallet) {
        Path directo = Paths.get(wallet);
        if (directo.isAbsolute() && Files.isDirectory(directo)) {
            return directo;
        }
        URL recurso = ConnectionFactory.class.getClassLoader().getResource(wallet);
        if (recurso == null) {
            throw new IllegalStateException("No se encontro la carpeta del wallet '" + wallet + "' en el classpath");
        }
        try {
            return Paths.get(recurso.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Ruta de wallet invalida", e);
        }
    }

    public static void cerrar() {
        HikariDataSource ds = dataSource;
        if (ds != null) {
            ds.close();
            dataSource = null;
        }
    }
}
