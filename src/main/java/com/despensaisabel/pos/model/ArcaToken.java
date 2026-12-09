package com.despensaisabel.pos.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record ArcaToken(
        String serviceName,
        String ambiente,
        String token,
        String sign,
        Instant generationTime,
        Instant expirationTime) {

    public boolean isValidForUse() {
        if (token == null || token.isBlank() || sign == null || sign.isBlank() || expirationTime == null) {
            return false;
        }
        return Instant.now().plus(15, ChronoUnit.MINUTES).isBefore(expirationTime);
    }
}
