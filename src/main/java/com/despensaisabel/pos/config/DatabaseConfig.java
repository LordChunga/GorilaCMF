package com.despensaisabel.pos.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DatabaseConfig {

    private static final Pattern REG_VALUE_PATTERN = Pattern.compile("\\s+REG_SZ\\s+(\\d+)");

    private final Properties properties;
    private final String dbType;
    private final String appVersion;
    private String githubRepo;

    private final String host;
    private final String instance;
    private final String port;
    private final String databaseName;
    private final String username;
    private final String password;
    private final boolean integratedSecurity;
    private final boolean encrypt;
    private final boolean trustServerCertificate;
    private final int loginTimeout;

    private volatile HikariDataSource dataSource;

    public DatabaseConfig() {
        this.properties = loadProperties();
        this.dbType = readSetting(properties, "DB_TYPE", "db.type", "sqlite").toLowerCase();
        this.appVersion = readSetting(properties, "APP_VERSION", "app.version", "2.4.0");
        this.githubRepo = readSetting(properties, "GITHUB_REPO", "github.repo", "LordChunga/GorilaCMF");

        this.host = readSetting(properties, "DB_HOST", "db.host", "localhost");
        this.instance = readSetting(properties, "DB_INSTANCE", "db.instance", "SQLEXPRESS");
        this.port = readSetting(properties, "DB_PORT", "db.port", "");
        this.databaseName = readSetting(properties, "DB_NAME", "db.database", "DespensaIsabelPOS");
        this.username = readSetting(properties, "DB_USER", "db.username", "sa");
        this.password = readSetting(properties, "DB_PASSWORD", "db.password", "");
        this.integratedSecurity = Boolean.parseBoolean(
                readSetting(properties, "DB_INTEGRATED_SECURITY", "db.integratedSecurity", "true"));
        this.encrypt = Boolean.parseBoolean(
                readSetting(properties, "DB_ENCRYPT", "db.encrypt", "true"));
        this.trustServerCertificate = Boolean.parseBoolean(
                readSetting(properties, "DB_TRUST_CERT", "db.trustServerCertificate", "true"));
        this.loginTimeout = Integer.parseInt(
                readSetting(properties, "DB_LOGIN_TIMEOUT", "db.loginTimeout", "5"));
    }

    public boolean isSqlite() {
        return !"sqlserver".equalsIgnoreCase(dbType);
    }

    public String getDbType() {
        return dbType;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public String getGithubRepo() {
        return githubRepo;
    }

    public void setAndSaveGithubRepo(String repo) {
        this.githubRepo = repo != null ? repo.trim() : "";
        saveProperty("github.repo", this.githubRepo);
    }

    public void saveProperty(String key, String value) {
        properties.setProperty(key, value != null ? value : "");
        Path target = AppPaths.getConfigFile();
        try (OutputStream out = Files.newOutputStream(target)) {
            properties.store(out, "GorillaCMF Configuration");
        } catch (IOException ex) {
            AppPaths.appendLog("ERROR", "No se pudo guardar database.properties: " + ex.getMessage());
        }
    }

    public DataSource getDataSource() {
        if (dataSource == null || dataSource.isClosed()) {
            synchronized (this) {
                if (dataSource == null || dataSource.isClosed()) {
                    dataSource = isSqlite() ? createSqliteDataSource() : createSqlServerDataSource();
                }
            }
        }
        return dataSource;
    }

    public Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    public Connection getMasterConnection() throws SQLException {
        String url = buildSqlServerJdbcUrl("master");
        if (integratedSecurity) {
            return DriverManager.getConnection(url);
        }
        return DriverManager.getConnection(url, username, password);
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    public String getDatabaseName() {
        return isSqlite() ? AppPaths.getSqliteDatabaseFile().getFileName().toString() : databaseName;
    }

    public String buildJdbcUrl(String targetDatabase) {
        if (isSqlite()) {
            return "jdbc:sqlite:" + AppPaths.getSqliteDatabaseFile().toAbsolutePath();
        }
        return buildSqlServerJdbcUrl(targetDatabase);
    }

    private HikariDataSource createSqliteDataSource() {
        Path dbFile = AppPaths.getSqliteDatabaseFile();
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");
        config.setPoolName("GorillaCMFSqlitePool");
        config.setMaximumPoolSize(4);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(10_000);
        config.setConnectionInitSql("PRAGMA foreign_keys = ON; PRAGMA journal_mode = WAL; PRAGMA busy_timeout = 5000;");
        AppPaths.appendLog("INFO", "Iniciando base SQLite embebida en: " + dbFile.toAbsolutePath());
        return new HikariDataSource(config);
    }

    private HikariDataSource createSqlServerDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(buildSqlServerJdbcUrl(databaseName));
        if (!integratedSecurity) {
            config.setUsername(username);
            config.setPassword(password);
        }
        config.setPoolName("GorillaCMFSqlServerPool");
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10_000);
        config.setIdleTimeout(300_000);
        config.setMaxLifetime(1_200_000);
        config.setConnectionTestQuery("SELECT 1");
        AppPaths.appendLog("INFO", "Iniciando pool SQL Server: " + databaseName);
        return new HikariDataSource(config);
    }

    private String buildSqlServerJdbcUrl(String targetDatabase) {
        StringBuilder url = new StringBuilder("jdbc:sqlserver://");
        url.append(host);

        String resolvedPort = resolvePortIfNeeded();
        if (resolvedPort != null && !resolvedPort.isBlank()) {
            url.append(":").append(resolvedPort.trim());
        } else if (instance != null && !instance.isBlank()) {
            url.append("\\").append(instance.trim());
        }

        url.append(";databaseName=").append(targetDatabase);
        url.append(";encrypt=").append(encrypt);
        url.append(";trustServerCertificate=").append(trustServerCertificate);
        url.append(";loginTimeout=").append(loginTimeout);
        if (integratedSecurity) {
            url.append(";integratedSecurity=true");
        }
        return url.toString();
    }

    private String resolvePortIfNeeded() {
        if (port != null && !port.isBlank()) {
            return port.trim();
        }
        if (instance == null || instance.isBlank() || !isLocalHost(host)) {
            return null;
        }
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            return null;
        }
        return detectLocalInstanceTcpPort(instance.trim());
    }

    private boolean isLocalHost(String hostName) {
        if (hostName == null) {
            return false;
        }
        String h = hostName.trim().toLowerCase();
        return "localhost".equals(h) || "127.0.0.1".equals(h) || ".".equals(h);
    }

    private String detectLocalInstanceTcpPort(String instanceName) {
        String staticPort = queryRegistryPort(instanceName, "TcpPort");
        if (staticPort != null && !staticPort.isBlank()) {
            return staticPort;
        }
        return queryRegistryPort(instanceName, "TcpDynamicPorts");
    }

    private String queryRegistryPort(String instanceName, String valueName) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "reg", "query",
                    "HKLM\\SOFTWARE\\Microsoft\\Microsoft SQL Server",
                    "/s", "/v", valueName);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String currentKey = "";
            String suffix = "." + instanceName.toLowerCase() + "\\mssqlserver\\supersocketnetlib\\tcp\\ipall";

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("HKEY_LOCAL_MACHINE\\")) {
                        currentKey = trimmed.toLowerCase();
                    } else if (currentKey.endsWith(suffix) && trimmed.startsWith(valueName)) {
                        Matcher m = REG_VALUE_PATTERN.matcher(trimmed);
                        if (m.find()) {
                            String found = m.group(1);
                            if (!"0".equals(found)) {
                                return found;
                            }
                        }
                    }
                }
            }
            process.waitFor();
        } catch (Exception ignored) {
        }
        return null;
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        // 1. Primero defaults desde classpath
        String bundledVersion = null;
        try (InputStream in = DatabaseConfig.class.getResourceAsStream("/database.properties")) {
            if (in != null) {
                props.load(in);
                bundledVersion = props.getProperty("app.version");
            }
        } catch (IOException ignored) {
        }
        // 2. Sobrescribe con %LOCALAPPDATA%\GorillaCMF\database.properties (se crea si no existe)
        Path appDataConfig = AppPaths.getConfigFile();
        if (Files.exists(appDataConfig)) {
            try (InputStream in = Files.newInputStream(appDataConfig)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        // 3. Mantener siempre la versión compilada del ejecutable al actualizar la app
        if (bundledVersion != null && !bundledVersion.isBlank()) {
            props.setProperty("app.version", bundledVersion.trim());
        }
        return props;
    }

    private String readSetting(Properties props, String envKey, String propKey, String defaultValue) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = props.getProperty(propKey);
        return propVal != null ? propVal.trim() : defaultValue;
    }
}
