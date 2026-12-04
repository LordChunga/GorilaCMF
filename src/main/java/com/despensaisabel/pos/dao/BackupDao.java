package com.despensaisabel.pos.dao;

import java.nio.file.Path;

public interface BackupDao {

    void createNativeSqlBackup(Path destinationFile);

    String getDefaultBackupDirectory();
}
