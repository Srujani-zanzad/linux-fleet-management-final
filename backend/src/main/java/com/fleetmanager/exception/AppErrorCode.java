package com.fleetmanager.exception;

public enum AppErrorCode {
    NODE_NOT_FOUND(404),
    INVALID_STATUS(400),
    METRICS_COLLECTION_FAILED(422),
    NODE_ALREADY_EXISTS(409);

    private final int statusCode;

    AppErrorCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
