package com.fleetmanager.exception;

public class NodeOnboardingException extends RuntimeException {

    public NodeOnboardingException(String message) {
        super(message);
    }

    public NodeOnboardingException(String message, Throwable cause) {
        super(message, cause);
    }
}
