package com.despensaisabel.pos.service.arca;

public class ArcaException extends RuntimeException {

    private final boolean networkError;

    public ArcaException(String message, boolean networkError) {
        super(message);
        this.networkError = networkError;
    }

    public ArcaException(String message, Throwable cause, boolean networkError) {
        super(message, cause);
        this.networkError = networkError;
    }

    public boolean isNetworkError() {
        return networkError;
    }
}
