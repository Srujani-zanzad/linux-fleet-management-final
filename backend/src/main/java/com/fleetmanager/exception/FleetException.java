package com.fleetmanager.exception;

public abstract class FleetException extends RuntimeException {
    private final AppErrorCode errorCode;

    public FleetException(AppErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public FleetException(AppErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public AppErrorCode getErrorCode() {
        return errorCode;
    }
}
