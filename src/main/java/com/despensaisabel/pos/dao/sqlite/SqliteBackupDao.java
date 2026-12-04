package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.BackupDao;
import com.despensaisabel.pos.dao.DataAccessException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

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
    public String getDefaultBackupDirectory() {
        return AppPaths.getBackupDir().toAbsolutePath().toString();
    }
}
