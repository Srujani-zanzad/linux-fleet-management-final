package com.fleetmanager.exception;

public class NodeNotFoundException extends FleetException {
    public NodeNotFoundException(String message) {
        super(AppErrorCode.NODE_NOT_FOUND, message);
    }
}
