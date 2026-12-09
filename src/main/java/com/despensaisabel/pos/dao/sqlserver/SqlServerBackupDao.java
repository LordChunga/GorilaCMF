package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.BackupDao;
import com.despensaisabel.pos.dao.DataAccessException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class SqlServerBackupDao implements BackupDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerBackupDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public void createNativeSqlBackup(Path destinationFile) {
        String dbName = databaseConfig.getDatabaseName().replace("]", "]]");
        String escapedPath = destinationFile.toAbsolutePath().toString().replace("'", "''");
        String sql = "BACKUP DATABASE [" + dbName + "] TO DISK = N'" + escapedPath
                + "' WITH FORMAT, INIT, NAME = N'DespensaIsabelPOS-FullBackup';";

        try (Connection conn = databaseConfig.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException ex) {
            throw new DataAccessException("No se pudo crear el backup nativo (.bak): " + ex.getMessage(), ex);
        }
    }

    @Override
    public void restoreNativeSqlBackup(Path sourceBackupFile) {
        Path abs = sourceBackupFile.toAbsolutePath();
        if (!Files.exists(abs) || !Files.isRegularFile(abs)) {
            throw new DataAccessException("El archivo de backup (.bak) seleccionado no existe.", null);
        }

        String dbName = databaseConfig.getDatabaseName().replace("]", "]]");
        String escapedPath = abs.toString().replace("'", "''");

        databaseConfig.close();

        try (Connection conn = databaseConfig.getMasterConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER DATABASE [" + dbName + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE;");
            try {
                stmt.execute("RESTORE DATABASE [" + dbName + "] FROM DISK = N'" + escapedPath + "' WITH REPLACE;");
            } finally {
                stmt.execute("ALTER DATABASE [" + dbName + "] SET MULTI_USER;");
            }
        } catch (SQLException ex) {
            throw new DataAccessException("No se pudo restaurar el backup de SQL Server (.bak): " + ex.getMessage(), ex);
        }
    }

    @Override
    public String getDefaultBackupDirectory() {
        String sql = "SELECT CAST(SERVERPROPERTY('InstanceDefaultBackupPath') AS NVARCHAR(400));";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String path = rs.getString(1);
                if (path != null && !path.isBlank()) {
                    return path;
                }
            }
            return System.getProperty("user.home");
        } catch (SQLException ex) {
            return System.getProperty("user.home");
        }
    }
}
