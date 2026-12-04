package com.despensaisabel.pos.model;

public record UpdateInfo(
        String currentVersion,
        String latestVersion,
        String releaseUrl,
        String releaseNotes,
        boolean updateAvailable,
        String message) {
}
