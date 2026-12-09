package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.dao.DataAccessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;

class SqliteBackupDaoTest {

    @Test
    void rejectsCorruptOrNonSqliteBackupBeforeTouchingLiveDb(@TempDir Path tempDir) throws Exception {
        Path fakeDb = tempDir.resolve("falso.db");
        Files.writeString(fakeDb, "esto no es un archivo sqlite");

        SqliteBackupDao dao = new SqliteBackupDao(null);
        assertThrows(DataAccessException.class, () -> dao.restoreNativeSqlBackup(fakeDb));
    }

    @Test
    void rejectsMissingBackupFile(@TempDir Path tempDir) {
        Path missing = tempDir.resolve("inexistente.db");
        SqliteBackupDao dao = new SqliteBackupDao(null);
        assertThrows(DataAccessException.class, () -> dao.restoreNativeSqlBackup(missing));
    }
}
