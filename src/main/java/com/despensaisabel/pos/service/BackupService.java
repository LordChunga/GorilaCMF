package com.despensaisabel.pos.service;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.config.SchemaInitializer;
import com.despensaisabel.pos.dao.BackupDao;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BackupService {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BackupDao backupDao;
    private final AuditService auditService;
    private final DatabaseConfig databaseConfig;
    private final SchemaInitializer schemaInitializer;

    public BackupService(
            BackupDao backupDao,
            AuditService auditService,
            DatabaseConfig databaseConfig,
            SchemaInitializer schemaInitializer) {
        this.backupDao = backupDao;
        this.auditService = auditService;
        this.databaseConfig = databaseConfig;
        this.schemaInitializer = schemaInitializer;
    }

    public String getBackupExtension() {
        return databaseConfig.isSqlite() ? ".db" : ".bak";
    }

    public Path createManualBackup(Path customDestination) {
        Path target = customDestination;
        if (target == null) {
            String dir = backupDao.getDefaultBackupDirectory();
            String fileName = "GorillaCMF_" + LocalDateTime.now().format(TS_FMT) + getBackupExtension();
            target = Path.of(dir, fileName);
        }
        backupDao.createNativeSqlBackup(target);
        auditService.record("BACKUP_MANUAL", "Database", "Respaldo creado en: " + target);
        return target;
    }

    public synchronized Path restoreFromBackup(Path backupFile) {
        if (backupFile == null || !Files.exists(backupFile)) {
            throw new ServiceException("Seleccioná un archivo de copia de seguridad válido.");
        }
        String expectedExt = getBackupExtension().toLowerCase();
        String fileName = backupFile.getFileName().toString().toLowerCase();
        if (!fileName.endsWith(expectedExt)) {
            throw new ServiceException("El archivo seleccionado debe tener extensión " + expectedExt + ".");
        }

        // 1. Crear copia de seguridad preventiva antes de sobrescribir
        Path safetyBackup = Path.of(
                backupDao.getDefaultBackupDirectory(),
                "GorillaCMF_PRE_RESTORE_" + LocalDateTime.now().format(TS_FMT) + expectedExt);
        try {
            backupDao.createNativeSqlBackup(safetyBackup);
        } catch (Exception ex) {
            AppPaths.appendLog("WARN", "No se pudo crear backup preventivo antes de restaurar: " + ex.getMessage());
        }

        // 2. Restaurar la copia de seguridad elegida
        backupDao.restoreNativeSqlBackup(backupFile);

        // 3. Ejecutar migraciones Flyway por si el backup proviene de una versión anterior (ej. v2.1.0 -> v2.2.0)
        try {
            schemaInitializer.initialize();
        } catch (Exception ex) {
            throw new ServiceException("El archivo se restauró pero falló la actualización del esquema: " + ex.getMessage(), ex);
        }

        auditService.record("BACKUP_RESTAURADO", "Database",
                "Importado desde: " + backupFile.getFileName() + " | Respaldo previo: " + safetyBackup.getFileName());
        AppPaths.appendLog("INFO", "Backup restaurado desde " + backupFile + " (respaldo previo: " + safetyBackup + ")");
        return safetyBackup;
    }

    public Path ensureDailyAutoBackup() {
        String dir = backupDao.getDefaultBackupDirectory();
        String fileName = "GorillaCMF_AUTO_" + LocalDate.now().format(DAY_FMT) + getBackupExtension();
        Path target = Path.of(dir, fileName);
        if (Files.exists(target)) {
            return target;
        }
        backupDao.createNativeSqlBackup(target);
        auditService.record("BACKUP_AUTOMATICO", "Database", "Backup diario automático: " + target);
        return target;
    }

    public String getDefaultBackupDirectory() {
        return backupDao.getDefaultBackupDirectory();
    }
}
