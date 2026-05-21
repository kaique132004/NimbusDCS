package br.edu.dcs.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseManager {
    private static HikariDataSource dataSource;

    public static void init() {
        Properties props = loadProperties();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(props.getProperty("db.url"));
        config.setUsername(props.getProperty("db.user"));
        config.setPassword(props.getProperty("db.password"));
        config.setMinimumIdle(Integer.parseInt(props.getProperty("db.pool.min", "2")));
        config.setMaximumPoolSize(Integer.parseInt(props.getProperty("db.pool.max", "10")));
        config.setConnectionTimeout(Long.parseLong(props.getProperty("db.pool.timeout", "30000")));
        config.setPoolName("DCS-Pool");

        dataSource = new HikariDataSource(config);

        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .load()
                .migrate();
    }

    public static Connection getConnection() throws SQLException {
        if (dataSource == null) throw new IllegalStateException("DatabaseManager não foi inicializado.");
        return dataSource.getConnection();
    }

    public static boolean isAvailable() {
        if (dataSource == null) return false;
        try (Connection c = dataSource.getConnection()) { return c.isValid(2); }
        catch (SQLException e) { return false; }
    }

    public static void close() {
        if (dataSource != null && !dataSource.isClosed()) dataSource.close();
    }

    private static Properties loadProperties() {
        Properties p = new Properties();
        try (InputStream is = DatabaseManager.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (is != null) p.load(is);
        } catch (Exception ignored) {}
        return p;
    }
}
