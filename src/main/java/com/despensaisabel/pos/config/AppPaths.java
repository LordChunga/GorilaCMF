package com.despensaisabel.pos.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AppPaths {

    private static final String APP_FOLDER_NAME = "GorillaCMF";
    private static final DateTimeFormatter LOG_TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AppPaths() {
    }

    public static Path getAppDataDir() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path dir;
        if (localAppData != null && !localAppData.isBlank()) {
            dir = Path.of(localAppData, APP_FOLDER_NAME);
        } else {
            dir = Path.of(System.getProperty("user.home"), "." + APP_FOLDER_NAME.toLowerCase());
        }
        ensureDir(dir);
        return dir;
    }

    public static Path getConfigFile() {
        Path configFile = getAppDataDir().resolve("database.properties");
        if (!Files.exists(configFile)) {
            try (InputStream in = AppPaths.class.getResourceAsStream("/database.properties")) {
                if (in != null) {
                    Files.copy(in, configFile);
                }
            } catch (IOException ignored) {
            }
        }
        return configFile;
    }

    public static Path getSqliteDatabaseFile() {
        return getAppDataDir().resolve("gorillacmf.db");
    }

    public static Path getBackupDir() {
        Path dir = getAppDataDir().resolve("backups");
        ensureDir(dir);
        return dir;
    }

    public static Path getLogsDir() {
        Path dir = getAppDataDir().resolve("logs");
        ensureDir(dir);
        return dir;
    }

    public static Path getArcaDir() {
        Path dir = getAppDataDir().resolve("arca");
        ensureDir(dir);
        return dir;
    }

    public static void appendLog(String level, String message) {
        try {
            Path logFile = getLogsDir().resolve("gorillacmf.log");
            String line = "[" + LocalDateTime.now().format(LOG_TS) + "] [" + level + "] " + message + System.lineSeparator();
            Files.writeString(logFile, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }

    private static void ensureDir(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
    }
}
