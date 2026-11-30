package com.fleetmanager.exception;

public class InvalidStatusException extends FleetException {
    public InvalidStatusException(String message) {
        super(AppErrorCode.INVALID_STATUS, message);
    }
}
