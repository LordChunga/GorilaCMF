package com.despensaisabel.pos.service;

import com.despensaisabel.pos.config.DatabaseConfig;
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

    public BackupService(BackupDao backupDao, AuditService auditService, DatabaseConfig databaseConfig) {
        this.backupDao = backupDao;
        this.auditService = auditService;
        this.databaseConfig = databaseConfig;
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
