package com.despensaisabel.pos.service;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.model.UpdateInfo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.awt.Desktop;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class UpdateCheckService {

    private final DatabaseConfig databaseConfig;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public UpdateCheckService(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    public String getCurrentVersion() {
        return databaseConfig.getAppVersion();
    }

    public String getConfiguredRepo() {
        return databaseConfig.getGithubRepo();
    }

    public void saveGithubRepo(String repo) {
        databaseConfig.setAndSaveGithubRepo(repo);
    }

    public UpdateInfo checkForUpdates() {
        String current = databaseConfig.getAppVersion();
        String repo = databaseConfig.getGithubRepo();
        if (repo == null || repo.isBlank() || !repo.contains("/")) {
            return new UpdateInfo(current, current, "", "", false,
                    "Configurá tu repositorio de GitHub (ej. usuario/GorillaCMF) para verificar actualizaciones.");
        }

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(4))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.github.com/repos/" + repo.trim() + "/releases/latest"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "GorillaCMF-POS/" + current)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 404) {
                return new UpdateInfo(current, current, "", "", false,
                        "No se encontraron releases publicados en GitHub para " + repo + ".");
            }
            if (response.statusCode() != 200) {
                return new UpdateInfo(current, current, "", "", false,
                        "GitHub respondió con estado HTTP " + response.statusCode() + ".");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String tag = root.path("tag_name").asText("").trim();
            String latest = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
            String url = root.path("html_url").asText("");
            String notes = root.path("body").asText("");

            if (latest.isBlank()) {
                return new UpdateInfo(current, current, url, "", false, "No se pudo leer la versión del último release.");
            }

            boolean newer = compareVersions(latest, current) > 0;
            String msg = newer
                    ? "¡Nueva versión disponible: v" + latest + " (tenés v" + current + ")!"
                    : "Tenés la última versión instalada (v" + current + ").";

            AppPaths.appendLog("INFO", "Update check (" + repo + "): " + msg);
            return new UpdateInfo(current, latest, url, notes, newer, msg);
        } catch (Exception ex) {
            AppPaths.appendLog("WARN", "Error al buscar actualizaciones: " + ex.getMessage());
            return new UpdateInfo(current, current, "", "", false,
                    "No se pudo conectar con GitHub (" + ex.getMessage() + ").");
        }
    }

    public void openReleasePage(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ex) {
            throw new ServiceException("No se pudo abrir el enlace de descarga: " + ex.getMessage(), ex);
        }
    }

    private int compareVersions(String v1, String v2) {
        String[] p1 = v1.replaceAll("[^0-9.]", "").split("\\.");
        String[] p2 = v2.replaceAll("[^0-9.]", "").split("\\.");
        int max = Math.max(p1.length, p2.length);
        for (int i = 0; i < max; i++) {
            int n1 = (i < p1.length && !p1[i].isBlank()) ? Integer.parseInt(p1[i]) : 0;
            int n2 = (i < p2.length && !p2[i].isBlank()) ? Integer.parseInt(p2[i]) : 0;
            if (n1 != n2) {
                return Integer.compare(n1, n2);
            }
        }
        return 0;
    }
}
