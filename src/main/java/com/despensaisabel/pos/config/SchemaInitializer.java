package com.despensaisabel.pos.config;

import org.flywaydb.core.Flyway;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class SchemaInitializer {

    private final DatabaseConfig databaseConfig;

    public SchemaInitializer(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public void initialize() throws SQLException {
        if (databaseConfig.isSqlite()) {
            runSqliteMigrations();
        } else {
            ensureSqlServerDatabaseExists();
            runSqlServerMigrations();
        }
    }

    private void runSqliteMigrations() {
        Flyway flyway = Flyway.configure()
                .dataSource(databaseConfig.getDataSource())
                .locations("classpath:db/migration/sqlite")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
        flyway.migrate();
    }

    private void ensureSqlServerDatabaseExists() throws SQLException {
        String dbName = databaseConfig.getDatabaseName().replace("]", "]]");
        String sql = "IF DB_ID(N'" + dbName.replace("'", "''") + "') IS NULL CREATE DATABASE [" + dbName + "];";
        try (Connection conn = databaseConfig.getMasterConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private void runSqlServerMigrations() {
        Flyway flyway = Flyway.configure()
                .dataSource(databaseConfig.getDataSource())
                .locations("classpath:db/migration/sqlserver")
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .outOfOrder(false)
                .load();
        flyway.migrate();
    }
}
