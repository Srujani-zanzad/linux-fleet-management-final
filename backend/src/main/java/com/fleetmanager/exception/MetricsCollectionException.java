package com.fleetmanager.exception;

public class MetricsCollectionException extends FleetException {
    public MetricsCollectionException(String message) {
        super(AppErrorCode.METRICS_COLLECTION_FAILED, message);
    }
    
    public MetricsCollectionException(String message, Throwable cause) {
        super(AppErrorCode.METRICS_COLLECTION_FAILED, message, cause);
    }
}
