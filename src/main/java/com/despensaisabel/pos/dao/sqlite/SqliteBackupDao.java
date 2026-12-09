package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.BackupDao;
import com.despensaisabel.pos.dao.DataAccessException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

public class SqliteBackupDao implements BackupDao {

    private final DatabaseConfig databaseConfig;

    public SqliteBackupDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public void createNativeSqlBackup(Path destinationFile) {
        try {
            Path abs = destinationFile.toAbsolutePath();
            if (abs.getParent() != null) {
                Files.createDirectories(abs.getParent());
            }
            Files.deleteIfExists(abs);
            String escaped = abs.toString().replace("'", "''");
            try (Connection conn = databaseConfig.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute("VACUUM INTO '" + escaped + "';");
            }
        } catch (SQLException | IOException ex) {
            throw new DataAccessException("No se pudo crear el backup SQLite (.db): " + ex.getMessage(), ex);
        }
    }

    @Override
    public void restoreNativeSqlBackup(Path sourceBackupFile) {
        Path absSource = sourceBackupFile.toAbsolutePath();
        if (!Files.exists(absSource) || !Files.isRegularFile(absSource)) {
            throw new DataAccessException("El archivo de backup seleccionado no existe: " + absSource, null);
        }

        validateSqliteBackupFile(absSource);

        Path liveDb = AppPaths.getSqliteDatabaseFile().toAbsolutePath();
        if (absSource.equals(liveDb)) {
            throw new DataAccessException("El archivo elegido es la base de datos activa actual.", null);
        }

        // Cerrar pool HikariCP para liberar los locks del archivo .db / -wal / -shm en Windows
        databaseConfig.close();

        try {
            if (liveDb.getParent() != null) {
                Files.createDirectories(liveDb.getParent());
            }
            Files.deleteIfExists(Path.of(liveDb + "-wal"));
            Files.deleteIfExists(Path.of(liveDb + "-shm"));
            Files.copy(absSource, liveDb, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new DataAccessException("No se pudo reemplazar la base de datos local: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String getDefaultBackupDirectory() {
        return AppPaths.getBackupDir().toAbsolutePath().toString();
    }

    private void validateSqliteBackupFile(Path backupFile) {
        String url = "jdbc:sqlite:" + backupFile.toAbsolutePath();
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("PRAGMA integrity_check;")) {
                if (!rs.next() || !"ok".equalsIgnoreCase(rs.getString(1))) {
                    throw new DataAccessException("El archivo .db está dañado o no es una base SQLite válida.", null);
                }
            }
            Set<String> tables = new HashSet<>();
            try (ResultSet rs = stmt.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table';")) {
                while (rs.next()) {
                    tables.add(rs.getString(1).toLowerCase());
                }
            }
            if (!tables.contains("products") || !tables.contains("ventas") || !tables.contains("clients")) {
                throw new DataAccessException(
                        "El archivo seleccionado es SQLite pero no corresponde a un backup válido de GorillaCMF.", null);
            }
        } catch (DataAccessException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DataAccessException("El archivo elegido no es un backup SQLite válido (.db): " + ex.getMessage(), ex);
        }
    }
}
